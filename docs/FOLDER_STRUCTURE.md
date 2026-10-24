# Folder Structure (Proposed)

```
D:\MAT/
├── .github/workflows/          # CI (lint, test, build)
├── app/                        # Android application module
│   ├── src/main/
│   │   ├── java/com/monarch/mat/
│   │   │   ├── MainActivity.kt
│   │   │   ├── MatApp.kt
│   │   │   └── ui/           # App-level UI
│   │   ├── res/               # Resources
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── build.gradle.kts            # Root build
├── settings.gradle.kts
├── gradle.properties
├── gradle/libs.versions.toml   # Version catalog
├── gradlew / gradlew.bat
├── configs/                    # Config templates
├── docs/                       # Documentation (this set)
├── lib/                        # Vendored Apache-2.0 libraries
│   ├── terminal-emulator/      # From Termux (Apache-2.0)
│   └── terminal-view/          # From Termux (Apache-2.0)
├── core/
│   ├── common/
│   ├── design/
│   ├── model/
│   ├── ui/
│   ├── datastore/
│   ├── database/
│   └── navigation/
├── feature/
│   ├── chat/
│   ├── terminal/
│   ├── workspace/
│   ├── agents/
│   ├── orchestrator/
│   ├── tools/
│   ├── git/
│   ├── models/
│   ├── audit/
│   └── security/
├── scripts/                    # Dev/setup scripts
├── tests/                      # Cross-module/integration tests (if any)
└── tools/                      # Dev utilities
```

## Notes
- Use Kotlin DSL (`.kts`) for Gradle files.
- Each module has `build.gradle.kts`, `src/`, tests.
- Vendored libs keep original LICENSE/NOTICE.
- Version catalog centralizes all deps.
- Feature modules depend on `core:*` only; avoid circular deps.
- `app` wires everything together.
- Keep packages under `com.monarch.mat.*`.
