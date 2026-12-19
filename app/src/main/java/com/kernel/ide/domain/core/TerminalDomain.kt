package com.kernel.ide.domain.core

import com.kernel.ide.domain.model.Breakpoint
import com.kernel.ide.domain.model.ExecutionMode
import com.kernel.ide.domain.model.SignalType

/**
 * Pure deterministic command escaping, ring-buffer scrollback management, and signal byte mapping.
 */
object TerminalDomain {

    /**
     * Builds a POSIX-safe shell command line terminated with `\n`.
     */
    fun buildExecutionCommand(
        scriptPath: String,
        mode: ExecutionMode,
        breakpoints: List<Breakpoint>,
    ): String {
        val escaped = posixSingleQuoteEscape(scriptPath)
        return when (mode) {
            ExecutionMode.SCRIPT -> "python3 -u $escaped\n"
            ExecutionMode.DEBUG -> {
                val bpArg = breakpoints
                    .filter { it.enabled }
                    .map { it.line }
                    .distinct()
                    .sorted()
                    .joinToString(",")
                "python3 -u -m ide_debugger --bps=$bpArg $escaped\n"
            }
            ExecutionMode.REPL -> "python3 -i\n"
            ExecutionMode.SHELL,
            ExecutionMode.PIP_TASK,
            -> ""
        }
    }

    /**
     * Wraps [value] in single quotes while escaping embedded single quotes per POSIX rules.
     */
    fun posixSingleQuoteEscape(value: String): String =
        "'" + value.replace("'", "'\\''") + "'"

    /**
     * Appends [incomingChunk] onto [buffer] using CR+LF normalization, partial-line stitching,
     * and bounded front slicing so output length never exceeds [maxLines].
     */
    fun appendToScrollback(
        buffer: List<String>,
        incomingChunk: String,
        maxLines: Int,
    ): List<String> {
        if (maxLines <= 0) return emptyList()
        val normalized = incomingChunk.replace("\r\n", "\n")
        val parts = normalized.split('\n')

        val merged = if (buffer.isEmpty()) {
            parts.toMutableList()
        } else {
            val result = buffer.toMutableList()
            result[result.lastIndex] = result.last() + parts[0]
            if (parts.size > 1) {
                result.addAll(parts.subList(1, parts.size))
            }
            result
        }

        return if (merged.size > maxLines) {
            merged.subList(merged.size - maxLines, merged.size)
        } else {
            merged
        }
    }

    /**
     * Maps control signals to PTY control bytes (`0x03` for SIGINT, `0x04` for EOF).
     */
    fun signalControlByte(signal: SignalType): Byte? = signal.controlByte
}
