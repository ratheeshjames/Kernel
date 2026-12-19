package com.kernel.ide.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.kernel.ide.domain.core.TkinterDomain.TkWidgetKind
import com.kernel.ide.domain.core.TkinterDomain.TkWindowSpec
import com.kernel.ide.ui.theme.KernelMonoValuePreviewTextStyle
import com.kernel.ide.ui.theme.KernelShapeTokens
import com.kernel.ide.ui.theme.KernelThemeTokens
import kotlin.math.roundToInt

/**
 * Native Material 3 interactive window sheet rendering Python tkinter scripts
 * inside Kernel without requiring an external X11/Wayland display server.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TkinterGuiSheet(
    window: TkWindowSpec,
    onWidgetLog: (String) -> Unit,
    onCloseProcess: () -> Unit,
    onDismissSheetOnly: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colorScheme = MaterialTheme.colorScheme
    val kernelColors = KernelThemeTokens.colors
    val haptics = LocalHapticFeedback.current

    val labelOverrides = remember(window.sessionId) { mutableStateMapOf<String, String>() }
    val varValues = remember(window.sessionId) {
        mutableStateMapOf<String, String>().apply { putAll(window.initialVars) }
    }
    val sliderValues = remember(window.sessionId) { mutableStateMapOf<String, Float>() }
    val entryValues = remember(window.sessionId) { mutableStateMapOf<String, String>() }
    var dialogBanner by remember(window.sessionId) { mutableStateOf<Pair<String, String>?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismissSheetOnly,
        sheetState = sheetState,
        shape = KernelShapeTokens.BottomSheet,
        containerColor = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = modifier.testTag("tkinter_gui_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Sheet header with live GUI status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.tk_sheet_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = KernelShapeTokens.Pill,
                            color = colorScheme.tertiaryContainer,
                            contentColor = colorScheme.onTertiaryContainer,
                            modifier = Modifier.wrapContentWidth(),
                        ) {
                            Text(
                                text = stringResource(R.string.tk_status_active),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .wrapContentWidth()
                                    .padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                        Text(
                            text = "${window.widthPx}×${window.heightPx} · ${window.scriptName}",
                            style = KernelMonoValuePreviewTextStyle,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Rendered virtual tkinter window frame
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tkinter_window_frame"),
                shape = KernelShapeTokens.ElevatedContainer,
                color = colorScheme.surfaceContainerLowest,
                contentColor = colorScheme.onSurface,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Simulated desktop window chrome bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colorScheme.surfaceContainerHigh)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.error.copy(alpha = 0.78f)),
                            )
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(kernelColors.debugAmber.copy(alpha = 0.85f)),
                            )
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.tertiary.copy(alpha = 0.85f)),
                            )
                        }

                        Icon(
                            imageVector = Icons.Rounded.Window,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )

                        Text(
                            text = window.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )

                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCloseProcess()
                            },
                            modifier = Modifier.testTag("tkinter_window_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.tk_close_window_cd),
                                tint = colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Window content body
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        window.widgets.forEach { widget ->
                            when (widget.kind) {
                                TkWidgetKind.LABEL -> {
                                    val displayText = labelOverrides[widget.varName]
                                        ?: widget.boundVar?.let { varValues[it] }
                                        ?: widget.text
                                    Text(
                                        text = displayText,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = colorScheme.onSurface,
                                    )
                                }

                                TkWidgetKind.ENTRY -> {
                                    val value = entryValues[widget.id]
                                        ?: widget.boundVar?.let { varValues[it] }
                                        ?: ""
                                    OutlinedTextField(
                                        value = value,
                                        onValueChange = { next ->
                                            entryValues[widget.id] = next
                                            widget.boundVar?.let { varValues[it] = next }
                                        },
                                        placeholder = {
                                            Text(
                                                text = widget.placeholder.ifEmpty { stringResource(R.string.tk_entry_hint) },
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        },
                                        singleLine = true,
                                        shape = KernelShapeTokens.Card,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("tk_entry_${widget.varName}"),
                                    )
                                }

                                TkWidgetKind.TEXT_AREA -> {
                                    val value = entryValues[widget.id] ?: ""
                                    OutlinedTextField(
                                        value = value,
                                        onValueChange = { entryValues[widget.id] = it },
                                        placeholder = { Text(stringResource(R.string.tk_entry_hint)) },
                                        minLines = 3,
                                        maxLines = 6,
                                        shape = KernelShapeTokens.Card,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("tk_text_${widget.varName}"),
                                    )
                                }

                                TkWidgetKind.CHECKBUTTON -> {
                                    val checked = widget.boundVar?.let { varValues[it] == "true" }
                                        ?: (entryValues[widget.id]?.toBoolean() ?: widget.initialChecked)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { next ->
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                widget.boundVar?.let { varValues[it] = next.toString() }
                                                entryValues[widget.id] = next.toString()
                                                onWidgetLog("[tk] ${widget.varName} = $next")
                                            },
                                            modifier = Modifier.testTag("tk_check_${widget.varName}"),
                                        )
                                        Text(
                                            text = widget.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colorScheme.onSurface,
                                        )
                                    }
                                }

                                TkWidgetKind.SCALE -> {
                                    val sliderVal = sliderValues[widget.id] ?: widget.initialValue
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = widget.varName,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                            Text(
                                                text = sliderVal.roundToInt().toString(),
                                                style = KernelMonoValuePreviewTextStyle,
                                                color = colorScheme.primary,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                        Slider(
                                            value = sliderVal,
                                            onValueChange = { sliderValues[widget.id] = it },
                                            valueRange = widget.minValue..widget.maxValue,
                                            onValueChangeFinished = {
                                                onWidgetLog("[tk] ${widget.varName} = ${(sliderValues[widget.id] ?: sliderVal).roundToInt()}")
                                            },
                                        )
                                    }
                                }

                                TkWidgetKind.BUTTON -> {
                                    Button(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val action = widget.commandName?.let { window.actions[it] }
                                            if (action != null) {
                                                action.labelUpdates.forEach { (target, newText) ->
                                                    labelOverrides[target] = newText
                                                }
                                                action.varUpdates.forEach { (target, newVal) ->
                                                    varValues[target] = newVal
                                                }
                                                if (action.messageboxTitle != null && action.messageboxBody != null) {
                                                    dialogBanner = action.messageboxTitle to action.messageboxBody
                                                }
                                                onWidgetLog(
                                                    action.printMessage
                                                        ?: "[tk] invoked ${action.functionName}()",
                                                )
                                            } else {
                                                onWidgetLog("[tk] clicked \"${widget.text}\"")
                                            }
                                        },
                                        shape = KernelShapeTokens.Pill,
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .wrapContentWidth()
                                            .testTag("tk_button_${widget.varName}"),
                                    ) {
                                        Text(
                                            text = widget.text,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.wrapContentWidth(),
                                        )
                                    }
                                }
                            }
                        }

                        // Inline tkinter.messagebox banner
                        dialogBanner?.let { (msgTitle, msgBody) ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tk_messagebox_banner"),
                                shape = RoundedCornerShape(16.dp),
                                color = colorScheme.secondaryContainer,
                                contentColor = colorScheme.onSecondaryContainer,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = msgTitle,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = msgBody,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                    Spacer(modifier = Modifier.size(8.dp))
                                    FilledTonalButton(
                                        onClick = { dialogBanner = null },
                                        shape = KernelShapeTokens.Pill,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier.wrapContentWidth(),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.tk_messagebox_ok),
                                            style = MaterialTheme.typography.labelMedium,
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
            }

            // Bottom action strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    onClick = onDismissSheetOnly,
                    shape = KernelShapeTokens.Pill,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 11.dp),
                    modifier = Modifier.wrapContentWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.tk_hide_to_terminal),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.wrapContentWidth(),
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onCloseProcess()
                    },
                    shape = KernelShapeTokens.Pill,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 11.dp),
                    modifier = Modifier
                        .wrapContentWidth()
                        .testTag("tk_stop_window_button"),
                ) {
                    Text(
                        text = stringResource(R.string.tk_close_window),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.wrapContentWidth(),
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
