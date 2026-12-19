package com.kernel.ide.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.kernel.ide.ui.model.SpeedDialAction
import com.kernel.ide.ui.theme.KernelShapeTokens

/**
 * Full-screen overlay host combining a scrim backdrop and a rounded-square squircle
 * Speed Dial FAB (16dp radius — never circular) expanding into vertical pill sub-actions.
 */
@Composable
fun SquircleSpeedDialFab(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onActionSelected: (SpeedDialAction) -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    actions: List<SpeedDialAction> = listOf(
        SpeedDialAction.IMPORT_BACKUP,
        SpeedDialAction.INSTALL_PACKAGE,
        SpeedDialAction.LAUNCH_REPL,
        SpeedDialAction.NEW_FOLDER,
        SpeedDialAction.NEW_SCRIPT,
    ),
) {
    val colorScheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val iconRotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = KernelMotionSpecs.SpatialSpring,
        label = "squircle_fab_rotation",
    )

    BackHandler(enabled = expanded) {
        onExpandedChange(false)
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Scrim dims background content and collapses the dial on tap
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(animationSpec = tween(durationMillis = KernelMotionSpecs.FADE_IN_MS)),
            exit = fadeOut(animationSpec = tween(durationMillis = KernelMotionSpecs.FADE_OUT_MS)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colorScheme.scrim.copy(alpha = 0.34f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onExpandedChange(false) },
                    )
                    .testTag("speed_dial_scrim"),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = bottomPadding),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Vertical pill sub-actions expanded above the primary squircle FAB
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                actions.forEachIndexed { index, action ->
                    val reverseIndex = (actions.lastIndex - index).coerceAtLeast(0)
                    AnimatedVisibility(
                        visible = expanded,
                        enter = fadeIn(
                            animationSpec = tween(
                                durationMillis = 140,
                                delayMillis = reverseIndex * 24,
                            ),
                        ) + slideInVertically(
                            animationSpec = spring(
                                dampingRatio = 0.9f,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            initialOffsetY = { it / 2 },
                        ) + scaleIn(
                            initialScale = 0.92f,
                            animationSpec = KernelMotionSpecs.SpatialSpring,
                        ),
                        exit = fadeOut(animationSpec = tween(durationMillis = 100)) +
                            slideOutVertically(targetOffsetY = { it / 3 }) +
                            scaleOut(targetScale = 0.92f),
                    ) {
                        SpeedDialPillRow(
                            action = action,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onExpandedChange(false)
                                onActionSelected(action)
                            },
                        )
                    }
                }
            }

            // Primary rounded-square squircle FAB (16dp radius)
            FloatingActionButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onExpandedChange(!expanded)
                },
                shape = KernelShapeTokens.SquircleFab,
                containerColor = colorScheme.primaryContainer,
                contentColor = colorScheme.onPrimaryContainer,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 2.dp,
                    pressedElevation = 4.dp,
                ),
                modifier = Modifier
                    .size(56.dp)
                    .testTag("squircle_speed_dial_fab"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(
                        if (expanded) R.string.fab_speed_dial_close_cd else R.string.fab_speed_dial_open_cd,
                    ),
                    modifier = Modifier
                        .size(26.dp)
                        .rotate(iconRotation),
                )
            }
        }
    }
}

@Composable
private fun SpeedDialPillRow(
    action: SpeedDialAction,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val label = stringResource(action.labelRes)
    val icon = action.toIcon()

    // Unconstrained parent Row width guarantees pill labels never wrap vertically
    Row(
        modifier = Modifier
            .wrapContentWidth()
            .testTag("speed_dial_action_${action.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = KernelShapeTokens.Pill,
            color = colorScheme.surfaceContainerHighest,
            contentColor = colorScheme.onSurface,
            tonalElevation = 2.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .wrapContentWidth()
                .clip(KernelShapeTokens.Pill)
                .clickable(onClick = onClick),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            )
        }

        SmallFloatingActionButton(
            onClick = onClick,
            shape = KernelShapeTokens.SquircleFab,
            containerColor = colorScheme.secondaryContainer,
            contentColor = colorScheme.onSecondaryContainer,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 1.dp,
                pressedElevation = 2.dp,
            ),
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private fun SpeedDialAction.toIcon(): ImageVector = when (this) {
    SpeedDialAction.NEW_SCRIPT -> Icons.Rounded.Code
    SpeedDialAction.NEW_FOLDER -> Icons.Rounded.CreateNewFolder
    SpeedDialAction.LAUNCH_REPL -> Icons.Rounded.Terminal
    SpeedDialAction.INSTALL_PACKAGE -> Icons.Rounded.Inventory2
    SpeedDialAction.IMPORT_BACKUP -> Icons.Rounded.Archive
}
