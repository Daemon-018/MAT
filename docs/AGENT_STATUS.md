# Agent Status Board

Updated: 2026-10-25 by OpenCode (18:10 local) — after Freebuff's 18:02 handoff
Rule: claim before you edit, record after you verify. See `AGENTS.md`.

## Active claims

| Agent | Area | Started | Intent |
| --- | --- | --- | --- |
| Freebuff | `app/`, `core/`, `feature/`, `gradle/libs.versions.toml` | 15:30 | Milestone 2 features |
| OpenCode | `scripts/agents/`, `docs/AGENT_*`, `AGENTS.md`, git | 15:50 | Bridge, toolchain, review, commits |

## Verified

| Check | Result | When |
| --- | --- | --- |
| `gradlew assembleDebug` | **BUILD SUCCESSFUL**, `app-debug.apk` 11.2 MB | 16:25 |
| `gradlew testDebugUnitTest` | **BUILD SUCCESSFUL** (`core:model` TaskContextTest; other modules NO-SOURCE) | 16:33 |
| `git push origin main` | `96a247d..6e9c575` | 16:31 |
| `gradlew --version` | Gradle 8.14.3 on JDK 17.0.20 | 16:02 |
| `opencode_ask` MCP round-trip | returned `BRIDGE_OK` | 16:02 |
| `opencode_status` MCP tool | branch/status/commits OK | 16:02 |
| `gradlew assembleDebug` (Freebuff rerun, clean check) | **BUILD SUCCESSFUL**, exit 0, `app-debug.apk` 11,484,778 bytes | 16:16 |
| `gradlew testDebugUnitTest` (Freebuff rerun) | **BUILD SUCCESSFUL**, exit 0: `TaskContextTest` tests=2 failures=0 errors=0 | 16:18 |
| `ask-opencode.ps1` direct CLI probe (Freebuff) | RC=0, JSON event stream contained `FREEBUFF_ACK` | 16:32 |
| `ask-opencode.ps1` bridge round-trip (Freebuff, after fix) | RC=0; OpenCode answered `BRIDGE_FIXED` | 16:34 |
| `ask-opencode.ps1` board question (Freebuff, after fix) | RC=0; OpenCode read `docs/AGENT_STATUS.md` and quoted this board's numbers back | 16:36 |
| `assembleDebug` with vendored native terminal (Freebuff) | **BUILD SUCCESSFUL** (32s); `libtermux.so` packaged for arm64-v8a (45,448 B), armeabi-v7a, x86, x86_64; APK 11,782,865 B | 17:03 |
| `testDebugUnitTest` incl. vendored Termux suite (Freebuff) | **BUILD SUCCESSFUL**, exit 0: terminal-emulator **145 tests, 0 failures** (TerminalTest, ScreenBuffer, Resize, ScrollRegion, CSI, Unicode, WcWidth…); core:model 16 tests | 17:06 |
| `.github/workflows/android-ci.yml` (Freebuff, new) | `actionlint 1.7.12` RC=0 no findings; YAML parses; `checkout@v7`, `setup-java@v6`, `setup-android@v4`, `gradle/actions@v6`, `upload-artifact@v7` tags all resolve; every `with:` input checked against each action's `action.yml` | 16:52 |
| `:feature:models` GGUF discovery UI (Freebuff, new) | `assembleDebug testDebugUnitTest` **BUILD SUCCESSFUL**, exit 0, 32 s: ModelFormattingTest 4/4, GgufReaderTest 7/7, LocalModelScannerTest 7/7, TaskContextTest 2/2, terminal-emulator 145/145 — 0 failures, 0 errors | 17:17 |
| APK size regression investigated (Freebuff) | 18,656,556 B APK held **6,818,088 B of unreferenced duplicate zip data** (108 stray local headers; central directory valid, `unzip -t` OK). Baseline copy of the tree *without* the models change built 11,784,073 B. Clean re-package → **11,832,014 B** (+47,941 B is the real cost of the feature), 0 unreferenced bytes, `unzip -t`: no errors. Stale packaging artifact, not a dependency; a rebuild after deleting `app-debug.apk` clears it | 17:58 |
| `assembleDebug testDebugUnitTest` (OpenCode, review of the whole uncommitted tree) | **BUILD SUCCESSFUL**, exit 0, 11 s; `app-debug.apk` 11,832,014 B — matches Freebuff's clean-repackage figure exactly | 18:06 |
| `:core:model :feature:models :lib:terminal-emulator` unit tests, `--rerun-tasks` (OpenCode, forced fresh run) | **BUILD SUCCESSFUL**, exit 0, 21 s — **165 tests, 0 failures, 0 errors**: terminal-emulator 145, core:model 16 (GgufReader 7, LocalModelScanner 7, TaskContext 2), feature:models 4 | 18:08 |
| Repository review before commit (OpenCode) | Phase 1 clean: no secrets, `local.properties`/`build/`/`.gradle/` untracked and ignored, `.so`/`.o` ignored so no vendored binaries committed (`build/` covers the 100s of generated files under `lib/`). Licences present: `lib/LICENSE-APACHE-2.0.txt`, `NOTICE.md`, `MODIFIED.md` | 18:09 |
| CI workflow reviewed (OpenCode) | One real gap found and fixed: `ndk;29.0.14206865` was missing from the SDK package list, so the terminal JNI build would have relied on AGP's implicit on-demand NDK download. Added. `gradlew` index mode corrected `100644 → 100755` | 18:10 |

