package com.kernel.ide.domain.model

import com.kernel.ide.domain.core.TkinterDomain

/**
 * Execution context for an active terminal or runtime session.
 */
enum class ExecutionMode {
    SCRIPT,
    REPL,
    SHELL,
    DEBUG,
    PIP_TASK,
}

/**
 * Live lifecycle state of a terminal or debugger process.
 */
enum class SessionStatus {
    IDLE,
    STARTING,
    RUNNING,
    PAUSED_ON_BREAKPOINT,
    STOPPING,
    EXITED,
    FAILED,
}

/**
 * Workspace entry type classification.
 */
enum class FileNodeType {
    FILE,
    DIRECTORY,
}

/**
 * Origin / packaging format for installed libraries.
 */
enum class PackageSource {
    PYPI_PURE,
    CUSTOM_NATIVE_WHEEL,
    LOCAL_WHEEL,
}

/**
 * Default sort strategy for workspace entries.
 */
enum class SortKey {
    NAME,
    MODIFIED_AT,
    SIZE_BYTES,
    TYPE,
}

/**
 * POSIX/control signals sent to interactive terminal processes.
 */
enum class SignalType(val controlByte: Byte? = null) {
    SIGINT(0x03),
    SIGTERM(null),
    SIGKILL(null),
    EOF(0x04),
}

/**
 * Scope filter for watched variables during paused breakpoint debugging.
 */
enum class VariableScope {
    LOCAL,
    GLOBAL,
}

/**
 * Schema-v1 workspace file or directory metadata node.
 */
data class WorkspaceNode(
    val id: String,
    val name: String,
    val path: String,
    val parentPath: String,
    val type: FileNodeType,
    val sizeBytes: Long = 0L,
    val modifiedAt: Long = 0L,
    val isHidden: Boolean = name.startsWith("."),
)

/**
 * Immutable editor buffer snapshot used inside undo/redo stacks (max depth 100).
 */
data class HistorySnapshot(
    val content: String,
    val cursorOffset: Int = content.length,
    val timestampMs: Long = 0L,
)

/**
 * Debugger breakpoint bound to a 1-indexed line number.
 */
data class Breakpoint(
    val line: Int,
    val condition: String? = null,
    val enabled: Boolean = true,
) {
    init {
        require(line >= 1) { "Breakpoint line must be >= 1" }
    }
}

/**
 * Schema-v1 open editor tab buffer with bounded undo/redo history.
 */
data class EditorTab(
    val id: String,
    val nodeId: String,
    val fileName: String,
    val filePath: String,
    val content: String,
    val savedContent: String = content,
    val undoStack: List<HistorySnapshot> = emptyList(),
    val redoStack: List<HistorySnapshot> = emptyList(),
    val breakpoints: List<Breakpoint> = emptyList(),
    val scrollOffsetLine: Int = 0,
    val activeDebugLine: Int? = null,
) {
    val isDirty: Boolean get() = content != savedContent
}

/**
 * Schema-v1 terminal/REPL/debug session record.
 */
data class TerminalSession(
    val id: String,
    val title: String,
    val mode: ExecutionMode,
    val status: SessionStatus,
    val commandHistory: List<String> = emptyList(),
    val historyIndex: Int = -1,
    val scrollbackLines: List<String> = emptyList(),
    val activeScriptPath: String? = null,
    val exitCode: Int? = null,
    val startedAt: Long? = null,
    val endedAt: Long? = null,
) {
    init {
        require(title.length in 1..64) { "Session title must be 1..64 characters" }
    }
}

/**
 * Single frame on the debugger call stack.
 */
data class StackFrame(
    val frameIndex: Int,
    val functionName: String,
    val filePath: String,
    val line: Int,
)

/**
 * Watched variable entry truncated at 512 chars for predictable rendering.
 */
data class DebugVariable(
    val name: String,
    val type: String,
    val valuePreview: String,
    val scope: VariableScope,
)

/**
 * Active debugger inspection snapshot.
 */
data class DebugState(
    val activeSessionId: String? = null,
    val callStack: List<StackFrame> = emptyList(),
    val activeFrameIndex: Int = 0,
    val variables: List<DebugVariable> = emptyList(),
    val lastError: String? = null,
)

/**
 * Installed package normalized according to PEP 503.
 */
data class InstalledPackage(
    val normalizedName: String,
    val version: String,
    val source: PackageSource,
    val requiresNativeBinary: Boolean = source == PackageSource.CUSTOM_NATIVE_WHEEL,
    val dependencies: List<String> = emptyList(),
    val sizeBytes: Long = 0L,
    val isPinned: Boolean = false,
)

/**
 * Captured inline headless graphics artifact (PNG or SVG).
 */
data class CapturedPlot(
    val id: String,
    val title: String,
    val mimeType: String,
    val byteLength: Long,
    val payloadRef: String,
    val createdAt: Long,
    val sessionOrigin: String = "REPL",
    val previewPoints: List<Float> = emptyList(),
)

/**
 * User preferences schema v1.
 */
data class EditorPreferences(
    val indentSpaces: Int = 4,
    val useTabs: Boolean = false,
    val fontSizePt: Int = 14,
    val themeId: String = "one-dark",
    val fontFamily: String = "jetbrains-mono",
    val showLineNumbers: Boolean = true,
    val wordWrap: Boolean = false,
    val maxScrollbackLines: Int = 10_000,
    val sortKey: SortKey = SortKey.NAME,
    val showHiddenFiles: Boolean = false,
) {
    init {
        require(indentSpaces in setOf(2, 4, 8)) { "indentSpaces must be 2, 4, or 8" }
        require(fontSizePt in 10..32) { "fontSizePt must be 10..32" }
        require(maxScrollbackLines in 500..50_000) { "maxScrollbackLines must be 500..50000" }
    }
}

/**
 * Exported backup archive manifest schema v1.
 */
data class WorkspaceManifest(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAt: Long,
    val projectName: String,
    val entryPoint: String,
    val dependencies: List<String>,
    val checksumSha256: String,
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

/**
 * Single source of truth representing the entire Kernel IDE state (schemaVersion = 1).
 */
data class AppState(
    val runtimeReady: Boolean = false,
    val isBootstrapping: Boolean = true,
    val isLoadingWorkspace: Boolean = true,
    val isLoadingPackages: Boolean = true,
    val runtimeError: String? = null,
    val workspaceRoot: String = "/home/projects",
    val nodes: Map<String, WorkspaceNode> = emptyMap(),
    val openTabs: List<EditorTab> = emptyList(),
    val activeTabId: String? = null,
    val terminalSessions: List<TerminalSession> = emptyList(),
    val activeSessionId: String? = null,
    val debugState: DebugState = DebugState(),
    val installedPackages: List<InstalledPackage> = emptyList(),
    val capturedPlots: List<CapturedPlot> = emptyList(),
    val activePlotId: String? = null,
    val activeTkWindow: TkinterDomain.TkWindowSpec? = null,
    val preferences: EditorPreferences = EditorPreferences(),
    val searchQuery: String = "",
    val lastError: String? = null,
    val schemaVersion: Int = 1,
)
