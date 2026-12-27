# Monarch AI (MAT) v0.4.0

A cohesive, AntiGem-inspired Android IDE built for developers and authorized security auditors who do not own a laptop.

## What Makes v0.4.0 Cohesive
- **Single Unified Workspace (`terminal-home/`)**: Linux Terminal, Code Editor, Offline AppSec Auditor, and Free CLI Agents all share `ShellSessions.workspace(context)` — zero file split.
- **Hoisted `MatAppState` + `MatPrefs` Persistence**: Theme, Companion Pet, `TokenSaver`, browser URL, and relay URL persist across restarts. Agent comms, FinOps counters, and live outputs stay alive across drawer switches.
- **Direct PTY Terminal Injection + Extra-Keys Bar**: Tap **`→ Terminal`** on any command card in Cyber Hub to execute inside the live vendored Termux `TerminalSession`, with a touch extra-keys bar (`ESC`, `TAB`, `CTRL+C`, `CTRL+D`, arrows, `|`, `/`, `-`, `~`, `PASTE`, `CLR`).

## Core Features
- **AntiGem-Style Navigation Drawer & 3 Themes**: `Midnight Cyber`, `Obsidian Dark`, `Daylight`.
- **Mini Companion Pets (`CompanionPetPill`, `PetPickerDialog`)**: `Monarch` 🦋, `Cyber Owl` 🦉, `Byte Fox` 🦊, `Shield Turtle` 🐢 reacting live to agent/audit states.
- **4-Agent Collaborative Pipeline (`AgentMessageBus`, `TeamPipeline`)**: `Pro Builder → Red Review → Threat Hunter → Blue Guardian` (defensive assessment & detection engineering only; zero exploit payloads).
- **Free, Key-Free Agents Only (`AgentHarness`)**: `Antigravity CLI` (`agy`), `OpenCode` (Free), `GitHub Copilot CLI`, `Aider + Ollama`, `Goose + Ollama`.
- **In-Built `TokenSaver` + `FinOpsGuard`**: Strips filler phrases, head/tail trims logs, caps tokens, and stops repeated loops.
- **Live Execution Bridge (`LocalCommandBridge`)**: Streams stdout/stderr directly in Cyber Hub with a 120s timeout guard.
- **Slim Debian `proot-distro` Installer (`TermuxEnvInstaller`)**: One-tap setup for minimal Debian container, free agents, AppSec tools (`semgrep`, `bandit`, `lynis`, `yara`), and any `apt`/`npm`/`pip` package.
- **Multi-File Code Editor & Offline AppSec Audit**: File tabs, create/save buffers, scope-locked OWASP/secret scan, and Markdown report generation.
- **Browser Preview, Local GGUF Models & Multiplayer Team**: `WebView` preview, `:feature:models` GGUF scanner, room invites, steering handoff, Share Sheet export, and HTTP POST relay sync.

## Download
Grab `app-debug.apk` from [Releases](https://github.com/Daemon-018/MAT/releases).
