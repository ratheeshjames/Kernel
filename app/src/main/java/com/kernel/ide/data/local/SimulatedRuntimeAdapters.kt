package com.kernel.ide.data.local

import com.kernel.ide.data.ports.BackupArchivePort
import com.kernel.ide.data.ports.FileStoragePort
import com.kernel.ide.data.ports.PackageIndexPort
import com.kernel.ide.data.ports.PreferencesStorePort
import com.kernel.ide.data.ports.PtyEvent
import com.kernel.ide.data.ports.PtyProcessPort
import com.kernel.ide.data.remote.OnlinePackageInfo
import com.kernel.ide.data.remote.PyPiRegistryClient
import com.kernel.ide.domain.core.ManifestDomain
import com.kernel.ide.domain.core.ManifestValidationResult
import com.kernel.ide.domain.core.PackageDomain
import com.kernel.ide.domain.core.TerminalDomain
import com.kernel.ide.domain.core.TkinterDomain
import com.kernel.ide.domain.core.WorkspaceDomain
import com.kernel.ide.domain.model.Breakpoint
import com.kernel.ide.domain.model.CapturedPlot
import com.kernel.ide.domain.model.DebugVariable
import com.kernel.ide.domain.model.EditorPreferences
import com.kernel.ide.domain.model.ExecutionMode
import com.kernel.ide.domain.model.FileNodeType
import com.kernel.ide.domain.model.InstalledPackage
import com.kernel.ide.domain.model.PackageSource
import com.kernel.ide.domain.model.SignalType
import com.kernel.ide.domain.model.StackFrame
import com.kernel.ide.domain.model.VariableScope
import com.kernel.ide.domain.model.WorkspaceManifest
import com.kernel.ide.domain.model.WorkspaceNode
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge

/**
 * Offline-first simulated in-memory runtime adapters behind the Kernel Port interfaces.
 * Designed so real native NDK/CPython/PTY adapters can swap in cleanly without changing
 * domain logic or UI layers.
 */
class SimulatedFileStorageAdapter : FileStoragePort {

    private val nodesByPath = ConcurrentHashMap<String, WorkspaceNode>()
    private val contentByPath = ConcurrentHashMap<String, String>()

    init {
        val now = System.currentTimeMillis()
        seedFile(
            name = "main.py",
            modifiedAt = now - 30_000L,
            content = """
                # Kernel starter entry point
                from utils import format_greeting

                def calculate(x: int) -> int:
                    total = x * 2
                    return total

                def main() -> None:
                    items = ["workspace", "editor", "terminal"]
                    for idx, name in enumerate(items):
                        print(format_greeting(name), calculate(idx + 1))

                if __name__ == "__main__":
                    main()
            """.trimIndent() + "\n",
        )
        seedFile(
            name = "scraper_demo.py",
            modifiedAt = now - 60_000L,
            content = """
                # Auto-install demo: Kernel installs missing packages before running
                from bs4 import BeautifulSoup
                import requests

                html = "<html><title>Kernel Offline</title><body><a href='/docs'>Docs</a></body></html>"
                soup = BeautifulSoup(html, "html.parser")
                print("Page title:", soup.title.string)
                print("Links found:", [a["href"] for a in soup.find_all("a")])
            """.trimIndent() + "\n",
        )
        seedFile(
            name = "gui_app.py",
            modifiedAt = now - 90_000L,
            content = """
                # Interactive tkinter GUI demo rendered natively inside Kernel
                import tkinter as tk
                from tkinter import messagebox

                root = tk.Tk()
                root.title("Kernel Task Counter")
                root.geometry("420x360")

                status_var = tk.StringVar(value="Ready to run")
                notify_var = tk.BooleanVar(value=True)

                def on_apply():
                    status_label.config(text="Updated from button click!")
                    messagebox.showinfo("Applied", "GUI state updated smoothly inside Kernel.")

                tk.Label(root, text="Welcome to Kernel GUI").pack()
                status_label = tk.Label(root, text="Ready to run", textvariable=status_var)
                status_label.pack()
                name_entry = tk.Entry(root)
                name_entry.pack()
                notify_check = tk.Checkbutton(root, text="Enable notifications", variable=notify_var)
                notify_check.pack()
                priority_scale = tk.Scale(root, from_=1, to=10)
                priority_scale.pack()
                apply_btn = tk.Button(root, text="Apply Changes", command=on_apply)
                apply_btn.pack()

                root.mainloop()
            """.trimIndent() + "\n",
        )
        seedFile(
            name = "analysis.py",
            modifiedAt = now - 120_000L,
            content = """
                # Headless chart generation demo
                import matplotlib.pyplot as plt

                def build_series() -> list[float]:
                    return [12.0, 19.5, 16.2, 24.8, 22.1, 31.4, 29.0]

                if __name__ == "__main__":
                    values = build_series()
                    plt.plot(values)
                    print("Captured inline SVG plot:", len(values), "points")
            """.trimIndent() + "\n",
        )
        seedFile(
            name = "utils.py",
            modifiedAt = now - 300_000L,
            content = """
                def format_greeting(name: str) -> str:
                    return f"Hello, {name}!"
            """.trimIndent() + "\n",
        )
        seedFile(
            name = "data.csv",
            modifiedAt = now - 600_000L,
            content = "day,latency_ms,throughput\nMon,18.2,420\nTue,16.9,455\nWed,14.5,498\n",
        )
        seedFile(
            name = "requirements.txt",
            modifiedAt = now - 900_000L,
            content = "requests==2.32.3\nflask==3.0.3\nnumpy==2.0.2\nmatplotlib==3.9.2\npytest==8.3.3\n",
        )
        seedFile(
            name = ".env",
            modifiedAt = now - 1_200_000L,
            content = "KERNEL_MODE=offline\nPYTHONUNBUFFERED=1\nMPLBACKEND=Agg\n",
        )
    }

