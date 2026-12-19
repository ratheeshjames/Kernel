package com.kernel.ide.ui.sheets

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.kernel.ide.ui.components.KernelMotionSpecs
import com.kernel.ide.ui.model.CapturedPlot
import com.kernel.ide.ui.theme.KernelMonoValuePreviewTextStyle
import com.kernel.ide.ui.theme.KernelShapeTokens

/**
 * Inline headless graphics viewer for CapturedPlot artifacts (image/png and image/svg+xml)
 * supporting pinch-zoom and pan gestures, thumbnail switching, and Save/Share pills.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlotViewerSheet(
    plots: List<CapturedPlot>,
    activePlotId: String?,
    onSelectPlot: (String) -> Unit,
    onSaveCopy: (CapturedPlot) -> Unit,
    onSharePlot: (CapturedPlot) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colorScheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val activePlot = plots.firstOrNull { it.id == activePlotId } ?: plots.firstOrNull()

    var scale by remember(activePlot?.id) { mutableFloatStateOf(1f) }
    var offset by remember(activePlot?.id) { mutableStateOf(Offset.Zero) }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = KernelShapeTokens.BottomSheet,
        containerColor = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = modifier.testTag("plot_viewer_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.plot_viewer_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
                if (scale > 1.01f || offset != Offset.Zero) {
                    val resetZoomCd = stringResource(R.string.plot_reset_zoom_cd)
                    FilledTonalButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scale = 1f
                            offset = Offset.Zero
                        },
                        shape = KernelShapeTokens.Pill,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .wrapContentWidth()
                            .semantics { contentDescription = resetZoomCd }
                            .testTag("plot_reset_zoom_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.plot_reset_zoom),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }
                }
            }

            if (activePlot == null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = KernelShapeTokens.ElevatedContainer,
                    color = colorScheme.surfaceContainerHigh,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_empty_plots),
                            contentDescription = null,
                            modifier = Modifier.size(92.dp),
                        )
                        Text(
                            text = stringResource(R.string.plot_viewer_empty_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                        Text(
                            text = stringResource(R.string.plot_viewer_empty_caption),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                // Pan & pinch-zoom graphics viewport
                val viewportCd = stringResource(R.string.plot_viewport_cd, activePlot.title)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.45f)
                        .clip(KernelShapeTokens.ElevatedContainer)
                        .semantics { contentDescription = viewportCd }
                        .pointerInput(activePlot.id) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val updatedScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = updatedScale
                                offset = if (updatedScale > 1f) {
                                    offset + pan
                                } else {
                                    Offset.Zero
                                }
                            }
                        }
                        .testTag("plot_viewport"),
                    shape = KernelShapeTokens.ElevatedContainer,
                    color = colorScheme.surfaceContainerLowest,
                ) {
                    AnimatedContent(
                        targetState = activePlot,
                        transitionSpec = { KernelMotionSpecs.shimmerToContentTransform() },
                        contentKey = { it.id },
                        label = "plot_preview_transition",
                    ) { plot ->
                        PlotVectorPreview(
                            plot = plot,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y,
                                ),
                        )
                    }
                }

                // Metadata caption
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = KernelShapeTokens.Card,
                    color = colorScheme.surfaceContainerHigh,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = activePlot.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(
                                R.string.plot_metadata_format,
                                activePlot.mimeType,
                                formatPlotSize(activePlot.sizeBytes),
                                activePlot.sessionOrigin,
                            ),
                            style = KernelMonoValuePreviewTextStyle,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Thumbnail switcher strip when multiple plots exist
                if (plots.size > 1) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(
                            items = plots,
                            key = { it.id },
                            contentType = { "plot_thumbnail" },
                        ) { plot ->
                            val selected = plot.id == activePlot.id
                            Surface(
                                shape = KernelShapeTokens.Pill,
                                color = if (selected) {
                                    colorScheme.primaryContainer
                                } else {
                                    colorScheme.surfaceContainerHigh
                                },
                                contentColor = if (selected) {
                                    colorScheme.onPrimaryContainer
                                } else {
                                    colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .wrapContentWidth()
                                    .clip(KernelShapeTokens.Pill)
                                    .clickable {
                                        if (!selected) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectPlot(plot.id)
                                        }
                                    }
                                    .testTag("plot_thumb_${plot.id}"),
                            ) {
                                Text(
                                    text = plot.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .wrapContentWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }

                // Save Copy & Share pill buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = { onSaveCopy(activePlot) },
                        shape = KernelShapeTokens.Pill,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 13.dp),
                        modifier = Modifier
                            .wrapContentWidth()
                            .testTag("plot_save_copy_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.plot_save_copy),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }

                    FilledTonalButton(
                        onClick = { onSharePlot(activePlot) },
                        shape = KernelShapeTokens.Pill,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 13.dp),
                        modifier = Modifier
                            .wrapContentWidth()
                            .testTag("plot_share_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.plot_share),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlotVectorPreview(
    plot: CapturedPlot,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val seriesColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.tertiary

    Canvas(modifier = modifier.padding(24.dp)) {
        val steps = 4
        for (i in 0..steps) {
            val y = size.height * (i.toFloat() / steps)
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
            )
        }
        val data = plot.points
        if (data.size >= 2) {
            val minVal = data.minOrNull() ?: 0f
            val maxVal = (data.maxOrNull() ?: 1f).let { if (it <= minVal) minVal + 1f else it }
            val path = Path()
            data.forEachIndexed { index, value ->
                val x = size.width * (index.toFloat() / (data.lastIndex))
                val normY = (value - minVal) / (maxVal - minVal)
                val y = size.height * (1f - normY)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                drawCircle(
                    color = accentColor,
                    radius = 3.5.dp.toPx(),
                    center = Offset(x, y),
                )
            }
            drawPath(
                path = path,
                color = seriesColor,
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}

private fun formatPlotSize(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
    else -> "${(bytes / (1024L * 1024L))} MB"
}
