package com.kernel.ide.data.ports

import com.kernel.ide.data.remote.OnlinePackageInfo
import com.kernel.ide.domain.core.TkinterDomain
import com.kernel.ide.domain.model.Breakpoint
import com.kernel.ide.domain.model.CapturedPlot
import com.kernel.ide.domain.model.DebugVariable
import com.kernel.ide.domain.model.EditorPreferences
import com.kernel.ide.domain.model.ExecutionMode
import com.kernel.ide.domain.model.InstalledPackage
import com.kernel.ide.domain.model.SignalType
import com.kernel.ide.domain.model.StackFrame
import com.kernel.ide.domain.model.WorkspaceManifest
import com.kernel.ide.domain.model.WorkspaceNode
import kotlinx.coroutines.flow.Flow

/**
 * Typed output events emitted by an interactive PTY runtime adapter.
 */
sealed interface PtyEvent {
    data class Output(val sessionId: String, val chunk: String) : PtyEvent
    data class BreakpointHit(
        val sessionId: String,
        val callStack: List<StackFrame>,
        val variables: List<DebugVariable>,
        val lastError: String? = null,
    ) : PtyEvent
    data class PlotCaptured(val sessionId: String, val plot: CapturedPlot) : PtyEvent
    data class GuiLaunched(val sessionId: String, val window: TkinterDomain.TkWindowSpec) : PtyEvent
    data class Exited(val sessionId: String, val exitCode: Int) : PtyEvent
}

/**
 * Boundary port for workspace file storage operations.
 */
interface FileStoragePort {
    suspend fun listNodes(rootPath: String): List<WorkspaceNode>
    suspend fun readText(path: String): String
    suspend fun writeText(path: String, content: String): WorkspaceNode
    suspend fun createDirectory(path: String): WorkspaceNode
    suspend fun renameNode(oldPath: String, newName: String): WorkspaceNode
    suspend fun duplicateNode(path: String): WorkspaceNode
    suspend fun deleteNode(path: String)
}

/**
 * Boundary port for spawning and controlling runtime/PTY sessions.
 */
interface PtyProcessPort {
    suspend fun bootstrapRuntime(): Result<Unit>
    fun launchSession(
        sessionId: String,
        mode: ExecutionMode,
        scriptPath: String?,
        scriptContent: String?,
        breakpoints: List<Breakpoint>,
    ): Flow<PtyEvent>

    suspend fun writeStdin(sessionId: String, input: String)
    suspend fun sendSignal(sessionId: String, signal: SignalType)
    suspend fun sendDebugCommand(sessionId: String, command: String)
}

/**
 * Boundary port for package index inspection and install/uninstall tasks.
 */
interface PackageIndexPort {
    suspend fun listInstalled(): List<InstalledPackage>
    suspend fun lookupOnline(rawName: String): Result<OnlinePackageInfo> =
        Result.failure(UnsupportedOperationException("Online package lookup unavailable"))

    suspend fun installPackage(
        rawName: String,
        versionPin: String?,
        onLog: suspend (String) -> Unit,
    ): InstalledPackage

    suspend fun uninstallPackage(normalizedName: String)
    suspend fun setPinned(normalizedName: String, pinned: Boolean): InstalledPackage?
}

/**
 * Boundary port for atomic backup archive export and manifest-verified import.
 */
interface BackupArchivePort {
    suspend fun exportWorkspace(
        projectName: String,
        nodes: Collection<WorkspaceNode>,
        dependencies: List<InstalledPackage>,
    ): WorkspaceManifest

    suspend fun importWorkspace(
        manifest: WorkspaceManifest,
        archiveBytes: ByteArray,
    ): Result<WorkspaceManifest>
}

/**
 * Boundary port for persistent editor/terminal/workspace preferences.
 */
interface PreferencesStorePort {
    suspend fun load(): EditorPreferences
    suspend fun save(preferences: EditorPreferences)
}
