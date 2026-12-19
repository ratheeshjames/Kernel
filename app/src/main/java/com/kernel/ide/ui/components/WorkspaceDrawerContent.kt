package com.kernel.ide.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.DrawerDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.kernel.ide.ui.navigation.DrawerDestination
import com.kernel.ide.ui.navigation.RuntimeHealthStatus
import com.kernel.ide.ui.theme.KernelMonoValuePreviewTextStyle
import com.kernel.ide.ui.theme.KernelShapeTokens
import com.kernel.ide.ui.theme.KernelThemeTokens

/**
 * Airy navigation drawer sheet with generous trailing corner rounding, tonal hierarchy,
 * runtime health card, open tabs jump, and secondary IDE tool entries.
 */
@Composable
fun WorkspaceDrawerContent(
    selectedDrawerDestination: DrawerDestination?,
    runtimeStatus: RuntimeHealthStatus,
    openTabCount: Int,
    onOpenTabsClick: () -> Unit,
    onDrawerDestinationClick: (DrawerDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val sandboxDescription = stringResource(R.string.drawer_sandbox_badge_cd)

    ModalDrawerSheet(
        modifier = modifier
            .width(320.dp)
            .testTag("workspace_drawer_sheet"),
        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
        drawerContainerColor = colorScheme.surfaceContainerLow,
        drawerContentColor = colorScheme.onSurface,
        drawerTonalElevation = 2.dp,
        windowInsets = DrawerDefaults.windowInsets,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Minimalist wordmark & offline sandbox pill badge
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.kernel_wordmark),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.8).sp,
                    ),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )

                Surface(
                    shape = KernelShapeTokens.Pill,
                    color = colorScheme.surfaceContainerHighest,
                    contentColor = colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .wrapContentWidth()
                        .semantics { contentDescription = sandboxDescription }
                        .testTag("drawer_sandbox_badge"),
                ) {
                    Row(
                        modifier = Modifier
                            .wrapContentWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = stringResource(R.string.drawer_sandbox_path),
                            style = KernelMonoValuePreviewTextStyle,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }
                }
            }

            // Runtime Status summary card
            RuntimeStatusSummaryCard(runtimeStatus = runtimeStatus)

            // Quick jump: Open Tabs count
            NavigationDrawerItem(
                label = {
                    Text(
                        text = stringResource(R.string.drawer_open_tabs),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.wrapContentWidth(),
                    )
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Tab,
                        contentDescription = null,
                    )
                },
                badge = {
                    val tabsCd = stringResource(R.string.drawer_open_tabs_cd, openTabCount)
                    Surface(
                        shape = KernelShapeTokens.Pill,
                        color = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .wrapContentWidth()
                            .semantics { contentDescription = tabsCd },
                    ) {
                        Text(
                            text = openTabCount.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .wrapContentWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                },
                selected = false,
                onClick = onOpenTabsClick,
                shape = KernelShapeTokens.Pill,
                colors = NavigationDrawerItemDefaults.colors(
                    unselectedContainerColor = colorScheme.surfaceContainer,
                ),
                modifier = Modifier.testTag("drawer_open_tabs_item"),
            )

            // Secondary tool destinations
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.drawer_section_tools),
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .wrapContentWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                )

                DrawerDestination.entries.forEach { destination ->
                    val isSelected = selectedDrawerDestination == destination
                    NavigationDrawerItem(
                        label = {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = stringResource(destination.labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.wrapContentWidth(),
                                )
                                destination.subtitleRes?.let { subtitleRes ->
                                    Text(
                                        text = stringResource(subtitleRes),
                                        style = KernelMonoValuePreviewTextStyle,
                                        color = if (isSelected) {
                                            colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
                                        } else {
                                            colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.wrapContentWidth(),
                                    )
                                }
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) {
                                    destination.selectedIcon
                                } else {
                                    destination.unselectedIcon
                                },
                                contentDescription = null,
                            )
                        },
                        selected = isSelected,
                        onClick = { onDrawerDestinationClick(destination) },
                        shape = KernelShapeTokens.Pill,
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = colorScheme.secondaryContainer,
                            selectedIconColor = colorScheme.onSecondaryContainer,
                            selectedTextColor = colorScheme.onSecondaryContainer,
                            unselectedContainerColor = Color.Transparent,
                            unselectedIconColor = colorScheme.onSurfaceVariant,
                            unselectedTextColor = colorScheme.onSurface,
                        ),
                        modifier = Modifier.testTag("drawer_item_${destination.route}"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun RuntimeStatusSummaryCard(
    runtimeStatus: RuntimeHealthStatus,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val kernelColors = KernelThemeTokens.colors

    val indicatorColor = when (runtimeStatus) {
        RuntimeHealthStatus.READY -> colorScheme.tertiary
        RuntimeHealthStatus.STARTING -> kernelColors.debugAmber
        RuntimeHealthStatus.REPAIR_NEEDED -> colorScheme.error
    }
    val containerColor = when (runtimeStatus) {
        RuntimeHealthStatus.READY -> colorScheme.surfaceContainerHigh
        RuntimeHealthStatus.STARTING -> kernelColors.debugAmberContainer.copy(alpha = 0.65f)
        RuntimeHealthStatus.REPAIR_NEEDED -> colorScheme.errorContainer.copy(alpha = 0.72f)
    }
    val statusIcon = when (runtimeStatus) {
        RuntimeHealthStatus.READY -> Icons.Rounded.CheckCircle
        RuntimeHealthStatus.STARTING -> Icons.Rounded.HourglassTop
        RuntimeHealthStatus.REPAIR_NEEDED -> Icons.Rounded.Warning
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("drawer_runtime_status_card"),
        shape = KernelShapeTokens.ElevatedContainer,
        color = containerColor,
        contentColor = colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.drawer_runtime_card_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = indicatorColor,
                    modifier = Modifier.size(18.dp),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(indicatorColor),
                )
                Text(
                    text = stringResource(runtimeStatus.labelRes),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
            }

            Text(
                text = stringResource(runtimeStatus.detailRes),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
