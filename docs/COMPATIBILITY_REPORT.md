# Compatibility Report

## Environment (D:\MAT, Windows 11)
- OS: Windows 11 Home Single Language build 26300 (Hyper-V present)
- CPU: Intel Core Ultra 5 225H
- RAM: ~15.5 GB
- Disk: C: ~93.6 GB free, D: ~149.9 GB free
- Node: v24.22.1, npm present
- Python: 3.12.10
- Git: MISSING (not in PATH)
- Java/JDK: MISSING
- Android SDK/Studio/ADB/Gradle: MISSING
- WSL: Not installed
- Docker: MISSING
- Network: Google/npm/Adoptium reachable

Conclusion: Android toolchain not installed. Need to install JDK 17, Android SDK (cmdline-tools), platform-tools, build-tools, NDK (29.x or matching), and Gradle wrapper. On Windows, can use Android Studio or cmdline-tools. WSL not required but can help for some builds; native Windows builds possible with NDK/AGP.

## Android Platform
- Target: Android-first. minSdk likely 24+ for modern Compose/Room; Termux uses minSdk 21 but modern AndroidX may need higher. Need to balance compatibility vs APIs.
- compileSdk/targetSdk: Follow recent Android requirements; Termux uses compileSdk 36, targetSdk 28 (older). For new app, aim compileSdk 35/36, targetSdk 34/35 as appropriate.
- Permissions: MANAGE_EXTERNAL_STORAGE, READ/WRITE_EXTERNAL_STORAGE (scoped storage), INTERNET, FOREGROUND_SERVICE, etc. Need runtime permission handling.
- Storage: Use scoped storage model; workspace isolated under app-specific dirs or user-selected dirs with SAF where needed.
- Native: NDK required for terminal-emulator JNI and potentially llama.cpp. Termux uses ndkVersion 29.0.14206865.

## OpenCode
- Repo: anomalyco/opencode (MIT), README shows CLI install, desktop app. v2 CLI `@opencode/cli` 2.1.4 published to npm (MIT). Optional deps provide platform binaries.
- Architecture: TypeScript monorepo (Bun/Node). Runs as CLI/TUI; can be invoked as subprocess or run server mode.
- Android compatibility: **Unknown/likely problematic** as-is. Running Node/Bun on Android needs Termux or a Node runtime; many native deps may not build. Desktop agents assume Unix/Windows desktop environment. Need adapter that spawns OpenCode in a compatible environment (e.g., Termux with Node) or uses its SDK/API if available. Also evaluate if we can bundle/run via Node.js on-device via a runtime.
- Recommendation: Treat as optional adapter. First make MAT work with local models/tools; add OpenCode adapter in Milestone 7 after verifying environment.

## Freebuff
- npm: `freebuff` 0.2.34 (MIT), bin `freebuff`, deps only `tar`. Repo referenced as `CodebuffAI/freebuff-private.git`. Bundle small.
- Community: `@nyxur/freebuff` Termux/Android fork exists; `freebuff2api` provides OpenAI-compatible local server. This suggests community interest in Android/Termux.
- Android compatibility: **Needs verification**. Likely runs in Node; may need native modules rebuilt. Network calls possible (auth/free tier) - must audit and make opt-in. 
- Recommendation: Same as OpenCode - optional adapter, verify in controlled environment (Termux/Node) before integrating.

## Local Inference (llama.cpp)
- Latest release v0.7.0 (2026-10-15). MIT license. Android support exists (examples/Android, CMake). GGUF models widely available.
- Requirements: NDK, CMake, decent RAM (4GB+ recommended, 8GB+ for larger models), storage for models. CPU inference works; GPU (Vulkan/OpenCL) may help depending on device.
- Integration: Build as native library via CMake/NDK, create Kotlin/JNI bindings, or use existing wrappers. Consider model management (download, quantization selection, context length, threads).
- Recommendation: Feasible for on-device inference if resources allow; make optional and show hardware compatibility.

## Termux Terminal
- `terminal-emulator` (Apache-2.0): Good candidate to reuse - pure Java + JNI, well-tested.
- `terminal-view` (Apache-2.0): View component, can integrate.
- `termux-shared`: Inspect license/usage - potentially restrictive; avoid unless necessary.
- Full Termux app GPLv3: Do **not** incorporate as a whole library into MAT app codebase without legal review. Reuse Apache-2.0 modules only.
- Recommendation: Vendor `terminal-emulator` and `terminal-view` as `:lib:terminal-emulator`, `:lib:terminal-view` modules with proper attribution and license files.

## Security Considerations
- Never trust model output for authorization; enforce policy in orchestrator
- Scope for red team actions must be explicit (target lists) and require confirmation
- Audit all tool calls; redact secrets
- Path traversal, command injection, SSRF risks - validate everything
- Android permissions: request only what's needed, explain rationale
- License compliance: track third-party licenses, provide NOTICE

## Blocking Issues / Gaps
1. No Android SDK/JDK installed on Windows host - must install before building APK
2. Git missing - needed for repo operations/checkpoints
3. Need to verify Node runtime viability on Android if running OpenCode/Freebuff
4. JGit Android compatibility needs testing
5. Legal review of Termux licensing for integration approach

## Recommendations for Milestone 1
- Install JDK 17 (Adoptium/Temurin)
- Install Android command-line tools, SDK packages (platforms;android-36, build-tools, platform-tools, cmdline-tools)
- Install Git for Windows
- Set env vars (JAVA_HOME, ANDROID_HOME/ANDROID_SDK_ROOT)
- Use Gradle wrapper
- Create Android project structure with version catalog
- Vendor Apache-2.0 Termux terminal modules with license files
- Document all steps
