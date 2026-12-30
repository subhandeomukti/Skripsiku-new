package com.aistudio.skripsiku.admin.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.skripsiku.admin.BuildConfig
import com.aistudio.skripsiku.admin.data.AdminSelfUpdateUiState
import com.aistudio.skripsiku.admin.ui.theme.CharcoalCard
import com.aistudio.skripsiku.admin.ui.theme.CharcoalElevated
import com.aistudio.skripsiku.admin.ui.theme.DangerCoral
import com.aistudio.skripsiku.admin.ui.theme.GoldBorderStrong
import com.aistudio.skripsiku.admin.ui.theme.GoldBright
import com.aistudio.skripsiku.admin.ui.theme.GoldLine
import com.aistudio.skripsiku.admin.ui.theme.GoldMain
import com.aistudio.skripsiku.admin.ui.theme.GoldSubtle
import com.aistudio.skripsiku.admin.ui.theme.InkMuted
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.OnCopperDark
import com.aistudio.skripsiku.admin.ui.theme.PlayfairDisplayFamily
import java.util.Locale

@Composable
fun AdminSelfUpdateDialog(
    state: AdminSelfUpdateUiState,
    onDownloadOrInstall: () -> Unit,
    onOpenInstallPermission: () -> Unit,
    onOpenBrowser: () -> Unit,
    onDismiss: () -> Unit
) {
    val update = state.availableUpdate ?: return
    val sizeMb = if (update.sizeBytes > 0L) {
        String.format(Locale.US, "%.1f MB", update.sizeBytes / (1024.0 * 1024.0))
    } else ""

    AlertDialog(
        onDismissRequest = { if (!state.isDownloading) onDismiss() },
        containerColor = CharcoalCard,
        titleContentColor = InkPrimary,
        textContentColor = InkSecondary,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GoldSubtle,
                    border = BorderStroke(1.dp, GoldBorderStrong),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.padding(9.dp)
                    )
                }
                Column {
                    Text(
                        text = "Pembaruan Admin",
                        fontFamily = PlayfairDisplayFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 19.sp,
                        color = InkPrimary
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (#${BuildConfig.VERSION_CODE}) → v${update.versionName} (#${update.versionCode})",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldBright
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = com.aistudio.skripsiku.admin.ui.theme.NeuInset,
                    border = BorderStroke(1.dp, GoldLine),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (sizeMb.isNotBlank()) "Catatan Rilis • $sizeMb" else "Catatan Rilis",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = GoldBright
                        )
                        Text(
                            text = update.releaseNotes.ifBlank {
                                "Versi terbaru KALAM Admin siap dipasang otomatis di perangkat ini."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary,
                            lineHeight = 18.sp
                        )
                    }
                }

                if (state.isDownloading) {
                    val pct = (state.downloadProgress * 100f).toInt().coerceIn(0, 100)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { state.downloadProgress.coerceIn(0f, 1f) },
                            color = GoldMain,
                            trackColor = com.aistudio.skripsiku.admin.ui.theme.NeuInset,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        val dlMb = String.format(Locale.US, "%.1f", state.downloadedBytes / (1024.0 * 1024.0))
                        val totalMb = if (state.totalBytes > 0L) {
                            String.format(Locale.US, "%.1f MB", state.totalBytes / (1024.0 * 1024.0))
                        } else "..."
                        Text(
                            text = "Mengunduh pembaruan: $pct% ($dlMb / $totalMb)",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldBright
                        )
                    }
                }

                state.errorMessage?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DangerCoral.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary,
                            modifier = Modifier.padding(10.dp),
                            lineHeight = 17.sp
                        )
                    }
                }

                if (state.needsInstallPermission) {
                    OutlinedButton(
                        onClick = onOpenInstallPermission,
                        border = BorderStroke(1.dp, GoldBorderStrong),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_update_permission_button")
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Izinkan Pemasangan Aplikasi", color = GoldBright, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (!state.isDownloading) {
                    TextButton(
                        onClick = onOpenBrowser,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_update_browser_button")
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Unduh lewat Browser", color = InkSecondary, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDownloadOrInstall,
                enabled = !state.isDownloading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldMain,
                    contentColor = OnCopperDark,
                    disabledContainerColor = CharcoalElevated,
                    disabledContentColor = InkMuted
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("admin_update_action_button")
            ) {
                val ready = state.readyApkFile != null && state.readyApkFile.exists()
                Icon(
                    imageVector = if (ready) Icons.Rounded.InstallMobile else Icons.Rounded.Download,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = when {
                        state.isDownloading -> "Mengunduh..."
                        ready -> "Pasang Sekarang"
                        else -> "Unduh & Pasang"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            if (!state.isDownloading) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("admin_update_dismiss_button")
                ) {
                    Text("Nanti", color = InkSecondary, fontSize = 12.sp)
                }
            }
        }
    )
}
