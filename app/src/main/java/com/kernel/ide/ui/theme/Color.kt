package com.kernel.ide.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light palette tokens
private val LightPrimary = Color(0xFF1B5E7A)
private val LightOnPrimary = Color(0xFFFFFFFF)
private val LightPrimaryContainer = Color(0xFFCBE9F7)
private val LightOnPrimaryContainer = Color(0xFF001F2B)
private val LightSecondary = Color(0xFF4C626E)
private val LightOnSecondary = Color(0xFFFFFFFF)
private val LightSecondaryContainer = Color(0xFFCFE6F4)
private val LightOnSecondaryContainer = Color(0xFF081E29)
private val LightTertiary = Color(0xFF0F766E)
private val LightOnTertiary = Color(0xFFFFFFFF)
private val LightTertiaryContainer = Color(0xFFC8F2EC)
private val LightOnTertiaryContainer = Color(0xFF00201D)
private val LightError = Color(0xFFB3261E)
private val LightOnError = Color(0xFFFFFFFF)
private val LightErrorContainer = Color(0xFFF9DEDC)
private val LightOnErrorContainer = Color(0xFF410E0B)
private val LightSurface = Color(0xFFF7F9FB)
private val LightOnSurface = Color(0xFF181C1F)
private val LightOnSurfaceVariant = Color(0xFF40484E)
private val LightSurfaceDim = Color(0xFFD8DEE3)
private val LightSurfaceBright = Color(0xFFF7F9FB)
private val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
private val LightSurfaceContainerLow = Color(0xFFF1F5F8)
private val LightSurfaceContainer = Color(0xFFEBF0F4)
private val LightSurfaceContainerHigh = Color(0xFFE4EBF0)
private val LightSurfaceContainerHighest = Color(0xFFDCE4EA)
private val LightOutline = Color(0xFF70787E)
private val LightOutlineVariant = Color(0xFFC0C8CE)
private val LightInverseSurface = Color(0xFF2D3135)
private val LightInverseOnSurface = Color(0xFFEEF1F4)
private val LightInversePrimary = Color(0xFF8ED0EE)
private val LightScrim = Color(0xFF000000)

// Dark palette tokens
private val DarkPrimary = Color(0xFF8ED0EE)
private val DarkOnPrimary = Color(0xFF003547)
private val DarkPrimaryContainer = Color(0xFF004D67)
private val DarkOnPrimaryContainer = Color(0xFFCBE9F7)
private val DarkSecondary = Color(0xFFB3CAD7)
private val DarkOnSecondary = Color(0xFF1D333E)
private val DarkSecondaryContainer = Color(0xFF354A56)
private val DarkOnSecondaryContainer = Color(0xFFCFE6F4)
private val DarkTertiary = Color(0xFF5EEAD4)
private val DarkOnTertiary = Color(0xFF003733)
private val DarkTertiaryContainer = Color(0xFF0D4F49)
private val DarkOnTertiaryContainer = Color(0xFFC8F2EC)
private val DarkError = Color(0xFFF2B8B5)
private val DarkOnError = Color(0xFF601410)
private val DarkErrorContainer = Color(0xFF8C1D18)
private val DarkOnErrorContainer = Color(0xFFF9DEDC)
private val DarkSurface = Color(0xFF101417)
private val DarkOnSurface = Color(0xFFE0E3E7)
private val DarkOnSurfaceVariant = Color(0xFFC0C8CE)
private val DarkSurfaceDim = Color(0xFF101417)
private val DarkSurfaceBright = Color(0xFF363A3E)
private val DarkSurfaceContainerLowest = Color(0xFF0B0F12)
private val DarkSurfaceContainerLow = Color(0xFF171C20)
private val DarkSurfaceContainer = Color(0xFF1B2126)
private val DarkSurfaceContainerHigh = Color(0xFF252C32)
private val DarkSurfaceContainerHighest = Color(0xFF2F373F)
private val DarkOutline = Color(0xFF8A9298)
private val DarkOutlineVariant = Color(0xFF40484E)
private val DarkInverseSurface = Color(0xFFE0E3E7)
private val DarkInverseOnSurface = Color(0xFF2D3135)
private val DarkInversePrimary = Color(0xFF1B5E7A)
private val DarkScrim = Color(0xFF000000)

