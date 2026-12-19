## Summary
Briefly describe the changes and why they are needed.

## Verification
- [ ] `./gradlew testDebugUnitTest` passes (all 6 acceptance tests in `CoreDomainTest`).
- [ ] `./gradlew :app:lintDebug` passes with no new blocking issues.
- [ ] `./gradlew :app:assembleDebug` succeeds cleanly.

## Architecture & Security Checklist
- [ ] Pure domain logic stays isolated under `com.kernel.ide.domain.core` with zero Android framework imports.
- [ ] New I/O, runtime, or PTY hooks go through interfaces in `com.kernel.ide.data.ports`.
- [ ] Path-traversal checks, POSIX single-quote escaping, and manifest SHA-256 verification remain intact.
- [ ] Zero hardcoded secrets, keystores, or trademarked corporate names/logos added.

## UI & Accessibility Checklist
- [ ] Zero Material 2 imports or `TopAppBar` / `CenterAlignedTopAppBar` usage.
- [ ] All interactive buttons, pills, tabs, and Speed Dial sub-action labels set `maxLines = 1`, `softWrap = false`, and `Modifier.wrapContentWidth()` inside unconstrained parents.
- [ ] `enableEdgeToEdge()` and non-duplicated `WindowInsets` (`imePadding()`, `navigationBarsPadding()`, `statusBarsPadding()`) are preserved.
- [ ] Directional or mirrored icons use `Icons.AutoMirrored.Rounded.*` (zero deprecated `Icons.Rounded.*` equivalents).
- [ ] Icon-only controls include meaningful TalkBack `contentDescription` semantics and `>= 48.dp` touch targets.
- [ ] Squircle Speed Dial FAB keeps rounded-square geometry (`16.dp` corner radius) and calm motion specs.
