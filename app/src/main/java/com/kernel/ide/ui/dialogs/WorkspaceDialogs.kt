package com.kernel.ide.ui.dialogs

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.kernel.ide.ui.model.EditorTab
import com.kernel.ide.ui.model.WorkspaceDialogState
import com.kernel.ide.ui.model.WorkspaceNode
import com.kernel.ide.ui.theme.KernelMonoValuePreviewTextStyle
import com.kernel.ide.ui.theme.KernelShapeTokens
import com.kernel.ide.ui.theme.KernelThemeTokens

private const val MAX_ENTRY_NAME_LENGTH = 255

/**
 * Dispatcher hosting all rounded (28dp) Workspace, Editor, Runtime, Archive, Package,
 * and About dialogs with pill action buttons and live inline validation.
 */
@Composable
fun WorkspaceDialogHost(
    dialogState: WorkspaceDialogState?,
    onDismiss: () -> Unit,
    onConfirmCreateNode: (name: String, isFolder: Boolean) -> Unit,
    onConfirmRenameNode: (node: WorkspaceNode, newName: String) -> Unit,
    onConfirmDeleteNode: (node: WorkspaceNode) -> Unit,
    onSaveAndCloseTab: (tab: EditorTab) -> Unit,
    onDiscardAndCloseTab: (tab: EditorTab) -> Unit,
    onConfirmRepairRuntime: () -> Unit,
    onConfirmInstallPackage: (normalizedName: String, versionPin: String, isNativeWheel: Boolean) -> Unit,
) {
    when (dialogState) {
        null -> Unit
        is WorkspaceDialogState.CreateNode -> NodeNameDialog(
            title = stringResource(
                if (dialogState.isFolder) R.string.dialog_create_folder_title else R.string.dialog_create_script_title,
            ),
            confirmLabel = stringResource(R.string.dialog_create_action),
            initialName = if (dialogState.isFolder) "" else "untitled.py",
            siblingNames = dialogState.siblingNames,
            onDismiss = onDismiss,
            onConfirm = { name -> onConfirmCreateNode(name, dialogState.isFolder) },
        )
        is WorkspaceDialogState.RenameNode -> NodeNameDialog(
            title = stringResource(R.string.dialog_rename_title),
            confirmLabel = stringResource(R.string.dialog_rename_action),
            initialName = dialogState.node.name,
            siblingNames = dialogState.siblingNames - dialogState.node.name,
            onDismiss = onDismiss,
            onConfirm = { newName -> onConfirmRenameNode(dialogState.node, newName) },
        )
        is WorkspaceDialogState.DeleteNode -> DeleteNodeDialog(
            node = dialogState.node,
            onDismiss = onDismiss,
            onConfirm = { onConfirmDeleteNode(dialogState.node) },
        )
        is WorkspaceDialogState.UnsavedTabClose -> UnsavedTabCloseDialog(
            tab = dialogState.tab,
            onSaveAndClose = { onSaveAndCloseTab(dialogState.tab) },
            onDiscard = { onDiscardAndCloseTab(dialogState.tab) },
            onCancel = onDismiss,
        )
        is WorkspaceDialogState.RuntimeRepair -> RuntimeRepairDialog(
            diagnosticMessage = dialogState.diagnosticMessage,
            onRepair = onConfirmRepairRuntime,
            onDismiss = onDismiss,
        )
        is WorkspaceDialogState.ArchiveImportError -> ArchiveImportErrorDialog(
            reason = dialogState.reason,
            onDismiss = onDismiss,
        )
        is WorkspaceDialogState.PackageInstallAdvisory -> PackageInstallAdvisoryDialog(
            packageName = dialogState.packageName,
            isNativeWheel = dialogState.isNativeWheel,
            initialVersionPin = dialogState.initialVersionPin,
            onInstall = onConfirmInstallPackage,
            onDismiss = onDismiss,
        )
        WorkspaceDialogState.AboutKernel -> AboutKernelDialog(onDismiss = onDismiss)
    }
}

