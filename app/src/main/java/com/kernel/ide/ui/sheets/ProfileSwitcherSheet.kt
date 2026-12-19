package com.kernel.ide.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.kernel.ide.ui.navigation.RuntimeHealthStatus
import com.kernel.ide.ui.theme.KernelMonoValuePreviewTextStyle
import com.kernel.ide.ui.theme.KernelShapeTokens
import com.kernel.ide.ui.theme.KernelThemeTokens

/**
 * Local workspace profile and runtime switcher modal sheet launched from the
 * trailing avatar in FloatingWorkspaceSearchBar. Uses elevated grouped cards
 * separated by whitespace without divider lines.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileSwitcherSheet(
    activeRootPath: String,
    runtimeStatus: RuntimeHealthStatus,
    capturedPlotCount: Int,
    onDismissRequest: () -> Unit,
    onSwitchProjectRoot: () -> Unit,
    onExportWorkspace: () -> Unit,
    onImportWorkspace: () -> Unit,
    onOpenCapturedPlots: () -> Unit,
    onOpenDebugInspector: () -> Unit,
    onOpenPackageIndex: () -> Unit,
    onRepairRuntime: () -> Unit,
    onOpenPreferences: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colorScheme = MaterialTheme.colorScheme
    val kernelColors = KernelThemeTokens.colors

    val statusDotColor = when (runtimeStatus) {
        RuntimeHealthStatus.READY -> colorScheme.tertiary
        RuntimeHealthStatus.STARTING -> kernelColors.debugAmber
        RuntimeHealthStatus.REPAIR_NEEDED -> colorScheme.error
    }
    val statusContainerColor = when (runtimeStatus) {
        RuntimeHealthStatus.READY -> colorScheme.tertiaryContainer
        RuntimeHealthStatus.STARTING -> kernelColors.debugAmberContainer
        RuntimeHealthStatus.REPAIR_NEEDED -> colorScheme.errorContainer
    }
    val statusContentColor = when (runtimeStatus) {
        RuntimeHealthStatus.READY -> colorScheme.onTertiaryContainer
        RuntimeHealthStatus.STARTING -> kernelColors.onDebugAmberContainer
        RuntimeHealthStatus.REPAIR_NEEDED -> colorScheme.onErrorContainer
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = KernelShapeTokens.BottomSheet,
        containerColor = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = modifier.testTag("profile_switcher_sheet"),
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
            // Top identity card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = KernelShapeTokens.ElevatedContainer,
                color = colorScheme.surfaceContainerHigh,
                contentColor = colorScheme.onSurface,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(52.dp),
                        shape = CircleShape,
                        color = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.search_profile_monogram),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.profile_local_sandbox),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = activeRootPath,
                            style = KernelMonoValuePreviewTextStyle,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Surface(
                        shape = KernelShapeTokens.Pill,
                        color = statusContainerColor,
                        contentColor = statusContentColor,
                        modifier = Modifier
                            .wrapContentWidth()
                            .testTag("profile_runtime_health_pill"),
                    ) {
                        Row(
                            modifier = Modifier
                                .wrapContentWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(statusDotColor),
                            )
                            Text(
                                text = stringResource(runtimeStatus.labelRes),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth(),
                            )
                        }
                    }
                }
            }

            // Workspace & Portability grouped card
            ProfileSectionCard(
                title = stringResource(R.string.profile_section_workspace),
            ) {
                ProfileOptionRow(
                    icon = Icons.Rounded.FolderOpen,
                    title = stringResource(R.string.profile_switch_root),
                    subtitle = activeRootPath,
                    subtitleMonospace = true,
                    onClick = onSwitchProjectRoot,
                    testTag = "profile_switch_root_row",
                )
                ProfileOptionRow(
                    icon = Icons.Rounded.Archive,
                    title = stringResource(R.string.profile_export_workspace),
                    subtitle = stringResource(R.string.profile_export_subtitle),
                    onClick = onExportWorkspace,
                    testTag = "profile_export_workspace_row",
                )
                ProfileOptionRow(
                    icon = Icons.Rounded.Unarchive,
                    title = stringResource(R.string.profile_import_workspace),
                    subtitle = stringResource(R.string.profile_import_subtitle),
                    onClick = onImportWorkspace,
                    testTag = "profile_import_workspace_row",
                )
            }

            // Tools & Diagnostics grouped card
            ProfileSectionCard(
                title = stringResource(R.string.profile_section_tools),
            ) {
                ProfileOptionRow(
                    icon = Icons.Rounded.Insights,
                    title = stringResource(R.string.profile_captured_plots),
                    badgeText = capturedPlotCount.toString(),
                    onClick = onOpenCapturedPlots,
                    testTag = "profile_captured_plots_row",
                )
                ProfileOptionRow(
                    icon = Icons.Rounded.BugReport,
                    title = stringResource(R.string.profile_debug_inspector),
                    onClick = onOpenDebugInspector,
                    testTag = "profile_debug_inspector_row",
                )
                ProfileOptionRow(
                    icon = Icons.Rounded.Inventory2,
                    title = stringResource(R.string.profile_package_index),
                    onClick = onOpenPackageIndex,
                    testTag = "profile_package_index_row",
                )
                ProfileOptionRow(
                    icon = Icons.Rounded.Build,
                    title = stringResource(R.string.profile_repair_runtime),
                    iconTint = if (runtimeStatus == RuntimeHealthStatus.REPAIR_NEEDED) {
                        colorScheme.error
                    } else {
                        colorScheme.primary
                    },
                    onClick = onRepairRuntime,
                    testTag = "profile_repair_runtime_row",
                )
            }

            // Footer pill row
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onOpenPreferences,
                    shape = KernelShapeTokens.Pill,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                    modifier = Modifier
                        .wrapContentWidth()
                        .testTag("profile_preferences_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.profile_editor_preferences),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.wrapContentWidth(),
                    )
                }

                FilledTonalButton(
                    onClick = onOpenAbout,
                    shape = KernelShapeTokens.Pill,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                    modifier = Modifier
                        .wrapContentWidth()
                        .testTag("profile_about_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.profile_about_kernel),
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

@Composable
private fun ProfileSectionCard(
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
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            content()
        }
    }
}

@Composable
private fun ProfileOptionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    testTag: String,
    subtitle: String? = null,
    subtitleMonospace: Boolean = false,
    badgeText: String? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
) {
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            modifier = Modifier.size(38.dp),
            shape = RoundedCornerShape(12.dp),
            color = iconTint.copy(alpha = 0.14f),
            contentColor = iconTint,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = if (subtitleMonospace) {
                        KernelMonoValuePreviewTextStyle
                    } else {
                        MaterialTheme.typography.bodySmall
                    },
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (badgeText != null) {
            Surface(
                shape = KernelShapeTokens.Pill,
                color = colorScheme.primaryContainer,
                contentColor = colorScheme.onPrimaryContainer,
                modifier = Modifier.wrapContentWidth(),
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .wrapContentWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
