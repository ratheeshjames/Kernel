# Contributing to Kernel

Thank you for contributing to Kernel. Please follow these architectural, testing, security, and UI guidelines so the codebase stays calm, modular, and maintainable.

## Architecture & Modularity

- Use **100% Kotlin**, **Jetpack Compose**, **Material 3**, and **MVVM with `StateFlow`** (`collectAsStateWithLifecycle()` in UI).
- Keep files concise and modular (target under ~500 lines per file where practical).
- Isolate business rules inside `com.kernel.ide.domain.core` using immutable models from `com.kernel.ide.domain.model` with **zero Android framework imports**.
- Place all file system, subprocess, PTY, archive, and package manager I/O behind interfaces in `com.kernel.ide.data.ports`.
- Never add Material 2 imports or hardcode hex color values inside Composables—always read from `MaterialTheme.colorScheme` and `KernelThemeTokens.colors`.
- Keep all code, comments, resources, and documentation strictly white-labeled with zero trademarked corporate names or logos.

## Test-First Domain Checklist

Before opening a pull request that changes domain logic:

1. Add or update deterministic JVM tests under `app/src/test/java/com/kernel/ide/domain/`.
2. Confirm all 6 acceptance tests in `CoreDomainTest` pass:
   ```bash
   ./gradlew testDebugUnitTest --tests "com.kernel.ide.domain.CoreDomainTest"
   ```
3. Run `./gradlew :app:lintDebug` and `./gradlew :app:assembleDebug` to verify resources, manifest wiring, and compilation.

## UI Anti-Clutter & Accessibility Standards

- **Typography**: Use geometric sans-serif UI typography (Plus Jakarta Sans) for controls and chrome, and JetBrains Mono for code editors, terminal scrollback, and debugger value previews.
- **Navigation Chrome**: Use the floating Material 3 `SearchBar` anchored with `statusBarsPadding()`. Do **not** introduce `TopAppBar` or `CenterAlignedTopAppBar`.
- **Shape & Elevation**: Keep primary bottom `NavigationBar` indicators pill-shaped, cards and sheets generously rounded (`20–28dp`), and use tonal surface stepping instead of heavy drop shadows or unnecessary divider lines.
- **Squircle Speed Dial FAB**: Keep the FAB strictly rounded-square (`16.dp` corner radius)—never circular.
- **Single-Line Anti-Wrapping Rule**: Every button, filter pill, tab, navigation label, and Speed Dial sub-action pill label must sit inside an unconstrained width parent with `maxLines = 1`, `softWrap = false`, and `Modifier.wrapContentWidth()`.
- **Edge-to-Edge & WindowInsets**: Preserve `enableEdgeToEdge()` in `MainActivity` and apply non-duplicated `WindowInsets` (`statusBarsPadding()`, `navigationBarsPadding()`, `imePadding()`).
- **Icons**: Prefer `Icons.AutoMirrored.Rounded.*` for directional or mirrored icons (avoid deprecated `Icons.Rounded.List`, `ArrowBack`, `Rule`, `Send`, `ArrowForward`, `KeyboardReturn`, `WrapText`, `Redo`, `KeyboardArrowRight`).
- **Accessibility**: Maintain minimum `48.dp` touch targets on all interactive controls and provide meaningful TalkBack `contentDescription` semantics on icon-only buttons and interactive viewports.
