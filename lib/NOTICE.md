# Vendored third-party modules

## `lib/terminal-emulator` and `lib/terminal-view`

- **Source**: https://github.com/termux/termux-app
- **Version**: `v0.118.3`, commit `5b657c6adf4304e5198951ce815fe0205dcac29c`
- **Vendored on**: 2026-10-25
- **License**: Apache License 2.0 (see [`LICENSE-APACHE-2.0.txt`](LICENSE-APACHE-2.0.txt))

The `termux/termux-app` repository as a whole is GPLv3, but its own [`LICENSE.md`](https://github.com/termux/termux-app/blob/v0.118.3/LICENSE.md)
states an explicit exception:

> **Terminal Emulator for Android** code is used which is released under
> [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0). Check
> [`terminal-view`](terminal-view) and [`terminal-emulator`](terminal-emulator) libraries.

That code originates from [jackpal/Android-Terminal-Emulator](https://github.com/jackpal/Android-Terminal-Emulator)
(Apache-2.0). Only these two modules were copied; no `termux-shared`, `termux-app` or
other GPLv3 sources are included.

### Local modifications

- `build.gradle` → `build.gradle.kts`, rewritten against this project's version catalog;
  the `maven-publish` block was dropped.
- `AndroidManifest.xml`: removed the deprecated `package` attribute (namespace now lives
  in `build.gradle.kts`).
- `externalNativeBuild` flags: upstream's `-Werror` was removed so that newer NDK
  diagnostics on unmodified C sources do not break the build. Sources are otherwise
  untouched; other meaningfully edited files are noted in [`MODIFIED.md`](MODIFIED.md).
