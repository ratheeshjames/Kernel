# Kernel

Kernel is a white-labeled, offline-first mobile Python IDE and interactive terminal built with 100% Kotlin, Jetpack Compose, Material 3, and MVVM architecture backed by `StateFlow`. It operates inside a private sandboxed project root with zero external account requirements.

## Core Features

- **Multi-Tab Code Editor**: Syntax-aware monospace editing with line numbers, word-wrap toggle, quick-symbol strip, breakpoint gutter dots, and bounded undo/redo history stacks (up to 100 snapshots per tab).
- **Workspace Explorer**: Sortable offline file and directory browser (`NAME`, `MODIFIED_AT`, `SIZE_BYTES`, `TYPE`), hidden-file visibility toggle, POSIX entry validation, quick actions, and a squircle Speed Dial FAB for rapid creation.
- **Multi-Session PTY & REPL Console**: Concurrent sessions across `SCRIPT`, `REPL`, `SHELL`, `DEBUG`, and `PIP_TASK` modes with ANSI/VT100 color rendering, bounded scrollback (default 10,000 lines), non-blocking output scrolling, and tactile signal pills (`SIGINT`, `SIGKILL`, `EOF`).
- **Visual Breakpoint Debugger**: Dedicated inspector sheet for `PAUSED_ON_BREAKPOINT` sessions featuring Continue / Step Over / Step In / Stop controls, call stack frame switching, and Local / Global watched variable scopes truncated safely at 512 characters.
- **Curated Package Manager**: Offline-friendly library presets and installed-package management with PEP 503 name normalization, version pinning, and explicit wheel-kind routing (`Pure`, `Native`, `Local`).
- **Headless Inline Plot Viewer**: Interactive pinch-zoom and pan canvas for captured PNG and SVG plot artifacts with thumbnail switching, Save Copy, and Share actions.
- **Versioned ZIP Backup**: Portable workspace archive export/import backed by `workspace.manifest.json` (`schemaVersion = 1`) and SHA-256 integrity verification.

## Architecture Overview

Kernel enforces a strict boundary between pure deterministic domain logic and platform I/O adapters:

```text
+------------------------------------------------------------------+
|                   UI Layer (Jetpack Compose / M3)                |
|  KernelAppShell · Workspace · Editor · Terminal · Packages       |
|  ProfileSwitcher · PlotViewer · DebugInspector · Preferences     |
+------------------------------+-----------------------------------+
                               | StateFlow / UiEvents
+------------------------------v-----------------------------------+
|               ViewModel Layer (KernelViewModel)                  |
|  Maps domain AppState <-> screen models, manages transient UI    |
+---------------+------------------------------+-------------------+
                |                              |
+---------------v--------------+  +------------v-------------------+
|      Pure Domain Core        |  |     Platform Ports (I/O)       |
|  com.kernel.ide.domain.core  |  |   com.kernel.ide.data.ports    |
|  EditorDomain                |  |  FileSystemPort                |
|  WorkspaceDomain             |  |  RuntimeBootstrapPort          |
|  TerminalDomain              |  |  ProcessSessionPort            |
|  PackageDomain               |  |  PackageManagerPort            |
|  ManifestDomain              |  |  ArchivePort                   |
+------------------------------+  +------------+-------------------+
                                               |
                                  +------------v-------------------+
                                  |   Adapters (Swappable Impl)    |
                                  |  SimulatedRuntimeAdapters      |
                                  |  -> Drop-in native runtime     |
                                  +--------------------------------+
```

### Attaching Native CPython / NDK PTY Binaries

No UI or domain code depends directly on the simulated adapter. To connect a real native CPython interpreter, NDK PTY bridge, wheel resolver, or SAF archive provider, implement the interfaces inside `com.kernel.ide.data.ports` and swap the adapter instances supplied to `KernelViewModel` while keeping `com.kernel.ide.domain.core` and its unit tests unchanged.

## Local Build & Verification

### Prerequisites
- JDK 21
- SDK Platform `android-37.0` (API 37) and Build-Tools `37.0.0`

### Common Commands

```bash
# Run all unit tests including the 6 specification acceptance tests
./gradlew testDebugUnitTest --tests "com.kernel.ide.domain.CoreDomainTest"

# Run lint checks
./gradlew :app:lintDebug

# Assemble a sideloadable debug APK
./gradlew :app:assembleDebug

# Assemble an R8-minified, resource-shrunk release APK
./gradlew :app:assembleRelease
```

APKs are distributed as sideloaded artifacts through **GitHub Releases**, accompanied by `SHA256SUMS.txt` for integrity verification.

## Signing Secrets Configuration

Configure these repository secrets for upgrade-compatible release builds in `.github/workflows/release.yml`:

| Secret Name | Required | Description |
| --- | --- | --- |
| `KEYSTORE_BASE64` | Yes (for persistent signing) | Base64-encoded PKCS12 (`.jks`) release keystore file. |
| `STORE_PASSWORD` | Yes (for persistent signing) | Password for the release keystore container. |
| `KEY_ALIAS` | Optional (defaults to `upload`) | Alias name of the signing key inside the keystore. |
| `KEY_PASSWORD` | Yes (for persistent signing) | Password for the signing key entry. |

### Ephemeral Keystore Upgrade Warning

When persistent signing secrets are unset, the release workflow generates a fresh ephemeral PKCS12 keystore so tag and manual builds still succeed. **APKs signed with an ephemeral keystore cannot seamlessly upgrade-install over prior releases signed with a different key**—users must uninstall the previous build before installing. Configure all four secrets above before distributing long-lived releases.

## License

Released under the [MIT License](LICENSE).
