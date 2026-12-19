package com.kernel.ide.ui.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.kernel.ide.ui.model.EditorPreferences
import com.kernel.ide.ui.model.WorkspaceSortMode
import com.kernel.ide.ui.theme.KernelMonoValuePreviewTextStyle
import com.kernel.ide.ui.theme.KernelShapeTokens
import java.text.NumberFormat
import kotlin.math.roundToInt

private val INDENT_OPTIONS = listOf(2, 4, 8)
private val SCROLLBACK_PRESETS = listOf(1_000, 5_000, 10_000, 25_000, 50_000)

/**
 * Grouped preferences modal bottom sheet for Editor, Terminal, and Workspace settings
 * arranged inside elevated 24dp cards with whitespace instead of divider lines.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PreferencesSheet(
    preferences: EditorPreferences,
    onPreferencesChange: (EditorPreferences) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colorScheme = MaterialTheme.colorScheme
    val numberFormat = NumberFormat.getIntegerInstance()

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = KernelShapeTokens.BottomSheet,
        containerColor = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = modifier.testTag("preferences_sheet"),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.prefs_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
                Button(
                    onClick = onDismissRequest,
                    shape = KernelShapeTokens.Pill,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier = Modifier
                        .wrapContentWidth()
                        .testTag("prefs_done_button"),
                ) {
                    Text(
                        text = stringResource(R.string.prefs_done),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.wrapContentWidth(),
                    )
                }
            }

            // Editor card
            PreferencesCard(title = stringResource(R.string.prefs_section_editor)) {
                Text(
                    text = stringResource(R.string.prefs_indent_spaces),
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    INDENT_OPTIONS.forEach { spaces ->
                        SelectablePill(
                            label = spaces.toString(),
                            selected = preferences.indentSpaces == spaces,
                            onClick = { onPreferencesChange(preferences.copy(indentSpaces = spaces)) },
                            testTag = "prefs_indent_$spaces",
                        )
                    }
                }

                PreferenceSwitchRow(
                    label = stringResource(R.string.prefs_use_tabs),
                    checked = preferences.useTabs,
                    onCheckedChange = { onPreferencesChange(preferences.copy(useTabs = it)) },
                    testTag = "prefs_use_tabs_switch",
                )

                // Font size slider (10..32 pt)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.prefs_font_size),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                        Text(
                            text = stringResource(R.string.prefs_font_size_value, preferences.fontSizePt),
                            style = KernelMonoValuePreviewTextStyle,
                            color = colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }
                    Slider(
                        value = preferences.fontSizePt.toFloat(),
                        onValueChange = { value ->
                            onPreferencesChange(preferences.copy(fontSizePt = value.roundToInt().coerceIn(10, 32)))
                        },
                        valueRange = 10f..32f,
                        steps = 21,
                        modifier = Modifier.testTag("prefs_font_size_slider"),
                    )
                }

                // Theme selector
                Text(
                    text = stringResource(R.string.prefs_theme),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val themes = listOf(
                        "one-dark" to R.string.prefs_theme_one_dark,
                        "light-studio" to R.string.prefs_theme_light_studio,
                        "dark-studio" to R.string.prefs_theme_dark_studio,
                    )
                    themes.forEach { (id, labelRes) ->
                        SelectablePill(
                            label = stringResource(labelRes),
                            selected = preferences.themeId == id,
                            onClick = { onPreferencesChange(preferences.copy(themeId = id)) },
                            testTag = "prefs_theme_$id",
                        )
                    }
                }

                // Font family selector
                Text(
                    text = stringResource(R.string.prefs_font_family),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val fonts = listOf(
                        "jetbrains-mono" to R.string.prefs_font_jetbrains,
                        "system-mono" to R.string.prefs_font_system_mono,
                    )
                    fonts.forEach { (id, labelRes) ->
                        SelectablePill(
                            label = stringResource(labelRes),
                            selected = preferences.fontFamilyId == id,
                            onClick = { onPreferencesChange(preferences.copy(fontFamilyId = id)) },
                            testTag = "prefs_font_$id",
                        )
                    }
                }

                PreferenceSwitchRow(
                    label = stringResource(R.string.prefs_line_numbers),
                    checked = preferences.showLineNumbers,
                    onCheckedChange = { onPreferencesChange(preferences.copy(showLineNumbers = it)) },
                    testTag = "prefs_line_numbers_switch",
                )

                PreferenceSwitchRow(
                    label = stringResource(R.string.prefs_word_wrap),
                    checked = preferences.wordWrap,
                    onCheckedChange = { onPreferencesChange(preferences.copy(wordWrap = it)) },
                    testTag = "prefs_word_wrap_switch",
                )
            }

            // Terminal card
            PreferencesCard(title = stringResource(R.string.prefs_section_terminal)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.prefs_scrollback),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                        Text(
                            text = stringResource(
                                R.string.prefs_scrollback_value,
                                numberFormat.format(preferences.maxScrollbackLines),
                            ),
                            style = KernelMonoValuePreviewTextStyle,
                            color = colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }
                    Slider(
                        value = preferences.maxScrollbackLines.toFloat(),
                        onValueChange = { value ->
                            val snapped = ((value / 500f).roundToInt() * 500).coerceIn(500, 50_000)
                            onPreferencesChange(preferences.copy(maxScrollbackLines = snapped))
                        },
                        valueRange = 500f..50_000f,
                        modifier = Modifier.testTag("prefs_scrollback_slider"),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SCROLLBACK_PRESETS.forEach { preset ->
                            SelectablePill(
                                label = "${preset / 1000}k",
                                selected = preferences.maxScrollbackLines == preset,
                                onClick = {
                                    onPreferencesChange(preferences.copy(maxScrollbackLines = preset))
                                },
                                testTag = "prefs_scrollback_$preset",
                            )
                        }
                    }
                }
            }

            // Workspace card
            PreferencesCard(title = stringResource(R.string.prefs_section_workspace)) {
                Text(
                    text = stringResource(R.string.prefs_default_sort),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WorkspaceSortMode.entries.forEach { mode ->
                        SelectablePill(
                            label = stringResource(mode.labelRes),
                            selected = preferences.defaultSortMode == mode,
                            onClick = { onPreferencesChange(preferences.copy(defaultSortMode = mode)) },
                            testTag = "prefs_sort_${mode.name.lowercase()}",
                        )
                    }
                }

                PreferenceSwitchRow(
                    label = stringResource(R.string.prefs_show_hidden),
                    checked = preferences.defaultShowHidden,
                    onCheckedChange = { onPreferencesChange(preferences.copy(defaultShowHidden = it)) },
                    testTag = "prefs_show_hidden_switch",
                )
            }
        }
    }
}

@Composable
private fun PreferencesCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = KernelShapeTokens.ElevatedContainer,
        color = colorScheme.surfaceContainerHigh,
        contentColor = colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentWidth(),
            )
            content()
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.wrapContentWidth(),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = KernelShapeTokens.Pill,
        color = if (selected) colorScheme.secondaryContainer else colorScheme.surfaceContainer,
        contentColor = if (selected) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .wrapContentWidth()
            .clip(KernelShapeTokens.Pill)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .wrapContentWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}
