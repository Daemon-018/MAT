# Monarch AI Terminal (MAT)

Android-first, local-first AI-agent terminal workspace inspired by OpenCode and Termux. One unified chat interface for building software, learning, and authorized security workflows.

## Status
**Milestone 1 Complete** - Architecture, dependencies, compatibility, and plan documented. See `docs/`.

## Features (Planned)
- Unified chat with Build/Learn/Red Team/Blue Team/Terminal contexts
- Agent orchestration (OpenCode, Freebuff adapters planned)
- Local model support (GGUF/llama.cpp)
- Terminal integration (Termux-style)
- Workspace management, Git, diffs, checkpoints
- Approvals, audit logging, scope-based permissions
- Offline-capable core

## Quick Start
See [SETUP_GUIDE.md](docs/SETUP_GUIDE.md) for environment setup and build instructions.

## Documentation
- [Architecture](docs/ARCHITECTURE.md)
- [Dependency Matrix](docs/DEPENDENCY_MATRIX.md)
- [Compatibility Report](docs/COMPATIBILITY_REPORT.md)
- [Folder Structure](docs/FOLDER_STRUCTURE.md)
- [Implementation Plan](docs/IMPLEMENTATION_PLAN.md)
- [Milestone 1 Checklist](docs/MILESTONE1_CHECKLIST.md)
- [Implementation Checklist](docs/IMPLEMENTATION_CHECKLIST.md)
- [Setup Guide](docs/SETUP_GUIDE.md)

## License
MAT is a new project. Third-party components have their own licenses:
- Termux `terminal-emulator` and `terminal-view`: Apache-2.0
- Termux app: GPLv3 (not incorporated wholesale)
- OpenCode: MIT
- Freebuff: MIT
- llama.cpp: MIT
- AndroidX/Jetpack: Apache-2.0

See individual component licenses when vendoring.

## Security
This tool can assist with authorized security testing. Users must only test systems they own or have explicit permission to test. Never use for malicious purposes.
