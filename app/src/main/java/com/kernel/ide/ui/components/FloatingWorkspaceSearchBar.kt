package com.kernel.ide.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.kernel.ide.ui.theme.KernelShapeTokens

/**
 * Floating pill-shaped workspace search bar that replaces any TopAppBar across the app.
 *
 * Uses [SearchBarDefaults.windowInsets] directly so status bar insets are handled once
 * in both collapsed and expanded presentations without double padding.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FloatingWorkspaceSearchBar(
    query: String,
    expanded: Boolean,
    hintText: String,
    recentQueries: List<String>,
    onQueryChange: (String) -> Unit,
    onExpandedChange: (Boolean) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onMenuClick: () -> Unit,
    onProfileClick: () -> Unit,
    onRecentQueryClick: (String) -> Unit,
    onClearRecentQueries: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val horizontalPadding by animateDpAsState(
        targetValue = if (expanded) 0.dp else 16.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "search_bar_horizontal_padding",
    )
    val topSpacing by animateDpAsState(
        targetValue = if (expanded) 0.dp else 8.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "search_bar_top_spacing",
    )

    BackHandler(enabled = expanded) {
        onExpandedChange(false)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .padding(top = topSpacing),
        contentAlignment = Alignment.TopCenter,
    ) {
        SearchBar(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (expanded) 960.dp else 640.dp)
                .testTag("floating_workspace_search_bar"),
            shape = KernelShapeTokens.SearchBar,
            colors = SearchBarDefaults.colors(
                containerColor = if (expanded) {
                    colorScheme.surfaceContainerLow
                } else {
                    colorScheme.surfaceContainerHigh
                },
                dividerColor = colorScheme.outlineVariant.copy(alpha = 0.25f),
            ),
            tonalElevation = if (expanded) 0.dp else 2.dp,
            shadowElevation = 0.dp,
            windowInsets = SearchBarDefaults.windowInsets,
            inputField = {
                SearchBarDefaults.InputField(
                    query = query,
                    onQueryChange = onQueryChange,
                    onSearch = { submitted ->
                        onSearchSubmit(submitted)
                        onExpandedChange(false)
                    },
                    expanded = expanded,
                    onExpandedChange = onExpandedChange,
                    placeholder = {
                        Text(
                            text = hintText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    },
                    leadingIcon = {
                        if (expanded) {
                            IconButton(
                                onClick = { onExpandedChange(false) },
                                modifier = Modifier.testTag("search_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.search_back_cd),
                                    tint = colorScheme.onSurface,
                                )
                            }
                        } else {
                            IconButton(
                                onClick = onMenuClick,
                                modifier = Modifier.testTag("search_menu_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = stringResource(R.string.search_menu_cd),
                                    tint = colorScheme.onSurface,
                                )
                            }
                        }
                    },
                    trailingIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            AnimatedVisibility(
                                visible = query.isNotEmpty(),
                                enter = fadeIn(),
                                exit = fadeOut(),
                            ) {
                                IconButton(
                                    onClick = { onQueryChange("") },
                                    modifier = Modifier.testTag("search_clear_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.search_clear_cd),
                                        tint = colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            if (!expanded) {
                                val profileDescription = stringResource(R.string.search_profile_cd)
                                IconButton(
                                    onClick = onProfileClick,
                                    modifier = Modifier
                                        .semantics { contentDescription = profileDescription }
                                        .testTag("search_profile_avatar_button"),
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape),
                                        shape = CircleShape,
                                        color = colorScheme.primaryContainer,
                                        contentColor = colorScheme.onPrimaryContainer,
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = stringResource(R.string.search_profile_monogram),
                                                style = MaterialTheme.typography.labelLarge.copy(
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
                        }
                    },
                )
            },
            expanded = expanded,
            onExpandedChange = onExpandedChange,
        ) {
            ExpandedSearchContent(
                query = query,
                recentQueries = recentQueries,
                onRecentQueryClick = onRecentQueryClick,
                onClearRecentQueries = onClearRecentQueries,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpandedSearchContent(
    query: String,
    recentQueries: List<String>,
    onRecentQueryClick: (String) -> Unit,
    onClearRecentQueries: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        if (recentQueries.isNotEmpty() && query.isBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.search_recent_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.wrapContentWidth(),
                    )
                    TextButton(
                        onClick = onClearRecentQueries,
                        shape = KernelShapeTokens.Pill,
                        modifier = Modifier.testTag("search_clear_recent_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.search_clear_recent),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    recentQueries.forEach { recent ->
                        Surface(
                            shape = KernelShapeTokens.Pill,
                            color = colorScheme.surfaceContainerHigh,
                            contentColor = colorScheme.onSurface,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(KernelShapeTokens.Pill)
                                .clickable { onRecentQueryClick(recent) }
                                .testTag("search_recent_chip_$recent"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .wrapContentWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = recent,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.wrapContentWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = KernelShapeTokens.ElevatedContainer,
            color = colorScheme.surfaceContainer,
            contentColor = colorScheme.onSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = KernelShapeTokens.SquircleFab,
                    color = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (query.isBlank()) {
                        stringResource(R.string.search_empty_title)
                    } else {
                        stringResource(R.string.search_query_results_title, query.trim())
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (query.isBlank()) {
                        stringResource(R.string.search_empty_caption)
                    } else {
                        stringResource(R.string.search_query_results_caption)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