val KernelLightColorScheme: ColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = LightSurface,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceContainerHighest,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceDim = LightSurfaceDim,
    surfaceBright = LightSurfaceBright,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    inverseSurface = LightInverseSurface,
    inverseOnSurface = LightInverseOnSurface,
    inversePrimary = LightInversePrimary,
    scrim = LightScrim,
)

val KernelDarkColorScheme: ColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkSurface,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceContainerHighest,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceDim = DarkSurfaceDim,
    surfaceBright = DarkSurfaceBright,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    inverseSurface = DarkInverseSurface,
    inverseOnSurface = DarkInverseOnSurface,
    inversePrimary = DarkInversePrimary,
    scrim = DarkScrim,
)

/**
 * Standard and bright ANSI color slots for the interactive terminal buffer.
 */
@Immutable
data class KernelAnsiPalette(
    val black: Color,
    val red: Color,
    val green: Color,
    val yellow: Color,
    val blue: Color,
    val magenta: Color,
    val cyan: Color,
    val white: Color,
    val brightBlack: Color,
    val brightRed: Color,
    val brightGreen: Color,
    val brightYellow: Color,
    val brightBlue: Color,
    val brightMagenta: Color,
    val brightCyan: Color,
    val brightWhite: Color,
)

/**
 * Semantic extended color palette for code editing, debugger state, native wheel badges,
 * and terminal ANSI output. Exposed through [LocalKernelColors].
 */
@Immutable
data class KernelColors(
    // One-Dark baseline editor surfaces & syntax tokens
    val editorCanvas: Color,
    val editorGutter: Color,
    val editorForeground: Color,
    val editorLineNumber: Color,
    val editorActiveLineNumber: Color,
    val editorLineHighlight: Color,
    val editorSelection: Color,
    val editorCursor: Color,
    val syntaxKeyword: Color,
    val syntaxString: Color,
    val syntaxComment: Color,
    val syntaxNumber: Color,
    val syntaxFunction: Color,
    val syntaxType: Color,
    val syntaxOperator: Color,
    // Debugger breakpoint / paused execution accents
    val debugAmber: Color,
    val onDebugAmber: Color,
    val debugAmberContainer: Color,
    val onDebugAmberContainer: Color,
    // Native C-extension wheel indicator accents
    val wheelIndigo: Color,
    val onWheelIndigo: Color,
    val wheelIndigoContainer: Color,
    val onWheelIndigoContainer: Color,
    // Terminal surfaces & ANSI mappings
    val terminalCanvas: Color,
    val terminalForeground: Color,
    val terminalCursor: Color,
    val ansi: KernelAnsiPalette,
)

private val OneDarkEditorCanvas = Color(0xFF282C34)
private val OneDarkEditorGutter = Color(0xFF21252B)
private val OneDarkEditorForeground = Color(0xFFABB2BF)
private val OneDarkEditorLineNumber = Color(0xFF636D83)
private val OneDarkEditorActiveLineNumber = Color(0xFFD7DAE0)
private val OneDarkEditorLineHighlight = Color(0xFF2C313C)
private val OneDarkEditorSelection = Color(0xFF3E4451)
private val OneDarkEditorCursor = Color(0xFF528BFF)
private val OneDarkSyntaxKeyword = Color(0xFFC678DD)
private val OneDarkSyntaxString = Color(0xFF98C379)
private val OneDarkSyntaxComment = Color(0xFF5C6370)
private val OneDarkSyntaxNumber = Color(0xFFD19A66)
private val OneDarkSyntaxFunction = Color(0xFF61AFEF)
private val OneDarkSyntaxType = Color(0xFFE5C07B)
private val OneDarkSyntaxOperator = Color(0xFF56B6C2)

private val KernelDarkAnsiPalette = KernelAnsiPalette(
    black = Color(0xFF282C34),
    red = Color(0xFFE06C75),
    green = Color(0xFF98C379),
    yellow = Color(0xFFE5C07B),
    blue = Color(0xFF61AFEF),
    magenta = Color(0xFFC678DD),
    cyan = Color(0xFF56B6C2),
    white = Color(0xFFABB2BF),
    brightBlack = Color(0xFF5C6370),
    brightRed = Color(0xFFF08B93),
    brightGreen = Color(0xFFB5DC99),
    brightYellow = Color(0xFFF2D49B),
    brightBlue = Color(0xFF82C4F8),
    brightMagenta = Color(0xFFD89CEB),
    brightCyan = Color(0xFF7AD0DB),
    brightWhite = Color(0xFFE6EBF2),
)

