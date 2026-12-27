# Monarch AI (MAT) v0.6.0

An AntiGem/Eta-inspired pocket cyber & multi-agent Android IDE built for developers and authorized security auditors who do not own a laptop.

## Inspired by AntiGem's Architecture (`v0.5.0`)
- **Eta-Style Chat Feed & Floating Pill Composer**: Right-aligned user bubbles, readable open replies, inline agent handoff cards, actionable tool cards (`▶ Live`, `→ Termux`, `Copy`), and Role/Agent selector chips inside the composer.
- **Disk-Persisted Chat Transcripts (`ConversationStore`)**: Sessions save to `filesDir/chats/*.mat` and reload across restarts, with delete, search, and Backup/Restore scripts.
- **Bundled `assets/bin/` Scripts (`ScriptAssets`)**: Extracts `git_clone.sh`, `backup_chats.sh`, and `restore_chats.sh` with strict `https://` URL and folder-name validation.
- **Floating Circular Header + Searchable History Drawer**: Circular `☰` & `+` controls, live `● <Agent> • <View>` subtitle, animated `CompanionPetPill`, searchable `ConversationStore` chat history, and instant `+ New` chat.
- **Project Checkpoints (`CheckpointManager`)**: Automatic snapshots before agent/team runs and one-tap **Restore** from the drawer so you can undo changes safely.
- **Pure Black AMOLED + 3 More Themes**: `Midnight`, `Pure Black` (`#000000` OLED battery saver), `Dark`, and `Light` — persisted via `MatPrefs`.
- **Unified `terminal-home/` Workspace**: Embedded Termux PTY Terminal (with extra-keys bar + `→ Termux` command injection), Multi-file Editor, Offline AppSec Auditor, and Free CLI Agents all share the exact same folder.

## Free Agents, Security & Collaboration
- **Free, Key-Free Agents Only (`AgentHarness`)**: `Antigravity CLI` (`agy`), `OpenCode` (Free), `GitHub Copilot CLI`, `Aider + Ollama`, `Goose + Ollama`.
- **4-Agent Collaborative Pipeline (`TeamPipeline`, `AgentMessageBus`)**: `Pro Builder → Red Review → Threat Hunter → Blue Guardian` (defensive assessment & detection engineering only; zero exploit payloads).
- **In-Built `TokenSaver` + `FinOpsGuard`**: Strips filler phrases, trims oversized logs, caps session tokens, and halts runaway loops.
- **Slim Debian `proot-distro` Installer (`TermuxEnvInstaller`)**: One-tap setup for minimal Debian container, free agents, defensive AppSec tools (`semgrep`, `bandit`, `lynis`, `yara`), and any `apt`/`npm`/`pip` package.
- **Mini Companion Pets (`CompanionPetPill`, `PetPickerDialog`)**: `Monarch` 🦋, `Cyber Owl` 🦉, `Byte Fox` 🦊, `Shield Turtle` 🐢.
- **Multiplayer Team Room, Browser Preview & GGUF Models**: Room invites, steering handoff, Share Sheet export, HTTP POST relay sync, `WebView` preview, and `:feature:models` GGUF scanner.

## Download
Grab `app-debug.apk` from [Releases](https://github.com/Daemon-018/MAT/releases).
