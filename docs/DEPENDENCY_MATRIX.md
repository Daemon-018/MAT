# Dependency Matrix

## Build Tooling
| Component | Candidate | Version (current stable/available) | License | Android Compatible | Notes |
|---|---|---|---|---|---|
| AGP | com.android.tools.build:gradle | 8.13.2 / 9.4.1 (check JDK) | Apache-2.0 | Yes | Termux uses 8.13.2; AGP 8.x needs JDK 17. AGP 9 requires newer Gradle/JDK. |
| Gradle | Gradle Wrapper | 8.14.3 (available, 200 OK) or 9.8.2 | Apache-2.0 | Yes | Prefer 8.14.3 for widest plugin compatibility now. |
| Kotlin | org.jetbrains.kotlin:kotlin-gradle-plugin | 2.4.21 stable | Apache-2.0 | Yes | Use with KSP matching Kotlin version. |
| KSP | com.google.devtools.ksp:symbol-processing-gradle-plugin | 2.3.12 | Apache-2.0 | Yes | Match Kotlin 2.4.x. |
| Java | JDK | 17 | Various | Yes | Required by AGP 8+. |

## AndroidX & UI
| Component | Version | License | Notes |
|---|---|---|---|
| Compose BOM | 2026.09.00 / 2025.12.01 | Apache-2.0 | Use BOM; prefer stable BOM. |
| androidx.core:core-ktx | 1.19.1 | Apache-2.0 |  |
| androidx.activity:activity-compose | 1.13.0 | Apache-2.0 |  |
| androidx.lifecycle:lifecycle-runtime-compose | 2.11.0 | Apache-2.0 |  |
| androidx.navigation:navigation-compose | 2.10.2 | Apache-2.0 |  |
| androidx.datastore:datastore-preferences | 1.3.0 | Apache-2.0 | For prefs/permissions config |
| androidx.room:room-* | 2.8.5 | Apache-2.0 | KSP compiler |
| Material3 | via BOM | Apache-2.0 |  |
| androidx.annotation | 1.9.0 | Apache-2.0 |  |

## Networking & Data
| Component | Version | License | Notes |
|---|---|---|---|
| OkHttp | 5.5.1 | Apache-2.0 | HTTP client for agent APIs/local servers |
| Kotlinx Serialization | 1.12.0 | Apache-2.0 | JSON |
| Kotlinx Coroutines | 1.11.0 | Apache-2.0 |  |

## Git & Files
| Component | Version | License | Notes |
|---|---|---|---|
| org.eclipse.jgit | 7.8.0.202609011348-r | EDL-1.0 (BSD-style) / EPL-2.0 | Common; check Android compatibility (some features need JDK). Pure Java parts usable. |
| Apache Commons IO (optional) | latest stable | Apache-2.0 | Be cautious with size; prefer Kotlin stdlib/extensions |

## Terminal (Termux-derived)
| Component | Source | License | Android Compatible | Notes |
|---|---|---|---|---|
| terminal-emulator | Termux/Android-Terminal-Emulator | Apache-2.0 | Yes | PTY emulation, subprocess via JNI, solid. Can vendor as module. |
| terminal-view | Termux | Apache-2.0 | Yes | View for terminal emulator. |
| termux-shared | Termux | Mixed/see repo exceptions | Needs inspection | May have GPLv3 implications depending on usage; prefer not to pull wholesale. |
| termux-app (full) | Termux | GPLv3 only (+ exceptions) | Yes | GPLv3 copyleft - likely not safe to link into a different app without compliance; better to reuse Apache-2.0 parts. |

## Agents
| Component | Source | License | Android/Node Compatible | Notes |
|---|---|---|---|---|
| @opencode/cli (v2) | anomalyco/opencode (MIT) | MIT | Uncertain on Android directly. Needs Node runtime or separate process. | Can spawn via Termux/Node, or run as local server. Evaluate packaging. |
| freebuff (npm) | CodebuffAI/freebuff-private published as freebuff (MIT) | MIT | Uncertain. Has Termux forks (@nyxur/freebuff). | Bundle is small (5 files, ~100KB unpacked) but likely needs Node; may call home depending on version/config. Must audit network calls. |

## Local Inference
| Component | License | Android | Notes |
|---|---|---|---|
| ggml-org/llama.cpp | MIT | Yes (Android examples, CMake/NDK) | Active, GGUF, good community support. Can build .so via NDK. Large binary size; needs RAM. |
| MNN | Apache-2.0 | Yes | Alibaba, good Android performance, can be heavy to integrate. |
| MediaPipe LLM Inference | Apache-2.0 | Yes | Google, easier API but model support/constraints vary. |

## Dev/Test
| Component | Version | License | Notes |
|---|---|---|---|
| JUnit4 | 4.13.2 | EPL-1.0 | Unit tests |
| Robolectric | 4.10 | MIT | Android unit tests (as used by Termux) |
| Espresso/AndroidX Test | latest | Apache-2.0 | Instrumentation (optional now) |

## Notes
- All Google Maven deps OK over HTTPS.
- JitPack used by Termux (for some deps) - available.
- Pin versions in `libs.versions.toml`.
- Verify transitive licenses before release.
