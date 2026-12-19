package com.kernel.ide.ui.screens.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.WrapText
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.kernel.ide.ui.model.EditorTab
import com.kernel.ide.ui.model.WorkspaceNodeType
import com.kernel.ide.ui.theme.KernelColors
import com.kernel.ide.ui.theme.KernelMonoGutterTextStyle
import com.kernel.ide.ui.theme.KernelMonoTextStyle
import com.kernel.ide.ui.theme.KernelMonoValuePreviewTextStyle
import com.kernel.ide.ui.theme.KernelShapeTokens
import com.kernel.ide.ui.theme.KernelThemeTokens

private val QUICK_SYMBOL_KEYS = listOf(
    "Tab", ":", "()", "[]", "{}", "=", "_", "'", "\"", "#", "->", "==", "!=", "return",
)

private val PYTHON_KEYWORDS = setOf(
    "False", "None", "True", "and", "as", "assert", "async", "await", "break", "class",
    "continue", "def", "del", "elif", "else", "except", "finally", "for", "from", "global",
    "if", "import", "in", "is", "lambda", "nonlocal", "not", "or", "pass", "raise", "return",
    "try", "while", "with", "yield",
)

private val PYTHON_BUILTINS = setOf(
    "print", "len", "range", "list", "dict", "set", "tuple", "str", "int", "float", "bool",
    "sum", "min", "max", "enumerate", "zip", "open", "type", "isinstance", "super", "self",
)

/**
 * Multi-tab monospace code editor screen using One-Dark semantic tokens, virtualized
 * line gutter with tappable breakpoints, word-wrap toggle, smart indentation, and a
 * docked quick-symbol pill accessory bar.
 */
