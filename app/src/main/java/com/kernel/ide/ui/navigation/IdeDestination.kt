package com.kernel.ide.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

/**
 * Primary destinations hosted inside the bottom NavigationBar.
 */
enum class IdeDestination(
    val route: String,
    @StringRes val labelRes: Int,
    @StringRes val searchHintRes: Int,
    @StringRes val placeholderTitleRes: Int,
    @StringRes val placeholderCaptionRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    WORKSPACE(
        route = "workspace",
        labelRes = R.string.nav_workspace,
        searchHintRes = R.string.search_hint_workspace,
        placeholderTitleRes = R.string.placeholder_workspace_title,
        placeholderCaptionRes = R.string.placeholder_workspace_caption,
        selectedIcon = Icons.AutoMirrored.Rounded.List,
        unselectedIcon = Icons.AutoMirrored.Outlined.List,
    ),
    EDITOR(
        route = "editor",
        labelRes = R.string.nav_editor,
        searchHintRes = R.string.search_hint_editor,
        placeholderTitleRes = R.string.placeholder_editor_title,
        placeholderCaptionRes = R.string.placeholder_editor_caption,
        selectedIcon = Icons.Rounded.Code,
        unselectedIcon = Icons.Outlined.Code,
    ),
    TERMINAL(
        route = "terminal",
        labelRes = R.string.nav_terminal,
        searchHintRes = R.string.search_hint_terminal,
        placeholderTitleRes = R.string.placeholder_terminal_title,
        placeholderCaptionRes = R.string.placeholder_terminal_caption,
        selectedIcon = Icons.Rounded.Terminal,
        unselectedIcon = Icons.Outlined.Terminal,
    ),
    PACKAGES(
        route = "packages",
        labelRes = R.string.nav_packages,
        searchHintRes = R.string.search_hint_packages,
        placeholderTitleRes = R.string.placeholder_packages_title,
        placeholderCaptionRes = R.string.placeholder_packages_caption,
        selectedIcon = Icons.Rounded.Inventory2,
        unselectedIcon = Icons.Outlined.Inventory2,
    ),
}

/**
 * Secondary tools and settings destinations exposed inside the modal navigation drawer.
 */
enum class DrawerDestination(
    val route: String,
    @StringRes val labelRes: Int,
    @StringRes val subtitleRes: Int? = null,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    DEBUG_INSPECTOR(
        route = "debug_inspector",
        labelRes = R.string.drawer_debug_inspector,
        selectedIcon = Icons.Rounded.BugReport,
        unselectedIcon = Icons.Outlined.BugReport,
    ),
    CAPTURED_PLOTS(
        route = "captured_plots",
        labelRes = R.string.drawer_captured_plots,
        selectedIcon = Icons.Rounded.Insights,
        unselectedIcon = Icons.Outlined.Insights,
    ),
    BACKUP_EXPORT(
        route = "backup_export",
        labelRes = R.string.drawer_backup_export,
        subtitleRes = R.string.drawer_backup_subtitle,
        selectedIcon = Icons.Rounded.Archive,
        unselectedIcon = Icons.Outlined.Archive,
    ),
    PREFERENCES(
        route = "preferences",
        labelRes = R.string.drawer_preferences,
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune,
    ),
}

/**
 * Health state rendered in the drawer's Runtime Status summary card.
 */
enum class RuntimeHealthStatus(
    @StringRes val labelRes: Int,
    @StringRes val detailRes: Int,
) {
    READY(
        labelRes = R.string.drawer_runtime_ready,
        detailRes = R.string.drawer_runtime_ready_detail,
    ),
    STARTING(
        labelRes = R.string.drawer_runtime_starting,
        detailRes = R.string.drawer_runtime_starting_detail,
    ),
    REPAIR_NEEDED(
        labelRes = R.string.drawer_runtime_repair,
        detailRes = R.string.drawer_runtime_repair_detail,
    ),
}
