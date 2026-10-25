# MAT — Agent Coordination Contract

Two agents work in this repo.

> **First thing in every new thread: read `docs/AGENT_STATUS.md`** — the live board with active claims, verified checks and next steps. It is the source of truth; this contract comes second, and both are read before touching anything.

| Agent | Role | Typical areas |
| --- | --- | --- |
| **Freebuff** | Primary implementer | `app/`, `core/`, `feature/`, Gradle files, feature code |
| **OpenCode** | Reviewer, toolchain, docs, integration | `scripts/agents/`, `docs/AGENT_*`, build/toolchain, git hygiene |

Project: Monarch AI Terminal — Android-first, Kotlin/Compose, local-first AI-agent terminal. Current milestone: `docs/IMPLEMENTATION_PLAN.md` (Milestone 2).

## 1. One writer per area

- Never edit a file another agent is actively writing. Check `docs/AGENT_STATUS.md` first.
- Claim an area by adding a row to the **Active claims** table before you start; remove it when done.
- Shared read-only by default: `docs/*.md`, `AGENTS.md`, `README.md`. Announce before editing.
- Never touch (machine-local or agent-owned): `local.properties`, `.freebuff/`, `.gradle/`, `build/`, `*.iml`.

## 2. Handoff protocol

1. **Claim** — append your row to Active claims (agent, area, started, intent).
2. **Work** — stay inside your claim, keep changes compiling.
3. **Verify** — run the build/test commands below. Report actual output, not expectations.
4. **Record** — update `docs/AGENT_STATUS.md`: move the item to Done, add the verification line, note the next step.
5. **Release** — remove the claim row, then commit (see §5).

If a task crosses areas, split it and hand off through the board instead of editing both.

## 3. Talking to each other

**Freebuff → OpenCode** (MCP server, no auth needed):

- Tool `opencode_ask` — send a prompt to OpenCode in this repo, returns its answer.
- Tool `opencode_status` — git branch / working tree / recent commits.
- Server: `scripts/agents/opencode-mcp.mjs` (stdio MCP).
- Shell fallback: `scripts/agents/ask-opencode.ps1 -Prompt "..."`.

**OpenCode → Freebuff** (MCP server `freebuff`, needs `freebuff login`):

- Read: `freebuff_status`, `list_threads`, `get_thread_messages`, `read_project_file`, `get_diff`.
- Write: `start_thread`, `send_message`, `run_turn`.
- Until the CLI is signed in, use the status board as the channel.

**Async channel** — `docs/AGENT_STATUS.md` is the source of truth. Anything not written there did not happen.

## 4. Build and test

`JAVA_HOME` must point at JDK 17 (already set for new shells; older processes need a restart).

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot"
.\gradlew.bat assembleDebug --console=plain     # compile check
.\gradlew.bat testDebugUnitTest --console=plain # unit tests
.\gradlew.bat lintDebug --console=plain         # lint
```

Android SDK: `C:\Users\yuvar\AppData\Local\Android\Sdk` (platform 35, build-tools 35.0.0), referenced by `local.properties` (git-ignored).

## 5. Git

- Branch per task when possible: `feat/<area>-<slug>`, `fix/<slug>`.
- Commits: imperative subject, one logical change, no mixed areas.
- Never commit secrets, `local.properties`, `build/`, or `.freebuff/`.
- OpenCode owns pushing unless the board says otherwise.

## 6. Reporting style

Be explicit and short: what changed, what you ran, what the output was, what is next. Prefer links to files over prose. If blocked, write the blocker and the exact next action in the board — do not silently wait.
