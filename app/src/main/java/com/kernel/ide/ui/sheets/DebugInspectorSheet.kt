package com.kernel.ide.ui.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.kernel.ide.ui.model.DebugFrame
import com.kernel.ide.ui.model.DebugSnapshot
import com.kernel.ide.ui.model.DebugVariable
import com.kernel.ide.ui.theme.KernelMonoValuePreviewTextStyle
import com.kernel.ide.ui.theme.KernelShapeTokens
import com.kernel.ide.ui.theme.KernelThemeTokens

private const val MAX_PREVIEW_CHARS = 512

/**
 * Dedicated inspector sheet for PAUSED_ON_BREAKPOINT debugger sessions with
 * execution control pills, call stack card, and Local/Global variable watches.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugInspectorSheet(
    snapshot: DebugSnapshot,
    onContinue: () -> Unit,
    onStepOver: () -> Unit,
    onStepIn: () -> Unit,
    onStop: () -> Unit,
    onSelectFrame: (Int) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colorScheme = MaterialTheme.colorScheme
    val kernelColors = KernelThemeTokens.colors
    val haptics = LocalHapticFeedback.current
    var showLocals by remember { mutableStateOf(true) }

    val filteredVariables = remember(snapshot.variables, showLocals) {
        snapshot.variables.filter { it.isLocal == showLocals }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = KernelShapeTokens.BottomSheet,
        containerColor = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = modifier.testTag("debug_inspector_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.debug_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.wrapContentWidth(),
                    )
                    Text(
                        text = snapshot.sessionTitle,
                        style = KernelMonoValuePreviewTextStyle,
                        color = kernelColors.debugAmber,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Horizontal debugger control pills
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "continue", contentType = "debug_control") {
                    DebugControlPill(
                        label = stringResource(R.string.debug_continue),
                        icon = Icons.Rounded.PlayArrow,
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onContinue()
                        },
                        testTag = "debug_control_continue",
                    )
                }
                item(key = "step_over", contentType = "debug_control") {
                    DebugControlPill(
                        label = stringResource(R.string.debug_step_over),
                        icon = Icons.AutoMirrored.Rounded.Redo,
                        containerColor = colorScheme.secondaryContainer,
                        contentColor = colorScheme.onSecondaryContainer,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStepOver()
                        },
                        testTag = "debug_control_step_over",
                    )
                }
                item(key = "step_in", contentType = "debug_control") {
                    DebugControlPill(
                        label = stringResource(R.string.debug_step_in),
                        icon = Icons.Rounded.ArrowDownward,
                        containerColor = colorScheme.secondaryContainer,
                        contentColor = colorScheme.onSecondaryContainer,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStepIn()
                        },
                        testTag = "debug_control_step_in",
                    )
                }
                item(key = "stop", contentType = "debug_control") {
                    DebugControlPill(
                        label = stringResource(R.string.debug_stop),
                        icon = Icons.Rounded.Stop,
                        containerColor = colorScheme.errorContainer,
                        contentColor = colorScheme.onErrorContainer,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onStop()
                        },
                        testTag = "debug_control_stop",
                    )
                }
            }

            // Inline lastError diagnostic banner
            snapshot.lastError?.let { errorMessage ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("debug_last_error_banner"),
                    shape = KernelShapeTokens.Card,
                    color = colorScheme.errorContainer,
                    contentColor = colorScheme.onErrorContainer,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.debug_error_banner_label),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth(),
                            )
                            Text(
                                text = errorMessage,
                                style = KernelMonoValuePreviewTextStyle,
                            )
                        }
                    }
                }
            }

            // Call Stack elevated rounded card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = KernelShapeTokens.ElevatedContainer,
                color = colorScheme.surfaceContainerHigh,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.debug_call_stack),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .wrapContentWidth()
                            .padding(horizontal = 6.dp),
                    )

                    if (snapshot.callStack.isEmpty()) {
                        Text(
                            text = stringResource(R.string.debug_empty_stack),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                        )
                    } else {
                        snapshot.callStack.forEach { frame ->
                            CallStackFrameRow(
                                frame = frame,
                                isActive = frame.frameIndex == snapshot.activeFrameIndex,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectFrame(frame.frameIndex)
                                },
                            )
                        }
                    }
                }
            }

            // Variable Watches elevated rounded card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = KernelShapeTokens.ElevatedContainer,
                color = colorScheme.surfaceContainerHigh,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.debug_variables),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .wrapContentWidth()
                                .padding(start = 6.dp),
                        )

                        // Local / Global segmented pill toggle
                        Surface(
                            shape = KernelShapeTokens.Pill,
                            color = colorScheme.surfaceContainerHighest,
                            modifier = Modifier.wrapContentWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .wrapContentWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                ScopeTogglePill(
                                    label = stringResource(R.string.debug_scope_local),
                                    selected = showLocals,
                                    onClick = {
                                        if (!showLocals) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showLocals = true
                                        }
                                    },
                                    testTag = "debug_scope_local",
                                )
                                ScopeTogglePill(
                                    label = stringResource(R.string.debug_scope_global),
                                    selected = !showLocals,
                                    onClick = {
                                        if (showLocals) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showLocals = false
                                        }
                                    },
                                    testTag = "debug_scope_global",
                                )
                            }
                        }
                    }

                    if (filteredVariables.isEmpty()) {
                        Text(
                            text = stringResource(R.string.debug_empty_variables),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                        )
                    } else {
                        filteredVariables.forEach { variable ->
                            VariableWatchRow(variable = variable)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DebugControlPill(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = KernelShapeTokens.Pill,
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .wrapContentWidth()
            .clip(KernelShapeTokens.Pill)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .wrapContentWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentWidth(),
            )
        }
    }
}

@Composable
private fun CallStackFrameRow(
    frame: DebugFrame,
    isActive: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = KernelShapeTokens.Pill,
        color = if (isActive) colorScheme.secondaryContainer else colorScheme.surfaceContainer,
        contentColor = if (isActive) colorScheme.onSecondaryContainer else colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(KernelShapeTokens.Pill)
            .clickable(onClick = onClick)
            .testTag("debug_frame_${frame.frameIndex}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "#${frame.frameIndex}",
                style = KernelMonoValuePreviewTextStyle.copy(fontWeight = FontWeight.SemiBold),
                color = if (isActive) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = frame.functionName,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${frame.filePath}:${frame.lineNumber}",
                    style = KernelMonoValuePreviewTextStyle,
                    color = if (isActive) {
                        colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    } else {
                        colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ScopeTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = KernelShapeTokens.Pill,
        color = if (selected) colorScheme.primary else Color.Transparent,
        contentColor = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
        modifier = Modifier
            .wrapContentWidth()
            .clip(KernelShapeTokens.Pill)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .wrapContentWidth()
                .padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun VariableWatchRow(
    variable: DebugVariable,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isTruncated = variable.valuePreview.length > MAX_PREVIEW_CHARS
    var expanded by remember(variable.name, variable.valuePreview) { mutableStateOf(false) }

    val displayValue = if (isTruncated && !expanded) {
        variable.valuePreview.take(MAX_PREVIEW_CHARS) + "…"
    } else {
        variable.valuePreview
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceContainer,
        contentColor = colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = variable.name,
                    style = KernelMonoValuePreviewTextStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.primary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = KernelShapeTokens.Pill,
                    color = colorScheme.surfaceContainerHighest,
                    contentColor = colorScheme.onSurfaceVariant,
                    modifier = Modifier.wrapContentWidth(),
                ) {
                    Text(
                        text = variable.typeName,
                        style = KernelMonoValuePreviewTextStyle,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .wrapContentWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = displayValue,
                style = KernelMonoValuePreviewTextStyle,
                color = colorScheme.onSurface,
            )
            if (isTruncated) {
                Spacer(modifier = Modifier.height(2.dp))
                TextButton(
                    onClick = { expanded = !expanded },
                    shape = KernelShapeTokens.Pill,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.wrapContentWidth(),
                ) {
                    Text(
                        text = stringResource(
                            if (expanded) R.string.debug_collapse_value else R.string.debug_expand_value,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.wrapContentWidth(),
                    )
                }
            }
        }
    }
}