@Composable
fun EditorScreen(
    tabs: List<EditorTab>,
    activeTabId: String?,
    wordWrap: Boolean,
    contentPadding: PaddingValues,
    onTabSelected: (String) -> Unit,
    onTabClosed: (String) -> Unit,
    onContentChange: (tabId: String, newContent: String) -> Unit,
    onToggleBreakpoint: (tabId: String, lineNumber: Int) -> Unit,
    onToggleWordWrap: () -> Unit,
    onRunClick: (EditorTab) -> Unit,
    onDebugClick: (EditorTab) -> Unit,
    onBrowseWorkspaceClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()
    var isEditingMode by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding(),
            )
            .testTag("editor_screen"),
    ) {
        if (activeTab == null) {
            EditorEmptyState(onBrowseWorkspaceClick = onBrowseWorkspaceClick)
            return@Column
        }

        // Track text field value with cursor state for smart indent & quick-symbol insertion
        var fieldValue by remember(activeTab.id) {
            mutableStateOf(
                TextFieldValue(
                    text = activeTab.content,
                    selection = TextRange(activeTab.content.length),
                ),
            )
        }

        LaunchedEffect(activeTab.content) {
            if (fieldValue.text != activeTab.content) {
                val safeCursor = fieldValue.selection.end.coerceIn(0, activeTab.content.length)
                fieldValue = TextFieldValue(
                    text = activeTab.content,
                    selection = TextRange(safeCursor),
                )
            }
        }

        val haptics = LocalHapticFeedback.current
        val lines by remember(activeTab.content) {
            derivedStateOf { activeTab.content.split('\n') }
        }
        val lineCount by remember(activeTab.content) {
            derivedStateOf { lines.size }
        }

        // Multi-tab pill strip
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(
                items = tabs,
                key = { it.id },
                contentType = { "editor_tab" },
            ) { tab ->
                EditorTabPill(
                    tab = tab,
                    selected = tab.id == activeTab.id,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTabSelected(tab.id)
                    },
                    onClose = { onTabClosed(tab.id) },
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Compact floating utility & Run / Debug pill action row
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item(key = "run_action", contentType = "action_pill") {
                EditorActionPill(
                    label = stringResource(R.string.editor_run),
                    icon = Icons.Rounded.PlayArrow,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onRunClick(activeTab)
                    },
                    testTag = "editor_run_button",
                )
            }
            item(key = "debug_action", contentType = "action_pill") {
                val kernelColors = KernelThemeTokens.colors
                EditorActionPill(
                    label = stringResource(R.string.editor_debug),
                    icon = Icons.Rounded.BugReport,
                    containerColor = kernelColors.debugAmberContainer,
                    contentColor = kernelColors.onDebugAmberContainer,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDebugClick(activeTab)
                    },
                    testTag = "editor_debug_button",
                )
            }
            item(key = "mode_toggle", contentType = "action_pill") {
                EditorActionPill(
                    label = stringResource(
                        if (isEditingMode) R.string.editor_mode_inspect else R.string.editor_mode_edit,
                    ),
                    icon = if (isEditingMode) Icons.Rounded.Visibility else Icons.Rounded.Edit,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isEditingMode = !isEditingMode
                    },
                    testTag = "editor_mode_toggle_pill",
                )
            }
            item(key = "wrap_toggle", contentType = "action_pill") {
                EditorActionPill(
                    label = stringResource(R.string.editor_word_wrap),
                    icon = Icons.AutoMirrored.Rounded.WrapText,
                    containerColor = if (wordWrap) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    contentColor = if (wordWrap) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleWordWrap()
                    },
                    testTag = "editor_word_wrap_toggle",
                )
            }
            item(key = "line_count", contentType = "metric_pill") {
                Surface(
                    shape = KernelShapeTokens.Pill,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.wrapContentWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.editor_lines_count, lineCount),
                        style = KernelMonoValuePreviewTextStyle,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .wrapContentWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Spacious One-Dark monospace editor canvas
        val kernelColors = KernelThemeTokens.colors
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = KernelShapeTokens.ElevatedContainer,
            color = kernelColors.editorCanvas,
            contentColor = kernelColors.editorForeground,
        ) {
            if (isEditingMode) {
                EditableCodeCanvas(
                    value = fieldValue,
                    linesCount = lines.size,
                    breakpoints = activeTab.breakpoints,
                    activeDebugLine = activeTab.activeDebugLine,
                    wordWrap = wordWrap,
                    kernelColors = kernelColors,
                    onValueChange = { incoming ->
                        val smart = applySmartIndentation(fieldValue, incoming)
                        fieldValue = smart
                        if (smart.text != activeTab.content) {
                            onContentChange(activeTab.id, smart.text)
                        }
                    },
                    onToggleBreakpoint = { line ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleBreakpoint(activeTab.id, line)
                    },
                )
            } else {
                VirtualizedCodeCanvas(
                    lines = lines,
                    breakpoints = activeTab.breakpoints,
                    activeDebugLine = activeTab.activeDebugLine,
                    wordWrap = wordWrap,
                    kernelColors = kernelColors,
                    onToggleBreakpoint = { line ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleBreakpoint(activeTab.id, line)
                    },
                    onLineClick = {
                        isEditingMode = true
                    },
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Docked quick-symbol accessory bar
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("editor_quick_symbol_bar"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(
                items = QUICK_SYMBOL_KEYS,
                key = { it },
                contentType = { "quick_symbol" },
            ) { symbol ->
                Surface(
                    shape = KernelShapeTokens.Pill,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .wrapContentWidth()
                        .clip(KernelShapeTokens.Pill)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            isEditingMode = true
                            val updated = insertSymbolAtCursor(fieldValue, symbol)
                            fieldValue = updated
                            onContentChange(activeTab.id, updated.text)
                        }
                        .testTag("editor_symbol_$symbol"),
                ) {
                    Text(
                        text = symbol,
                        style = KernelMonoValuePreviewTextStyle.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .wrapContentWidth()
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun VirtualizedCodeCanvas(
    lines: List<String>,
    breakpoints: Set<Int>,
    activeDebugLine: Int?,
    wordWrap: Boolean,
    kernelColors: KernelColors,
    onToggleBreakpoint: (Int) -> Unit,
    onLineClick: () -> Unit,
) {
    val horizontalScrollState = rememberScrollState()
    val gutterWidth = remember(lines.size) {
        when {
            lines.size >= 10000 -> 76.dp
            lines.size >= 1000 -> 68.dp
            else -> 60.dp
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("editor_virtualized_canvas"),
        contentPadding = PaddingValues(vertical = 12.dp),
    ) {
        itemsIndexed(
            items = lines,
            key = { index, _ -> index },
            contentType = { _, _ -> "code_line" },
        ) { index, lineText ->
            val lineNumber = index + 1
            val hasBreakpoint = breakpoints.contains(lineNumber)
            val isDebugPaused = activeDebugLine == lineNumber
            val highlighted = remember(lineText, kernelColors) {
                highlightPythonLine(lineText, kernelColors)
            }
            val breakpointCd = stringResource(R.string.editor_breakpoint_cd, lineNumber)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        when {
                            isDebugPaused -> kernelColors.debugAmber.copy(alpha = 0.22f)
                            hasBreakpoint -> kernelColors.editorLineHighlight
                            else -> Color.Transparent
                        },
                    )
                    .clickable(onClick = onLineClick),
                verticalAlignment = Alignment.Top,
            ) {
                // Crisp One-Dark line gutter with tappable breakpoint indicator dot
                Row(
                    modifier = Modifier
                        .width(gutterWidth)
                        .background(kernelColors.editorGutter)
                        .clickable { onToggleBreakpoint(lineNumber) }
                        .semantics { contentDescription = breakpointCd }
                        .padding(start = 10.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    BreakpointDot(
                        active = hasBreakpoint,
                        amberColor = kernelColors.debugAmber,
                        mutedColor = kernelColors.editorLineNumber.copy(alpha = 0.55f),
                    )
                    Text(
                        text = lineNumber.toString(),
                        style = KernelMonoGutterTextStyle,
                        color = if (isDebugPaused || hasBreakpoint) {
                            kernelColors.editorActiveLineNumber
                        } else {
                            kernelColors.editorLineNumber
                        },
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.End,
                    )
                }

                val codeModifier = Modifier
                    .weight(1f)
                    .then(
                        if (!wordWrap) Modifier.horizontalScroll(horizontalScrollState) else Modifier,
                    )
                    .padding(horizontal = 12.dp, vertical = 4.dp)

                Text(
                    text = highlighted,
                    style = KernelMonoTextStyle,
                    softWrap = wordWrap,
                    maxLines = if (wordWrap) Int.MAX_VALUE else 1,
                    modifier = codeModifier,
                )
            }
        }
    }
}

@Composable
private fun EditableCodeCanvas(
    value: TextFieldValue,
    linesCount: Int,
    breakpoints: Set<Int>,
    activeDebugLine: Int?,
    wordWrap: Boolean,
    kernelColors: KernelColors,
    onValueChange: (TextFieldValue) -> Unit,
    onToggleBreakpoint: (Int) -> Unit,
) {
    val verticalScrollState = rememberScrollState()
    val horizontalScrollState = rememberScrollState()
    val gutterWidth = 60.dp

    Row(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(verticalScrollState)
            .padding(vertical = 12.dp)
            .testTag("editor_editable_canvas"),
    ) {
        // Synced line gutter with breakpoint toggles
        Column(
            modifier = Modifier
                .width(gutterWidth)
                .background(kernelColors.editorGutter),
        ) {
            repeat(linesCount.coerceAtLeast(1)) { index ->
                val lineNumber = index + 1
                val hasBreakpoint = breakpoints.contains(lineNumber)
                val isDebugPaused = activeDebugLine == lineNumber
                val breakpointCd = stringResource(R.string.editor_breakpoint_cd, lineNumber)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                        .clickable { onToggleBreakpoint(lineNumber) }
                        .semantics { contentDescription = breakpointCd }
                        .padding(start = 10.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    BreakpointDot(
                        active = hasBreakpoint,
                        amberColor = kernelColors.debugAmber,
                        mutedColor = kernelColors.editorLineNumber.copy(alpha = 0.55f),
                    )
                    Text(
                        text = lineNumber.toString(),
                        style = KernelMonoGutterTextStyle,
                        color = if (isDebugPaused || hasBreakpoint) {
                            kernelColors.editorActiveLineNumber
                        } else {
                            kernelColors.editorLineNumber
                        },
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.End,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (!wordWrap) Modifier.horizontalScroll(horizontalScrollState) else Modifier,
                )
                .padding(horizontal = 12.dp),
        ) {
            if (value.text.isEmpty()) {
                Text(
                    text = stringResource(R.string.editor_code_placeholder),
                    style = KernelMonoTextStyle,
                    color = kernelColors.syntaxComment,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = KernelMonoTextStyle.copy(color = kernelColors.editorForeground),
                cursorBrush = SolidColor(kernelColors.editorCursor),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_code_text_field"),
            )
        }
    }
}

@Composable
private fun BreakpointDot(
    active: Boolean,
    amberColor: Color,
    mutedColor: Color,
) {
    if (active) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(amberColor),
        )
    } else {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .border(width = 1.2.dp, color = mutedColor, shape = CircleShape),
        )
    }
}

@Composable
private fun EditorTabPill(
    tab: EditorTab,
    selected: Boolean,
    onClick: () -> Unit,
    onClose: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val kernelColors = KernelThemeTokens.colors
    val containerColor = if (selected) {
        colorScheme.primaryContainer
    } else {
        colorScheme.surfaceContainerLow
    }
    val contentColor = if (selected) {
        colorScheme.onPrimaryContainer
    } else {
        colorScheme.onSurfaceVariant
    }
    val icon = when (tab.language) {
        WorkspaceNodeType.PYTHON -> Icons.Rounded.Code
        WorkspaceNodeType.JSON -> Icons.Rounded.DataObject
        else -> Icons.AutoMirrored.Rounded.Article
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
            .testTag("editor_tab_${tab.fileName}"),
    ) {
        Row(
            modifier = Modifier
                .wrapContentWidth()
                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = tab.fileName,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.wrapContentWidth(),
            )
            if (tab.isDirty) {
                val dirtyCd = stringResource(R.string.editor_tab_dirty_cd)
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(kernelColors.debugAmber)
                        .semantics { contentDescription = dirtyCd },
                )
            }
            val closeCd = stringResource(R.string.editor_tab_close_cd, tab.fileName)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose)
                    .semantics { contentDescription = closeCd }
                    .testTag("editor_tab_close_${tab.fileName}"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun EditorActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.wrapContentWidth(),
            )
        }
    }
}

@Composable
private fun EditorEmptyState(onBrowseWorkspaceClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .testTag("editor_empty_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            modifier = Modifier.size(72.dp),
            shape = KernelShapeTokens.HeroCard,
            color = colorScheme.primaryContainer.copy(alpha = 0.72f),
            contentColor = colorScheme.onPrimaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.editor_empty_title),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.3).sp,
                ),
                color = colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentWidth(),
            )
            Text(
                text = stringResource(R.string.editor_empty_caption),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onBrowseWorkspaceClick,
            shape = KernelShapeTokens.Pill,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
            modifier = Modifier
                .wrapContentWidth()
                .testTag("editor_browse_workspace_button"),
        ) {
            Text(
                text = stringResource(R.string.editor_open_workspace),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentWidth(),
            )
        }
    }
}

