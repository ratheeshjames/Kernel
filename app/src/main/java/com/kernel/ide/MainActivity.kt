package com.kernel.ide

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kernel.ide.ui.shell.KernelAppShell
import com.kernel.ide.ui.state.KernelViewModel
import com.kernel.ide.ui.theme.KernelTheme
import com.kernel.ide.ui.theme.KernelThemeMode

class MainActivity : ComponentActivity() {

    private var isFirstFrameReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        // Hold only until Compose renders the initial shell frame; never stall on bootstrap I/O.
        splashScreen.setKeepOnScreenCondition { !isFirstFrameReady }

        splashScreen.setOnExitAnimationListener { splashViewProvider ->
            val splashView = splashViewProvider.view
            val iconView = runCatching { splashViewProvider.iconView }.getOrNull()

            iconView?.animate()
                ?.scaleX(1.06f)
                ?.scaleY(1.06f)
                ?.alpha(0f)
                ?.setDuration(220L)
                ?.setInterpolator(DecelerateInterpolator())
                ?.start()

            ObjectAnimator.ofPropertyValuesHolder(
                splashView,
                PropertyValuesHolder.ofFloat(View.ALPHA, 1f, 0f),
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.02f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.02f),
            ).apply {
                duration = 260L
                interpolator = DecelerateInterpolator()
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        splashViewProvider.remove()
                    }
                })
                start()
            }
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                lightScrim = AndroidColor.TRANSPARENT,
                darkScrim = AndroidColor.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                lightScrim = AndroidColor.TRANSPARENT,
                darkScrim = AndroidColor.TRANSPARENT,
            ),
        )

        setContent {
            val isDarkTheme = isSystemInDarkTheme()

            LaunchedEffect(Unit) {
                isFirstFrameReady = true
            }

            DisposableEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            scrim = AndroidColor.TRANSPARENT,
                            darkScrim = AndroidColor.TRANSPARENT,
                        )
                    },
                    navigationBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            scrim = AndroidColor.TRANSPARENT,
                            darkScrim = AndroidColor.TRANSPARENT,
                        )
                    },
                )
                onDispose {}
            }

            val kernelViewModel: KernelViewModel = viewModel()

            KernelTheme(
                themeMode = KernelThemeMode.SYSTEM,
                dynamicColor = true,
            ) {
                KernelAppShell(viewModel = kernelViewModel)
            }
        }
    }
}

@Preview(
    name = "Kernel — Light",
    showBackground = true,
    showSystemUi = true,
)
@Composable
private fun KernelAppLightPreview() {
    KernelTheme(
        themeMode = KernelThemeMode.LIGHT,
        dynamicColor = false,
    ) {
        KernelAppShell()
    }
}

@Preview(
    name = "Kernel — Dark",
    showBackground = true,
    showSystemUi = true,
)
@Composable
private fun KernelAppDarkPreview() {
    KernelTheme(
        themeMode = KernelThemeMode.DARK,
        dynamicColor = false,
    ) {
        KernelAppShell()
    }
}
