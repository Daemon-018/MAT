# Monarch AI Terminal (MAT) - Architecture

## Vision
MAT is an Android-first, local-first AI-agent terminal workspace. The UI is inspired by OpenCode's minimalist chat and Termux's terminal UX. The system provides one unified chat interface through which users can build software, learn, perform authorized security testing (red/blue team), manage files, run commands, and orchestrate AI agents.

## Design Principles
- **Local-first**: Core functionality must work offline. Network/hosted models are opt-in and clearly labeled.
- **Single surface**: Build/Learn/Red Team/Blue Team/Terminal are task contexts in the same chat, not separate apps.
- **Security by default**: Explicit scopes, per-tool permissions, approvals for destructive/privileged actions, audit logs, workspace isolation, path/arg validation, timeouts, cancellation, resource limits.
- **License-aware**: Only integrate FOSS with compatible licenses. Termux app is GPLv3; `terminal-emulator` and `terminal-view` are Apache-2.0. Be careful about linking/redistribution.
- **Android-realistic**: Don't assume desktop agents run unchanged. Account for SELinux, scoped storage, permissions, NDK, limited resources, no root assumptions.
- **Modular & testable**: Clear boundaries, DI-friendly, small verifiable milestones.

## High-Level Modules
| Module | Purpose | Notes |
|---|---|---|
| `app` (Android) | Entry point, activities/services, navigation, permissions UI | Use Kotlin + Jetpack Compose. Target API/compileSdk per AGP/AndroidX current stable. |
| `core:ui` | Design system, chat components, session sidebar, selectors, approvals, diffs | Compose Material 3, dark-first theme |
| `core:design` | Tokens, typography, icons, theming | Shared |
| `core:model` | Data models (messages, sessions, tasks, plans, tool calls) | Kotlinx Serialization |
| `core:datastore` | Preferences, permissions, scopes, audit config | DataStore Preferences |
| `core:database` | Sessions, messages, history, checkpoints metadata | Room (or SQLDelight). Plan for migrations |
| `core:navigation` | Compose Navigation with type-safe routes |  |
| `core:common` | Utils, Result/Flow, logging, validation |  |
| `feature:chat` | Unified chat UI/state, streaming, task context shortcuts | Coordinator integration |
| `feature:terminal` | Terminal tab/view, integrate or reuse Termux terminal libs where appropriate | Can wrap `terminal-view`/`terminal-emulator` or embed PTY. Must respect licenses. |
| `feature:workspace` | File browser, editor integration points, read/write with sandbox | Scoped storage aware, path traversal prevention |
| `feature:agents` | Agent adapters (OpenCode, Freebuff), capability discovery, routing | Pluggable interface |
| `feature:orchestrator` | Coordinator/planner, tool registry, approvals, execution policy | Central policy enforcement |
| `feature:tools` | Built-in tools (fs, shell, git, http, search, network scan stubs with scope) | Each tool declares permissions |
| `feature:git` | JGit or Git integration, diffs, checkpoints, stash/recover | Use `org.eclipse.jgit` if compatible on Android |
| `feature:models` | Local model runtime management (llama.cpp/gguf), downloads, quant selection, hardware caps | See compatibility report |
| `feature:audit` | Append-only audit log (structured), export, redaction | Tamper-evident considerations where possible |
| `feature:security` | Scope manager, permission gate, credential redaction, safe modes | Critical path |

## Data Flow (Simplified)
1. User message in chat -> Orchestrator (Coordinator)
2. Coordinator classifies task/context (build/learn/red/blue/general), selects agents/tools, builds plan
3. Agent adapter streams thoughts/tool calls with proposals
4. Orchestrator checks permissions/scope/approvals; if needed, prompts user
5. Tools execute with validation/timeouts; results streamed back
6. File changes produce diffs; Git checkpoints created as configured
7. All actions logged to audit
8. Response rendered with citations/tool trace

## Termux Integration Strategy
Termux is GPLv3. `terminal-emulator` and `terminal-view` are Apache-2.0. 
Options:
- **Reuse**: Integrate `terminal-emulator` and `terminal-view` as libraries (Apache-2.0 parts) where clean. `termux-shared` has its own license (see Termux repo exceptions) - inspect carefully.
- **Embed PTY**: Implement minimal PTY wrapper using Android APIs + native code (like Termux JNI) if licensing/complexity dictates. Must still follow Android NDK rules.
- **External**: Open Termux sessions via intents only where user explicitly opts in (less integrated). Avoid forcing GPLv3 copyleft on entire MAT app if unnecessary; better to isolate or use Apache-2.0 modules.

Recommendation: Start with `terminal-view` + `terminal-emulator` (Apache-2.0) integrated as modules; isolate GPLv3 parts. Full Termux app integration as a library is complex; better to provide compatible terminal surface with Termux-like UX.

## Agent Adapters
- **OpenCode**: TypeScript-based CLI/agent (MIT). Can run via Node.js on Android (Termux/Node) or via local HTTP server spawned by app, or integrate logic where feasible. V2 has `@opencode/cli`. Android support is not guaranteed.
- **Freebuff**: npm package `freebuff` MIT, published as bundle with `bin/freebuff`. Also has community Termux forks. Like OpenCode, likely runs in Node; needs evaluation for Android/Termux environment.

Adapters must expose: capabilities, models, tools, permissions, streaming, cancellation, error handling.

## Local Inference
Options: `llama.cpp` (GGUF) via `ggml` bindings (C++/JNI), `MNN`, `MediaPipe LLM`, `koboldcpp`-style, or use existing apps via intents. `llama.cpp` is active (recent release v0.7.0) and has Android support paths; GGUF models common. Need to consider RAM/SoC, storage.

## Security Model
- **Scope**: Target allowlists (CIDR/domains/IPs), time windows, explicit consent per assessment type
- **Permissions**: Per tool (fs.read, fs.write, shell.exec, net.scan, git.*), approval modes (always/ask/never) with safe defaults
- **Validation**: Path normalization + jail to workspace, shell arg allowlists where possible, no shell interpolation of untrusted strings without escaping
- **Execution**: Timeouts, process cancellation, memory/cpu limits where OS allows
- **Audit**: Structured logs (timestamp, session, agent, tool, args hash/redacted, result summary, decision), append-only
- **Secrets**: Never log raw env/secrets; redaction; use Android Keystore if storing tokens
- **No self-modification**: Agent cannot change permission rules/scope

## Build System (Proposed)
- Android Gradle Plugin: use AGP 8.13.x (stable line available) with Gradle 8.14.x/9.x? Termux uses AGP 8.13.2 and Gradle wrapper pattern; be compatible. Prefer Gradle 8.14.3 for broad AndroidX compatibility unless forced otherwise.
- Kotlin 2.4.x stable, KSP 2.3.x, Compose BOM 2026.09.00 or recent stable 2025.12.x. Use version catalogs (`gradle/libs.versions.toml`).
- Java 17 (AGP 8+ requires JDK 17).
- Modules: `:app`, `:core:*`, `:feature:*`, optional `:lib:*` for vendored Apache-2.0 libs.
- NDK as needed for terminal/native/llama.cpp.