    private fun seedFile(name: String, modifiedAt: Long, content: String) {
        val path = "/home/projects/$name"
        val node = WorkspaceNode(
            id = "node_${name.replace('.', '_')}",
            name = name,
            path = path,
            parentPath = "/home/projects",
            type = FileNodeType.FILE,
            sizeBytes = content.toByteArray().size.toLong(),
            modifiedAt = modifiedAt,
            isHidden = name.startsWith("."),
        )
        nodesByPath[path] = node
        contentByPath[path] = content
    }

    override suspend fun listNodes(rootPath: String): List<WorkspaceNode> {
        val normalized = WorkspaceDomain.normalizePath(rootPath)
        return nodesByPath.values.filter {
            it.parentPath == normalized || it.path.startsWith("$normalized/")
        }
    }

    override suspend fun readText(path: String): String =
        contentByPath[WorkspaceDomain.normalizePath(path)].orEmpty()

    override suspend fun writeText(path: String, content: String): WorkspaceNode {
        val normalized = WorkspaceDomain.normalizePath(path)
        val name = normalized.substringAfterLast('/')
        val parent = normalized.substringBeforeLast('/').ifEmpty { "/home/projects" }
        val existing = nodesByPath[normalized]
        val updated = WorkspaceNode(
            id = existing?.id ?: "node_${normalized.hashCode()}",
            name = name,
            path = normalized,
            parentPath = parent,
            type = FileNodeType.FILE,
            sizeBytes = content.toByteArray().size.toLong(),
            modifiedAt = System.currentTimeMillis(),
            isHidden = name.startsWith("."),
        )
        nodesByPath[normalized] = updated
        contentByPath[normalized] = content
        return updated
    }

    override suspend fun createDirectory(path: String): WorkspaceNode {
        val normalized = WorkspaceDomain.normalizePath(path)
        val name = normalized.substringAfterLast('/')
        val parent = normalized.substringBeforeLast('/').ifEmpty { "/home/projects" }
        val node = WorkspaceNode(
            id = "dir_${normalized.hashCode()}",
            name = name,
            path = normalized,
            parentPath = parent,
            type = FileNodeType.DIRECTORY,
            sizeBytes = 0L,
            modifiedAt = System.currentTimeMillis(),
            isHidden = name.startsWith("."),
        )
        nodesByPath[normalized] = node
        return node
    }