@Composable
private fun NodeNameDialog(
    title: String,
    confirmLabel: String,
    initialName: String,
    siblingNames: Set<String>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    var nameInput by remember(initialName) { mutableStateOf(initialName) }
    val errorEmpty = stringResource(R.string.dialog_err_empty)
    val errorLength = stringResource(R.string.dialog_err_length)
    val errorReserved = stringResource(R.string.dialog_err_reserved)
    val errorChars = stringResource(R.string.dialog_err_chars)
    val errorDuplicate = stringResource(R.string.dialog_err_duplicate)

    val validationError = remember(nameInput, siblingNames) {
        validatePosixEntryName(
            raw = nameInput,
            existingSiblings = siblingNames,
            errorEmpty = errorEmpty,
            errorLength = errorLength,
            errorReserved = errorReserved,
            errorChars = errorChars,
            errorDuplicate = errorDuplicate,
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = KernelShapeTokens.HeroCard,
        containerColor = colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = {
                        Text(
                            text = stringResource(R.string.dialog_name_label),
                            maxLines = 1,
                            softWrap = false,
                        )
                    },
                    isError = validationError != null,
                    supportingText = if (validationError != null) {
                        {
                            Text(
                                text = validationError,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.error,
                            )
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = KernelShapeTokens.Card,
                    textStyle = KernelMonoValuePreviewTextStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_node_name_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(nameInput.trim()) },
                enabled = validationError == null,
                shape = KernelShapeTokens.Pill,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                modifier = Modifier
                    .wrapContentWidth()
                    .testTag("dialog_node_name_confirm"),
            ) {
                Text(
                    text = confirmLabel,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = KernelShapeTokens.Pill,
                modifier = Modifier.wrapContentWidth(),
            ) {
                Text(
                    text = stringResource(R.string.dialog_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
            }
        },
    )
}

@Composable
private fun DeleteNodeDialog(
    node: WorkspaceNode,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = KernelShapeTokens.HeroCard,
        containerColor = colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(R.string.dialog_delete_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.dialog_delete_body, node.name),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onConfirm()
                },
                shape = KernelShapeTokens.Pill,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.error,
                    contentColor = colorScheme.onError,
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                modifier = Modifier
                    .wrapContentWidth()
                    .testTag("dialog_delete_confirm"),
            ) {
                Text(
                    text = stringResource(R.string.dialog_delete_confirm),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = KernelShapeTokens.Pill,
                modifier = Modifier.wrapContentWidth(),
            ) {
                Text(
                    text = stringResource(R.string.dialog_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnsavedTabCloseDialog(
    tab: EditorTab,
    onSaveAndClose: () -> Unit,
    onDiscard: () -> Unit,
    onCancel: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    // Custom Dialog surface lets all three pill actions render on single horizontal lines cleanly
    Dialog(onDismissRequest = onCancel) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dialog_unsaved_tab_close"),
            shape = KernelShapeTokens.HeroCard,
            color = colorScheme.surfaceContainerHigh,
            contentColor = colorScheme.onSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.dialog_unsaved_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = stringResource(R.string.dialog_unsaved_body, tab.fileName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onSaveAndClose,
                        shape = KernelShapeTokens.Pill,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        modifier = Modifier
                            .wrapContentWidth()
                            .testTag("dialog_unsaved_save_close"),
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_unsaved_save_close),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TextButton(
                            onClick = onCancel,
                            shape = KernelShapeTokens.Pill,
                            modifier = Modifier.wrapContentWidth(),
                        ) {
                            Text(
                                text = stringResource(R.string.dialog_cancel),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth(),
                            )
                        }
                        FilledTonalButton(
                            onClick = onDiscard,
                            shape = KernelShapeTokens.Pill,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colorScheme.errorContainer,
                                contentColor = colorScheme.onErrorContainer,
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            modifier = Modifier
                                .wrapContentWidth()
                                .testTag("dialog_unsaved_discard"),
                        ) {
                            Text(
                                text = stringResource(R.string.dialog_unsaved_discard),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RuntimeRepairDialog(
    diagnosticMessage: String,
    onRepair: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = KernelShapeTokens.HeroCard,
        containerColor = colorScheme.surfaceContainerHigh,
        icon = {
            Image(
                painter = painterResource(R.drawable.ic_bootstrap_repair),
                contentDescription = null,
                modifier = Modifier.size(64.dp),
            )
        },
        title = {
            Text(
                text = stringResource(R.string.dialog_repair_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.dialog_repair_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.errorContainer.copy(alpha = 0.72f),
                    contentColor = colorScheme.onErrorContainer,
                ) {
                    Text(
                        text = diagnosticMessage,
                        style = KernelMonoValuePreviewTextStyle,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onRepair,
                shape = KernelShapeTokens.Pill,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                modifier = Modifier
                    .wrapContentWidth()
                    .testTag("dialog_repair_confirm"),
            ) {
                Text(
                    text = stringResource(R.string.dialog_repair_action),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = KernelShapeTokens.Pill,
                modifier = Modifier.wrapContentWidth(),
            ) {
                Text(
                    text = stringResource(R.string.dialog_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
            }
        },
    )
}

@Composable
private fun ArchiveImportErrorDialog(
    reason: String,
    onDismiss: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = KernelShapeTokens.HeroCard,
        containerColor = colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(R.string.dialog_archive_err_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.dialog_archive_err_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.errorContainer.copy(alpha = 0.72f),
                    contentColor = colorScheme.onErrorContainer,
                ) {
                    Text(
                        text = reason,
                        style = KernelMonoValuePreviewTextStyle,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = KernelShapeTokens.Pill,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                modifier = Modifier.wrapContentWidth(),
            ) {
                Text(
                    text = stringResource(R.string.dialog_archive_err_ok),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
            }
        },
    )
}

@Composable
private fun PackageInstallAdvisoryDialog(
    packageName: String,
    isNativeWheel: Boolean,
    initialVersionPin: String,
    onInstall: (String, String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val kernelColors = KernelThemeTokens.colors
    val normalizedName = remember(packageName) {
        packageName.trim().lowercase().replace(Regex("[-_.]+"), "-")
    }
    var versionPin by remember(initialVersionPin) { mutableStateOf(initialVersionPin) }
    val pinnedSpec = if (versionPin.trim().isNotEmpty()) {
        "$normalizedName==${versionPin.trim()}"
    } else {
        normalizedName
    }
    val commandPreview = if (isNativeWheel) {
        "pip install --extra-index-url <wheel-mirror> $pinnedSpec"
    } else {
        "pip install $pinnedSpec"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = KernelShapeTokens.HeroCard,
        containerColor = colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(R.string.dialog_pkg_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.dialog_pkg_name_label) + ": $normalizedName",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurface,
                )

                OutlinedTextField(
                    value = versionPin,
                    onValueChange = { versionPin = it },
                    label = {
                        Text(
                            text = stringResource(R.string.dialog_pkg_pin_label),
                            maxLines = 1,
                            softWrap = false,
                        )
                    },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.dialog_pkg_pin_hint),
                            style = KernelMonoValuePreviewTextStyle,
                        )
                    },
                    singleLine = true,
                    shape = KernelShapeTokens.Card,
                    textStyle = KernelMonoValuePreviewTextStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_pkg_pin_input"),
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surfaceContainer,
                    contentColor = colorScheme.onSurface,
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_pkg_command_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                        Text(
                            text = commandPreview,
                            style = KernelMonoValuePreviewTextStyle,
                            color = colorScheme.primary,
                        )
                    }
                }

                if (isNativeWheel) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = kernelColors.wheelIndigoContainer,
                        contentColor = kernelColors.onWheelIndigoContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_pkg_native_notice),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onInstall(normalizedName, versionPin.trim(), isNativeWheel) },
                shape = KernelShapeTokens.Pill,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                modifier = Modifier
                    .wrapContentWidth()
                    .testTag("dialog_pkg_install_confirm"),
            ) {
                Text(
                    text = stringResource(R.string.dialog_pkg_install_action),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = KernelShapeTokens.Pill,
                modifier = Modifier.wrapContentWidth(),
            ) {
                Text(
                    text = stringResource(R.string.dialog_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
            }
        },
    )
}

@Composable
private fun AboutKernelDialog(
    onDismiss: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = KernelShapeTokens.HeroCard,
        containerColor = colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(R.string.dialog_about_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = KernelShapeTokens.Pill,
                    color = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    modifier = Modifier.wrapContentWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.dialog_about_version),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .wrapContentWidth()
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.dialog_about_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = KernelShapeTokens.Pill,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                modifier = Modifier.wrapContentWidth(),
            ) {
                Text(
                    text = stringResource(R.string.dialog_about_ok),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
            }
        },
    )
}

private fun validatePosixEntryName(
    raw: String,
    existingSiblings: Set<String>,
    errorEmpty: String,
    errorLength: String,
    errorReserved: String,
    errorChars: String,
    errorDuplicate: String,
): String? {
    val trimmed = raw.trim()
    return when {
        trimmed.isEmpty() -> errorEmpty
        trimmed.length > MAX_ENTRY_NAME_LENGTH -> errorLength
        trimmed == "." || trimmed == ".." -> errorReserved
        raw.contains('/') || raw.contains('\\') || raw.contains('\u0000') -> errorChars
        existingSiblings.any { it == trimmed } -> errorDuplicate
        else -> null
    }
}
