package com.kernel.ide.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kernel.ide.data.local.InMemoryPreferencesStoreAdapter
import com.kernel.ide.data.local.SimulatedBackupArchiveAdapter
import com.kernel.ide.data.local.SimulatedFileStorageAdapter
import com.kernel.ide.data.local.SimulatedPackageIndexAdapter
import com.kernel.ide.data.local.SimulatedPtyProcessAdapter
import com.kernel.ide.data.ports.BackupArchivePort
import com.kernel.ide.data.ports.FileStoragePort
import com.kernel.ide.data.ports.PackageIndexPort
import com.kernel.ide.data.ports.PreferencesStorePort
import com.kernel.ide.data.ports.PtyEvent
import com.kernel.ide.data.ports.PtyProcessPort
import com.kernel.ide.domain.core.EditorDomain
import com.kernel.ide.domain.core.FileNameValidationResult
import com.kernel.ide.domain.core.PackageDomain
import com.kernel.ide.domain.core.TerminalDomain
import com.kernel.ide.domain.core.TkinterDomain
import com.kernel.ide.domain.core.WorkspaceDomain
import com.kernel.ide.domain.model.AppState
import com.kernel.ide.domain.model.Breakpoint
import com.kernel.ide.domain.model.CapturedPlot
import com.kernel.ide.domain.model.DebugState
import com.kernel.ide.domain.model.EditorPreferences
import com.kernel.ide.domain.model.EditorTab
import com.kernel.ide.domain.model.ExecutionMode
import com.kernel.ide.domain.model.FileNodeType
import com.kernel.ide.domain.model.InstalledPackage
import com.kernel.ide.domain.model.PackageSource
import com.kernel.ide.domain.model.SessionStatus
import com.kernel.ide.domain.model.SignalType
import com.kernel.ide.domain.model.SortKey
import com.kernel.ide.domain.model.TerminalSession
import com.kernel.ide.domain.model.VariableScope
import com.kernel.ide.domain.model.WorkspaceManifest
import com.kernel.ide.domain.model.WorkspaceNode
import com.kernel.ide.ui.model.CapturedPlot as UiCapturedPlot
import com.kernel.ide.ui.model.DebugFrame as UiDebugFrame
import com.kernel.ide.ui.model.DebugSnapshot as UiDebugSnapshot
import com.kernel.ide.ui.model.DebugVariable as UiDebugVariable
import com.kernel.ide.ui.model.EditorPreferences as UiEditorPreferences
import com.kernel.ide.ui.model.EditorTab as UiEditorTab
import com.kernel.ide.ui.model.ExecutionMode as UiExecutionMode
import com.kernel.ide.ui.model.InstalledPackage as UiInstalledPackage
import com.kernel.ide.ui.model.OnlinePackageCandidate
import com.kernel.ide.ui.model.PackagePreset as UiPackagePreset
import com.kernel.ide.ui.model.PackageWheelKind as UiPackageWheelKind
import com.kernel.ide.ui.model.SessionStatus as UiSessionStatus
import com.kernel.ide.ui.model.TerminalLine as UiTerminalLine
import com.kernel.ide.ui.model.TerminalLineStyle as UiTerminalLineStyle
import com.kernel.ide.ui.model.TerminalSession as UiTerminalSession
import com.kernel.ide.ui.model.WorkspaceNode as UiWorkspaceNode
import com.kernel.ide.ui.model.WorkspaceNodeType as UiWorkspaceNodeType
import com.kernel.ide.ui.model.WorkspaceSortMode as UiWorkspaceSortMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Single MVVM ViewModel driving Kernel via immutable [AppState] StateFlow,
 * derived presentation slices, debounced autosave, and Port-isolated runtime adapters.
 */
