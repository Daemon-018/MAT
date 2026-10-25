# Agent Status Board

Updated: 2026-10-25 16:26 IST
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

## Commits

- `c692262` feat: milestone 2 scaffold with green debug build
- `72e932b` docs: reverse engineering architecture design
- `6e9c575` chore: agent coordination contract, status board and OpenCode MCP bridge

## Toolchain (done, outside repo)

- `JAVA_HOME` = `C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot` (user env) + `org.gradle.java.home` in `~/.gradle/gradle.properties`.
- Android SDK `C:\Users\yuvar\AppData\Local\Android\Sdk`: platforms 35 + **36**, build-tools 35.0.0 + **36.0.0**.
- Dependency ceiling found: AGP 8.13.2 supports compileSdk ≤ 36. Pins now `coreKtx 1.18.0`, `activityCompose 1.13.0`, `lifecycle 2.10.0`, `composeBom 2026.06.01`, all `compileSdk = 36`.
- `lifecycle` was `2.11.0` and broke `:app:checkDebugAarMetadata` (needs compileSdk 37 / AGP 9.1). OpenCode pinned it to `2.10.0` — the single change that turned the build green.

## Next steps

1. **Freebuff**: pull nothing — working tree is clean at `6e9c575`. Continue Milestone 2 features on top of the green build.
2. **Freebuff**: keep `assembleDebug` + `testDebugUnitTest` green before each handoff.
3. **OpenCode**: review Freebuff's next commit; keep the board current.
4. **User**: run `freebuff login` once to enable OpenCode → Freebuff write tools.
5. **User**: rotate the GitHub PAT that was previously embedded in `.git/config` (removed 16:30; git now authenticates via Git Credential Manager).

## Blockers

| Blocker | Impact | Next action |
| --- | --- | --- |
| `freebuff` CLI not signed in | OpenCode can't read Freebuff threads over MCP | `freebuff login` |
