# Changelog

All notable changes to Kernel are documented in this file. This project follows semantic versioning.

## [1.0.0] - 2026-12-19

### Added
- **Theme & Typography System**: Full Material 3 light and dark color schemes with semantic syntax/terminal palette tokens (`LocalKernelColors`), Plus Jakarta Sans UI font, JetBrains Mono code font, and generous rounded shape tokens.
- **Navigation Shell**: Floating Material 3 `SearchBar` (no `TopAppBar`), modal navigation drawer, 4-destination pill-indicator bottom `NavigationBar` (`Workspace`, `Editor`, `Terminal`, `Packages`), edge-to-edge `WindowInsets` handling, and squircle Speed Dial FAB (`16.dp` corner radius).
- **Core IDE Screens**: Workspace Explorer with sorting and hidden-file toggle, Multi-Tab Editor with breakpoint gutter dots and quick-symbol strip, Multi-Session Terminal/REPL console with ANSI rendering and signal pills (`SIGINT`, `SIGKILL`, `EOF`), and Curated Offline Package Manager with wheel-kind routing.
- **Inspectors, Sheets & Dialogs**: Profile Switcher sheet, interactive pinch-zoom `PlotViewerSheet`, `DebugInspectorSheet` with call stack and variable watches, Preferences sheet, and rounded POSIX-validated dialogs.
- **Pure Domain Core & Ports**: Strict separation between `com.kernel.ide.domain.core` (editor, workspace, terminal, package, and manifest algorithms), `com.kernel.ide.data.ports` runtime interfaces, simulated offline adapters, custom shimmer skeletons, `KernelViewModel`, and `CoreDomainTest` (6 acceptance tests).
- **Motion, Haptics & Accessibility**: Shared calm spring specs, `SharedTransitionLayout` shell transitions, `ShimmerToContent` crossfades, targeted haptic feedback, `derivedStateOf` optimizations, `contentType` list keys, and TalkBack semantics.
- **Visual Assets & Splash Screen**: Glassmorphic vector adaptive launcher icon (`background`, `foreground`, `monochrome`), matching legacy raster mipmaps, five minimalist light/dark-aware empty/repair vector illustrations, and Core Splash Screen API integration (`1.2.0`) with smooth exit animation.
- **Build, Signing & CI/CD**: R8 minification, resource shrinking, ABI-safe filters, ProGuard keep rules for serialization/manifest/domain/debugger payloads, hardened GitHub Actions `ci.yml` and `release.yml` workflows targeting API 37.0, SHA-256 release checksums, and complete white-labeled repository documentation.