class KernelViewModel(
    private val fileStorage: FileStoragePort = SimulatedFileStorageAdapter(),
    private val ptyProcess: PtyProcessPort = SimulatedPtyProcessAdapter(),
    private val packageIndex: PackageIndexPort = SimulatedPackageIndexAdapter(),
    private val backupArchive: BackupArchivePort = SimulatedBackupArchiveAdapter(),
    private val preferencesStore: PreferencesStorePort = InMemoryPreferencesStoreAdapter(),
) : ViewModel() {

    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _tkLaunchEvents = MutableSharedFlow<TkinterDomain.TkWindowSpec>(extraBufferCapacity = 4)
    val tkLaunchEvents: SharedFlow<TkinterDomain.TkWindowSpec> = _tkLaunchEvents.asSharedFlow()

    private val _onlineCandidate = MutableStateFlow<OnlinePackageCandidate?>(null)
    val onlineCandidate: StateFlow<OnlinePackageCandidate?> = _onlineCandidate.asStateFlow()

    private val _onlineLookupLoading = MutableStateFlow(false)
    val onlineLookupLoading: StateFlow<Boolean> = _onlineLookupLoading.asStateFlow()

    private val _onlineLookupError = MutableStateFlow<String?>(null)
    val onlineLookupError: StateFlow<String?> = _onlineLookupError.asStateFlow()

    private val _requirementsMissing = MutableStateFlow<List<String>>(emptyList())
    val requirementsMissing: StateFlow<List<String>> = _requirementsMissing.asStateFlow()

    private var autosaveJob: Job? = null
    private var sessionCounter = 2
    private val sessionJobs = mutableMapOf<String, Job>()

    val curatedPresets: List<UiPackagePreset> = PackageDomain.CURATED_PRESETS.map { preset ->
        UiPackagePreset(
            id = preset.id,
            title = preset.title,
            subtitle = preset.subtitle,
            packages = preset.packages,
        )
    }

    val uiWorkspaceNodes: StateFlow<List<UiWorkspaceNode>> = state
        .map { app ->
            val sorted = WorkspaceDomain.filterAndSort(
                nodes = app.nodes.values,
                sortKey = app.preferences.sortKey,
                showHiddenFiles = app.preferences.showHiddenFiles,
                searchQuery = app.searchQuery,
            )
            sorted.map { it.toUiNode() }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiTabs: StateFlow<List<UiEditorTab>> = state
        .map { app -> app.openTabs.map { it.toUiTab() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiSessions: StateFlow<List<UiTerminalSession>> = state
        .map { app ->
            val guiSessionId = app.activeTkWindow?.sessionId
            app.terminalSessions.map { it.toUiSession(hasGuiWindow = it.id == guiSessionId) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiPackages: StateFlow<List<UiInstalledPackage>> = state
        .map { app -> app.installedPackages.map { it.toUiPackage() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiPlots: StateFlow<List<UiCapturedPlot>> = state
        .map { app -> app.capturedPlots.map { it.toUiPlot() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiDebugSnapshot: StateFlow<UiDebugSnapshot> = state
        .map { app ->
            val sessionTitle = app.terminalSessions
                .firstOrNull { it.id == app.debugState.activeSessionId }
                ?.title ?: "Idle"
            UiDebugSnapshot(
                sessionTitle = sessionTitle,
                callStack = app.debugState.callStack.map { frame ->
                    UiDebugFrame(frame.frameIndex, frame.functionName, frame.filePath, frame.line)
                },
                activeFrameIndex = app.debugState.activeFrameIndex,
                variables = app.debugState.variables.map { variable ->
                    UiDebugVariable(
                        name = variable.name,
                        typeName = variable.type,
                        valuePreview = variable.valuePreview,
                        isLocal = variable.scope == VariableScope.LOCAL,
                    )
                },
                lastError = app.debugState.lastError,
            )
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            UiDebugSnapshot("Idle", emptyList(), 0, emptyList(), null),
        )

    val uiPreferences: StateFlow<UiEditorPreferences> = state
        .map { it.preferences.toUiPreferences() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiEditorPreferences())

    init {
        bootstrap()
    }

    fun bootstrap() {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isBootstrapping = true,
                    isLoadingWorkspace = true,
                    isLoadingPackages = true,
                    runtimeError = null,
                )
            }
            val savedPrefs = preferencesStore.load()
            val result = ptyProcess.bootstrapRuntime()
            if (result.isSuccess) {
                val nodes = fileStorage.listNodes(_state.value.workspaceRoot)
                val installed = packageIndex.listInstalled()
                val initialSession = TerminalSession(
                    id = "repl_1",
                    title = "REPL 1",
                    mode = ExecutionMode.REPL,
                    status = SessionStatus.IDLE,
                    scrollbackLines = listOf("Python 3.12 (Kernel Offline Runtime)", ">>> "),
                )
                onBootstrapComplete(
                    nodes = nodes,
                    installedPackages = installed,
                    preferences = savedPrefs,
                    initialSession = initialSession,
                )
            } else {
                onBootstrapFailed(result.exceptionOrNull()?.message ?: "Bootstrap failed")
            }
        }
    }

    // BOOTSTRAP_COMPLETE
    private fun onBootstrapComplete(
        nodes: List<WorkspaceNode>,
        installedPackages: List<InstalledPackage>,
        preferences: EditorPreferences,
        initialSession: TerminalSession,
    ) {
        _state.update { current ->
            current.copy(
                runtimeReady = true,
                isBootstrapping = false,
                isLoadingWorkspace = false,
                isLoadingPackages = false,
                runtimeError = null,
                nodes = nodes.associateBy { it.path },
                installedPackages = installedPackages,
                preferences = preferences,
                terminalSessions = current.terminalSessions.ifEmpty { listOf(initialSession) },
                activeSessionId = current.activeSessionId ?: initialSession.id,
            )
        }
        viewModelScope.launch { refreshMissingRequirements() }
    }

    // BOOTSTRAP_FAILED
    private fun onBootstrapFailed(reason: String) {
        _state.update {
            it.copy(
                runtimeReady = false,
                isBootstrapping = false,
                isLoadingWorkspace = false,
                isLoadingPackages = false,
                runtimeError = reason,
                lastError = reason,
            )
        }
        emitMessage(reason)
    }

    // OPEN_FILE
    fun openFile(nodePath: String) {
        val existingNode = _state.value.nodes[nodePath] ?: return
        if (existingNode.type == FileNodeType.DIRECTORY) {
            emitMessage("Opened ${existingNode.name}")
            return
        }
        val alreadyOpen = _state.value.openTabs.firstOrNull { it.filePath == nodePath }
        if (alreadyOpen != null) {
            _state.update { it.copy(activeTabId = alreadyOpen.id) }
            return
        }
        viewModelScope.launch {
            val content = fileStorage.readText(nodePath)
            val newTab = EditorTab(
                id = "tab_${existingNode.id}",
                nodeId = existingNode.id,
                fileName = existingNode.name,
                filePath = existingNode.path,
                content = content,
                savedContent = content,
            )
            _state.update { app ->
                app.copy(
                    openTabs = app.openTabs + newTab,
                    activeTabId = newTab.id,
                )
            }
        }
    }

    fun selectTab(tabId: String) {
        _state.update { it.copy(activeTabId = tabId) }
    }

    fun closeTab(tabId: String, saveFirst: Boolean) {
        val tab = _state.value.openTabs.firstOrNull { it.id == tabId } ?: return
        viewModelScope.launch {
            if (saveFirst && EditorDomain.isTabDirty(tab)) {
                saveTabInternal(tab)
            }
            _state.update { app ->
                val remaining = app.openTabs.filterNot { it.id == tabId }
                app.copy(
                    openTabs = remaining,
                    activeTabId = if (app.activeTabId == tabId) remaining.firstOrNull()?.id else app.activeTabId,
                )
            }
            if (saveFirst) emitMessage("Saved and closed ${tab.fileName}")
        }
    }

    // EDIT_BUFFER with 2-second debounced autosave
    fun editBuffer(tabId: String, newContent: String) {
        val now = System.currentTimeMillis()
        _state.update { app ->
            app.copy(
                openTabs = app.openTabs.map { tab ->
                    if (tab.id == tabId) {
                        EditorDomain.applyEdit(tab, newContent, timestampMs = now)
                    } else {
                        tab
                    }
                },
            )
        }
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(2_000L)
            val latestTab = _state.value.openTabs.firstOrNull { it.id == tabId } ?: return@launch
            if (EditorDomain.isTabDirty(latestTab)) {
                saveTabInternal(latestTab)
            }
        }
    }

    // UNDO
    fun undo(tabId: String) {
        val now = System.currentTimeMillis()
        _state.update { app ->
            app.copy(
                openTabs = app.openTabs.map { tab ->
                    if (tab.id == tabId) EditorDomain.undo(tab, now) else tab
                },
            )
        }
    }

    // REDO
    fun redo(tabId: String) {
        val now = System.currentTimeMillis()
        _state.update { app ->
            app.copy(
                openTabs = app.openTabs.map { tab ->
                    if (tab.id == tabId) EditorDomain.redo(tab, now) else tab
                },
            )
        }
    }

    // TOGGLE_BREAKPOINT
    fun toggleBreakpoint(tabId: String, lineNumber: Int) {
        if (lineNumber < 1) return
        var enabled = false
        _state.update { app ->
            app.copy(
                openTabs = app.openTabs.map { tab ->
                    if (tab.id == tabId) {
                        val exists = tab.breakpoints.any { it.line == lineNumber }
                        val nextBps = if (exists) {
                            tab.breakpoints.filterNot { it.line == lineNumber }
                        } else {
                            enabled = true
                            (tab.breakpoints + Breakpoint(line = lineNumber)).sortedBy { it.line }
                        }
                        tab.copy(breakpoints = nextBps)
                    } else {
                        tab
                    }
                },
            )
        }
        emitMessage(if (enabled) "Breakpoint set at line $lineNumber" else "Breakpoint cleared at line $lineNumber")
    }

    // RUN_SCRIPT / DEBUG_SCRIPT (auto-saves and auto-installs missing requirements before running)
    fun runTab(tabId: String, debugMode: Boolean) {
        val tab = _state.value.openTabs.firstOrNull { it.id == tabId } ?: return
        viewModelScope.launch {
            if (EditorDomain.isTabDirty(tab)) {
                saveTabInternal(tab)
            }
            val mode = if (debugMode) ExecutionMode.DEBUG else ExecutionMode.SCRIPT
            val sessionId = "${mode.name.lowercase()}_${sessionCounter++}"
            val session = TerminalSession(
                id = sessionId,
                title = tab.fileName,
                mode = mode,
                status = SessionStatus.STARTING,
                activeScriptPath = tab.filePath,
                startedAt = System.currentTimeMillis(),
            )
            onProcessStarted(session)

            // Detect third-party imports not yet installed and seamlessly install them first.
            val localModules = _state.value.nodes.values
                .filter { it.name.endsWith(".py") }
                .map { it.name.removeSuffix(".py") }
                .toSet()
            val required = PackageDomain.extractImportedPackages(tab.content, localModules)
            val missing = PackageDomain.findMissingPackages(required, _state.value.installedPackages)

            if (missing.isNotEmpty()) {
                appendOutput(
                    sessionId,
                    "\u001B[33m[auto-install] Missing requirement(s): ${missing.joinToString(", ")}\u001B[0m\n",
                )
                emitMessage("Auto-installing ${missing.joinToString(", ")}…")
                for (pkgName in missing) {
                    val installed = packageIndex.installPackage(pkgName, null) { logChunk ->
                        appendOutput(sessionId, logChunk)
                    }
                    _state.update { app ->
                        val without = app.installedPackages.filterNot { it.normalizedName == installed.normalizedName }
                        app.copy(installedPackages = without + installed)
                    }
                }
                refreshMissingRequirements()
                appendOutput(sessionId, "\u001B[32m[auto-install] All requirements ready — launching ${tab.fileName}\u001B[0m\n")
            }

            emitMessage(
                if (debugMode) "Debugging ${tab.fileName}" else "Running ${tab.fileName} in Terminal",
            )
            collectPtyStream(
                sessionId = sessionId,
                mode = mode,
                scriptPath = tab.filePath,
                scriptContent = tab.content,
                breakpoints = tab.breakpoints,
            )
        }
    }

    // PROCESS_STARTED
    private fun onProcessStarted(session: TerminalSession) {
        _state.update { app ->
            app.copy(
                terminalSessions = app.terminalSessions + session.copy(status = SessionStatus.RUNNING),
                activeSessionId = session.id,
            )
        }
    }

    private fun collectPtyStream(
        sessionId: String,
        mode: ExecutionMode,
        scriptPath: String?,
        scriptContent: String?,
        breakpoints: List<Breakpoint>,
    ) {
        sessionJobs[sessionId]?.cancel()
        sessionJobs[sessionId] = viewModelScope.launch {
            ptyProcess.launchSession(sessionId, mode, scriptPath, scriptContent, breakpoints)
                .collect { event ->
                    when (event) {
                        is PtyEvent.Output -> appendOutput(event.sessionId, event.chunk)
                        is PtyEvent.BreakpointHit -> onHitBreakpoint(event)
                        is PtyEvent.PlotCaptured -> onPlotCaptured(event.plot)
                        is PtyEvent.GuiLaunched -> onGuiLaunched(event.window)
                        is PtyEvent.Exited -> onProcessExited(event.sessionId, event.exitCode)
                    }
                }
        }
    }

    private fun onGuiLaunched(window: TkinterDomain.TkWindowSpec) {
        _state.update { it.copy(activeTkWindow = window) }
        _tkLaunchEvents.tryEmit(window)
        emitMessage("Opened GUI window: ${window.title}")
    }

    fun logTkWidgetEvent(message: String) {
        val sessionId = _state.value.activeTkWindow?.sessionId ?: _state.value.activeSessionId ?: return
        appendOutput(sessionId, "$message\n")
    }

    fun closeTkWindow() {
        val window = _state.value.activeTkWindow ?: return
        appendOutput(window.sessionId, "\u001B[32mClosed GUI window \"${window.title}\" (exit code 0)\u001B[0m\n")
        _state.update { it.copy(activeTkWindow = null) }
        onProcessExited(window.sessionId, 0)
    }

    private fun appendOutput(sessionId: String, chunk: String) {
        val maxLines = _state.value.preferences.maxScrollbackLines
        _state.update { app ->
            app.copy(
                terminalSessions = app.terminalSessions.map { session ->
                    if (session.id == sessionId) {
                        session.copy(
                            scrollbackLines = TerminalDomain.appendToScrollback(
                                buffer = session.scrollbackLines,
                                incomingChunk = chunk,
                                maxLines = maxLines,
                            ),
                        )
                    } else {
                        session
                    }
                },
            )
        }
    }

    // HIT_BREAKPOINT
    private fun onHitBreakpoint(event: PtyEvent.BreakpointHit) {
        val topLine = event.callStack.firstOrNull()?.line
        _state.update { app ->
            app.copy(
                terminalSessions = app.terminalSessions.map { session ->
                    if (session.id == event.sessionId) {
                        session.copy(status = SessionStatus.PAUSED_ON_BREAKPOINT)
                    } else {
                        session
                    }
                },
                openTabs = app.openTabs.map { tab ->
                    val matchPath = event.callStack.firstOrNull()?.filePath
                    if (tab.filePath == matchPath) tab.copy(activeDebugLine = topLine) else tab
                },
                debugState = DebugState(
                    activeSessionId = event.sessionId,
                    callStack = event.callStack,
                    activeFrameIndex = event.callStack.firstOrNull()?.frameIndex ?: 0,
                    variables = event.variables,
                    lastError = event.lastError,
                ),
            )
        }
    }

    // DEBUG_CONTINUE / STEP
    fun sendDebugCommand(command: String) {
        val sessionId = _state.value.debugState.activeSessionId ?: return
        viewModelScope.launch {
            ptyProcess.sendDebugCommand(sessionId, command)
            if (command == "Continue" || command == "Stop") {
                _state.update { app ->
                    app.copy(
                        terminalSessions = app.terminalSessions.map { session ->
                            if (session.id == sessionId) {
                                session.copy(
                                    status = if (command == "Stop") SessionStatus.STOPPING else SessionStatus.RUNNING,
                                )
                            } else {
                                session
                            }
                        },
                        openTabs = app.openTabs.map { it.copy(activeDebugLine = null) },
                    )
                }
            }
            emitMessage("Debugger command: $command")
        }
    }

    fun selectDebugFrame(frameIndex: Int) {
        _state.update { app ->
            app.copy(debugState = app.debugState.copy(activeFrameIndex = frameIndex))
        }
    }

    // SEND_SIGNAL
    fun sendSignal(sessionId: String, signal: SignalType) {
        viewModelScope.launch {
            ptyProcess.sendSignal(sessionId, signal)
            if (signal == SignalType.SIGKILL || signal == SignalType.SIGTERM) {
                onProcessExited(sessionId, 137)
            }
            emitMessage("Sent ${signal.name}")
        }
    }

    // PROCESS_EXITED
    private fun onProcessExited(sessionId: String, exitCode: Int) {
        _state.update { app ->
            app.copy(
                terminalSessions = app.terminalSessions.map { session ->
                    if (session.id == sessionId) {
                        session.copy(
                            status = if (exitCode == 0) SessionStatus.EXITED else SessionStatus.FAILED,
                            exitCode = exitCode,
                            endedAt = System.currentTimeMillis(),
                        )
                    } else {
                        session
                    }
                },
            )
        }
    }

    // PLOT_CAPTURED
    private fun onPlotCaptured(plot: CapturedPlot) {
        _state.update { app ->
            app.copy(
                capturedPlots = listOf(plot) + app.capturedPlots,
                activePlotId = plot.id,
            )
        }
        emitMessage("Captured plot ${plot.title}")
    }

    fun selectPlot(plotId: String) {
        _state.update { it.copy(activePlotId = plotId) }
    }

    fun selectSession(sessionId: String) {
        _state.update { it.copy(activeSessionId = sessionId) }
    }

    fun sendStdin(sessionId: String, input: String) {
        viewModelScope.launch {
            _state.update { app ->
                app.copy(
                    terminalSessions = app.terminalSessions.map { session ->
                        if (session.id == sessionId) {
                            val updatedHistory = (session.commandHistory + input).takeLast(500)
                            session.copy(
                                status = SessionStatus.RUNNING,
                                commandHistory = updatedHistory,
                                historyIndex = updatedHistory.lastIndex,
                            )
                        } else {
                            session
                        }
                    },
                )
            }
            ptyProcess.writeStdin(sessionId, input)
        }
    }

    fun clearSession(sessionId: String) {
        _state.update { app ->
            app.copy(
                terminalSessions = app.terminalSessions.map { session ->
                    if (session.id == sessionId) session.copy(scrollbackLines = emptyList()) else session
                },
            )
        }
    }

    fun newReplSession() {
        val sessionId = "repl_${sessionCounter}"
        val session = TerminalSession(
            id = sessionId,
            title = "REPL ${sessionCounter++}",
            mode = ExecutionMode.REPL,
            status = SessionStatus.IDLE,
            scrollbackLines = emptyList(),
        )
        _state.update { app ->
            app.copy(
                terminalSessions = app.terminalSessions + session,
                activeSessionId = sessionId,
            )
        }
        viewModelScope.launch {
            collectPtyStream(sessionId, ExecutionMode.REPL, null, null, emptyList())
        }
        emitMessage("Opened ${session.title}")
    }

    // Workspace CRUD
    fun createNode(rawName: String, isFolder: Boolean) {
        val siblings = _state.value.nodes.values.map { it.name }
        when (val validation = WorkspaceDomain.validateFileName(rawName, siblings)) {
            is FileNameValidationResult.Invalid -> {
                emitMessage(validation.message)
                return
            }
            FileNameValidationResult.Valid -> Unit
        }
        val path = "${_state.value.workspaceRoot}/$rawName"
        viewModelScope.launch {
            val created = if (isFolder) {
                fileStorage.createDirectory(path)
            } else {
                val initial = if (rawName.endsWith(".py")) {
                    "# $rawName\n\ndef main() -> None:\n    pass\n"
                } else {
                    ""
                }
                fileStorage.writeText(path, initial)
            }
            _state.update { app ->
                app.copy(nodes = app.nodes + (created.path to created))
            }
            if (!isFolder) openFile(created.path)
            emitMessage(if (isFolder) "Created folder $rawName" else "Created $rawName")
        }
    }

    fun renameNode(oldPath: String, newName: String) {
        val siblings = _state.value.nodes.values
            .filterNot { it.path == oldPath }
            .map { it.name }
        when (val validation = WorkspaceDomain.validateFileName(newName, siblings)) {
            is FileNameValidationResult.Invalid -> {
                emitMessage(validation.message)
                return
            }
            FileNameValidationResult.Valid -> Unit
        }
        viewModelScope.launch {
            val updated = fileStorage.renameNode(oldPath, newName)
            _state.update { app ->
                app.copy(
                    nodes = (app.nodes - oldPath) + (updated.path to updated),
                    openTabs = app.openTabs.map { tab ->
                        if (tab.filePath == oldPath) {
                            tab.copy(fileName = updated.name, filePath = updated.path)
                        } else {
                            tab
                        }
                    },
                )
            }
            emitMessage("Renamed to $newName")
        }
    }

    fun duplicateNode(path: String) {
        viewModelScope.launch {
            val copy = fileStorage.duplicateNode(path)
            _state.update { app ->
                app.copy(nodes = app.nodes + (copy.path to copy))
            }
            emitMessage("Duplicated as ${copy.name}")
        }
    }

    fun deleteNode(path: String) {
        viewModelScope.launch {
            val name = _state.value.nodes[path]?.name ?: path.substringAfterLast('/')
            fileStorage.deleteNode(path)
            _state.update { app ->
                val remainingTabs = app.openTabs.filterNot { it.filePath == path }
                app.copy(
                    nodes = app.nodes - path,
                    openTabs = remainingTabs,
                    activeTabId = if (remainingTabs.any { it.id == app.activeTabId }) {
                        app.activeTabId
                    } else {
                        remainingTabs.firstOrNull()?.id
                    },
                )
            }
            emitMessage("Removed $name")
        }
    }

    fun createStarterProject() {
        createNode("main.py", isFolder = false)
    }

    // Packages & online registry lookup
    fun lookupOnlinePackage(rawQuery: String) {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) {
            _onlineCandidate.value = null
            _onlineLookupError.value = null
            return
        }
        val normalized = PackageDomain.normalizePackageName(trimmed)
        if (!PackageDomain.isValidPackageName(normalized)) {
            _onlineCandidate.value = null
            _onlineLookupError.value = "Enter a valid package name (letters, digits, hyphens)."
            return
        }
        viewModelScope.launch {
            _onlineLookupLoading.value = true
            _onlineLookupError.value = null
            val result = packageIndex.lookupOnline(normalized)
            _onlineLookupLoading.value = false
            result.fold(
                onSuccess = { info ->
                    val alreadyInstalled = _state.value.installedPackages.any {
                        it.normalizedName == info.normalizedName
                    }
                    _onlineCandidate.value = OnlinePackageCandidate(
                        normalizedName = info.normalizedName,
                        version = info.version,
                        summary = info.summary,
                        wheelKind = if (info.requiresNativeWheel) {
                            UiPackageWheelKind.NATIVE_WHEEL
                        } else {
                            UiPackageWheelKind.PURE_PYTHON
                        },
                        dependencies = info.dependencies,
                        isInstalled = alreadyInstalled,
                    )
                },
                onFailure = { err ->
                    _onlineCandidate.value = null
                    _onlineLookupError.value = err.message ?: "Offline — you can still queue install directly."
                },
            )
        }
    }

    fun clearOnlineLookup() {
        _onlineCandidate.value = null
        _onlineLookupError.value = null
    }

    fun installAllMissingRequirements() {
        val missing = _requirementsMissing.value
        if (missing.isEmpty()) return
        val sessionId = "pip_${sessionCounter++}"
        val session = TerminalSession(
            id = sessionId,
            title = "pip: requirements".take(64),
            mode = ExecutionMode.PIP_TASK,
            status = SessionStatus.RUNNING,
            startedAt = System.currentTimeMillis(),
        )
        _state.update { app ->
            app.copy(
                terminalSessions = app.terminalSessions + session,
                activeSessionId = sessionId,
            )
        }
        viewModelScope.launch {
            val reqPath = "${_state.value.workspaceRoot}/requirements.txt"
            val reqText = fileStorage.readText(reqPath)
            val pins = PackageDomain.parseRequirementsTxt(reqText).toMap()
            for (pkgName in missing) {
                val installed = packageIndex.installPackage(pkgName, pins[pkgName]) { logChunk ->
                    appendOutput(sessionId, logChunk)
                }
                _state.update { app ->
                    val without = app.installedPackages.filterNot { it.normalizedName == installed.normalizedName }
                    app.copy(installedPackages = without + installed)
                }
            }
            refreshMissingRequirements()
            onProcessExited(sessionId, 0)
            emitMessage("Installed ${missing.size} requirement(s)")
        }
    }

    private suspend fun refreshMissingRequirements() {
        val reqPath = "${_state.value.workspaceRoot}/requirements.txt"
        val reqText = fileStorage.readText(reqPath)
        val parsed = PackageDomain.parseRequirementsTxt(reqText).map { it.first }
        _requirementsMissing.value = PackageDomain.findMissingPackages(parsed, _state.value.installedPackages)
    }

    fun installPackage(rawName: String, versionPin: String?) {
        val normalized = PackageDomain.normalizePackageName(rawName)
        val conflict = PackageDomain.checkConflicts(_state.value.installedPackages, normalized, versionPin)
        if (conflict != null) {
            emitMessage(conflict)
            return
        }
        val sessionId = "pip_${sessionCounter++}"
        val session = TerminalSession(
            id = sessionId,
            title = "pip: $normalized".take(64),
            mode = ExecutionMode.PIP_TASK,
            status = SessionStatus.RUNNING,
            startedAt = System.currentTimeMillis(),
        )
        _state.update { app ->
            app.copy(
                terminalSessions = app.terminalSessions + session,
                activeSessionId = sessionId,
            )
        }
        viewModelScope.launch {
            val installed = packageIndex.installPackage(normalized, versionPin) { logChunk ->
                appendOutput(sessionId, logChunk)
            }
            _state.update { app ->
                val without = app.installedPackages.filterNot { it.normalizedName == installed.normalizedName }
                app.copy(installedPackages = without + installed)
            }
            _onlineCandidate.value?.let { candidate ->
                if (candidate.normalizedName == installed.normalizedName) {
                    _onlineCandidate.value = candidate.copy(isInstalled = true)
                }
            }
            refreshMissingRequirements()
            onProcessExited(sessionId, 0)
            emitMessage("Installed ${installed.normalizedName} ${installed.version}")
        }
    }

    fun installPreset(presetId: String) {
        val preset = PackageDomain.CURATED_PRESETS.firstOrNull { it.id == presetId } ?: return
        viewModelScope.launch {
            val existing = _state.value.installedPackages.map { it.normalizedName }.toSet()
            val added = preset.packages
                .filterNot { PackageDomain.normalizePackageName(it) in existing }
                .map { pkg ->
                    packageIndex.installPackage(pkg, null) {}
                }
            _state.update { app ->
                app.copy(installedPackages = app.installedPackages + added)
            }
            refreshMissingRequirements()
            emitMessage("Installed ${preset.title} preset")
        }
    }

    fun togglePinPackage(normalizedName: String) {
        val current = _state.value.installedPackages.firstOrNull { it.normalizedName == normalizedName } ?: return
        viewModelScope.launch {
            val updated = packageIndex.setPinned(normalizedName, !current.isPinned) ?: return@launch
            _state.update { app ->
                app.copy(
                    installedPackages = app.installedPackages.map {
                        if (it.normalizedName == normalizedName) updated else it
                    },
                )
            }
            emitMessage("${updated.normalizedName} pin updated")
        }
    }

    fun uninstallPackage(normalizedName: String) {
        viewModelScope.launch {
            packageIndex.uninstallPackage(normalizedName)
            _state.update { app ->
                app.copy(
                    installedPackages = app.installedPackages.filterNot { it.normalizedName == normalizedName },
                )
            }
            _onlineCandidate.value?.let { candidate ->
                if (candidate.normalizedName == normalizedName) {
                    _onlineCandidate.value = candidate.copy(isInstalled = false)
                }
            }
            refreshMissingRequirements()
            emitMessage("Removed $normalizedName")
        }
    }

    // Search, sort, hidden files, preferences, portability
    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun setSortMode(mode: UiWorkspaceSortMode) {
        val key = mode.toSortKey()
        updatePreferences(_state.value.preferences.copy(sortKey = key))
    }

    fun toggleShowHiddenFiles() {
        val prefs = _state.value.preferences
        updatePreferences(prefs.copy(showHiddenFiles = !prefs.showHiddenFiles))
    }

    fun updateUiPreferences(uiPrefs: UiEditorPreferences) {
        val domainPrefs = EditorPreferences(
            indentSpaces = if (uiPrefs.indentSpaces in setOf(2, 4, 8)) uiPrefs.indentSpaces else 4,
            useTabs = uiPrefs.useTabs,
            fontSizePt = uiPrefs.fontSizePt.coerceIn(10, 32),
            themeId = uiPrefs.themeId,
            fontFamily = uiPrefs.fontFamilyId,
            showLineNumbers = uiPrefs.showLineNumbers,
            wordWrap = uiPrefs.wordWrap,
            maxScrollbackLines = uiPrefs.maxScrollbackLines.coerceIn(500, 50_000),
            sortKey = uiPrefs.defaultSortMode.toSortKey(),
            showHiddenFiles = uiPrefs.defaultShowHidden,
        )
        updatePreferences(domainPrefs)
    }

    private fun updatePreferences(prefs: EditorPreferences) {
        _state.update { it.copy(preferences = prefs) }
        viewModelScope.launch { preferencesStore.save(prefs) }
    }

    fun switchProjectRoot() {
        val nextRoot = if (_state.value.workspaceRoot == "/home/projects") {
            "/home/sandbox"
        } else {
            "/home/projects"
        }
        _state.update { it.copy(workspaceRoot = nextRoot) }
        emitMessage("Active root set to $nextRoot")
    }

    fun exportWorkspace() {
        viewModelScope.launch {
            val manifest = backupArchive.exportWorkspace(
                projectName = _state.value.workspaceRoot.substringAfterLast('/'),
                nodes = _state.value.nodes.values,
                dependencies = _state.value.installedPackages,
            )
            emitMessage("Exported manifest v${manifest.schemaVersion} (${manifest.checksumSha256.take(8)}…)")
        }
    }

    fun validateSampleArchiveImport(onError: (String) -> Unit) {
        viewModelScope.launch {
            val invalidManifest = WorkspaceManifest(
                schemaVersion = 99,
                exportedAt = System.currentTimeMillis(),
                projectName = "archive",
                entryPoint = "main.py",
                dependencies = emptyList(),
                checksumSha256 = "0000",
            )
            val result = backupArchive.importWorkspace(invalidManifest, "corrupt".toByteArray())
            result.exceptionOrNull()?.message?.let(onError)
        }
    }

    private suspend fun saveTabInternal(tab: EditorTab) {
        val savedNode = fileStorage.writeText(tab.filePath, tab.content)
        _state.update { app ->
            app.copy(
                nodes = app.nodes + (savedNode.path to savedNode),
                openTabs = app.openTabs.map { current ->
                    if (current.id == tab.id) current.copy(savedContent = tab.content) else current
                },
            )
        }
    }

    private fun emitMessage(message: String) {
        _messages.tryEmit(message)
    }
}

// Pure mappers bridging domain models <-> Stage 3/4 UI models
private val timeFormatter = SimpleDateFormat("MMM d", Locale.getDefault())

private fun WorkspaceNode.toUiNode(): UiWorkspaceNode {
    val uiType = when {
        type == FileNodeType.DIRECTORY -> UiWorkspaceNodeType.DIRECTORY
        name.startsWith(".env") -> UiWorkspaceNodeType.ENV
        name.endsWith(".py") -> UiWorkspaceNodeType.PYTHON
        name.endsWith(".json") -> UiWorkspaceNodeType.JSON
        name.endsWith(".csv") -> UiWorkspaceNodeType.CSV
        name.endsWith(".md") -> UiWorkspaceNodeType.MARKDOWN
        name.endsWith(".zip") || name.endsWith(".whl") -> UiWorkspaceNodeType.ARCHIVE
        else -> UiWorkspaceNodeType.TEXT
    }
    return UiWorkspaceNode(
        id = id,
        name = name,
        path = path,
        type = uiType,
        sizeBytes = sizeBytes,
        modifiedEpochMs = modifiedAt,
        modifiedLabel = if (modifiedAt > 0L) timeFormatter.format(Date(modifiedAt)) else "Now",
        isHidden = isHidden,
    )
}

private fun EditorTab.toUiTab(): UiEditorTab {
    val lang = when {
        fileName.endsWith(".py") -> UiWorkspaceNodeType.PYTHON
        fileName.endsWith(".json") -> UiWorkspaceNodeType.JSON
        fileName.startsWith(".env") -> UiWorkspaceNodeType.ENV
        else -> UiWorkspaceNodeType.TEXT
    }
    return UiEditorTab(
        id = id,
        fileName = fileName,
        filePath = filePath,
        content = content,
        language = lang,
        isDirty = isDirty,
        breakpoints = breakpoints.filter { it.enabled }.map { it.line }.toSet(),
        activeDebugLine = activeDebugLine,
    )
}

private fun TerminalSession.toUiSession(hasGuiWindow: Boolean = false): UiTerminalSession {
    val uiMode = when (mode) {
        ExecutionMode.SCRIPT -> UiExecutionMode.SCRIPT
        ExecutionMode.REPL -> UiExecutionMode.REPL
        ExecutionMode.SHELL -> UiExecutionMode.SHELL
        ExecutionMode.DEBUG -> UiExecutionMode.DEBUG
        ExecutionMode.PIP_TASK -> UiExecutionMode.PIP_TASK
    }
    val uiStatus = when (status) {
        SessionStatus.IDLE -> UiSessionStatus.IDLE
        SessionStatus.STARTING -> UiSessionStatus.STARTING
        SessionStatus.RUNNING -> UiSessionStatus.RUNNING
        SessionStatus.PAUSED_ON_BREAKPOINT -> UiSessionStatus.PAUSED_ON_BREAKPOINT
        SessionStatus.STOPPING -> UiSessionStatus.STOPPING
        SessionStatus.EXITED -> UiSessionStatus.EXITED
        SessionStatus.FAILED -> UiSessionStatus.FAILED
    }
    return UiTerminalSession(
        id = id,
        title = title,
        mode = uiMode,
        status = uiStatus,
        lines = scrollbackLines.mapIndexed { index, text ->
            val style = when {
                text.startsWith("$ ") || text.startsWith(">>>") -> UiTerminalLineStyle.PROMPT
                text.contains("Paused at") || text.contains("[debug]") -> UiTerminalLineStyle.DEBUG
                text.contains("[auto-install]") -> UiTerminalLineStyle.WARNING
                text.contains("error", ignoreCase = true) -> UiTerminalLineStyle.STDERR
                text.contains("Successfully") || text.contains("exit code 0") -> UiTerminalLineStyle.SUCCESS
                else -> UiTerminalLineStyle.STDOUT
            }
            UiTerminalLine(id = index.toLong(), text = text, style = style)
        },
        exitCode = exitCode,
        hasGuiWindow = hasGuiWindow,
    )
}

private fun com.kernel.ide.domain.model.InstalledPackage.toUiPackage(): UiInstalledPackage {
    val kind = when (source) {
        PackageSource.PYPI_PURE -> UiPackageWheelKind.PURE_PYTHON
        PackageSource.CUSTOM_NATIVE_WHEEL -> UiPackageWheelKind.NATIVE_WHEEL
        PackageSource.LOCAL_WHEEL -> UiPackageWheelKind.LOCAL_WHEEL
    }
    return UiInstalledPackage(
        id = normalizedName,
        name = normalizedName,
        version = version,
        wheelKind = kind,
        dependencyCount = dependencies.size,
        isPinned = isPinned,
    )
}

private fun CapturedPlot.toUiPlot(): UiCapturedPlot = UiCapturedPlot(
    id = id,
    title = title,
    mimeType = mimeType,
    sizeBytes = byteLength,
    sessionOrigin = sessionOrigin,
    points = previewPoints,
)

private fun EditorPreferences.toUiPreferences(): UiEditorPreferences = UiEditorPreferences(
    indentSpaces = indentSpaces,
    useTabs = useTabs,
    fontSizePt = fontSizePt,
    themeId = themeId,
    fontFamilyId = fontFamily,
    showLineNumbers = showLineNumbers,
    wordWrap = wordWrap,
    maxScrollbackLines = maxScrollbackLines,
    defaultSortMode = when (sortKey) {
        SortKey.NAME -> UiWorkspaceSortMode.NAME
        SortKey.MODIFIED_AT -> UiWorkspaceSortMode.MODIFIED
        SortKey.SIZE_BYTES -> UiWorkspaceSortMode.SIZE
        SortKey.TYPE -> UiWorkspaceSortMode.TYPE
    },
    defaultShowHidden = showHiddenFiles,
)

private fun UiWorkspaceSortMode.toSortKey(): SortKey = when (this) {
    UiWorkspaceSortMode.NAME -> SortKey.NAME
    UiWorkspaceSortMode.MODIFIED -> SortKey.MODIFIED_AT
    UiWorkspaceSortMode.SIZE -> SortKey.SIZE_BYTES
    UiWorkspaceSortMode.TYPE -> SortKey.TYPE
}