    override suspend fun renameNode(oldPath: String, newName: String): WorkspaceNode {
        val normalizedOld = WorkspaceDomain.normalizePath(oldPath)
        val existing = nodesByPath.remove(normalizedOld)
            ?: error("Node not found: $normalizedOld")
        val content = contentByPath.remove(normalizedOld)
        val newPath = WorkspaceDomain.normalizePath("${existing.parentPath}/$newName")
        val updated = existing.copy(
            name = newName,
            path = newPath,
            modifiedAt = System.currentTimeMillis(),
            isHidden = newName.startsWith("."),
        )
        nodesByPath[newPath] = updated
        if (content != null) contentByPath[newPath] = content
        return updated
    }

    override suspend fun duplicateNode(path: String): WorkspaceNode {
        val normalized = WorkspaceDomain.normalizePath(path)
        val existing = nodesByPath[normalized] ?: error("Node not found: $normalized")
        val content = contentByPath[normalized]
        val base = existing.name.substringBeforeLast('.', existing.name)
        val ext = if (existing.name.contains('.')) ".${existing.name.substringAfterLast('.')}" else ""
        var copyIndex = 1
        var candidateName = "${base}_copy$ext"
        while (nodesByPath.containsKey("${existing.parentPath}/$candidateName")) {
            copyIndex++
            candidateName = "${base}_copy_$copyIndex$ext"
        }
        val copyPath = "${existing.parentPath}/$candidateName"
        val copyNode = existing.copy(
            id = "copy_${copyPath.hashCode()}",
            name = candidateName,
            path = copyPath,
            modifiedAt = System.currentTimeMillis(),
        )
        nodesByPath[copyPath] = copyNode
        if (content != null) contentByPath[copyPath] = content
        return copyNode
    }

    override suspend fun deleteNode(path: String) {
        val normalized = WorkspaceDomain.normalizePath(path)
        nodesByPath.remove(normalized)
        contentByPath.remove(normalized)
    }
}

class SimulatedPtyProcessAdapter : PtyProcessPort {

    private val interruptedFlags = ConcurrentHashMap<String, AtomicBoolean>()
    private val liveStreams = ConcurrentHashMap<String, MutableSharedFlow<PtyEvent>>()

    override suspend fun bootstrapRuntime(): Result<Unit> {
        delay(380L)
        return Result.success(Unit)
    }

