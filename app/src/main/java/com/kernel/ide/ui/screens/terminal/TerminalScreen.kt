package com.kernel.ide.ui.screens.terminal

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.kernel.ide.ui.model.SessionStatus
import com.kernel.ide.ui.model.TerminalLine
import com.kernel.ide.ui.model.TerminalLineStyle
import com.kernel.ide.ui.model.TerminalSession
import com.kernel.ide.ui.theme.KernelColors
import com.kernel.ide.ui.theme.KernelMonoTerminalTextStyle
import com.kernel.ide.ui.theme.KernelMonoValuePreviewTextStyle
import com.kernel.ide.ui.theme.KernelShapeTokens
import com.kernel.ide.ui.theme.KernelThemeTokens

/**
 * Interactive multi-session console with ANSI/VT100 scrollback, ExecutionMode badges,
 * live SessionStatus tonal pills, signal controls, and bottom stdin input bar.
 */
@Composable
fun TerminalScreen(
    sessions: List<TerminalSession>,
    activeSessionId: String?,
    contentPadding: PaddingValues,
    onSessionSelected: (String) -> Unit,
    onSendStdin: (sessionId: String, input: String) -> Unit,
    onSendSignal: (sessionId: String, signal: String) -> Unit,
    onClearSession: (sessionId: String) -> Unit,
    onNewReplSession: () -> Unit,
    onOpenDebugInspector: () -> Unit,
    onOpenGuiWindow: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val kernelColors = KernelThemeTokens.colors
    val haptics = LocalHapticFeedback.current
    val activeSession = sessions.firstOrNull { it.id == activeSessionId } ?: sessions.firstOrNull()
    var stdinText by remember(activeSession?.id) { mutableStateOf("") }
    val scrollState = rememberLazyListState()
    val lineCount by remember(activeSession?.id, activeSession?.lines?.size) {
        derivedStateOf { activeSession?.lines?.size ?: 0 }
    }

    LaunchedEffect(activeSession?.id, lineCount) {
        if (lineCount > 0) {
            // Non-blocking scroll keeps SIGINT taps immediately responsive during rapid output
            scrollState.scrollToItem(lineCount - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding(),
            )
            .testTag("terminal_screen"),
    ) {
        // Multi-session pill switcher
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(
                items = sessions,
                key = { it.id },
                contentType = { "terminal_session_pill" },
            ) { session ->
                TerminalSessionPill(
                    session = session,
                    selected = session.id == activeSession?.id,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSessionSelected(session.id)
                    },
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Signal & session utility pill bar
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (activeSession?.hasGuiWindow == true) {
                item(key = "open_gui_window", contentType = "signal_pill") {
                    TerminalActionPill(
                        label = stringResource(R.string.terminal_open_gui_window),
                        icon = Icons.Rounded.Window,
                        containerColor = colorScheme.tertiaryContainer,
                        contentColor = colorScheme.onTertiaryContainer,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenGuiWindow()
                        },
                        testTag = "terminal_open_gui_window_button",
                    )
                }
            }
            if (activeSession?.status == SessionStatus.PAUSED_ON_BREAKPOINT) {
                item(key = "debug_inspector_trigger", contentType = "signal_pill") {
                    TerminalActionPill(
                        label = stringResource(R.string.terminal_open_debug_inspector),
                        icon = Icons.Rounded.BugReport,
                        containerColor = kernelColors.debugAmberContainer,
                        contentColor = kernelColors.onDebugAmberContainer,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenDebugInspector()
                        },
                        testTag = "terminal_inspect_breakpoint_button",
                    )
                }
            }
            item(key = "sigint", contentType = "signal_pill") {
                TerminalActionPill(
                    label = stringResource(R.string.terminal_signal_sigint),
                    icon = Icons.Rounded.Stop,
                    containerColor = colorScheme.surfaceContainerHigh,
                    contentColor = colorScheme.onSurface,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        activeSession?.let { onSendSignal(it.id, "SIGINT") }
                    },
                    testTag = "terminal_signal_sigint",
                )
            }
            item(key = "sigkill", contentType = "signal_pill") {
                TerminalActionPill(
                    label = stringResource(R.string.terminal_signal_sigkill),
                    icon = Icons.Rounded.PowerSettingsNew,
                    containerColor = colorScheme.errorContainer.copy(alpha = 0.78f),
                    contentColor = colorScheme.onErrorContainer,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        activeSession?.let { onSendSignal(it.id, "SIGKILL") }
                    },
                    testTag = "terminal_signal_sigkill",
                )
            }
            item(key = "eof", contentType = "signal_pill") {
                TerminalActionPill(
                    label = stringResource(R.string.terminal_signal_eof),
                    icon = null,
                    containerColor = colorScheme.surfaceContainerLow,
                    contentColor = colorScheme.onSurfaceVariant,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        activeSession?.let { onSendSignal(it.id, "EOF") }
                    },
                    testTag = "terminal_signal_eof",
                )
            }
            item(key = "clear", contentType = "signal_pill") {
                TerminalActionPill(
                    label = stringResource(R.string.terminal_action_clear),
                    icon = Icons.Rounded.DeleteSweep,
                    containerColor = colorScheme.surfaceContainerLow,
                    contentColor = colorScheme.onSurfaceVariant,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activeSession?.let { onClearSession(it.id) }
                    },
                    testTag = "terminal_action_clear",
                )
            }
            item(key = "new_repl", contentType = "signal_pill") {
                TerminalActionPill(
                    label = stringResource(R.string.terminal_action_new_repl),
                    icon = Icons.Rounded.Add,
                    containerColor = colorScheme.secondaryContainer,
                    contentColor = colorScheme.onSecondaryContainer,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNewReplSession()
                    },
                    testTag = "terminal_action_new_repl",
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // ANSI/VT100 monospace scrollback viewport
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = KernelShapeTokens.ElevatedContainer,
            color = kernelColors.terminalCanvas,
            contentColor = kernelColors.terminalForeground,
        ) {
            if (activeSession == null || activeSession.lines.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_empty_terminal),
                        contentDescription = null,
                        modifier = Modifier.size(88.dp),
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.terminal_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = kernelColors.terminalForeground,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.wrapContentWidth(),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.terminal_empty_caption),
                        style = MaterialTheme.typography.bodySmall,
                        color = kernelColors.terminalForeground.copy(alpha = 0.68f),
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    state = scrollState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("terminal_scrollback_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    items(
                        items = activeSession.lines,
                        key = { it.id },
                        contentType = { "console_line" },
                    ) { line ->
                        val styledText = remember(line, kernelColors) {
                            renderAnsiLine(line, kernelColors)
                        }
                        Text(
                            text = styledText,
                            style = KernelMonoTerminalTextStyle,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive bottom stdin bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = KernelShapeTokens.Pill,
                color = colorScheme.surfaceContainerHigh,
                contentColor = colorScheme.onSurface,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = ">",
                        style = KernelMonoTerminalTextStyle.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (stdinText.isEmpty()) {
                            Text(
                                text = stringResource(R.string.terminal_stdin_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = stdinText,
                            onValueChange = { stdinText = it },
                            singleLine = true,
                            textStyle = KernelMonoTerminalTextStyle.copy(color = colorScheme.onSurface),
                            cursorBrush = SolidColor(colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    val cmd = stdinText.trim()
                                    if (cmd.isNotEmpty() && activeSession != null) {
                                        onSendStdin(activeSession.id, cmd)
                                        stdinText = ""
                                    }
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("terminal_stdin_input"),
                        )
                    }
                }
            }

            FilledIconButton(
                onClick = {
                    val cmd = stdinText.trim()
                    if (cmd.isNotEmpty() && activeSession != null) {
                        onSendStdin(activeSession.id, cmd)
                        stdinText = ""
                    }
                },
                shape = KernelShapeTokens.SquircleFab,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("terminal_stdin_send_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = stringResource(R.string.terminal_stdin_send_cd),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun TerminalSessionPill(
    session: TerminalSession,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val kernelColors = KernelThemeTokens.colors

    val statusDotColor = when (session.status) {
        SessionStatus.RUNNING -> colorScheme.tertiary
        SessionStatus.STARTING -> kernelColors.debugAmber
        SessionStatus.PAUSED_ON_BREAKPOINT -> kernelColors.debugAmber
        SessionStatus.FAILED -> colorScheme.error
        SessionStatus.STOPPING -> colorScheme.secondary
        SessionStatus.IDLE,
        SessionStatus.EXITED,
        -> colorScheme.outline
    }

    val containerColor = if (selected) {
        colorScheme.primaryContainer
    } else {
        colorScheme.surfaceContainerLow
    }
    val contentColor = if (selected) {
        colorScheme.onPrimaryContainer
    } else {
        colorScheme.onSurface
    }

    Surface(
        shape = KernelShapeTokens.Pill,
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .wrapContentWidth()
            .clip(KernelShapeTokens.Pill)
            .clickable(onClick = onClick)
            .testTag("terminal_session_pill_${session.id}"),
    ) {
        Row(
            modifier = Modifier
                .wrapContentWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(statusDotColor),
            )
            Text(
                text = session.title,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.wrapContentWidth(),
            )
            // Execution mode chip
            Surface(
                shape = KernelShapeTokens.Pill,
                color = contentColor.copy(alpha = 0.12f),
                contentColor = contentColor,
                modifier = Modifier.wrapContentWidth(),
            ) {
                Text(
                    text = stringResource(session.mode.badgeRes),
                    style = KernelMonoValuePreviewTextStyle.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .wrapContentWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            // Live status label
            Text(
                text = stringResource(session.status.labelRes),
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.78f),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentWidth(),
            )
        }
    }
}

@Composable
private fun TerminalActionPill(
    label: String,
    icon: ImageVector?,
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
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentWidth(),
            )
        }
    }
}

