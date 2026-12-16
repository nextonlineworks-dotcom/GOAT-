package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.localization.LocalStrings
import com.example.ui.theme.LocalBirrTapColors
import com.example.update.AppUpdateStatus
import com.example.update.InAppUpdateDownloadState
import com.example.update.InAppUpdateInstaller

@Composable
fun AppUpdateSettingsCard(
    autoCheckUpdates: Boolean,
    updateStatus: AppUpdateStatus,
    downloadState: InAppUpdateDownloadState,
    onToggleAutoCheckUpdates: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    onStartInAppDownload: (AppUpdateStatus.UpdateAvailable) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallDownloaded: () -> Unit,
    onOpenInstallPermissionSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val isUpdateReady = updateStatus is AppUpdateStatus.UpdateAvailable
    val isDownloading = downloadState is InAppUpdateDownloadState.Downloading

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(
            width = if (isUpdateReady) 1.5.dp else 1.dp,
            color = if (isUpdateReady) extended.gold else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Version header & ready badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = extended.goldText,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = strings.currentVersionLabel(
                                BuildConfig.VERSION_NAME,
                                BuildConfig.VERSION_CODE,
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.updateKeepDataNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (updateStatus is AppUpdateStatus.UpdateAvailable) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = extended.gold,
                    ) {
                        Text(
                            text = strings.updateReadyBadge(updateStatus.latestVersion),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = extended.onGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // Auto-check toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.NewReleases,
                    contentDescription = null,
                    tint = extended.emerald,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.autoCheckUpdatesLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = strings.autoCheckUpdatesSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = autoCheckUpdates,
                    onCheckedChange = onToggleAutoCheckUpdates,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF1A1200),
                        checkedTrackColor = extended.gold,
                    ),
                    modifier = Modifier.testTag("auto_check_updates_switch"),
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Clean Update Status Banner (In-app Download & Install — never redirects outside app)
            when (updateStatus) {
                AppUpdateStatus.Idle -> Unit

                AppUpdateStatus.Checking -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = extended.gold,
                        )
                        Text(
                            text = strings.checkingUpdatesLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                is AppUpdateStatus.NotAvailable -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = extended.emeraldContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = extended.emerald,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = strings.updateNotAvailableBanner(updateStatus.currentVersion),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }

                is AppUpdateStatus.UpdateAvailable -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extended.gold.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = strings.updateDialogVersionLine(
                                    updateStatus.currentVersion,
                                    updateStatus.latestVersion,
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = extended.goldText,
                            )
                            Text(
                                text = updateStatus.releaseNotes.ifBlank { strings.updateDialogDefaultNotes },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                            )

                            InAppDownloadControls(
                                update = updateStatus,
                                downloadState = downloadState,
                                onStartDownload = { onStartInAppDownload(updateStatus) },
                                onCancelDownload = onCancelDownload,
                                onInstallDownloaded = onInstallDownloaded,
                                onOpenInstallPermissionSettings = onOpenInstallPermissionSettings,
                            )
                        }
                    }
                }

                AppUpdateStatus.NetworkUnavailable -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = strings.updateNetworkError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Single clean Check for Updates button
            OutlinedButton(
                onClick = onCheckForUpdates,
                enabled = updateStatus !is AppUpdateStatus.Checking && !isDownloading,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, extended.goldText),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("check_updates_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = extended.goldText,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.checkUpdatesCta,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = extended.goldText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun InAppDownloadControls(
    update: AppUpdateStatus.UpdateAvailable,
    downloadState: InAppUpdateDownloadState,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallDownloaded: () -> Unit,
    onOpenInstallPermissionSettings: () -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current

    when (downloadState) {
        InAppUpdateDownloadState.Idle -> {
            Button(
                onClick = onStartDownload,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = extended.gold,
                    contentColor = extended.onGold,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("settings_download_update_apk_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudDownload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.downloadUpdateApkCta,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }

        is InAppUpdateDownloadState.Downloading -> {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("in_app_update_progress_section"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = downloadState.percent?.let { "Downloading in app... $it%" }
                            ?: "Downloading in app...",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = extended.goldText,
                    )
                    val sizeLabel = if (downloadState.totalBytes > 0L) {
                        "${InAppUpdateInstaller.formatBytesMb(downloadState.downloadedBytes)} / ${InAppUpdateInstaller.formatBytesMb(downloadState.totalBytes)}"
                    } else if (downloadState.downloadedBytes > 0L) {
                        InAppUpdateInstaller.formatBytesMb(downloadState.downloadedBytes)
                    } else {
                        "Connecting..."
                    }
                    Text(
                        text = sizeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                val progress = downloadState.progress
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress },
                        color = extended.gold,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                    )
                } else {
                    LinearProgressIndicator(
                        color = extended.gold,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                    )
                }

                OutlinedButton(
                    onClick = onCancelDownload,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("cancel_in_app_update_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Cancel Download",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        is InAppUpdateDownloadState.ReadyToInstall -> {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = extended.emerald,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "GOAT v${downloadState.version} downloaded and ready to install.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = extended.emeraldText,
                    )
                }
                Button(
                    onClick = onInstallDownloaded,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.emerald,
                        contentColor = Color(0xFF002114),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("install_downloaded_update_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.InstallMobile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Install Update Now",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }

        is InAppUpdateDownloadState.PermissionRequired -> {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = extended.gold,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Update downloaded! Enable \"Allow from this source\" for GOAT once — installation will start automatically when you return.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Button(
                    onClick = onOpenInstallPermissionSettings,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.gold,
                        contentColor = extended.onGold,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("allow_unknown_sources_install_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.InstallMobile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Allow & Install Update",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }

        is InAppUpdateDownloadState.Error -> {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = downloadState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Button(
                    onClick = onStartDownload,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.gold,
                        contentColor = extended.onGold,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("retry_in_app_update_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Retry Download (v${update.latestVersion})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}

@Composable
fun AppUpdatePromptDialog(
    update: AppUpdateStatus.UpdateAvailable,
    downloadState: InAppUpdateDownloadState,
    onDismissLater: () -> Unit,
    onStartInAppDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallDownloaded: () -> Unit,
    onOpenInstallPermissionSettings: () -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val isDownloading = downloadState is InAppUpdateDownloadState.Downloading

    AlertDialog(
        onDismissRequest = {
            if (!isDownloading) onDismissLater()
        },
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = extended.gold,
                modifier = Modifier.size(32.dp),
            )
        },
        title = {
            Text(
                text = strings.updateDialogTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = extended.gold.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = strings.updateDialogVersionLine(
                            update.currentVersion,
                            update.latestVersion,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = extended.goldText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                Text(
                    text = update.releaseNotes.ifBlank { strings.updateDialogDefaultNotes },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                )

                when (downloadState) {
                    is InAppUpdateDownloadState.Downloading -> {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = downloadState.percent?.let { "Downloading... $it%" }
                                    ?: "Downloading...",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = extended.goldText,
                            )
                            val sizeLabel = if (downloadState.totalBytes > 0L) {
                                "${InAppUpdateInstaller.formatBytesMb(downloadState.downloadedBytes)} / ${InAppUpdateInstaller.formatBytesMb(downloadState.totalBytes)}"
                            } else if (downloadState.downloadedBytes > 0L) {
                                InAppUpdateInstaller.formatBytesMb(downloadState.downloadedBytes)
                            } else {
                                "Starting..."
                            }
                            Text(
                                text = sizeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val progress = downloadState.progress
                        if (progress != null) {
                            LinearProgressIndicator(
                                progress = { progress },
                                color = extended.gold,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                            )
                        } else {
                            LinearProgressIndicator(
                                color = extended.gold,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                            )
                        }
                    }

                    is InAppUpdateDownloadState.ReadyToInstall -> {
                        Text(
                            text = "Download complete! Tap Install Update Now to upgrade GOAT.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = extended.emeraldText,
                        )
                    }

                    is InAppUpdateDownloadState.PermissionRequired -> {
                        Text(
                            text = "Download complete! Allow GOAT to install updates once — installation will start automatically when you return.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = extended.goldText,
                        )
                    }

                    is InAppUpdateDownloadState.Error -> {
                        Text(
                            text = downloadState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    InAppUpdateDownloadState.Idle -> {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = strings.updateKeepDataNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = {
                    if (isDownloading) onCancelDownload() else onDismissLater()
                },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("update_dialog_later_button"),
            ) {
                Text(if (isDownloading) "Cancel" else strings.updateLaterCta)
            }
        },
        confirmButton = {
            when (downloadState) {
                is InAppUpdateDownloadState.Downloading -> Unit

                is InAppUpdateDownloadState.ReadyToInstall -> {
                    Button(
                        onClick = onInstallDownloaded,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extended.emerald,
                            contentColor = Color(0xFF002114),
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("update_dialog_install_now_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.InstallMobile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Install Now",
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }

                is InAppUpdateDownloadState.PermissionRequired -> {
                    Button(
                        onClick = onOpenInstallPermissionSettings,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extended.gold,
                            contentColor = extended.onGold,
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("update_dialog_allow_install_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Allow & Install",
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }

                else -> {
                    Button(
                        onClick = onStartInAppDownload,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extended.gold,
                            contentColor = extended.onGold,
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("update_dialog_download_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (downloadState is InAppUpdateDownloadState.Error) {
                                "Retry Download"
                            } else {
                                strings.downloadUpdateApkCta
                            },
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        },
    )
}