private fun insertSymbolAtCursor(current: TextFieldValue, symbol: String): TextFieldValue {
    val insertText = when (symbol) {
        "Tab" -> "    "
        "return" -> "return "
        else -> symbol
    }
    val cursorOffsetInside = when (symbol) {
        "()", "[]", "{}" -> 1
        else -> insertText.length
    }
    val start = current.selection.start.coerceIn(0, current.text.length)
    val end = current.selection.end.coerceIn(start, current.text.length)
    val updatedText = buildString {
        append(current.text.substring(0, start))
        append(insertText)
        append(current.text.substring(end))
    }
    val newCursor = (start + cursorOffsetInside).coerceIn(0, updatedText.length)
    return TextFieldValue(text = updatedText, selection = TextRange(newCursor))
}

private fun applySmartIndentation(previous: TextFieldValue, next: TextFieldValue): TextFieldValue {
    if (next.text.length != previous.text.length + 1) return next
    val cursor = next.selection.start
    if (cursor <= 0 || next.text[cursor - 1] != '\n') return next
    val prevLineStart = next.text.lastIndexOf('\n', startIndex = (cursor - 2).coerceAtLeast(0))
        .let { if (it < 0) 0 else it + 1 }
    val prevLine = next.text.substring(prevLineStart, cursor - 1)
    val leadingSpaces = prevLine.takeWhile { it == ' ' || it == '\t' }
    val extraIndent = if (prevLine.trimEnd().endsWith(":")) "    " else ""
    val indent = leadingSpaces + extraIndent
    if (indent.isEmpty()) return next
    val newText = next.text.substring(0, cursor) + indent + next.text.substring(cursor)
    return TextFieldValue(text = newText, selection = TextRange(cursor + indent.length))
}

