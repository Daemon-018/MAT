# Reverse Engineering Architecture (MAT)

## Vision
Reverse engineering is a **task context inside the unified chat** (alongside Build/Learn/Red Team/Blue Team/Terminal), not a separate app. A user opens a workspace, imports an artifact (APK/DEX, `.so`, ELF, later PE/firmware), and works through a staged analysis pipeline — inventory -> static analysis -> decompilation -> dynamic observation -> report — with every action gated by the same scope, approval, and audit machinery the rest of MAT uses.

**Primary target (v1): Android artifacts** — APK/AAB, DEX/smali, resources/manifests, and bundled native `.so` libraries. Secondary targets (ELF/Linux, PE, firmware images) are designed for but added later; the pipeline below is target-agnostic by construction.

**Legal framing**: this context is for artifacts the user owns or is explicitly authorized to analyze (their own apps, licensed binaries, CTF/lab material, authorized assessment scope). Consent, target scope, and provenance of the artifact are recorded like any other red-team scope.

## Design Principles (inherited + RE-specific)
- **Local-first**: all parsing/decompilation runs on-device or on a user-provisioned local helper. Uploaded-artifact cloud analysis is opt-in and clearly labeled.
- **Artifacts are untrusted input**: everything parsed (manifests, DEX, ELF headers, archives, embedded scripts) is treated as hostile — size caps, depth caps, decompression-bomb limits, no code execution from the artifact.
- **Read-only by default**: static analysis never mutates the artifact; repackaging/signing/instrumentation are separate, explicitly approved capabilities.
- **Staged, resumable analysis**: each stage produces inspectable, persisted outputs so work survives a session restart and can be diffed across artifact versions.
- **Explainable outputs**: every decompiled construct or finding links back to file offset/address and the tool that produced it (traceability, not black-box summaries).
- **License-aware tooling**: same policy as the rest of MAT — vendor only FOSS with compatible licenses; document each tool in the dependency matrix.

## High-Level Modules
| Module | Purpose | Notes |
|---|---|---|
| `feature:reverseeng` | RE context entry point: artifact import, analysis session state, pipeline orchestration UI | Depends on `core:*` and orchestrator interfaces only |
| `feature:reverseeng:artifact` | Artifact store, manifest/entrypoint discovery, hashing, provenance + consent record | Content-addressed; original bytes immutable |
| `feature:reverseeng:static` | Format parsers: ZIP/APK, binary manifest (AXML), DEX/smali, ELF, resources | Pure Kotlin where possible; JNI only for native parsers |
| `feature:reverseeng:decompile` | Decompiler/analysis-tool adapter layer (pluggable backends) | See Tooling; runs as sandboxed subprocess or in-process |
| `feature:reverseeng:dynamic` | Instrumentation/observation adapters (Frida-style hooks, emulator/device runs) | Highest-privilege tier; approval always required |
| `feature:reverseeng:findings` | Findings model, notes, cross-references, export to report | Feeds chat citations and audit |
| `feature:tools` additions | `re.import`, `re.analyze`, `re.decompile`, `re.xref`, `re.export` tool declarations | Each declares permissions + approval mode |
| `feature:audit` additions | Structured events for every RE action (tool, args redacted, target hash, decision) | Same append-only log as all contexts |
| `feature:security` additions | RE scope (allowed artifact origins, allowed targets), read-only vs. mutating tier | No agent self-modification of RE scope |

Supporting existing modules: `core:model` (artifacts, analysis tasks, findings), `core:database` (sessions, stage outputs, xrefs), `feature:chat` (context selector + rendered results), `feature:terminal` (shell-out to CLI tools where used), `feature:orchestrator` (plan/approval policy).

## Analysis Pipeline
```
1. Import      -> copy artifact into workspace jail, hash (SHA-256), record source + consent
2. Inventory   -> container listing, manifest, permissions, entry points, ABI/arch, SDK levels
3. Static      -> class/method inventory, strings, resources, exported components, native symbols
4. Decompile   -> selected classes/functions to readable source (per-item, on demand)
5. XREF/Cross  -> build reference graph (who calls/uses/defines X), persist to DB
6. Dynamic     -> optional: run on emulator/device or instrumented process, capture traces
7. Findings    -> annotated issues with evidence (file offset / address / snippet)
8. Report      -> export Markdown/HTML with citations and audit trail
```
Stages 2-5 are the default loop; 6 requires the dynamic tier; 7-8 are always available. Each stage writes a **stage output** record so an interrupted analysis resumes without re-running.

## Data Flow
1. User selects the RE context and imports an artifact -> `re.import` tool proposal
2. Orchestrator checks RE scope + consent record; approval required for first import
3. Pipeline stages execute as declared tool calls (`re.analyze`, `re.decompile`, ...)
4. Large/long operations run as cancellable background tasks with timeouts and progress streamed into chat
5. Results (inventory, decompiled source, xrefs) render in a linked viewer panel; citations point back to offsets
6. Mutating/repackaging operations escalate to always-approve; dynamic instrumentation escalates further (explicit target confirmation)
7. Everything is audited; findings can be attached to the chat response as citations

