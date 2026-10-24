# Implementation Plan (Phased)

## Milestone 1: Inspect, Plan, Report (Current)
**Goal**: Environment inspection, architecture, deps, compatibility, structure, plan. Create docs.

**Tasks**:
- [x] Inspect environment (tools, SDKs, network)
- [x] Research Termux (structure, licenses, modules)
- [x] Research OpenCode (npm/GitHub, MIT, Android feasibility)
- [x] Research Freebuff (npm, MIT, Termux forks)
- [x] Research local inference (llama.cpp)
- [x] Check dependency versions (AGP/Gradle/Kotlin/Compose)
- [x] Create docs: ARCHITECTURE.md, DEPENDENCY_MATRIX.md, COMPATIBILITY_REPORT.md, FOLDER_STRUCTURE.md, IMPLEMENTATION_PLAN.md, MILESTONE1_CHECKLIST.md
- [ ] Present plan to user (done in response) and get confirmation
- [ ] Run any available tests in repo (none found yet) - report exact results

**Exit Criteria**: All docs written, clear first actionable steps for Milestone 2.

## Milestone 2: Android Project, Terminal Integration, Local-Model PoC
**Goal**: Bootstrap Android project, integrate Apache-2.0 terminal modules, basic shell/PTY, local-model discovery stubs.

**Tasks**:
- [ ] Install prerequisites (JDK 17, Android cmdline-tools/SDK, Git) - document exact commands
- [ ] Create project with Kotlin + Compose, version catalog, modules
- [ ] Vendor `terminal-emulator` and `terminal-view` (Apache-2.0) with licenses
- [ ] Create `:feature:terminal` wrapping terminal view
- [ ] Basic PTY/shell integration (respect Android permissions)
- [ ] `:feature:models` discovery UI (GGUF files), llama.cpp PoC stub or integration plan
- [ ] Add minimal tests
- [ ] Build debug APK if possible, report results

**Exit Criteria**: Project builds, terminal screen works, model list shows local GGUF files.

## Milestone 3: Unified Chat Interface & Orchestrator
**Goal**: OpenCode-like chat UI, session sidebar, agent/model selectors, coordinator/orchestrator skeleton.

**Tasks**:
- [ ] `core:model`, `core:ui` design system
- [ ] `feature:chat` UI (messages, streaming, tool calls, plans)
- [ ] Session management (Room/DataStore)
- [ ] Orchestrator interface, policy engine, approval queue
- [ ] Agent adapter interface
- [ ] Local echo agent for testing
- [ ] Shortcuts (Build/Learn/Red/Blue/Terminal) set context
- [ ] Tests for orchestrator policy

**Exit Criteria**: Can chat, switch context, see plans/tool calls, approvals enforced.

## Milestone 4: Workspace, Approvals, Diffs, Git Checkpoints
**Goal**: File operations, command approvals, diffs, JGit checkpoints.

**Tasks**:
- [ ] `feature:workspace` file browser/editor hooks
- [ ] Path validation, workspace jail
- [ ] Tool registry with permissions
- [ ] Approval UI/modal
- [ ] Diff viewer
- [ ] JGit integration, checkpoints, restore
- [ ] Audit logging
- [ ] Tests

**Exit Criteria**: Can edit files with approval, see diff, create/restore checkpoint.

## Milestone 5: Builder Mode
**Goal**: Build real sample project from natural language.

**Tasks**:
- [ ] Builder workflow (plan, scaffold, implement, build, test)
- [ ] Template system
- [ ] Integration with tools/git/orchestrator
- [ ] Demo: create simple Android/Kotlin app or script
- [ ] Verify build/test
- [ ] Tests

**Exit Criteria**: End-to-end demo works.

## Milestone 6: Learning, Red Team, Blue Team
**Goal**: Specialized workflows with scope/permissions.

**Tasks**:
- [ ] Learning mode (explain, quiz, exercises)
- [ ] Red Team: scope manager, target allowlist, safe commands, explicit consent, audit
- [ ] Blue Team: log analysis, IOC detection, remediation suggestions
- [ ] Permissions UI per category
- [ ] Tests for scope enforcement

**Exit Criteria**: Workflows functional with strict controls.

## Milestone 7: OpenCode & Freebuff Adapters
**Goal**: Evaluate and integrate adapters.

**Tasks**:
- [ ] Environment check for Node on Android/Termux
- [ ] OpenCode adapter (spawn/process or HTTP)
- [ ] Freebuff adapter (with network audit)
- [ ] Capability mapping, fallback to local
- [ ] Tests

**Exit Criteria**: Can use either adapter if available; graceful fallback.

## Milestone 8: Tests, Security, Docs, Packaging
**Goal**: Polish, test, document, package.

**Tasks**:
- [ ] Unit/integration tests coverage for core
- [ ] Security tests (path traversal, injection, scope bypass attempts)
- [ ] README, setup guide, user guide
- [tip] Architecture/implementation checklist updated
- [ ] Packaging (APK signing notes, installation)
- [ ] Final report

**Exit Criteria**: Ready for use with docs.

## Immediate Next Steps (Post-Milestone 1)
1. Install JDK 17 and set JAVA_HOME
2. Install Android cmdline-tools and required SDK packages
3. Install Git
4. Create Android project skeleton
5. Vendor terminal-emulator/view modules
6. Commit initial structure
7. Try to build (report exact errors)