/**
 * Fast single-pass Python line highlighter aligned to the One-Dark semantic tokens.
 */
private fun highlightPythonLine(line: String, colors: KernelColors): AnnotatedString = buildAnnotatedString {
    append(line)
    val length = line.length
    var i = 0
    while (i < length) {
        val ch = line[i]
        when {
            ch == '#' -> {
                addStyle(SpanStyle(color = colors.syntaxComment), i, length)
                return@buildAnnotatedString
            }
            ch == '"' || ch == '\'' -> {
                val start = i
                i++
                while (i < length) {
                    if (line[i] == '\\' && i + 1 < length) {
                        i += 2
                    } else if (line[i] == ch) {
                        i++
                        break
                    } else {
                        i++
                    }
                }
                addStyle(SpanStyle(color = colors.syntaxString), start, i)
            }
            ch.isDigit() -> {
                val start = i
                while (i < length && (line[i].isDigit() || line[i] == '.')) i++
                addStyle(SpanStyle(color = colors.syntaxNumber), start, i)
            }
            ch.isLetter() || ch == '_' -> {
                val start = i
                while (i < length && (line[i].isLetterOrDigit() || line[i] == '_')) i++
                val token = line.substring(start, i)
                val nextChar = if (i < length) line[i] else null
                val spanColor = when {
                    token in PYTHON_KEYWORDS -> colors.syntaxKeyword
                    token in PYTHON_BUILTINS -> colors.syntaxType
                    nextChar == '(' -> colors.syntaxFunction
                    else -> null
                }
                if (spanColor != null) {
                    addStyle(SpanStyle(color = spanColor), start, i)
                }
            }
            ch in "+-*/%=<>!&|:^~" -> {
                addStyle(SpanStyle(color = colors.syntaxOperator), i, i + 1)
                i++
            }
            else -> i++
        }
    }
}