private val ANSI_SGR_REGEX = Regex("\u001B\\[([0-9;]*)m")

/**
 * Renders terminal lines with semantic base color and basic ANSI SGR color escape codes.
 */
private fun renderAnsiLine(line: TerminalLine, colors: KernelColors): AnnotatedString {
    val baseColor = when (line.style) {
        TerminalLineStyle.DEFAULT,
        TerminalLineStyle.STDOUT,
        -> colors.terminalForeground
        TerminalLineStyle.STDERR -> colors.ansi.brightRed
        TerminalLineStyle.PROMPT -> colors.ansi.cyan
        TerminalLineStyle.SYSTEM -> colors.ansi.brightBlack
        TerminalLineStyle.SUCCESS -> colors.ansi.green
        TerminalLineStyle.WARNING -> colors.ansi.yellow
        TerminalLineStyle.DEBUG -> colors.debugAmber
    }

    if (!line.text.contains("\u001B[")) {
        return buildAnnotatedString {
            append(line.text)
            addStyle(SpanStyle(color = baseColor), 0, line.text.length)
        }
    }

    return buildAnnotatedString {
        var currentColor = baseColor
        var isBold = false
        var lastIndex = 0
        for (match in ANSI_SGR_REGEX.findAll(line.text)) {
            if (match.range.first > lastIndex) {
                val segment = line.text.substring(lastIndex, match.range.first)
                val start = length
                append(segment)
                addStyle(
                    SpanStyle(
                        color = currentColor,
                        fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                    ),
                    start,
                    length,
                )
            }
            val codes = match.groupValues[1].split(';').mapNotNull { it.toIntOrNull() }
            if (codes.isEmpty()) {
                currentColor = baseColor
                isBold = false
            } else {
                codes.forEach { code ->
                    when (code) {
                        0 -> {
                            currentColor = baseColor
                            isBold = false
                        }
                        1 -> isBold = true
                        30 -> currentColor = colors.ansi.black
                        31 -> currentColor = colors.ansi.red
                        32 -> currentColor = colors.ansi.green
                        33 -> currentColor = colors.ansi.yellow
                        34 -> currentColor = colors.ansi.blue
                        35 -> currentColor = colors.ansi.magenta
                        36 -> currentColor = colors.ansi.cyan
                        37 -> currentColor = colors.ansi.white
                        90 -> currentColor = colors.ansi.brightBlack
                        91 -> currentColor = colors.ansi.brightRed
                        92 -> currentColor = colors.ansi.brightGreen
                        93 -> currentColor = colors.ansi.brightYellow
                        94 -> currentColor = colors.ansi.brightBlue
                        95 -> currentColor = colors.ansi.brightMagenta
                        96 -> currentColor = colors.ansi.brightCyan
                        97 -> currentColor = colors.ansi.brightWhite
                    }
                }
            }
            lastIndex = match.range.last + 1
        }
        if (lastIndex < line.text.length) {
            val tail = line.text.substring(lastIndex)
            val start = length
            append(tail)
            addStyle(
                SpanStyle(
                    color = currentColor,
                    fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                ),
                start,
                length,
            )
        }
    }
}