## Tooling (candidates — to be verified against current versions and licenses)
| Capability | Candidate | License | Runtime on Android | Notes |
|---|---|---|---|---|
| APK/manifest/resource inventory | in-house parser (AXML/ZIP) + `aapt2`-style logic | own code | in-process | Avoids heavy toolchain; deterministic |
| DEX -> Java-ish source | jadx / jadx-cli | Apache-2.0 | JVM subprocess or ported core | Best-in-class readability; check headless Android feasibility |
| DEX disassembly | baksmali / smali | BSD-3 / MIT-ish | JVM or ported | Authoritative for exact bytecode |
| Bytecode inspection | dexlib2 | BSD-3 | JVM | Library form of baksmali |
| ELF/native analysis | readelf/objdump (binutils), lief, Ghidra headless (PCode) | GPL-2.0 (binutils), MIT (lief), Apache-2.0 (Ghidra) | Termux/pkg or desktop helper | GPL tools used as **separate processes**, never linked into MAT |
| Disassembly/decompilation framework | Ghidra headless, or rizin/radare2 | Apache-2.0 / LGPL-3.0 | rizin builds on Termux | LGPL dynamic/子 linking needs care; prefer subprocess isolation |
| Dynamic instrumentation | Frida | Apache-2.0 | frida-server on device/emulator | Requires root/emulator; approval always |
| Emulator-driven runs | Android emulator / AVD, or Termux-side execution | Apache-2.0 (AOSP) | Host-dependent | Desktop/Cloud fallback when device can't run it |
| Signature/cert inspection | apksig / `apksigner` logic | Apache-2.0 | Java/Kotlin | Read-only inspection first |

**Isolation rule**: any GPL/LGPL tool runs as an **external process** invoked through the terminal/tool layer (like Termux does), never statically or dynamically linked into the MAT APK, and never granted write access outside the workspace jail. This keeps MAT's license posture clean while still offering the full toolchain.

**Backend tiers** (adapters behind `reverseeng:decompile`):
1. **In-process Kotlin parsers** — inventory, strings, AXML, basic DEX (always available, offline)
2. **On-device subprocess** (Termux-style: jadx, baksmali, rizin) — optional, detected at runtime
3. **Local helper on desktop/cloud** — for heavyweight Ghidra/emulator work when the device is insufficient; clearly labeled as off-device

## Security Model (RE-specific additions)
- **Provenance & consent**: artifact source, owner/authorization statement, and scope window recorded at import; analysis refused without them.
- **Read-only default**: `re.import`/`re.analyze`/`re.decompile`/`re.xref` are read-only; `re.repackage`, `re.sign`, `re.instrument` sit in the mutating tier (always-approve, typed confirmation).
- **Parser hardening**: max archive entries, max uncompressed size (bomb guard), max nesting, per-file size caps, malformed-input fuzz tests in CI; parser crashes must never take down the app (isolated process/worker).
- **Workspace jail**: artifacts and all derived outputs live inside the workspace; no path traversal out; no execution of artifact code on import.
- **Tool output hygiene**: subprocess output streamed through the same redaction as other tools (secrets, tokens); timeouts + cancellation on every stage.
- **Audit**: structured events `{ts, session, artifactHash, stage, tool, argsRedacted, decision, duration}`; findings export includes the audit slice.
- **No privilege shortcuts**: RE context cannot widen its own scope or grant itself approvals — same rule as all contexts.

## UI/UX Surface
- Context chip in chat: **RE** (alongside Build/Learn/Red/Blue/Terminal)
- Artifact panel: import, hash, manifest summary, entry points
- Viewer tabs: Inventory / Source (decompiled) / Bytecode / Strings / Xrefs / Findings
- Clicking any finding jumps to file offset or address with surrounding context
- Progress card in chat for long stages with cancel
- Findings render as citable blocks in the chat response

## Open Questions / Risks
1. **Android feasibility of JVM tools** (jadx, Ghidra headless): RAM, storage, and JVM availability on-device — benchmark before committing to tier 2; tier 3 (helper) is the fallback.
2. **rzin/Ghidra binary size & startup time** on mid-range phones — may force helper-tier default.
3. **Emulator availability** for dynamic work — likely desktop-bound in v1; device-root path is opt-in and documented as such.
4. **Scale**: large games/apps (100k+ classes) need paging/incremental xref builds, not full-graph-in-memory.
5. **Version drift** of third-party tools — pin versions, verify in `DEPENDENCY_MATRIX.md`, re-check licenses.

## Milestone Placement
- **Milestone 6 (Learning/Red/Blue)** gains an RE sub-phase: scope + consent + read-only pipeline (stages 1-5, tier-1 parsers).
- **Follow-on milestone**: subprocess tool tier (jadx/baksmali/rizin) + viewer/xref UI.
- **Later**: dynamic instrumentation + emulator-driven analysis + repackaging tier.

## References
- Existing docs: [ARCHITECTURE](ARCHITECTURE.md), [DEPENDENCY_MATRIX](DEPENDENCY_MATRIX.md), [COMPATIBILITY_REPORT](COMPATIBILITY_REPORT.md), [FOLDER_STRUCTURE](FOLDER_STRUCTURE.md), [IMPLEMENTATION_PLAN](IMPLEMENTATION_PLAN.md)