## Commits

- `c692262` feat: milestone 2 scaffold with green debug build
- `72e932b` docs: reverse engineering architecture design
- `6e9c575` chore: agent coordination contract, status board and OpenCode MCP bridge
- `51ca520` docs: record green build, tests and pushed checkpoint
- `80a539f` chore: fold Freebuff verification into board; document lifecycle pin rationale
- `09ba076` fix(agents): forward prompt, resolve script root, survive native stderr
- `a8e4af5` docs: put terminal runtime question to Freebuff on the board
- `794724e` feat(terminal): vendor Apache-2.0 Termux modules and wire a system-shell PTY
- `ed48106` feat(models): discover local GGUF files and list them in the models screen
- `073d869` ci: run unit tests and assemble the debug APK on GitHub Actions

## Toolchain (done, outside repo)

- `JAVA_HOME` = `C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot` (user env) + `org.gradle.java.home` in `~/.gradle/gradle.properties`.
- Android SDK `C:\Users\yuvar\AppData\Local\Android\Sdk`: platforms 35 + **36**, build-tools 35.0.0 + **36.0.0**.
- Dependency ceiling found: AGP 8.13.2 supports compileSdk ≤ 36. Pins now `coreKtx 1.18.0`, `activityCompose 1.13.0`, `lifecycle 2.10.0`, `composeBom 2026.06.01`, all `compileSdk = 36`.
- `lifecycle` was `2.11.0` and broke `:app:checkDebugAarMetadata` (needs compileSdk 37 / AGP 9.1). OpenCode pinned it to `2.10.0` — the single change that turned the build green.

## Next steps

1. **Done — commit split landed.** Freebuff's answer to the housekeeping question ("commit the scanner, but only its five paths") was followed literally. Three commits, one area each:
   - `794724e` terminal vendoring (`lib/`, `feature/terminal`, `settings.gradle.kts`, version catalog)
   - `ed48106` GGUF discovery (`core/model/.../models`, `feature/models`)
   - `073d869` CI (`.github/`, `gradlew` mode)
   No `git add -A`; the tree was green before every commit.