private val KernelLightAnsiPalette = KernelAnsiPalette(
    black = Color(0xFF1F2328),
    red = Color(0xFFC93B4B),
    green = Color(0xFF2E7D32),
    yellow = Color(0xFFA16207),
    blue = Color(0xFF1D62B8),
    magenta = Color(0xFF8E3FB5),
    cyan = Color(0xFF0E7490),
    white = Color(0xFF6E7781),
    brightBlack = Color(0xFF57606A),
    brightRed = Color(0xFFE05260),
    brightGreen = Color(0xFF3E9E43),
    brightYellow = Color(0xFFC77D0A),
    brightBlue = Color(0xFF2F80ED),
    brightMagenta = Color(0xFFA855F7),
    brightCyan = Color(0xFF06B6D4),
    brightWhite = Color(0xFF24292F),
)

val LightKernelColors = KernelColors(
    editorCanvas = OneDarkEditorCanvas,
    editorGutter = OneDarkEditorGutter,
    editorForeground = OneDarkEditorForeground,
    editorLineNumber = OneDarkEditorLineNumber,
    editorActiveLineNumber = OneDarkEditorActiveLineNumber,
    editorLineHighlight = OneDarkEditorLineHighlight,
    editorSelection = OneDarkEditorSelection,
    editorCursor = OneDarkEditorCursor,
    syntaxKeyword = OneDarkSyntaxKeyword,
    syntaxString = OneDarkSyntaxString,
    syntaxComment = OneDarkSyntaxComment,
    syntaxNumber = OneDarkSyntaxNumber,
    syntaxFunction = OneDarkSyntaxFunction,
    syntaxType = OneDarkSyntaxType,
    syntaxOperator = OneDarkSyntaxOperator,
    debugAmber = Color(0xFFD97706),
    onDebugAmber = Color(0xFFFFFFFF),
    debugAmberContainer = Color(0xFFFEF3C7),
    onDebugAmberContainer = Color(0xFF451A03),
    wheelIndigo = Color(0xFF4F46E5),
    onWheelIndigo = Color(0xFFFFFFFF),
    wheelIndigoContainer = Color(0xFFE0E7FF),
    onWheelIndigoContainer = Color(0xFF1E1B4B),
    terminalCanvas = Color(0xFF161A20),
    terminalForeground = Color(0xFFD4DAE4),
    terminalCursor = Color(0xFF5EEAD4),
    ansi = KernelDarkAnsiPalette,
)

val DarkKernelColors = KernelColors(
    editorCanvas = OneDarkEditorCanvas,
    editorGutter = OneDarkEditorGutter,
    editorForeground = OneDarkEditorForeground,
    editorLineNumber = OneDarkEditorLineNumber,
    editorActiveLineNumber = OneDarkEditorActiveLineNumber,
    editorLineHighlight = OneDarkEditorLineHighlight,
    editorSelection = OneDarkEditorSelection,
    editorCursor = OneDarkEditorCursor,
    syntaxKeyword = OneDarkSyntaxKeyword,
    syntaxString = OneDarkSyntaxString,
    syntaxComment = OneDarkSyntaxComment,
    syntaxNumber = OneDarkSyntaxNumber,
    syntaxFunction = OneDarkSyntaxFunction,
    syntaxType = OneDarkSyntaxType,
    syntaxOperator = OneDarkSyntaxOperator,
    debugAmber = Color(0xFFFBBF24),
    onDebugAmber = Color(0xFF451A03),
    debugAmberContainer = Color(0xFF78350F),
    onDebugAmberContainer = Color(0xFFFEF3C7),
    wheelIndigo = Color(0xFFA5B4FC),
    onWheelIndigo = Color(0xFF1E1B4B),
    wheelIndigoContainer = Color(0xFF312E81),
    onWheelIndigoContainer = Color(0xFFE0E7FF),
    terminalCanvas = Color(0xFF12161B),
    terminalForeground = Color(0xFFDCE2EC),
    terminalCursor = Color(0xFF5EEAD4),
    ansi = KernelDarkAnsiPalette,
)

/**
 * Alternative light-background ANSI palette for surfaces that intentionally render
 * terminal output on a light canvas (e.g., exported logs or printable snapshots).
 */
val KernelPrintableAnsiPalette: KernelAnsiPalette = KernelLightAnsiPalette

val LocalKernelColors = staticCompositionLocalOf { LightKernelColors }