    override fun launchSession(
        sessionId: String,
        mode: ExecutionMode,
        scriptPath: String?,
        scriptContent: String?,
        breakpoints: List<Breakpoint>,
    ): Flow<PtyEvent> {
        val interrupted = AtomicBoolean(false)
        interruptedFlags[sessionId] = interrupted
        val stdinChannel = MutableSharedFlow<PtyEvent>(extraBufferCapacity = 32)
        liveStreams[sessionId] = stdinChannel

        val scripted = flow {
            val command = TerminalDomain.buildExecutionCommand(
                scriptPath = scriptPath.orEmpty(),
                mode = mode,
                breakpoints = breakpoints,
            )
            if (command.isNotEmpty()) {
                emit(PtyEvent.Output(sessionId, "\u001B[36m$ ${command.trimEnd()}\u001B[0m\n"))
            }
            delay(180L)

            when (mode) {
                ExecutionMode.REPL -> {
                    emit(PtyEvent.Output(sessionId, "Python 3.12 (Kernel Offline Runtime)\n>>> "))
                }
                ExecutionMode.DEBUG -> {
                    val bpLine = breakpoints.filter { it.enabled }.minOfOrNull { it.line } ?: 4
                    val targetPath = scriptPath ?: "/home/projects/main.py"
                    emit(
                        PtyEvent.Output(
                            sessionId,
                            "\u001B[33mPaused at breakpoint $targetPath:$bpLine\u001B[0m\n",
                        ),
                    )
                    emit(
                        PtyEvent.BreakpointHit(
                            sessionId = sessionId,
                            callStack = listOf(
                                StackFrame(0, "calculate", targetPath, bpLine),
                                StackFrame(1, "main", targetPath, bpLine + 5),
                                StackFrame(2, "<module>", targetPath, bpLine + 9),
                            ),
                            variables = listOf(
                                DebugVariable("x", "int", "3", VariableScope.LOCAL),
                                DebugVariable("total", "int", "6", VariableScope.LOCAL),
                                DebugVariable(
                                    "items",
                                    "list[str]",
                                    "['workspace', 'editor', 'terminal']",
                                    VariableScope.GLOBAL,
                                ),
                                DebugVariable("__name__", "str", "'__main__'", VariableScope.GLOBAL),
                            ),
                        ),
                    )
                }
                ExecutionMode.SCRIPT -> {
                    val body = scriptContent.orEmpty()
                    if (body.contains("while True")) {
                        emit(PtyEvent.Output(sessionId, "Entering loop (send SIGINT to stop)...\n"))
                        var tick = 1
                        while (!interrupted.get() && tick <= 12) {
                            delay(250L)
                            if (interrupted.get()) break
                            emit(PtyEvent.Output(sessionId, "tick #$tick\n"))
                            tick++
                        }
                        if (interrupted.get()) {
                            emit(PtyEvent.Output(sessionId, "\u001B[33mKeyboardInterrupt (0x03)\u001B[0m\n"))
                            emit(PtyEvent.Exited(sessionId, 130))
                        } else {
                            emit(PtyEvent.Exited(sessionId, 0))
                        }
                    } else if (body.contains("matplotlib") || scriptPath?.endsWith("analysis.py") == true) {
                        emit(PtyEvent.Output(sessionId, "\u001B[32mCaptured inline SVG plot: 7 points\u001B[0m\n"))
                        emit(
                            PtyEvent.PlotCaptured(
                                sessionId = sessionId,
                                plot = CapturedPlot(
                                    id = "plot_${System.currentTimeMillis()}",
                                    title = "analysis_series.svg",
                                    mimeType = "image/svg+xml",
                                    byteLength = 2_480L,
                                    payloadRef = "inline://svg/analysis_series",
                                    createdAt = System.currentTimeMillis(),
                                    sessionOrigin = scriptPath?.substringAfterLast('/') ?: "analysis.py",
                                    previewPoints = listOf(12f, 19.5f, 16.2f, 24.8f, 22.1f, 31.4f, 29f),
                                ),
                            ),
                        )
                        emit(PtyEvent.Exited(sessionId, 0))
                    } else if (PackageDomain.usesTkinterGui(body)) {
                        val scriptName = scriptPath?.substringAfterLast('/') ?: "gui_app.py"
                        val windowSpec = TkinterDomain.parseTkinterProgram(
                            sessionId = sessionId,
                            scriptName = scriptName,
                            sourceCode = body,
                        )
                        emit(
                            PtyEvent.Output(
                                sessionId,
                                "\u001B[36mLaunching interactive tkinter window: \"${windowSpec.title}\" (${windowSpec.widgets.size} widgets)\u001B[0m\n",
                            ),
                        )
                        emit(PtyEvent.GuiLaunched(sessionId, windowSpec))
                    } else if (body.contains("BeautifulSoup") || body.contains("bs4")) {
                        emit(PtyEvent.Output(sessionId, "Page title: Kernel Offline\n"))
                        emit(PtyEvent.Output(sessionId, "Links found: ['/docs']\n"))
                        emit(PtyEvent.Output(sessionId, "\u001B[32mProcess finished with exit code 0\u001B[0m\n"))
                        emit(PtyEvent.Exited(sessionId, 0))
                    } else {
                        emit(PtyEvent.Output(sessionId, "Hello, workspace! 2\nHello, editor! 4\nHello, terminal! 6\n"))
                        emit(PtyEvent.Output(sessionId, "\u001B[32mProcess finished with exit code 0\u001B[0m\n"))
                        emit(PtyEvent.Exited(sessionId, 0))
                    }
                }
                ExecutionMode.SHELL,
                ExecutionMode.PIP_TASK,
                -> emit(PtyEvent.Exited(sessionId, 0))
            }
        }

        return merge(scripted, stdinChannel)
    }

