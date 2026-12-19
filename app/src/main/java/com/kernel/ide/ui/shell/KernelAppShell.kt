package com.kernel.ide.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.kernel.ide.domain.core.TkinterDomain
import com.kernel.ide.domain.model.SignalType
import com.kernel.ide.ui.components.BootstrapShimmerBanner
import com.kernel.ide.ui.components.FloatingWorkspaceSearchBar
import com.kernel.ide.ui.components.KernelBottomBar
import com.kernel.ide.ui.components.KernelMotionSpecs
import com.kernel.ide.ui.components.PackagesShimmerList
import com.kernel.ide.ui.components.ShimmerToContent
import com.kernel.ide.ui.components.SquircleSpeedDialFab
import com.kernel.ide.ui.components.WorkspaceDrawerContent
import com.kernel.ide.ui.components.WorkspaceShimmerList
import com.kernel.ide.ui.dialogs.WorkspaceDialogHost
import com.kernel.ide.ui.model.ActiveModalSheet
import com.kernel.ide.ui.model.CapturedPlot
import com.kernel.ide.ui.model.DebugSnapshot
import com.kernel.ide.ui.model.EditorPreferences
import com.kernel.ide.ui.model.EditorTab
import com.kernel.ide.ui.model.InstalledPackage
import com.kernel.ide.ui.model.OnlinePackageCandidate
import com.kernel.ide.ui.model.PackagePreset
import com.kernel.ide.ui.model.PackageWheelKind
import com.kernel.ide.ui.model.SpeedDialAction
import com.kernel.ide.ui.model.TerminalSession
import com.kernel.ide.ui.model.WorkspaceDialogState
import com.kernel.ide.ui.model.WorkspaceNode
import com.kernel.ide.ui.model.WorkspaceSortMode
import com.kernel.ide.ui.navigation.DrawerDestination
import com.kernel.ide.ui.navigation.IdeDestination
import com.kernel.ide.ui.navigation.RuntimeHealthStatus
import com.kernel.ide.ui.screens.editor.EditorScreen
import com.kernel.ide.ui.screens.packages.PackagesScreen
import com.kernel.ide.ui.screens.terminal.TerminalScreen
import com.kernel.ide.ui.screens.workspace.WorkspaceScreen
import com.kernel.ide.ui.sheets.DebugInspectorSheet
import com.kernel.ide.ui.sheets.PlotViewerSheet
import com.kernel.ide.ui.sheets.PreferencesSheet
import com.kernel.ide.ui.sheets.ProfileSwitcherSheet
import com.kernel.ide.ui.sheets.TkinterGuiSheet
import com.kernel.ide.ui.state.KernelViewModel
import kotlinx.coroutines.launch

/**
 * ViewModel-backed entry point binding [KernelViewModel]'s StateFlow streams with
 * collectAsStateWithLifecycle() across all screens, sheets, dialogs, and shimmer states.
 */
