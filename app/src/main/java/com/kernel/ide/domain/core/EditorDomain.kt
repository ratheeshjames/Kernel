package com.kernel.ide.domain.core

import com.kernel.ide.domain.model.EditorTab
import com.kernel.ide.domain.model.HistorySnapshot

/**
 * Pure deterministic algorithms for code editing, smart indentation, dirty tracking,
 * and bounded undo/redo history stacks.
 */
object EditorDomain {

    const val MAX_HISTORY_DEPTH = 100

    private val DEDENT_KEYWORDS = setOf("return", "break", "continue", "pass", "raise")

    /**
     * Computes whitespace-only indentation for the next line after [previousLine].
     *
     * Rules:
     * - Extract leading whitespace as baseIndent.
     * - Strip inline `#` comments outside quoted strings and trim trailing whitespace.
     * - If trimmed ends with `:`, add one unit.
     * - Else if first whitespace-delimited token is in {return, break, continue, pass, raise},
     *   strip one unit from the end of baseIndent if length permits.
     * - Otherwise return baseIndent.
     */
    fun computeNextLineIndent(
        previousLine: String,
        indentSpaces: Int = 4,
        useTabs: Boolean = false,
    ): String {
        val safeSpaces = indentSpaces.coerceAtLeast(1)
        val unit = if (useTabs) "\t" else " ".repeat(safeSpaces)
        val baseIndent = previousLine.takeWhile { it == ' ' || it == '\t' }
        val stripped = stripInlineCommentOutsideQuotes(previousLine).trimEnd()
        val trimmedContent = stripped.trimStart()

        if (trimmedContent.isEmpty()) {
            return baseIndent
        }

        if (trimmedContent.endsWith(":")) {
            return baseIndent + unit
        }

        val firstToken = trimmedContent.takeWhile { !it.isWhitespace() && it != ':' && it != '(' && it != ';' }
        if (firstToken in DEDENT_KEYWORDS) {
            return when {
                baseIndent.endsWith(unit) -> baseIndent.dropLast(unit.length)
                baseIndent.length >= unit.length -> baseIndent.dropLast(unit.length)
                else -> ""
            }
        }

        return baseIndent
    }

    /**
     * Returns true when the tab's current text diverges from its last saved content.
     */
    fun isTabDirty(tab: EditorTab): Boolean = tab.content != tab.savedContent

    /**
     * Records an edit in [tab], pushing the previous snapshot onto undoStack (capped at 100)
     * and clearing redoStack.
     */
    fun applyEdit(
        tab: EditorTab,
        newContent: String,
        cursorOffset: Int = newContent.length,
        timestampMs: Long = 0L,
    ): EditorTab {
        if (newContent == tab.content) return tab
        val snapshot = HistorySnapshot(
            content = tab.content,
            cursorOffset = cursorOffset.coerceIn(0, tab.content.length),
            timestampMs = timestampMs,
        )
        val nextUndo = pushBounded(tab.undoStack, snapshot)
        return tab.copy(
            content = newContent,
            undoStack = nextUndo,
            redoStack = emptyList(),
        )
    }

    /**
     * Pops the most recent snapshot from undoStack onto content and pushes current state to redoStack.
     */
    fun undo(tab: EditorTab, timestampMs: Long = 0L): EditorTab {
        if (tab.undoStack.isEmpty()) return tab
        val previous = tab.undoStack.last()
        val currentSnapshot = HistorySnapshot(
            content = tab.content,
            cursorOffset = tab.content.length,
            timestampMs = timestampMs,
        )
        return tab.copy(
            content = previous.content,
            undoStack = tab.undoStack.dropLast(1),
            redoStack = pushBounded(tab.redoStack, currentSnapshot),
        )
    }

    /**
     * Pops the most recent snapshot from redoStack onto content and pushes current state to undoStack.
     */
    fun redo(tab: EditorTab, timestampMs: Long = 0L): EditorTab {
        if (tab.redoStack.isEmpty()) return tab
        val next = tab.redoStack.last()
        val currentSnapshot = HistorySnapshot(
            content = tab.content,
            cursorOffset = tab.content.length,
            timestampMs = timestampMs,
        )
        return tab.copy(
            content = next.content,
            undoStack = pushBounded(tab.undoStack, currentSnapshot),
            redoStack = tab.redoStack.dropLast(1),
        )
    }

    fun pushBounded(
        stack: List<HistorySnapshot>,
        snapshot: HistorySnapshot,
        maxDepth: Int = MAX_HISTORY_DEPTH,
    ): List<HistorySnapshot> {
        val appended = stack + snapshot
        return if (appended.size > maxDepth) {
            appended.subList(appended.size - maxDepth, appended.size)
        } else {
            appended
        }
    }

    private fun stripInlineCommentOutsideQuotes(line: String): String {
        var inSingle = false
        var inDouble = false
        var escaped = false
        for (i in line.indices) {
            val ch = line[i]
            if (escaped) {
                escaped = false
                continue
            }
            when {
                ch == '\\' && (inSingle || inDouble) -> escaped = true
                ch == '\'' && !inDouble -> inSingle = !inSingle
                ch == '"' && !inSingle -> inDouble = !inDouble
                ch == '#' && !inSingle && !inDouble -> return line.substring(0, i)
            }
        }
        return line
    }
}