    override suspend fun writeStdin(sessionId: String, input: String) {
        val stream = liveStreams[sessionId] ?: return
        stream.emit(PtyEvent.Output(sessionId, "$input\n"))
        if (input.startsWith("print(") && input.endsWith(")")) {
            val inner = input.removePrefix("print(").removeSuffix(")").trim('\'', '"')
            stream.emit(PtyEvent.Output(sessionId, "$inner\n>>> "))
        } else if (input.contains("input(")) {
            stream.emit(PtyEvent.Output(sessionId, "echo: received input\n>>> "))
        } else {
            stream.emit(PtyEvent.Output(sessionId, ">>> "))
        }
    }

    override suspend fun sendSignal(sessionId: String, signal: SignalType) {
        val stream = liveStreams[sessionId]
        when (signal) {
            SignalType.SIGINT -> {
                interruptedFlags[sessionId]?.set(true)
                val byte = TerminalDomain.signalControlByte(signal)
                stream?.emit(PtyEvent.Output(sessionId, "\u001B[33m^C (SIGINT 0x${byte?.toString(16)})\u001B[0m\n"))
            }
            SignalType.EOF -> {
                val byte = TerminalDomain.signalControlByte(signal)
                stream?.emit(PtyEvent.Output(sessionId, "^D (EOF 0x${byte?.toString(16)})\n"))
                stream?.emit(PtyEvent.Exited(sessionId, 0))
            }
            SignalType.SIGTERM,
            SignalType.SIGKILL,
            -> {
                interruptedFlags[sessionId]?.set(true)
                stream?.emit(PtyEvent.Output(sessionId, "\u001B[31m[${signal.name}]\u001B[0m\n"))
                stream?.emit(PtyEvent.Exited(sessionId, 137))
            }
        }
    }

    override suspend fun sendDebugCommand(sessionId: String, command: String) {
        val stream = liveStreams[sessionId] ?: return
        stream.emit(PtyEvent.Output(sessionId, "\u001B[33m[debug] $command\u001B[0m\n"))
        if (command == "Continue" || command == "Stop") {
            stream.emit(PtyEvent.Exited(sessionId, if (command == "Stop") 130 else 0))
        }
    }
}

