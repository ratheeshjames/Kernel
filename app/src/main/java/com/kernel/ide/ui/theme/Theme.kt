package com.kernel.ide.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext

/**
 * User-selectable appearance mode for Kernel.
 */
enum class KernelThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

/**
 * Convenient access point for Kernel's extended semantic design tokens.
 */
object KernelThemeTokens {
    val colors: KernelColors
        @Composable
        @ReadOnlyComposable
        get() = LocalKernelColors.current
}

/**
 * Root theme wrapper supporting light, dark, and system modes alongside
 * wallpaper-derived dynamic color on API 31+ with exact static fallbacks.
 */
@Composable
fun KernelTheme(
    themeMode: KernelThemeMode = KernelThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        KernelThemeMode.SYSTEM -> isSystemInDarkTheme()
        KernelThemeMode.LIGHT -> false
        KernelThemeMode.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> KernelDarkColorScheme
        else -> KernelLightColorScheme
    }

    val kernelColors = if (darkTheme) DarkKernelColors else LightKernelColors

    CompositionLocalProvider(LocalKernelColors provides kernelColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KernelTypography,
            shapes = KernelShapes,
            content = content,
        )
    }
}
