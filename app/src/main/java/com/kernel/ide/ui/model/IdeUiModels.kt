package com.kernel.ide.ui.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R

/**
 * Sorting strategy for the Workspace file list.
 */
enum class WorkspaceSortMode(@StringRes val labelRes: Int) {
    NAME(R.string.workspace_sort_name),
    MODIFIED(R.string.workspace_sort_modified),
    SIZE(R.string.workspace_sort_size),
    TYPE(R.string.workspace_sort_type),
}

/**
 * Visual classification for workspace files and directories.
 */
enum class WorkspaceNodeType {
    DIRECTORY,
    PYTHON,
    JSON,
    CSV,
    MARKDOWN,
    ENV,
    TEXT,
    ARCHIVE,
    OTHER,
}

/**
 * Single file or folder node inside the offline workspace sandbox.
 */
@Immutable
data class WorkspaceNode(
    val id: String,
    val name: String,
    val path: String,
    val type: WorkspaceNodeType,
    val sizeBytes: Long,
    val modifiedEpochMs: Long,
    val modifiedLabel: String,
    val isHidden: Boolean = name.startsWith("."),
    val lineCount: Int = 0,
) {
    val isDirectory: Boolean get() = type == WorkspaceNodeType.DIRECTORY
}

/**
 * Quick actions exposed by the Workspace Squircle Speed Dial FAB.
 */
enum class SpeedDialAction(@StringRes val labelRes: Int) {
    NEW_SCRIPT(R.string.fab_action_new_script),
    NEW_FOLDER(R.string.fab_action_new_folder),
    LAUNCH_REPL(R.string.fab_action_launch_repl),
    INSTALL_PACKAGE(R.string.fab_action_install_package),
    IMPORT_BACKUP(R.string.fab_action_import_backup),
}

/**
 * Open file buffer displayed inside the multi-tab EditorScreen.
 */
@Immutable
data class EditorTab(
    val id: String,
    val fileName: String,
    val filePath: String,
    val content: String,
    val language: WorkspaceNodeType = WorkspaceNodeType.PYTHON,
    val isDirty: Boolean = false,
    val breakpoints: Set<Int> = emptySet(),
    val activeDebugLine: Int? = null,
)

/**
 * Runtime execution context for a terminal session tab.
 */
enum class ExecutionMode(@StringRes val badgeRes: Int) {
    SCRIPT(R.string.terminal_mode_script),
    REPL(R.string.terminal_mode_repl),
    SHELL(R.string.terminal_mode_shell),
    DEBUG(R.string.terminal_mode_debug),
    PIP_TASK(R.string.terminal_mode_pip),
}

/**
 * Live lifecycle status displayed as a tonal pill on each terminal session.
 */
enum class SessionStatus(@StringRes val labelRes: Int) {
    IDLE(R.string.terminal_status_idle),
    STARTING(R.string.terminal_status_starting),
    RUNNING(R.string.terminal_status_running),
    PAUSED_ON_BREAKPOINT(R.string.terminal_status_paused),
    STOPPING(R.string.terminal_status_stopping),
    EXITED(R.string.terminal_status_exited),
    FAILED(R.string.terminal_status_failed),
}

/**
 * Semantic styling category for ANSI/VT100 console scrollback lines.
 */
enum class TerminalLineStyle {
    DEFAULT,
    STDOUT,
    STDERR,
    PROMPT,
    SYSTEM,
    SUCCESS,
    WARNING,
    DEBUG,
}

@Immutable
data class TerminalLine(
    val id: Long,
    val text: String,
    val style: TerminalLineStyle = TerminalLineStyle.DEFAULT,
)

@Immutable
data class TerminalSession(
    val id: String,
    val title: String,
    val mode: ExecutionMode,
    val status: SessionStatus,
    val lines: List<TerminalLine>,
    val exitCode: Int? = null,
    val hasGuiWindow: Boolean = false,
)

/**
 * Distribution type badge for offline-installed packages.
 */
enum class PackageWheelKind(@StringRes val badgeRes: Int) {
    PURE_PYTHON(R.string.packages_wheel_pure),
    NATIVE_WHEEL(R.string.packages_wheel_native),
    LOCAL_WHEEL(R.string.packages_wheel_local),
}

@Immutable
data class InstalledPackage(
    val id: String,
    val name: String,
    val version: String,
    val wheelKind: PackageWheelKind,
    val dependencyCount: Int,
    val isPinned: Boolean = false,
)

@Immutable
data class PackagePreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val packages: List<String>,
)

@Immutable
data class OnlinePackageCandidate(
    val normalizedName: String,
    val version: String,
    val summary: String,
    val wheelKind: PackageWheelKind,
    val dependencies: List<String>,
    val isInstalled: Boolean,
)

/**
 * Inline headless graphic artifact captured from a script or REPL session.
 */
@Immutable
data class CapturedPlot(
    val id: String,
    val title: String,
    val mimeType: String,
    val sizeBytes: Long,
    val sessionOrigin: String,
    val points: List<Float> = emptyList(),
)

/**
 * Debugger call-stack frame displayed inside DebugInspectorSheet.
 */
@Immutable
data class DebugFrame(
    val frameIndex: Int,
    val functionName: String,
    val filePath: String,
    val lineNumber: Int,
)

/**
 * Watched variable entry displayed inside DebugInspectorSheet.
 */
@Immutable
data class DebugVariable(
    val name: String,
    val typeName: String,
    val valuePreview: String,
    val isLocal: Boolean,
)

/**
 * Snapshot state for the active paused debugger session.
 */
@Immutable
data class DebugSnapshot(
    val sessionTitle: String,
    val callStack: List<DebugFrame>,
    val activeFrameIndex: Int,
    val variables: List<DebugVariable>,
    val lastError: String? = null,
)

/**
 * User-configurable editor, terminal, and workspace preferences.
 */
@Immutable
data class EditorPreferences(
    val indentSpaces: Int = 4,
    val useTabs: Boolean = false,
    val fontSizePt: Int = 14,
    val themeId: String = "one-dark",
    val fontFamilyId: String = "jetbrains-mono",
    val showLineNumbers: Boolean = true,
    val wordWrap: Boolean = false,
    val maxScrollbackLines: Int = 10_000,
    val defaultSortMode: WorkspaceSortMode = WorkspaceSortMode.NAME,
    val defaultShowHidden: Boolean = false,
)

/**
 * Active modal sheet overlay managed by the shell.
 */
enum class ActiveModalSheet {
    PROFILE_SWITCHER,
    PLOT_VIEWER,
    DEBUG_INSPECTOR,
    PREFERENCES,
    TKINTER_GUI,
}

/**
 * Typed dialog requests rendered by WorkspaceDialogs.
 */
sealed interface WorkspaceDialogState {
    data class CreateNode(
        val isFolder: Boolean,
        val siblingNames: Set<String>,
    ) : WorkspaceDialogState

    data class RenameNode(
        val node: WorkspaceNode,
        val siblingNames: Set<String>,
    ) : WorkspaceDialogState

    data class DeleteNode(
        val node: WorkspaceNode,
    ) : WorkspaceDialogState

    data class UnsavedTabClose(
        val tab: EditorTab,
    ) : WorkspaceDialogState

    data class RuntimeRepair(
        val diagnosticMessage: String,
    ) : WorkspaceDialogState

    data class ArchiveImportError(
        val reason: String,
    ) : WorkspaceDialogState

    data class PackageInstallAdvisory(
        val packageName: String,
        val isNativeWheel: Boolean,
        val initialVersionPin: String = "",
    ) : WorkspaceDialogState

    data object AboutKernel : WorkspaceDialogState
}