class SimulatedPackageIndexAdapter(
    private val registryClient: PyPiRegistryClient = PyPiRegistryClient(),
) : PackageIndexPort {

    private val packages = mutableListOf(
        InstalledPackage("requests", "2.32.3", PackageSource.PYPI_PURE, false, listOf("urllib3", "certifi"), 64_500L),
        InstalledPackage("flask", "3.0.3", PackageSource.PYPI_PURE, false, listOf("werkzeug", "jinja2", "click"), 102_400L),
        InstalledPackage("numpy", "2.0.2", PackageSource.CUSTOM_NATIVE_WHEEL, true, emptyList(), 14_200_000L),
        InstalledPackage("matplotlib", "3.9.2", PackageSource.CUSTOM_NATIVE_WHEEL, true, listOf("numpy", "pillow"), 8_600_000L),
        InstalledPackage("pytest", "8.3.3", PackageSource.PYPI_PURE, false, listOf("pluggy", "iniconfig"), 340_000L),
    )

    override suspend fun listInstalled(): List<InstalledPackage> {
        delay(220L)
        return packages.toList()
    }

    override suspend fun lookupOnline(rawName: String): Result<OnlinePackageInfo> =
        registryClient.fetchPackageInfo(rawName)

    override suspend fun installPackage(
        rawName: String,
        versionPin: String?,
        onLog: suspend (String) -> Unit,
    ): InstalledPackage {
        val normalized = PackageDomain.normalizePackageName(rawName)
        val cmd = PackageDomain.buildInstallCommand(normalized, versionPin)
        onLog("\u001B[36m$ $cmd\u001B[0m\n")

        // Attempt live online PyPI metadata lookup first; degrade cleanly if offline.
        val onlineInfo = registryClient.fetchPackageInfo(normalized).getOrNull()
        val isNative = onlineInfo?.requiresNativeWheel ?: PackageDomain.requiresNativeWheel(normalized)
        val resolvedVersion = versionPin?.trim()?.takeIf { it.isNotEmpty() }
            ?: onlineInfo?.version
            ?: "latest"
        val resolvedDeps = onlineInfo?.dependencies.orEmpty()

        if (onlineInfo != null) {
            onLog("Resolved $normalized==${onlineInfo.version} from pypi.org (${if (isNative) "native wheel" else "pure wheel"})\n")
            if (resolvedDeps.isNotEmpty()) {
                onLog("Requirements: ${resolvedDeps.joinToString(", ")}\n")
            }
        } else {
            onLog("Offline mode: using local package metadata for $normalized\n")
        }

        if (isNative) {
            onLog("Routing native wheel through --extra-index-url\n")
            delay(140L)
        }
        onLog("Collecting $normalized...\n")
        delay(140L)

        val installed = InstalledPackage(
            normalizedName = onlineInfo?.normalizedName ?: normalized,
            version = if (resolvedVersion == "latest") "1.0.0" else resolvedVersion,
            source = if (isNative) PackageSource.CUSTOM_NATIVE_WHEEL else PackageSource.PYPI_PURE,
            requiresNativeBinary = isNative,
            dependencies = resolvedDeps,
            sizeBytes = if (isNative) 4_200_000L else 82_000L,
            isPinned = !versionPin.isNullOrBlank(),
        )
        packages.removeAll { it.normalizedName == installed.normalizedName }
        packages.add(installed)
        onLog("\u001B[32mSuccessfully installed ${installed.normalizedName}-${installed.version}\u001B[0m\n")
        return installed
    }

    override suspend fun uninstallPackage(normalizedName: String) {
        val normalized = PackageDomain.normalizePackageName(normalizedName)
        packages.removeAll { it.normalizedName == normalized }
    }

    override suspend fun setPinned(normalizedName: String, pinned: Boolean): InstalledPackage? {
        val normalized = PackageDomain.normalizePackageName(normalizedName)
        val index = packages.indexOfFirst { it.normalizedName == normalized }
        if (index < 0) return null
        val updated = packages[index].copy(isPinned = pinned)
        packages[index] = updated
        return updated
    }
}

class SimulatedBackupArchiveAdapter : BackupArchivePort {
    override suspend fun exportWorkspace(
        projectName: String,
        nodes: Collection<WorkspaceNode>,
        dependencies: List<InstalledPackage>,
    ): WorkspaceManifest {
        val payload = buildString {
            append(projectName)
            nodes.sortedBy { it.path }.forEach { append(it.path) }
            dependencies.sortedBy { it.normalizedName }.forEach { append("${it.normalizedName}==${it.version}") }
        }.toByteArray()
        return WorkspaceManifest(
            schemaVersion = WorkspaceManifest.CURRENT_SCHEMA_VERSION,
            exportedAt = System.currentTimeMillis(),
            projectName = projectName,
            entryPoint = "main.py",
            dependencies = dependencies.map { "${it.normalizedName}==${it.version}" },
            checksumSha256 = ManifestDomain.sha256Hex(payload),
        )
    }

    override suspend fun importWorkspace(
        manifest: WorkspaceManifest,
        archiveBytes: ByteArray,
    ): Result<WorkspaceManifest> {
        val digest = ManifestDomain.sha256Hex(archiveBytes)
        return when (val result = ManifestDomain.validateManifest(manifest, digest)) {
            is ManifestValidationResult.Valid -> Result.success(result.manifest)
            is ManifestValidationResult.Invalid -> Result.failure(IllegalArgumentException(result.reason))
        }
    }
}

class InMemoryPreferencesStoreAdapter : PreferencesStorePort {
    private var stored = EditorPreferences()

    override suspend fun load(): EditorPreferences = stored

    override suspend fun save(preferences: EditorPreferences) {
        stored = preferences
    }
}
