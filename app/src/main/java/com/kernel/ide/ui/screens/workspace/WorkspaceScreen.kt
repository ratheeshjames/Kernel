package com.kernel.ide.ui.screens.workspace

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.kernel.ide.ui.components.FileNodeRow
import com.kernel.ide.ui.model.WorkspaceNode
import com.kernel.ide.ui.model.WorkspaceSortMode
import com.kernel.ide.ui.theme.KernelShapeTokens

/**
 * Offline project browser featuring quick-sort pill chips, hidden-file toggle,
 * calm starter empty state, and spacious rounded FileNodeRow entries.
 */
@Composable
fun WorkspaceScreen(
    nodes: List<WorkspaceNode>,
    sortMode: WorkspaceSortMode,
    showHiddenFiles: Boolean,
    contentPadding: PaddingValues,
    onSortModeSelected: (WorkspaceSortMode) -> Unit,
    onToggleShowHidden: () -> Unit,
    onCreateStarterProject: () -> Unit,
    onOpenNode: (WorkspaceNode) -> Unit,
    onRenameNode: (WorkspaceNode) -> Unit,
    onDuplicateNode: (WorkspaceNode) -> Unit,
    onExportNode: (WorkspaceNode) -> Unit,
    onDeleteNode: (WorkspaceNode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val visibleNodes = remember(nodes, sortMode, showHiddenFiles) {
        val filtered = if (showHiddenFiles) nodes else nodes.filterNot { it.isHidden }
        val comparator = when (sortMode) {
            WorkspaceSortMode.NAME -> compareByDescending<WorkspaceNode> { it.isDirectory }
                .thenBy { it.name.lowercase() }
            WorkspaceSortMode.MODIFIED -> compareByDescending<WorkspaceNode> { it.isDirectory }
                .thenByDescending { it.modifiedEpochMs }
            WorkspaceSortMode.SIZE -> compareByDescending<WorkspaceNode> { it.isDirectory }
                .thenByDescending { it.sizeBytes }
            WorkspaceSortMode.TYPE -> compareByDescending<WorkspaceNode> { it.isDirectory }
                .thenBy { it.type.ordinal }
                .thenBy { it.name.lowercase() }
        }
        filtered.sortedWith(comparator)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding())
            .testTag("workspace_screen"),
    ) {
        // Horizontal scrollable sort & visibility pill chips
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(
                items = WorkspaceSortMode.entries,
                key = { it.name },
                contentType = { "sort_pill" },
            ) { mode ->
                val isSelected = mode == sortMode
                WorkspaceFilterPill(
                    label = stringResource(mode.labelRes),
                    selected = isSelected,
                    onClick = { onSortModeSelected(mode) },
                    testTag = "workspace_sort_pill_${mode.name.lowercase()}",
                )
            }

            item(key = "show_hidden_toggle", contentType = "toggle_pill") {
                WorkspaceFilterPill(
                    label = stringResource(R.string.workspace_show_hidden),
                    selected = showHiddenFiles,
                    onClick = onToggleShowHidden,
                    leadingIcon = {
                        Icon(
                            imageVector = if (showHiddenFiles) {
                                Icons.Rounded.Visibility
                            } else {
                                Icons.Rounded.VisibilityOff
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    testTag = "workspace_toggle_hidden_pill",
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (visibleNodes.isEmpty()) {
            WorkspaceEmptyState(
                onCreateStarterProject = onCreateStarterProject,
                bottomPadding = contentPadding.calculateBottomPadding() + 88.dp,
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("workspace_node_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = contentPadding.calculateBottomPadding() + 92.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(
                    items = visibleNodes,
                    key = { it.id },
                    contentType = { node -> if (node.isDirectory) "folder_row" else "file_row" },
                ) { node ->
                    FileNodeRow(
                        node = node,
                        onOpen = onOpenNode,
                        onRename = onRenameNode,
                        onDuplicate = onDuplicateNode,
                        onExport = onExportNode,
                        onDelete = onDeleteNode,
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkspaceFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor = if (selected) {
        colorScheme.secondaryContainer
    } else {
        colorScheme.surfaceContainerLow
    }
    val contentColor = if (selected) {
        colorScheme.onSecondaryContainer
    } else {
        colorScheme.onSurfaceVariant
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
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .wrapContentWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (leadingIcon != null) {
                leadingIcon()
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.wrapContentWidth(),
            )
        }
    }
}

@Composable
private fun WorkspaceEmptyState(
    onCreateStarterProject: () -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp,
) {
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = bottomPadding)
            .testTag("workspace_empty_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_empty_workspace),
            contentDescription = null,
            modifier = Modifier.size(96.dp),
        )

        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.workspace_empty_title),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.3).sp,
                ),
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentWidth(),
            )
            Text(
                text = stringResource(R.string.workspace_empty_caption),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = onCreateStarterProject,
            shape = KernelShapeTokens.Pill,
            colors = ButtonDefaults.buttonColors(
                containerColor = colorScheme.primary,
                contentColor = colorScheme.onPrimary,
            ),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
            modifier = Modifier
                .wrapContentWidth()
                .testTag("workspace_create_starter_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = stringResource(R.string.workspace_create_starter),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.wrapContentWidth(),
            )
        }
    }
}