@Composable
fun KernelAppShell(
    modifier: Modifier = Modifier,
    viewModel: KernelViewModel = viewModel(),
) {
    val appState by viewModel.state.collectAsStateWithLifecycle()
    val workspaceNodes by viewModel.uiWorkspaceNodes.collectAsStateWithLifecycle()
    val editorTabs by viewModel.uiTabs.collectAsStateWithLifecycle()
    val terminalSessions by viewModel.uiSessions.collectAsStateWithLifecycle()
    val installedPackages by viewModel.uiPackages.collectAsStateWithLifecycle()
    val capturedPlots by viewModel.uiPlots.collectAsStateWithLifecycle()
    val debugSnapshot by viewModel.uiDebugSnapshot.collectAsStateWithLifecycle()
    val uiPreferences by viewModel.uiPreferences.collectAsStateWithLifecycle()
    val onlineCandidate by viewModel.onlineCandidate.collectAsStateWithLifecycle()
    val onlineLookupLoading by viewModel.onlineLookupLoading.collectAsStateWithLifecycle()
    val onlineLookupError by viewModel.onlineLookupError.collectAsStateWithLifecycle()
    val missingRequirements by viewModel.requirementsMissing.collectAsStateWithLifecycle()

    var selectedDestination by rememberSaveable { mutableStateOf(IdeDestination.WORKSPACE) }
    var selectedDrawerDestination by rememberSaveable { mutableStateOf<DrawerDestination?>(null) }
    var isSearchExpanded by rememberSaveable { mutableStateOf(false) }
    var speedDialExpanded by rememberSaveable { mutableStateOf(false) }
    var recentQueries by remember { mutableStateOf(listOf("main.py", "beautifulsoup4", "gui_app.py")) }
    var activeSheet by remember { mutableStateOf<ActiveModalSheet?>(null) }
    var dialogState by remember { mutableStateOf<WorkspaceDialogState?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.tkLaunchEvents.collect {
            activeSheet = ActiveModalSheet.TKINTER_GUI
        }
    }

    val runtimeStatus = when {
        appState.runtimeError != null -> RuntimeHealthStatus.REPAIR_NEEDED
        appState.isBootstrapping || !appState.runtimeReady -> RuntimeHealthStatus.STARTING
        else -> RuntimeHealthStatus.READY
    }

    val plotSavedFmt = stringResource(R.string.plot_saved_toast)
    val plotSharedFmt = stringResource(R.string.plot_shared_toast)
    val scope = rememberCoroutineScope()

    KernelAppShell(
        selectedDestination = selectedDestination,
        selectedDrawerDestination = selectedDrawerDestination,
        activeRootPath = appState.workspaceRoot,
        searchQuery = appState.searchQuery,
        isSearchExpanded = isSearchExpanded,
        recentQueries = recentQueries,
        runtimeStatus = runtimeStatus,
        isBootstrapping = appState.isBootstrapping,
        isLoadingWorkspace = appState.isLoadingWorkspace,
        isLoadingPackages = appState.isLoadingPackages,
        openTabCount = editorTabs.size,
        capturedPlotCount = capturedPlots.size,
        speedDialExpanded = speedDialExpanded,
        activeSheet = activeSheet,
        dialogState = dialogState,
        preferences = uiPreferences,
        capturedPlots = capturedPlots,
        activePlotId = appState.activePlotId,
        activeTkWindow = appState.activeTkWindow,
        debugSnapshot = debugSnapshot,
        onlineCandidate = onlineCandidate,
        onlineLookupLoading = onlineLookupLoading,
        onlineLookupError = onlineLookupError,
        missingRequirements = missingRequirements,
        snackbarHostState = snackbarHostState,
        onDestinationSelected = { destination ->
            selectedDestination = destination
            selectedDrawerDestination = null
            speedDialExpanded = false
        },
        onDrawerDestinationSelected = { drawerDestination ->
            selectedDrawerDestination = drawerDestination
            when (drawerDestination) {
                DrawerDestination.DEBUG_INSPECTOR -> activeSheet = ActiveModalSheet.DEBUG_INSPECTOR
                DrawerDestination.CAPTURED_PLOTS -> activeSheet = ActiveModalSheet.PLOT_VIEWER
                DrawerDestination.BACKUP_EXPORT -> viewModel.exportWorkspace()
                DrawerDestination.PREFERENCES -> activeSheet = ActiveModalSheet.PREFERENCES
            }
        },
        onOpenTabsClick = {
            selectedDestination = IdeDestination.EDITOR
            selectedDrawerDestination = null
        },
        onSearchQueryChange = viewModel::setSearchQuery,
        onSearchExpandedChange = {
            isSearchExpanded = it
            if (it) speedDialExpanded = false
        },
        onSearchSubmit = { submitted ->
            val trimmed = submitted.trim()
            if (trimmed.isNotEmpty()) {
                recentQueries = (listOf(trimmed) + recentQueries.filterNot { it == trimmed }).take(6)
                viewModel.setSearchQuery(trimmed)
            }
        },
        onRecentQueryClick = viewModel::setSearchQuery,
        onClearRecentQueries = { recentQueries = emptyList() },
        onProfileClick = { activeSheet = ActiveModalSheet.PROFILE_SWITCHER },
        onDismissSheet = { activeSheet = null },
        onSwitchProjectRoot = {
            activeSheet = null
            viewModel.switchProjectRoot()
        },
        onExportWorkspace = {
            activeSheet = null
            viewModel.exportWorkspace()
        },
        onImportWorkspace = {
            activeSheet = null
            viewModel.validateSampleArchiveImport { reason ->
                dialogState = WorkspaceDialogState.ArchiveImportError(reason)
            }
        },
        onOpenCapturedPlotsSheet = { activeSheet = ActiveModalSheet.PLOT_VIEWER },
        onOpenDebugInspectorSheet = { activeSheet = ActiveModalSheet.DEBUG_INSPECTOR },
        onOpenPackageIndex = {
            activeSheet = null
            selectedDestination = IdeDestination.PACKAGES
        },
        onRequestRepairRuntime = {
            activeSheet = null
            dialogState = WorkspaceDialogState.RuntimeRepair(
                diagnosticMessage = appState.runtimeError
                    ?: "Verify sandbox interpreter symlinks and stdlib archive integrity.",
            )
        },
        onOpenPreferencesSheet = { activeSheet = ActiveModalSheet.PREFERENCES },
        onOpenAboutDialog = {
            activeSheet = null
            dialogState = WorkspaceDialogState.AboutKernel
        },
        onPreferencesChange = viewModel::updateUiPreferences,
        onSelectPlot = viewModel::selectPlot,
        onSavePlotCopy = { plot ->
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(plotSavedFmt.format(plot.title))
            }
        },
        onSharePlot = { plot ->
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(plotSharedFmt.format(plot.title))
            }
        },
        onDebugAction = { action ->
            viewModel.sendDebugCommand(action)
            if (action == "Continue" || action == "Stop") activeSheet = null
        },
        onSelectDebugFrame = viewModel::selectDebugFrame,
        onDismissDialog = { dialogState = null },
        onConfirmCreateNode = { name, isFolder ->
            viewModel.createNode(name, isFolder)
            dialogState = null
            if (!isFolder) selectedDestination = IdeDestination.EDITOR
        },
        onConfirmRenameNode = { target, newName ->
            viewModel.renameNode(target.path, newName)
            dialogState = null
        },
        onConfirmDeleteNode = { target ->
            viewModel.deleteNode(target.path)
            dialogState = null
        },
        onSaveAndCloseTab = { tab ->
            viewModel.closeTab(tab.id, saveFirst = true)
            dialogState = null
        },
        onDiscardAndCloseTab = { tab ->
            viewModel.closeTab(tab.id, saveFirst = false)
            dialogState = null
        },
        onConfirmRepairRuntime = {
            dialogState = null
            viewModel.bootstrap()
        },
        onConfirmInstallPackage = { normalizedName, versionPin, _ ->
            dialogState = null
            viewModel.installPackage(normalizedName, versionPin.ifEmpty { null })
            selectedDestination = IdeDestination.TERMINAL
        },
        onSpeedDialExpandedChange = { speedDialExpanded = it },
        onSpeedDialActionSelected = { action ->
            val siblings = appState.nodes.values.map { it.name }.toSet()
            when (action) {
                SpeedDialAction.NEW_SCRIPT -> {
                    dialogState = WorkspaceDialogState.CreateNode(isFolder = false, siblingNames = siblings)
                }
                SpeedDialAction.NEW_FOLDER -> {
                    dialogState = WorkspaceDialogState.CreateNode(isFolder = true, siblingNames = siblings)
                }
                SpeedDialAction.LAUNCH_REPL -> {
                    viewModel.newReplSession()
                    selectedDestination = IdeDestination.TERMINAL
                }
                SpeedDialAction.INSTALL_PACKAGE -> {
                    selectedDestination = IdeDestination.PACKAGES
                }
                SpeedDialAction.IMPORT_BACKUP -> {
                    viewModel.validateSampleArchiveImport { reason ->
                        dialogState = WorkspaceDialogState.ArchiveImportError(reason)
                    }
                }
            }
        },
        workspaceNodes = workspaceNodes,
        workspaceSortMode = uiPreferences.defaultSortMode,
        showHiddenFiles = uiPreferences.defaultShowHidden,
        onSortModeSelected = viewModel::setSortMode,
        onToggleShowHidden = viewModel::toggleShowHiddenFiles,
        onCreateStarterProject = {
            viewModel.createStarterProject()
            selectedDestination = IdeDestination.EDITOR
        },
        onOpenNode = { node ->
            viewModel.openFile(node.path)
            if (!node.isDirectory) selectedDestination = IdeDestination.EDITOR
        },
        onRenameNode = { node ->
            dialogState = WorkspaceDialogState.RenameNode(
                node = node,
                siblingNames = appState.nodes.values.map { it.name }.toSet(),
            )
        },
        onDuplicateNode = { node -> viewModel.duplicateNode(node.path) },
        onExportNode = { viewModel.exportWorkspace() },
        onDeleteNode = { node -> dialogState = WorkspaceDialogState.DeleteNode(node) },
        editorTabs = editorTabs,
        activeTabId = appState.activeTabId,
        wordWrap = uiPreferences.wordWrap,
        onTabSelected = viewModel::selectTab,
        onTabClosed = { tabId ->
            val target = editorTabs.firstOrNull { it.id == tabId }
            if (target != null && target.isDirty) {
                dialogState = WorkspaceDialogState.UnsavedTabClose(target)
            } else {
                viewModel.closeTab(tabId, saveFirst = false)
            }
        },
        onEditorContentChange = viewModel::editBuffer,
        onToggleBreakpoint = viewModel::toggleBreakpoint,
        onToggleWordWrap = {
            viewModel.updateUiPreferences(uiPreferences.copy(wordWrap = !uiPreferences.wordWrap))
        },
        onRunTab = { tab ->
            viewModel.runTab(tab.id, debugMode = false)
            selectedDestination = IdeDestination.TERMINAL
        },
        onDebugTab = { tab ->
            viewModel.runTab(tab.id, debugMode = true)
            selectedDestination = IdeDestination.TERMINAL
        },
        terminalSessions = terminalSessions,
        activeSessionId = appState.activeSessionId,
        onSessionSelected = viewModel::selectSession,
        onSendStdin = viewModel::sendStdin,
        onSendSignal = { sessionId, signalName ->
            val signal = when (signalName) {
                "SIGINT" -> SignalType.SIGINT
                "SIGKILL" -> SignalType.SIGKILL
                "SIGTERM" -> SignalType.SIGTERM
                "EOF" -> SignalType.EOF
                else -> SignalType.SIGINT
            }
            viewModel.sendSignal(sessionId, signal)
        },
        onClearSession = viewModel::clearSession,
        onNewReplSession = viewModel::newReplSession,
        packagePresets = viewModel.curatedPresets,
        installedPackages = installedPackages,
        onInstallPreset = { preset -> viewModel.installPreset(preset.id) },
        onUpgradePackage = { pkg ->
            dialogState = WorkspaceDialogState.PackageInstallAdvisory(
                packageName = pkg.name,
                isNativeWheel = pkg.wheelKind == PackageWheelKind.NATIVE_WHEEL,
                initialVersionPin = pkg.version,
            )
        },
        onTogglePinPackage = { pkg -> viewModel.togglePinPackage(pkg.name) },
        onUninstallPackage = { pkg -> viewModel.uninstallPackage(pkg.name) },
        onLookupOnlinePackage = viewModel::lookupOnlinePackage,
        onInstallOnlinePackage = { pkgName ->
            viewModel.installPackage(pkgName, null)
            selectedDestination = IdeDestination.TERMINAL
        },
        onInstallAllRequirements = {
            viewModel.installAllMissingRequirements()
            selectedDestination = IdeDestination.TERMINAL
        },
        onOpenGuiWindow = { activeSheet = ActiveModalSheet.TKINTER_GUI },
        onTkWidgetLog = viewModel::logTkWidgetEvent,
        onCloseTkWindow = {
            viewModel.closeTkWindow()
            activeSheet = null
        },
        modifier = modifier,
    )
}

