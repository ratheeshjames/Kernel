package com.kernel.ide.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.kernel.ide.ui.model.WorkspaceNode
import com.kernel.ide.ui.model.WorkspaceNodeType
import com.kernel.ide.ui.theme.KernelShapeTokens
import com.kernel.ide.ui.theme.KernelThemeTokens

/**
 * Uncluttered workspace list row rendered as a soft tonal 20dp rounded card with
 * leading file-type squircle badge, single-line title + metadata, and overflow menu.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileNodeRow(
    node: WorkspaceNode,
    onOpen: (WorkspaceNode) -> Unit,
    onRename: (WorkspaceNode) -> Unit,
    onDuplicate: (WorkspaceNode) -> Unit,
    onExport: (WorkspaceNode) -> Unit,
    onDelete: (WorkspaceNode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }

    val (icon, badgeContainer, badgeTint) = node.type.visualStyle()
    val subtitle = if (node.isDirectory) {
        stringResource(R.string.workspace_folder_subtitle, node.modifiedLabel)
    } else {
        stringResource(
            R.string.workspace_file_subtitle,
            formatFileSize(node.sizeBytes),
            node.modifiedLabel,
        )
    }

    Surface(
        shape = KernelShapeTokens.Card,
        color = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
        modifier = modifier
            .fillMaxWidth()
            .clip(KernelShapeTokens.Card)
            .combinedClickable(
                onClick = { onOpen(node) },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuExpanded = true
                },
            )
            .testTag("file_node_row_${node.name}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(14.dp),
                color = badgeContainer,
                contentColor = badgeTint,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = node.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box {
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        menuExpanded = true
                    },
                    modifier = Modifier.testTag("file_node_overflow_${node.name}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.workspace_node_more_cd, node.name),
                        tint = colorScheme.onSurfaceVariant,
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    shape = KernelShapeTokens.Card,
                    containerColor = colorScheme.surfaceContainerHigh,
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.workspace_menu_open), maxLines = 1, softWrap = false) },
                        leadingIcon = {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                        },
                        onClick = {
                            menuExpanded = false
                            onOpen(node)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.workspace_menu_rename), maxLines = 1, softWrap = false) },
                        leadingIcon = {
                            Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null)
                        },
                        onClick = {
                            menuExpanded = false
                            onRename(node)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.workspace_menu_duplicate), maxLines = 1, softWrap = false) },
                        leadingIcon = {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                        },
                        onClick = {
                            menuExpanded = false
                            onDuplicate(node)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.workspace_menu_export), maxLines = 1, softWrap = false) },
                        leadingIcon = {
                            Icon(Icons.Rounded.IosShare, contentDescription = null)
                        },
                        onClick = {
                            menuExpanded = false
                            onExport(node)
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.workspace_menu_delete),
                                color = colorScheme.error,
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = colorScheme.error,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete(node)
                        },
                    )
                }
            }
        }
    }
}

private data class NodeVisualStyle(
    val icon: ImageVector,
    val container: Color,
    val tint: Color,
)

@Composable
private fun WorkspaceNodeType.visualStyle(): NodeVisualStyle {
    val colorScheme = MaterialTheme.colorScheme
    val kernelColors = KernelThemeTokens.colors
    return when (this) {
        WorkspaceNodeType.DIRECTORY -> NodeVisualStyle(
            icon = Icons.Rounded.Folder,
            container = colorScheme.secondaryContainer,
            tint = colorScheme.onSecondaryContainer,
        )
        WorkspaceNodeType.PYTHON -> NodeVisualStyle(
            icon = Icons.Rounded.Code,
            container = colorScheme.primaryContainer,
            tint = colorScheme.onPrimaryContainer,
        )
        WorkspaceNodeType.JSON -> NodeVisualStyle(
            icon = Icons.Rounded.DataObject,
            container = colorScheme.tertiaryContainer,
            tint = colorScheme.onTertiaryContainer,
        )
        WorkspaceNodeType.CSV -> NodeVisualStyle(
            icon = Icons.Rounded.TableChart,
            container = colorScheme.tertiaryContainer,
            tint = colorScheme.onTertiaryContainer,
        )
        WorkspaceNodeType.ENV -> NodeVisualStyle(
            icon = Icons.Rounded.SettingsEthernet,
            container = kernelColors.debugAmberContainer,
            tint = kernelColors.onDebugAmberContainer,
        )
        WorkspaceNodeType.ARCHIVE -> NodeVisualStyle(
            icon = Icons.Rounded.Archive,
            container = kernelColors.wheelIndigoContainer,
            tint = kernelColors.onWheelIndigoContainer,
        )
        WorkspaceNodeType.MARKDOWN,
        WorkspaceNodeType.TEXT,
        WorkspaceNodeType.OTHER,
        -> NodeVisualStyle(
            icon = Icons.AutoMirrored.Rounded.Article,
            container = colorScheme.surfaceContainerHighest,
            tint = colorScheme.onSurfaceVariant,
        )
    }
}

private fun formatFileSize(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
    else -> String.format("%.1f MB", bytes / (1024f * 1024f))
}
