package com.kernel.ide.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.kernel.ide.ui.theme.KernelShapeTokens

/**
 * Custom smooth animated linear-gradient shimmer honoring Material 3 surfaceContainer tokens.
 */
fun Modifier.kernelShimmer(): Modifier = composed {
    val colorScheme = MaterialTheme.colorScheme
    val base = colorScheme.surfaceContainerHigh
    val highlight = colorScheme.surfaceContainerHighest.copy(alpha = 0.92f)
    val transition = rememberInfiniteTransition(label = "kernel_shimmer_transition")
    val translate by transition.animateFloat(
        initialValue = -600f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "kernel_shimmer_offset",
    )
    background(
        brush = Brush.linearGradient(
            colors = listOf(base, highlight, base),
            start = Offset(x = translate, y = 0f),
            end = Offset(x = translate + 420f, y = 180f),
        ),
    )
}

/**
 * Skeleton shimmer placeholder list for Workspace file loading states.
 */
@Composable
fun WorkspaceShimmerList(
    contentPadding: PaddingValues,
    rowCount: Int = 5,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding(),
            )
            .testTag("workspace_shimmer_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Filter chip row skeleton
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(72.dp, 88.dp, 64.dp, 108.dp).forEach { chipWidth ->
                Box(
                    modifier = Modifier
                        .width(chipWidth)
                        .height(36.dp)
                        .clip(KernelShapeTokens.Pill)
                        .kernelShimmer(),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        repeat(rowCount) {
            SkeletonCardRow()
        }
    }
}

/**
 * Skeleton shimmer placeholder list for Package manager loading states.
 */
@Composable
fun PackagesShimmerList(
    contentPadding: PaddingValues,
    rowCount: Int = 4,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding(),
            )
            .testTag("packages_shimmer_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(2) {
                Box(
                    modifier = Modifier
                        .width(220.dp)
                        .height(132.dp)
                        .clip(KernelShapeTokens.ElevatedContainer)
                        .kernelShimmer(),
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        repeat(rowCount) {
            SkeletonCardRow()
        }
    }
}

/**
 * Compact rounded shimmer banner shown briefly while the runtime initializes.
 */
@Composable
fun BootstrapShimmerBanner(
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(44.dp)
            .clip(KernelShapeTokens.Pill)
            .kernelShimmer()
            .testTag("bootstrap_shimmer_banner"),
        shape = KernelShapeTokens.Pill,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {}
}

@Composable
private fun SkeletonCardRow() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = KernelShapeTokens.Card,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .kernelShimmer(),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(14.dp)
                        .clip(KernelShapeTokens.Pill)
                        .kernelShimmer(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.36f)
                        .height(10.dp)
                        .clip(KernelShapeTokens.Pill)
                        .kernelShimmer(),
                )
            }
        }
    }
}
