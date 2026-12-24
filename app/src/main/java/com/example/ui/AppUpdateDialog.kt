package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.data.update.RemoteAppVersion
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkMutedTeal
import com.example.ui.theme.MintGlow

/**
 * Dialog pembaruan APK dalam aplikasi untuk SELURUH pengguna (mahasiswa maupun admin)
 * agar aplikasi dapat diperbarui langsung menimpa versi lama tanpa hapus-pasang manual.
 */
@Composable
fun AppUpdateDialog(
    latestVersion: RemoteAppVersion,
    downloadState: UpdateDownloadUiState,
    onStartDownload: (RemoteAppVersion) -> Unit,
    onOpenInstallPermission: () -> Unit,
    onInstallDownloaded: (String) -> Unit,
    onResumeCheckPermission: (String) -> Unit,
    onOpenBrowserFallback: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, downloadState) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && downloadState is UpdateDownloadUiState.PermissionNeeded) {
                onResumeCheckPermission(downloadState.filePath)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler {
        onDismiss()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = DockActivePill.copy(alpha = 0.12f),
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp)
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = DockActivePill,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Update ${BuildConfig.APP_DISPLAY_NAME} Tersedia",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkDarkTeal
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} (#${BuildConfig.VERSION_CODE}) -> v${latestVersion.versionName} (#${latestVersion.versionCode})",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMutedTeal
                        )
                    }
                }

                if (latestVersion.releaseNotes.isNotBlank()) {
                    Surface(
                        color = InkDarkTeal.copy(alpha = 0.05f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Yang baru:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = InkDarkTeal
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = latestVersion.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkDarkTeal
                            )
                        }
                    }
                }

                if (latestVersion.sizeBytes > 0L) {
                    val mb = "%.1f".format(latestVersion.sizeBytes / (1024.0 * 1024.0))
                    Text(
                        text = "Ukuran paket: ~$mb MB · Langsung menimpa aplikasi tanpa menghapus data.",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMutedTeal
                    )
                }

                when (downloadState) {
                    is UpdateDownloadUiState.Idle -> Unit
                    is UpdateDownloadUiState.Downloading -> {
                        val mbDone = "%.1f".format(downloadState.downloadedBytes / (1024.0 * 1024.0))
                        val mbTotal = if (downloadState.totalBytes > 0L) {
                            " / ${"%.1f".format(downloadState.totalBytes / (1024.0 * 1024.0))} MB"
                        } else ""
                        Text(
                            text = "Mengunduh pembaruan… ${(downloadState.progress * 100).toInt()}% ($mbDone$mbTotal)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = InkDarkTeal
                        )
                        LinearProgressIndicator(
                            progress = { downloadState.progress.coerceIn(0f, 1f) },
                            color = DockActivePill,
                            trackColor = InkDarkTeal.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                        )
                    }
                    is UpdateDownloadUiState.ReadyToInstall -> {
                        Surface(
                            color = Color(0xFFDCFCE7),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF166534), modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Pembaruan siap dipasang. Ketuk Pasang Sekarang untuk memperbarui.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF166534)
                                )
                            }
                        }
                    }
                    is UpdateDownloadUiState.PermissionNeeded -> {
                        Surface(
                            color = Color(0xFFFEF3C7),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = Color(0xFF92400E), modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Aktifkan izin \"Izinkan dari sumber ini\" di Pengaturan Android, lalu kembali ke layar ini untuk memasang otomatis.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF92400E)
                                )
                            }
                        }
                    }
                    is UpdateDownloadUiState.Error -> {
                        Surface(
                            color = Color(0xFFFEE2E2),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = Color(0xFF991B1B), modifier = Modifier.size(18.dp))
                                Text(
                                    text = downloadState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF991B1B)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    when (downloadState) {
                        is UpdateDownloadUiState.Downloading -> {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("app_update_later_button")
                            ) {
                                Text("Sembunyikan (Unduhan Tetap Jalan)", color = InkDarkTeal)
                            }
                        }
                        is UpdateDownloadUiState.PermissionNeeded -> {
                            Button(
                                onClick = onOpenInstallPermission,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("app_update_permission_button")
                            ) {
                                Text("Izinkan Pemasangan APK")
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                TextButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("app_update_later_button")
                                ) {
                                    Text("Nanti", color = InkMutedTeal)
                                }
                                OutlinedButton(
                                    onClick = { onInstallDownloaded(downloadState.filePath) },
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("app_update_install_now_button")
                                ) {
                                    Text("Coba Pasang", color = InkDarkTeal)
                                }
                            }
                        }
                        is UpdateDownloadUiState.ReadyToInstall -> {
                            Button(
                                onClick = { onInstallDownloaded(downloadState.filePath) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF166534), contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("app_update_install_now_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Pasang Sekarang")
                            }
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("app_update_later_button")
                            ) {
                                Text("Nanti", color = InkMutedTeal)
                            }
                        }
                        else -> {
                            Button(
                                onClick = { onStartDownload(latestVersion) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("app_update_now_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(if (downloadState is UpdateDownloadUiState.Error) "Coba Unduh Ulang" else "Update Sekarang")
                            }
                            if (downloadState is UpdateDownloadUiState.Error &&
                                downloadState.message.contains("tanda tangan", ignoreCase = true)
                            ) {
                                val fallbackUrl = latestVersion.releaseUrl.ifBlank { latestVersion.apkUrl }
                                OutlinedButton(
                                    onClick = { onOpenBrowserFallback(fallbackUrl) },
                                    shape = CircleShape,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("app_update_browser_fallback_button")
                                ) {
                                    Text("Unduh Manual via Browser", color = InkDarkTeal)
                                }
                            }
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("app_update_later_button")
                            ) {
                                Text("Nanti", color = InkMutedTeal)
                            }
                        }
                    }
                }
            }
        }
    }
}