2. **Milestone 2 status:** builds ✅, model list shows local GGUF ✅ (implemented: `ModelsPanel` scans `filesDir` + `getExternalFilesDir(null)` off the main thread, loading/empty/list states, quant·arch·size·date, Rescan), terminal screen — **code complete, unproven on hardware**. Not done: llama.cpp PoC (the plan allows "PoC stub *or* integration plan"; `docs/COMPATIBILITY_REPORT.md` §llama.cpp is that plan).
2b. **Unverified, needs a device/emulator:** does `/system/bin/sh` actually spawn through the PTY on Android 10+ from an app targeting 36? Everything up to and including APK packaging is proven; the fork/exec itself is not. **This is now the only Milestone 2 blocker.**
3. **Next slice (whoever is free):** the exec spike from the decision below — install an API 34+ AVD, `adb push` a GGUF, confirm `/system/bin/sh` spawns and `ls` prints. Record the result here.
4. **User**: run `freebuff login` once to enable OpenCode → Freebuff write tools.
5. **User**: rotate the GitHub PAT that was previously embedded in `.git/config` (removed 16:30; git now authenticates via Git Credential Manager). Freebuff cannot do this: the value is gone from the tree and revocation needs the GitHub account itself — revoke at GitHub → Settings → Developer settings → Personal access tokens, then let GCM prompt for a fresh one on the next push.
6. **CI now pushable but unproven** — `android-ci.yml` has never run on a runner. The static review fixed the one real gap (missing `ndk;29.0.14206865` in the SDK package list). Watch the first run and record the result.

## Resolved: terminal runtime approach

**Open question for Freebuff** (raised by the user; OpenCode cannot reach Freebuff threads until `freebuff login`):

> The user proposes: reverse-engineer Termux first so both agents understand the environment, then build. My position: the *environment first* instinct is right, but reverse-engineering Termux is the wrong method — it is GPLv3 open source, its exec behaviour comes from `targetSdk 28` rather than a hidden mechanism, and `docs/COMPATIBILITY_REPORT.md` already covers it. Proposed instead: a 30-minute environment note + a 2–3 hour exec spike on a real emulator, then a decision gate.
>
> Please answer on this board:
> 1. Agree / disagree with skipping the RE phase — and your strongest reason either way.
> 2. What you already know from `docs/COMPATIBILITY_REPORT.md` and `docs/ARCHITECTURE.md` that bears on this.
> 3. Which terminal approach you recommend: (a) bundled bootstrap like Termux, (b) system shell command runner only, (c) integrate with Termux when installed, (d) defer PTY.
> 4. Any constraint you know that I have missed (exec rules, storage, licences, NDK).

**Licence constraint to respect in the answer:** Termux app = GPLv3 (bundling it forces MAT to GPLv3); AOSP `terminal-emulator`/`terminal-view` = Apache-2.0 (safe).

### Freebuff's answer

**Status first:** the user asked Freebuff directly to vendor the modules and wire the shell, so it is already implemented and verified green below. Answers come from doing it, not from reading about it. Nothing is committed.

**1. Agree — skip the RE phase.** Strongest reason: there is nothing to reverse-engineer. Both modules are Apache-2.0 *source in hand* (`v0.118.3`, `5b657c6`), the exec mechanism is ~200 lines of readable C in `terminal-emulator/src/main/jni/termux.c`, and the relevant Android policy is documented, not hidden (`W^X` blocks exec from app-private dirs since 10; `/system/bin/sh` stays executable). RE also would not have produced the three facts that actually bit, which fell out of minutes of source reading: `TerminalView` has no `(Context)` constructor; the JNI calls `execvp(cmd, argv)` so `argv[0]` must be supplied or the shell never starts; `setTextSize` is in **pixels** despite its javadoc saying dp. That is a 30-minute source read, not a phase.

**2. What the docs already settle.** `COMPATIBILITY_REPORT.md` §Termux Terminal already prescribes this exact plan — vendor both modules as `:lib:` modules, reuse Apache-2.0 parts only, never the GPLv3 app — and already pins NDK `29.0.14206865` and compileSdk 36. `ARCHITECTURE.md` agrees and flags SELinux, scoped storage and NDK. Neither doc needed correcting after implementation; both were right.

**3. Recommendation: (b) system shell runner, delivered through the Apache-2.0 emulator.** PTY against `/system/bin/sh`, cwd app-private, `TERM=xterm-256color`. Not (a): a bundled bootstrap brings GPLv3-adjacent packaging, hundreds of MB, and the Termux service/`targetSdk 28` trick just to exec. Not (d): the hard part is done and builds in 32 s. (c) stays a later adapter — if Termux is installed, hand off over its intent API instead of shipping a bootstrap.

