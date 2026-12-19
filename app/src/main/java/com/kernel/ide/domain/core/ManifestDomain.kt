package com.kernel.ide.domain.core

import com.kernel.ide.domain.model.WorkspaceManifest
import java.security.MessageDigest

/**
 * Result of validating a workspace backup archive manifest.
 */
sealed interface ManifestValidationResult {
    data class Valid(val manifest: WorkspaceManifest) : ManifestValidationResult
    data class Invalid(val reason: String) : ManifestValidationResult
}

/**
 * Pure validation, SHA-256 verification, and deterministic migration stub for workspace manifests.
 */
object ManifestDomain {

    /**
     * Validates schemaVersion == 1 and compares expected vs computed SHA-256 hex digest.
     */
    fun validateManifest(
        manifest: WorkspaceManifest,
        computedSha256Hex: String,
    ): ManifestValidationResult {
        if (manifest.schemaVersion != WorkspaceManifest.CURRENT_SCHEMA_VERSION) {
            return ManifestValidationResult.Invalid(
                "Unsupported schemaVersion ${manifest.schemaVersion}. Expected ${WorkspaceManifest.CURRENT_SCHEMA_VERSION}.",
            )
        }
        if (manifest.checksumSha256.isBlank() ||
            !manifest.checksumSha256.equals(computedSha256Hex.trim(), ignoreCase = true)
        ) {
            return ManifestValidationResult.Invalid(
                "SHA-256 checksum mismatch. Archive may be corrupted or modified.",
            )
        }
        if (manifest.projectName.isBlank()) {
            return ManifestValidationResult.Invalid("Manifest missing projectName.")
        }
        return ManifestValidationResult.Valid(manifest)
    }

    /**
     * Computes lowercase SHA-256 hex digest for arbitrary archive bytes.
     */
    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return buildString(digest.size * 2) {
            for (byte in digest) {
                append("%02x".format(byte))
            }
        }
    }

    /**
     * Deterministic migration stub prepared for future v2 manifest evolution.
     */
    fun migrateV1ToV2(manifest: WorkspaceManifest): WorkspaceManifest =
        manifest.copy(
            schemaVersion = 2,
            entryPoint = WorkspaceDomain.normalizePath(manifest.entryPoint),
        )
}
