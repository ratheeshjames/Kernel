package com.kernel.ide.ui.screens.packages

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.ImeAction
import com.example.R
import com.kernel.ide.ui.model.InstalledPackage
import com.kernel.ide.ui.model.OnlinePackageCandidate
import com.kernel.ide.ui.model.PackagePreset
import com.kernel.ide.ui.model.PackageWheelKind
import com.kernel.ide.ui.theme.KernelMonoValuePreviewTextStyle
import com.kernel.ide.ui.theme.KernelShapeTokens
import com.kernel.ide.ui.theme.KernelThemeTokens

/**
 * Offline package manager displaying curated environment presets (Web, Data Science)
 * and installed libraries with Pure / Native Wheel / Local Wheel badges.
 */
@Composable
fun PackagesScreen(
    presets: List<PackagePreset>,
    installedPackages: List<InstalledPackage>,
    contentPadding: PaddingValues,
    onInstallPreset: (PackagePreset) -> Unit,
    onUpgradePackage: (InstalledPackage) -> Unit,
    onTogglePinPackage: (InstalledPackage) -> Unit,
    onUninstallPackage: (InstalledPackage) -> Unit,
    onlineCandidate: OnlinePackageCandidate? = null,
    onlineLookupLoading: Boolean = false,
    onlineLookupError: String? = null,
    missingRequirements: List<String> = emptyList(),
    onLookupOnlinePackage: (String) -> Unit = {},
    onInstallOnlinePackage: (String) -> Unit = {},
    onInstallAllRequirements: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    var lookupInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("packages_screen"),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Inline online registry lookup & seamless install card
        item(key = "online_lookup_card", contentType = "online_lookup") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = KernelShapeTokens.ElevatedContainer,
                color = colorScheme.surfaceContainerHigh,
                contentColor = colorScheme.onSurface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = lookupInput,
                            onValueChange = { lookupInput = it },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.packages_online_placeholder),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            singleLine = true,
                            shape = KernelShapeTokens.Pill,
                            textStyle = KernelMonoValuePreviewTextStyle,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { onLookupOnlinePackage(lookupInput) },
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("packages_online_search_input"),
                        )

                        Button(
                            onClick = { onLookupOnlinePackage(lookupInput) },
                            enabled = lookupInput.isNotBlank() && !onlineLookupLoading,
                            shape = KernelShapeTokens.Pill,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .wrapContentWidth()
                                .testTag("packages_online_find_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.packages_online_lookup_action),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth(),
                            )
                        }
                    }

                    if (onlineLookupLoading) {
                        Text(
                            text = stringResource(R.string.packages_online_searching),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    } else if (onlineLookupError != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = onlineLookupError,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            if (lookupInput.isNotBlank()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                FilledTonalButton(
                                    onClick = { onInstallOnlinePackage(lookupInput) },
                                    shape = KernelShapeTokens.Pill,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier.wrapContentWidth(),
                                ) {
                                    Text(
                                        text = stringResource(R.string.packages_online_install_now),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.wrapContentWidth(),
                                    )
                                }
                            }
                        }
                    } else if (onlineCandidate != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("packages_online_result_card"),
                            shape = KernelShapeTokens.Card,
                            color = colorScheme.surfaceContainer,
                            contentColor = colorScheme.onSurface,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "${onlineCandidate.normalizedName} ${onlineCandidate.version}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.packages_online_deps_count,
                                                onlineCandidate.dependencies.size,
                                            ) + " · " + stringResource(onlineCandidate.wheelKind.badgeRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    if (onlineCandidate.isInstalled) {
                                        Surface(
                                            shape = KernelShapeTokens.Pill,
                                            color = colorScheme.tertiaryContainer,
                                            contentColor = colorScheme.onTertiaryContainer,
                                            modifier = Modifier.wrapContentWidth(),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.packages_online_installed_badge),
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier
                                                    .wrapContentWidth()
                                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                            )
                                        }
                                    } else {
                                        Button(
                                            onClick = { onInstallOnlinePackage(onlineCandidate.normalizedName) },
                                            shape = KernelShapeTokens.Pill,
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .wrapContentWidth()
                                                .testTag("packages_online_install_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CloudDownload,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.packages_online_install_now),
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.wrapContentWidth(),
                                            )
                                        }
                                    }
                                }
                                if (onlineCandidate.summary.isNotBlank()) {
                                    Text(
                                        text = onlineCandidate.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // One-tap banner when requirements.txt has missing packages
        if (missingRequirements.isNotEmpty()) {
            item(key = "missing_requirements_banner", contentType = "requirements_banner") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("packages_missing_requirements_banner"),
                    shape = KernelShapeTokens.Card,
                    color = colorScheme.secondaryContainer,
                    contentColor = colorScheme.onSecondaryContainer,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.packages_req_banner_title),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = missingRequirements.joinToString(", "),
                                style = KernelMonoValuePreviewTextStyle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = onInstallAllRequirements,
                            shape = KernelShapeTokens.Pill,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .wrapContentWidth()
                                .testTag("packages_install_all_requirements_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.packages_req_install_all),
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

        item(key = "presets_header", contentType = "section_header") {
            Text(
                text = stringResource(R.string.packages_presets_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(horizontal = 20.dp),
            )
        }

        item(key = "presets_carousel", contentType = "presets_carousel") {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    items = presets,
                    key = { it.id },
                    contentType = { "preset_card" },
                ) { preset ->
                    PresetCard(
                        preset = preset,
                        onInstall = { onInstallPreset(preset) },
                    )
                }
            }
        }

        item(key = "installed_header", contentType = "section_header") {
            Text(
                text = stringResource(R.string.packages_installed_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp),
            )
        }

        if (installedPackages.isEmpty()) {
            item(key = "packages_empty", contentType = "empty_card") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = KernelShapeTokens.ElevatedContainer,
                    color = colorScheme.surfaceContainerLow,
                    contentColor = colorScheme.onSurface,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_empty_packages),
                            contentDescription = null,
                            modifier = Modifier.size(88.dp),
                        )
                        Text(
                            text = stringResource(R.string.packages_empty_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                        Text(
                            text = stringResource(R.string.packages_empty_caption),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            items(
                items = installedPackages,
                key = { it.id },
                contentType = { "package_row" },
            ) { pkg ->
                InstalledPackageRow(
                    pkg = pkg,
                    onUpgrade = { onUpgradePackage(pkg) },
                    onTogglePin = { onTogglePinPackage(pkg) },
                    onUninstall = { onUninstallPackage(pkg) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun PresetCard(
    preset: PackagePreset,
    onInstall: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier
            .width(248.dp)
            .testTag("packages_preset_card_${preset.id}"),
        shape = KernelShapeTokens.ElevatedContainer,
        color = colorScheme.surfaceContainerHigh,
        contentColor = colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = preset.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = KernelShapeTokens.Pill,
                    color = colorScheme.surfaceContainerHighest,
                    contentColor = colorScheme.onSurfaceVariant,
                    modifier = Modifier.wrapContentWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.packages_preset_count, preset.packages.size),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .wrapContentWidth()
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }

                FilledTonalButton(
                    onClick = onInstall,
                    shape = KernelShapeTokens.Pill,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier
                        .wrapContentWidth()
                        .testTag("packages_preset_install_${preset.id}"),
                ) {
                    Text(
                        text = stringResource(R.string.packages_install_preset),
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

@Composable
private fun InstalledPackageRow(
    pkg: InstalledPackage,
    onUpgrade: () -> Unit,
    onTogglePin: () -> Unit,
    onUninstall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val kernelColors = KernelThemeTokens.colors
    var menuExpanded by remember { mutableStateOf(false) }

    val normalizedName = remember(pkg.name) {
        pkg.name.trim().lowercase().replace(Regex("[-_.]+"), "-")
    }

    val (icon, badgeContainer, badgeTint) = when (pkg.wheelKind) {
        PackageWheelKind.PURE_PYTHON -> Triple(
            Icons.Rounded.Extension,
            colorScheme.primaryContainer,
            colorScheme.onPrimaryContainer,
        )
        PackageWheelKind.NATIVE_WHEEL -> Triple(
            Icons.Rounded.Memory,
            kernelColors.wheelIndigoContainer,
            kernelColors.wheelIndigo,
        )
        PackageWheelKind.LOCAL_WHEEL -> Triple(
            Icons.Rounded.FolderZip,
            colorScheme.tertiaryContainer,
            colorScheme.onTertiaryContainer,
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("package_row_$normalizedName"),
        shape = KernelShapeTokens.Card,
        color = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(14.dp),
                color = badgeContainer,
                contentColor = badgeTint,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = normalizedName,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                        shape = KernelShapeTokens.Pill,
                        color = badgeContainer.copy(alpha = 0.85f),
                        contentColor = badgeTint,
                        modifier = Modifier.wrapContentWidth(),
                    ) {
                        Text(
                            text = stringResource(pkg.wheelKind.badgeRes),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .wrapContentWidth()
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(
                            R.string.packages_deps_subtitle,
                            pkg.version,
                            pkg.dependencyCount,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (pkg.isPinned) {
                        Text(
                            text = stringResource(R.string.packages_pinned_suffix),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("package_overflow_$normalizedName"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.packages_more_cd, normalizedName),
                        tint = colorScheme.onSurfaceVariant,
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    shape = KernelShapeTokens.Card,
                    containerColor = colorScheme.surfaceContainerHigh,
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.packages_menu_upgrade), maxLines = 1, softWrap = false) },
                        leadingIcon = { Icon(Icons.Rounded.Upgrade, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onUpgrade()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(
                                    if (pkg.isPinned) R.string.packages_menu_unpin else R.string.packages_menu_pin,
                                ),
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onTogglePin()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.packages_menu_uninstall),
                                color = colorScheme.error,
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = colorScheme.error,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onUninstall()
                        },
                    )
                }
            }
        }
    }
}
