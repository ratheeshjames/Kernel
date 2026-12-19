package com.kernel.ide.domain

import com.kernel.ide.domain.core.EditorDomain
import com.kernel.ide.domain.core.FileNameValidationResult
import com.kernel.ide.domain.core.PackageDomain
import com.kernel.ide.domain.core.TerminalDomain
import com.kernel.ide.domain.core.WorkspaceDomain
import com.kernel.ide.domain.model.ExecutionMode
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pure JVM unit tests covering all 6 Stage 5 specification acceptance criteria.
 */
class CoreDomainTest {

    @Test
    fun `computeNextLineIndent adds one indent unit after colon`() {
        val result = EditorDomain.computeNextLineIndent(
            previousLine = "  def calculate(x):",
            indentSpaces = 4,
            useTabs = false,
        )
        assertEquals("      ", result)
    }

    @Test
    fun `computeNextLineIndent dedents one unit after return statement`() {
        val result = EditorDomain.computeNextLineIndent(
            previousLine = "        return x * 2",
            indentSpaces = 4,
            useTabs = false,
        )
        assertEquals("    ", result)
    }

    @Test
    fun `validateFileName rejects invalid path characters and duplicates with exact messages`() {
        val siblings = listOf("main.py", "utils.py")

        val invalidCharResult = WorkspaceDomain.validateFileName("../evil.py", siblings)
        assertEquals(
            FileNameValidationResult.Invalid("Name contains invalid path characters."),
            invalidCharResult,
        )

        val duplicateResult = WorkspaceDomain.validateFileName("main.py", siblings)
        assertEquals(
            FileNameValidationResult.Invalid("An item with this name already exists."),
            duplicateResult,
        )
    }

    @Test
    fun `buildExecutionCommand escapes spaces and apostrophes using POSIX single quotes`() {
        val command = TerminalDomain.buildExecutionCommand(
            scriptPath = "my scripts/test's file.py",
            mode = ExecutionMode.SCRIPT,
            breakpoints = emptyList(),
        )
        assertEquals("python3 -u 'my scripts/test'\\''s file.py'\n", command)
    }

    @Test
    fun `appendToScrollback normalizes lines stitches chunks and caps length`() {
        val result = TerminalDomain.appendToScrollback(
            buffer = listOf("line1", "line2", "line3"),
            incomingChunk = "\nline4\nline5\nline6",
            maxLines = 4,
        )
        assertEquals(listOf("line3", "line4", "line5", "line6"), result)
        assertEquals(4, result.size)
    }

    @Test
    fun `normalizePackageName applies PEP 503 lowercasing and separator collapsing`() {
        assertEquals(
            "scikit-learn-plus",
            PackageDomain.normalizePackageName("  Scikit__Learn.Plus  "),
        )
    }
}