/**
 * State-hoisted outer navigation shell keeping rendering completely decoupled from runtime I/O.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun KernelAppShell(
    selectedDestination: IdeDestination,
    selectedDrawerDestination: DrawerDestination?,
    activeRootPath: String,
    searchQuery: String,
    isSearchExpanded: Boolean,
    recentQueries: List<String>,
    runtimeStatus: RuntimeHealthStatus,
    isBootstrapping: Boolean,
    isLoadingWorkspace: Boolean,
    isLoadingPackages: Boolean,
    openTabCount: Int,
    capturedPlotCount: Int,
    speedDialExpanded: Boolean,
    activeSheet: ActiveModalSheet?,
    dialogState: WorkspaceDialogState?,
    preferences: EditorPreferences,
    capturedPlots: List<CapturedPlot>,
    activePlotId: String?,
    debugSnapshot: DebugSnapshot,
    onDestinationSelected: (IdeDestination) -> Unit,
    onDrawerDestinationSelected: (DrawerDestination) -> Unit,
    onOpenTabsClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchExpandedChange: (Boolean) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onRecentQueryClick: (String) -> Unit,
    onClearRecentQueries: () -> Unit,
    onProfileClick: () -> Unit,
    onDismissSheet: () -> Unit,
    onSwitchProjectRoot: () -> Unit,
    onExportWorkspace: () -> Unit,
    onImportWorkspace: () -> Unit,
    onOpenCapturedPlotsSheet: () -> Unit,
    onOpenDebugInspectorSheet: () -> Unit,
    onOpenPackageIndex: () -> Unit,
    onRequestRepairRuntime: () -> Unit,
    onOpenPreferencesSheet: () -> Unit,
    onOpenAboutDialog: () -> Unit,
    onPreferencesChange: (EditorPreferences) -> Unit,
    onSelectPlot: (String) -> Unit,
    onSavePlotCopy: (CapturedPlot) -> Unit,
    onSharePlot: (CapturedPlot) -> Unit,
    onDebugAction: (String) -> Unit,
    onSelectDebugFrame: (Int) -> Unit,
    onDismissDialog: () -> Unit,
    onConfirmCreateNode: (String, Boolean) -> Unit,
    onConfirmRenameNode: (WorkspaceNode, String) -> Unit,
    onConfirmDeleteNode: (WorkspaceNode) -> Unit,
    onSaveAndCloseTab: (EditorTab) -> Unit,
    onDiscardAndCloseTab: (EditorTab) -> Unit,
    onConfirmRepairRuntime: () -> Unit,
    onConfirmInstallPackage: (String, String, Boolean) -> Unit,
    onSpeedDialExpandedChange: (Boolean) -> Unit,
    onSpeedDialActionSelected: (SpeedDialAction) -> Unit,
    workspaceNodes: List<WorkspaceNode>,
    workspaceSortMode: WorkspaceSortMode,
    showHiddenFiles: Boolean,
    onSortModeSelected: (WorkspaceSortMode) -> Unit,
    onToggleShowHidden: () -> Unit,
    onCreateStarterProject: () -> Unit,
    onOpenNode: (WorkspaceNode) -> Unit,
    onRenameNode: (WorkspaceNode) -> Unit,
    onDuplicateNode: (WorkspaceNode) -> Unit,
    onExportNode: (WorkspaceNode) -> Unit,
    onDeleteNode: (WorkspaceNode) -> Unit,
    editorTabs: List<EditorTab>,
    activeTabId: String?,
    wordWrap: Boolean,
    onTabSelected: (String) -> Unit,
    onTabClosed: (String) -> Unit,
    onEditorContentChange: (String, String) -> Unit,
    onToggleBreakpoint: (String, Int) -> Unit,
    onToggleWordWrap: () -> Unit,
    onRunTab: (EditorTab) -> Unit,
    onDebugTab: (EditorTab) -> Unit,
    terminalSessions: List<TerminalSession>,
    activeSessionId: String?,
    onSessionSelected: (String) -> Unit,
    onSendStdin: (String, String) -> Unit,
    onSendSignal: (String, String) -> Unit,
    onClearSession: (String) -> Unit,
    onNewReplSession: () -> Unit,
    packagePresets: List<PackagePreset>,
    installedPackages: List<InstalledPackage>,
    onInstallPreset: (PackagePreset) -> Unit,
    onUpgradePackage: (InstalledPackage) -> Unit,
    onTogglePinPackage: (InstalledPackage) -> Unit,
    onUninstallPackage: (InstalledPackage) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    activeTkWindow: TkinterDomain.TkWindowSpec? = null,
    onlineCandidate: OnlinePackageCandidate? = null,
    onlineLookupLoading: Boolean = false,
    onlineLookupError: String? = null,
    missingRequirements: List<String> = emptyList(),
    onLookupOnlinePackage: (String) -> Unit = {},
    onInstallOnlinePackage: (String) -> Unit = {},
    onInstallAllRequirements: () -> Unit = {},
    onOpenGuiWindow: () -> Unit = {},
    onTkWidgetLog: (String) -> Unit = {},
    onCloseTkWindow: () -> Unit = {},
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    BackHandler(
        enabled = !drawerState.isOpen &&
            !isSearchExpanded &&
            !speedDialExpanded &&
            activeSheet == null &&
            dialogState == null &&
            selectedDestination != IdeDestination.WORKSPACE,
    ) {
        onDestinationSelected(IdeDestination.WORKSPACE)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isSearchExpanded && !speedDialExpanded && activeSheet == null,
        drawerContent = {
            WorkspaceDrawerContent(
                selectedDrawerDestination = selectedDrawerDestination,
                runtimeStatus = runtimeStatus,
                openTabCount = openTabCount,
                onOpenTabsClick = {
                    scope.launch { drawerState.close() }
                    onOpenTabsClick()
                },
                onDrawerDestinationClick = { destination ->
                    scope.launch { drawerState.close() }
                    onDrawerDestinationSelected(destination)
                },
            )
        },
        modifier = modifier,
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("kernel_app_scaffold"),
            containerColor = colorScheme.surface,
            contentColor = colorScheme.onSurface,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                KernelBottomBar(
                    selectedDestination = selectedDestination,
                    onDestinationSelected = onDestinationSelected,
                )
            },
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = if (selectedDestination == IdeDestination.WORKSPACE) 76.dp else 8.dp,
                        )
                        .imePadding()
                        .testTag("kernel_snackbar_host"),
                )
            },
        ) { innerPadding ->
            val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val contentPadding = PaddingValues(
                top = statusBarTop + 80.dp,
                bottom = 8.dp,
            )

            SharedTransitionLayout(
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(innerPadding)
                    .padding(bottom = innerPadding.calculateBottomPadding()),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding(),
                    ) {
                        AnimatedContent(
                            targetState = selectedDestination,
                            transitionSpec = { KernelMotionSpecs.destinationTransform() },
                            label = "destination_transition",
                        ) { destination ->
                            when (destination) {
                                IdeDestination.WORKSPACE -> {
                                    ShimmerToContent(
                                        isLoading = isLoadingWorkspace,
                                        shimmerContent = {
                                            WorkspaceShimmerList(contentPadding = contentPadding)
                                        },
                                        loadedContent = {
                                            WorkspaceScreen(
                                                nodes = workspaceNodes,
                                                sortMode = workspaceSortMode,
                                                showHiddenFiles = showHiddenFiles,
                                                contentPadding = contentPadding,
                                                onSortModeSelected = onSortModeSelected,
                                                onToggleShowHidden = onToggleShowHidden,
                                                onCreateStarterProject = onCreateStarterProject,
                                                onOpenNode = onOpenNode,
                                                onRenameNode = onRenameNode,
                                                onDuplicateNode = onDuplicateNode,
                                                onExportNode = onExportNode,
                                                onDeleteNode = onDeleteNode,
                                            )
                                        },
                                    )
                                }
                                IdeDestination.EDITOR -> EditorScreen(
                                    tabs = editorTabs,
                                    activeTabId = activeTabId,
                                    wordWrap = wordWrap,
                                    contentPadding = contentPadding,
                                    onTabSelected = onTabSelected,
                                    onTabClosed = onTabClosed,
                                    onContentChange = onEditorContentChange,
                                    onToggleBreakpoint = onToggleBreakpoint,
                                    onToggleWordWrap = onToggleWordWrap,
                                    onRunClick = onRunTab,
                                    onDebugClick = onDebugTab,
                                    onBrowseWorkspaceClick = {
                                        onDestinationSelected(IdeDestination.WORKSPACE)
                                    },
                                )
                                IdeDestination.TERMINAL -> TerminalScreen(
                                    sessions = terminalSessions,
                                    activeSessionId = activeSessionId,
                                    contentPadding = contentPadding,
                                    onSessionSelected = onSessionSelected,
                                    onSendStdin = onSendStdin,
                                    onSendSignal = onSendSignal,
                                    onClearSession = onClearSession,
                                    onNewReplSession = onNewReplSession,
                                    onOpenDebugInspector = onOpenDebugInspectorSheet,
                                    onOpenGuiWindow = onOpenGuiWindow,
                                )
                                IdeDestination.PACKAGES -> {
                                    ShimmerToContent(
                                        isLoading = isLoadingPackages,
                                        shimmerContent = {
                                            PackagesShimmerList(contentPadding = contentPadding)
                                        },
                                        loadedContent = {
                                            PackagesScreen(
                                                presets = packagePresets,
                                                installedPackages = installedPackages,
                                                contentPadding = contentPadding,
                                                onInstallPreset = onInstallPreset,
                                                onUpgradePackage = onUpgradePackage,
                                                onTogglePinPackage = onTogglePinPackage,
                                                onUninstallPackage = onUninstallPackage,
                                                onlineCandidate = onlineCandidate,
                                                onlineLookupLoading = onlineLookupLoading,
                                                onlineLookupError = onlineLookupError,
                                                missingRequirements = missingRequirements,
                                                onLookupOnlinePackage = onLookupOnlinePackage,
                                                onInstallOnlinePackage = onInstallOnlinePackage,
                                                onInstallAllRequirements = onInstallAllRequirements,
                                            )
                                        },
                                    )
                                }
                            }
                        }

                        if (isBootstrapping) {
                            BootstrapShimmerBanner(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = statusBarTop + 76.dp),
                            )
                        }
                    }

                // Floating SearchBar anchored at top edge
                FloatingWorkspaceSearchBar(
                    query = searchQuery,
                    expanded = isSearchExpanded,
                    hintText = stringResource(selectedDestination.searchHintRes),
                    recentQueries = recentQueries,
                    onQueryChange = onSearchQueryChange,
                    onExpandedChange = onSearchExpandedChange,
                    onSearchSubmit = onSearchSubmit,
                    onMenuClick = {
                        scope.launch { drawerState.open() }
                    },
                    onProfileClick = onProfileClick,
                    onRecentQueryClick = onRecentQueryClick,
                    onClearRecentQueries = onClearRecentQueries,
                    modifier = Modifier.align(Alignment.TopCenter),
                )

                // Squircle Speed Dial FAB overlaid on Workspace
                if (selectedDestination == IdeDestination.WORKSPACE && !isSearchExpanded) {
                    SquircleSpeedDialFab(
                        expanded = speedDialExpanded,
                        onExpandedChange = onSpeedDialExpandedChange,
                        onActionSelected = onSpeedDialActionSelected,
                        bottomPadding = 16.dp,
                    )
                }
                }
            }
        }
    }

    when (activeSheet) {
        null -> Unit
        ActiveModalSheet.PROFILE_SWITCHER -> ProfileSwitcherSheet(
            activeRootPath = activeRootPath,
            runtimeStatus = runtimeStatus,
            capturedPlotCount = capturedPlotCount,
            onDismissRequest = onDismissSheet,
            onSwitchProjectRoot = onSwitchProjectRoot,
            onExportWorkspace = onExportWorkspace,
            onImportWorkspace = onImportWorkspace,
            onOpenCapturedPlots = onOpenCapturedPlotsSheet,
            onOpenDebugInspector = onOpenDebugInspectorSheet,
            onOpenPackageIndex = onOpenPackageIndex,
            onRepairRuntime = onRequestRepairRuntime,
            onOpenPreferences = onOpenPreferencesSheet,
            onOpenAbout = onOpenAboutDialog,
        )
        ActiveModalSheet.PLOT_VIEWER -> PlotViewerSheet(
            plots = capturedPlots,
            activePlotId = activePlotId,
            onSelectPlot = onSelectPlot,
            onSaveCopy = onSavePlotCopy,
            onSharePlot = onSharePlot,
            onDismissRequest = onDismissSheet,
        )
        ActiveModalSheet.DEBUG_INSPECTOR -> DebugInspectorSheet(
            snapshot = debugSnapshot,
            onContinue = { onDebugAction("Continue") },
            onStepOver = { onDebugAction("Step Over") },
            onStepIn = { onDebugAction("Step In") },
            onStop = { onDebugAction("Stop") },
            onSelectFrame = onSelectDebugFrame,
            onDismissRequest = onDismissSheet,
        )
        ActiveModalSheet.PREFERENCES -> PreferencesSheet(
            preferences = preferences,
            onPreferencesChange = onPreferencesChange,
            onDismissRequest = onDismissSheet,
        )
        ActiveModalSheet.TKINTER_GUI -> {
            activeTkWindow?.let { window ->
                TkinterGuiSheet(
                    window = window,
                    onWidgetLog = onTkWidgetLog,
                    onCloseProcess = onCloseTkWindow,
                    onDismissSheetOnly = onDismissSheet,
                )
            }
        }
    }

    WorkspaceDialogHost(
        dialogState = dialogState,
        onDismiss = onDismissDialog,
        onConfirmCreateNode = onConfirmCreateNode,
        onConfirmRenameNode = onConfirmRenameNode,
        onConfirmDeleteNode = onConfirmDeleteNode,
        onSaveAndCloseTab = onSaveAndCloseTab,
        onDiscardAndCloseTab = onDiscardAndCloseTab,
        onConfirmRepairRuntime = onConfirmRepairRuntime,
        onConfirmInstallPackage = onConfirmInstallPackage,
    )
}