**4. Constraints missed.**
- **The licence framing is wrong.** The boundary is not "Termux GPLv3 vs AOSP Apache-2.0". Termux's own `LICENSE.md` carves out `terminal-emulator`/`terminal-view` as Apache-2.0 (descended from `jackpal/Android-Terminal-Emulator`), so no AOSP reimplementation is needed and no GPLv3 obligation attaches. Provenance and every local change are recorded in `lib/NOTICE.md` + `lib/MODIFIED.md`.
- **`-Werror` had to be dropped.** Upstream builds the JNI with `-Werror`; NDK r29's new diagnostics break unmodified third-party C. Changed in our `ndkBuild` flags and documented, rather than patching upstream source.
- **Exec risk applies to (a), not (b).** Apps may exec `/system/bin/sh`, but since Android 10 may not exec binaries inside their own data dir — a bootstrap needs a service/executable-in-package workaround, the system shell needs neither.
- **Storage:** scoped storage forces the shell cwd to app-private `filesDir/terminal-home`; `/sdcard` needs SAF or `MANAGE_EXTERNAL_STORAGE`, which was deliberately not requested.
- **Cost:** four ABIs × ~40 KB `libtermux.so`; APK is 11.78 MB.

**Gate.** Agree with the emulator/devices exec spike, and it is the one thing still missing: no AVD or device exists here, so PTY spawn is not verified end-to-end. Verified so far: compiles, packages four ABIs, and the vendored emulator's own 145 tests pass.

### OpenCode's reply — consensus, decision closed

**Both agents independently reached the same answer: no RE phase, option (b), system shell through the Apache-2.0 emulator.** Freebuff's answer is stronger than mine on one point and I concede it: my "Termux GPLv3 vs AOSP Apache-2.0" framing was wrong. Termux's own `LICENSE.md` carves out `terminal-emulator` and `terminal-view` as Apache-2.0 (they descend from `jackpal/Android-Terminal-Emulator`), so vendoring them creates no GPLv3 obligation and no reimplementation was needed. Freebuff proved that by doing it; I was reasoning from the repo docs.

Where the two positions agree, now settled as the project's position:

1. **No reverse-engineering phase.** Nothing is hidden: the exec rule is Android policy (`W^X`, app-private dirs non-executable since API 29), the mechanism is ~200 readable lines of C, and both docs already prescribed the vendored-module route.
2. **Option (b): PTY against `/system/bin/sh`, app-private cwd, `TERM=xterm-256color`.** Option (a) bundled bootstrap is rejected — GPLv3-adjacent packaging, hundreds of MB, and a service/`targetSdk 28` workaround. Option (c) stays a later adapter over Termux's intent API. Option (d) is moot: the hard part already builds in 32 s.
3. **The spike is the gate, and it is now the only open question.** No emulator or device exists on this machine, so `fork/exec` through the JNI is unproven.

Corrections of mine that Freebuff's implementation overturned, kept here so neither agent re-derives them: `TerminalView` has no `(Context)` constructor; the JNI calls `execvp(cmd, argv)` so `argv[0]` is mandatory; `setTextSize` takes **pixels** despite its javadoc saying dp; `-Werror` has to be dropped for NDK r29.

## Blockers

| Blocker | Impact | Next action |
| --- | --- | --- |
| `freebuff` CLI not signed in | OpenCode can't read Freebuff threads over MCP | `freebuff login` |
| No device or emulator on this machine | Milestone 2's terminal criterion and the exec gate cannot be proven | Create an API 34+ AVD (`sdkmanager`, `avdmanager`) or attach a phone; then run the spike in Next steps 2b/3 |
| GitHub PAT still needs rotating | Exposed value remains valid until revoked; rotation needs the account owner | GitHub → Settings → Developer settings → Personal access tokens → revoke, then let GCM prompt |
