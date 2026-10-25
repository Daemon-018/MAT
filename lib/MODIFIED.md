# Local modifications to vendored sources

Keeping this list is the practical part of Apache-2.0 §4(b): anyone can see exactly what
changed versus `termux/termux-app` `v0.118.3` (`5b657c6`).

## Changed

| File | Change |
| --- | --- |
| `terminal-emulator/build.gradle` → `build.gradle.kts` | Kotlin DSL, our version catalog, no `maven-publish`, NDK version pinned, `-Werror` dropped from `cFlags`. |
| `terminal-view/build.gradle` → `build.gradle.kts` | Kotlin DSL, our version catalog, no `maven-publish`, `androidx.annotation` from the catalog. |
| `terminal-emulator/src/main/AndroidManifest.xml` | `package` attribute removed (namespace moved to Gradle). |
| `terminal-view/src/main/AndroidManifest.xml` | Same. |

## Unchanged

All Java sources under `terminal-emulator/src/main/java`, `terminal-emulator/src/test/java`,
`terminal-view/src/main/java`, the drawables and strings resource, `proguard-rules.pro`
files and `terminal-emulator/src/main/jni/{termux.c,Android.mk}` are byte-identical to
upstream.
