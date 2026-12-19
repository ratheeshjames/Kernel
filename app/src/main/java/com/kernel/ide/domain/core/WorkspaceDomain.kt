package com.kernel.ide.domain.core

import com.kernel.ide.domain.model.FileNodeType
import com.kernel.ide.domain.model.SortKey
import com.kernel.ide.domain.model.WorkspaceNode

/**
 * Outcome of validating a POSIX entry name inside a workspace directory.
 */
sealed interface FileNameValidationResult {
    data object Valid : FileNameValidationResult
    data class Invalid(val message: String) : FileNameValidationResult
}

/**
 * Pure deterministic workspace validation, path normalization, filtering, and sorting logic.
 */
object WorkspaceDomain {

    const val MAX_FILE_NAME_LENGTH = 255

    const val ERR_EMPTY = "File name cannot be empty."
    const val ERR_TOO_LONG = "File name exceeds 255 characters."
    const val ERR_RESERVED = "Reserved path name."
    const val ERR_INVALID_CHARS = "Name contains invalid path characters."
    const val ERR_DUPLICATE = "An item with this name already exists."

    /**
     * Validates a proposed file or directory name against sibling entries.
     */
    fun validateFileName(
        name: String,
        siblingNames: Collection<String>,
    ): FileNameValidationResult {
        if (name.isEmpty() || name.trim().isEmpty()) {
            return FileNameValidationResult.Invalid(ERR_EMPTY)
        }
        if (name.length > MAX_FILE_NAME_LENGTH) {
            return FileNameValidationResult.Invalid(ERR_TOO_LONG)
        }
        if (name == "." || name == "..") {
            return FileNameValidationResult.Invalid(ERR_RESERVED)
        }
        if (name.contains('/') || name.contains('\\') || name.contains('\u0000')) {
            return FileNameValidationResult.Invalid(ERR_INVALID_CHARS)
        }
        if (siblingNames.any { it == name }) {
            return FileNameValidationResult.Invalid(ERR_DUPLICATE)
        }
        return FileNameValidationResult.Valid
    }

    /**
     * Normalizes redundant slashes and trims trailing separators while preserving root '/'.
     */
    fun normalizePath(rawPath: String): String {
        val collapsed = rawPath.replace(Regex("/+"), "/")
        return if (collapsed.length > 1) collapsed.trimEnd('/') else collapsed
    }

    /**
     * Filters by hidden visibility and optional search query, then sorts directories first.
     */
    fun filterAndSort(
        nodes: Collection<WorkspaceNode>,
        sortKey: SortKey,
        showHiddenFiles: Boolean,
        searchQuery: String = "",
    ): List<WorkspaceNode> {
        val query = searchQuery.trim().lowercase()
        val filtered = nodes.filter { node ->
            (showHiddenFiles || !node.isHidden) &&
                (query.isEmpty() || node.name.lowercase().contains(query) || node.path.lowercase().contains(query))
        }

        val comparator = when (sortKey) {
            SortKey.NAME -> compareByDescending<WorkspaceNode> { it.type == FileNodeType.DIRECTORY }
                .thenBy { it.name.lowercase() }
            SortKey.MODIFIED_AT -> compareByDescending<WorkspaceNode> { it.type == FileNodeType.DIRECTORY }
                .thenByDescending { it.modifiedAt }
            SortKey.SIZE_BYTES -> compareByDescending<WorkspaceNode> { it.type == FileNodeType.DIRECTORY }
                .thenByDescending { it.sizeBytes }
            SortKey.TYPE -> compareByDescending<WorkspaceNode> { it.type == FileNodeType.DIRECTORY }
                .thenBy { it.name.substringAfterLast('.', missingDelimiterValue = "").lowercase() }
                .thenBy { it.name.lowercase() }
        }

        return filtered.sortedWith(comparator)
    }
}
