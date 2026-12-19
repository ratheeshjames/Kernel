package com.kernel.ide.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize

/**
 * Calm, crisp Material 3 expressive motion specs shared across Kernel.
 * Tuned for mechanical precision with zero bouncy gimmickry.
 */
object KernelMotionSpecs {

    const val FADE_IN_MS = 180
    const val FADE_OUT_MS = 130

    /** Primary spatial spring for container bounds, cards, and shared transitions. */
    val SpatialSpring = spring<Float>(
        dampingRatio = 0.88f,
        stiffness = Spring.StiffnessMediumLow,
    )

    /** Spatial spring for animated padding and corner offsets. */
    val SpatialDpSpring = spring<Dp>(
        dampingRatio = 0.9f,
        stiffness = Spring.StiffnessMedium,
    )

    /** Spatial spring for AnimatedContent size transforms. */
    val SpatialSizeSpring = spring<IntSize>(
        dampingRatio = 0.9f,
        stiffness = Spring.StiffnessMediumLow,
    )

    /** Effects spring for opacity and subtle emphasis feedback. */
    val EffectsSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    )

    /** Smooth crossfade for primary bottom navigation destination switches. */
    fun destinationTransform(): ContentTransform =
        (fadeIn(animationSpec = tween(durationMillis = FADE_IN_MS)) +
            scaleIn(
                initialScale = 0.985f,
                animationSpec = SpatialSpring,
            )) togetherWith fadeOut(animationSpec = tween(durationMillis = FADE_OUT_MS))

    /** Crossfade used between shimmer skeleton layouts and loaded content. */
    fun shimmerToContentTransform(): ContentTransform =
        fadeIn(animationSpec = tween(durationMillis = 220)) togetherWith
            fadeOut(animationSpec = tween(durationMillis = 150))
}

/**
 * Consistent shared-element keys connecting Workspace nodes, Editor tabs, and Plot previews.
 */
object KernelSharedKeys {
    fun fileToEditor(path: String): String = "shared_file_$path"
    fun plotToViewer(plotId: String): String = "shared_plot_$plotId"
}

/**
 * Reusable shimmer-to-content AnimatedContent wrapper enforcing consistent motion timing.
 */
@Composable
fun ShimmerToContent(
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    shimmerContent: @Composable () -> Unit,
    loadedContent: @Composable () -> Unit,
) {
    AnimatedContent(
        targetState = isLoading,
        modifier = modifier,
        transitionSpec = { KernelMotionSpecs.shimmerToContentTransform() },
        label = "shimmer_to_content",
    ) { loading ->
        if (loading) {
            shimmerContent()
        } else {
            loadedContent()
        }
    }
}
