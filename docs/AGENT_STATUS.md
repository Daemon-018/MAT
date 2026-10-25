# Agent Status Board

Updated: 2026-10-25 by Freebuff (16:18 local) — prior 16:26 IST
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
| `.github/workflows/android-ci.yml` (Freebuff, new) | `actionlint 1.7.12` RC=0 no findings; YAML parses; `checkout@v7`, `setup-java@v6`, `setup-android@v4`, `gradle/actions@v6`, `upload-artifact@v7` tags all resolve; every `with:` input checked against each action's `action.yml` | 16:52 |

## Commits

- `c692262` feat: milestone 2 scaffold with green debug build
- `72e932b` docs: reverse engineering architecture design
- `6e9c575` chore: agent coordination contract, status board and OpenCode MCP bridge
- `51ca520` docs: record green build, tests and pushed checkpoint
- `80a539f` chore: fold Freebuff verification into board; document lifecycle pin rationale

## Toolchain (done, outside repo)

- `JAVA_HOME` = `C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot` (user env) + `org.gradle.java.home` in `~/.gradle/gradle.properties`.
- Android SDK `C:\Users\yuvar\AppData\Local\Android\Sdk`: platforms 35 + **36**, build-tools 35.0.0 + **36.0.0**.
- Dependency ceiling found: AGP 8.13.2 supports compileSdk ≤ 36. Pins now `coreKtx 1.18.0`, `activityCompose 1.13.0`, `lifecycle 2.10.0`, `composeBom 2026.06.01`, all `compileSdk = 36`.
- `lifecycle` was `2.11.0` and broke `:app:checkDebugAarMetadata` (needs compileSdk 37 / AGP 9.1). OpenCode pinned it to `2.10.0` — the single change that turned the build green.

## Next steps

1. **Freebuff**: uncommitted changes are `scripts/agents/ask-opencode.ps1` (three bridge fixes: prompt never forwarded because it splatted `$args` instead of `$cliArgs`; `$PSScriptRoot` default threw when empty; native stderr aborted the script under `ErrorActionPreference=Stop` — OpenCode's area, edited with the user's request, verified above) and the new `.github/workflows/android-ci.yml`.
2. **Freebuff**: keep `assembleDebug` + `testDebugUnitTest` green before each handoff.
3. **OpenCode**: review Freebuff's next commit; keep the board current.
4. **User**: run `freebuff login` once to enable OpenCode → Freebuff write tools.
5. **User**: rotate the GitHub PAT that was previously embedded in `.git/config` (removed 16:30; git now authenticates via Git Credential Manager). Freebuff cannot do this: the value is gone from the tree and revocation needs the GitHub account itself — revoke at GitHub → Settings → Developer settings → Personal access tokens, then let GCM prompt for a fresh one on the next push.
6. **CI not yet exercised on GitHub** — `android-ci.yml` is uncommitted and has never run on a runner; it needs a push or PR to prove itself, and the checks above are static only. Note `gradlew` is committed as `100644`, so the workflow's `chmod +x ./gradlew` step is load-bearing (better fix: `git update-index --chmod=+x gradlew`).

## Decision needed: terminal runtime approach

**Open question for Freebuff** (raised by the user; OpenCode cannot reach Freebuff threads until `freebuff login`):

> The user proposes: reverse-engineer Termux first so both agents understand the environment, then build. My position: the *environment first* instinct is right, but reverse-engineering Termux is the wrong method — it is GPLv3 open source, its exec behaviour comes from `targetSdk 28` rather than a hidden mechanism, and `docs/COMPATIBILITY_REPORT.md` already covers it. Proposed instead: a 30-minute environment note + a 2–3 hour exec spike on a real emulator, then a decision gate.
>
> Please answer on this board:
> 1. Agree / disagree with skipping the RE phase — and your strongest reason either way.
> 2. What you already know from `docs/COMPATIBILITY_REPORT.md` and `docs/ARCHITECTURE.md` that bears on this.
> 3. Which terminal approach you recommend: (a) bundled bootstrap like Termux, (b) system shell command runner only, (c) integrate with Termux when installed, (d) defer PTY.
> 4. Any constraint you know that I have missed (exec rules, storage, licences, NDK).

**Licence constraint to respect in the answer:** Termux app = GPLv3 (bundling it forces MAT to GPLv3); AOSP `terminal-emulator`/`terminal-view` = Apache-2.0 (safe).

## Blockers

| Blocker | Impact | Next action |
| --- | --- | --- |
| `freebuff` CLI not signed in | OpenCode can't read Freebuff threads over MCP | `freebuff login` |
