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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LaptopWindows
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.skripsiku.admin.data.DevStagingConfig
import com.aistudio.skripsiku.admin.ui.theme.HairlineOutline
import com.aistudio.skripsiku.admin.ui.theme.IceCard
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.PureCanvas
import com.aistudio.skripsiku.admin.ui.theme.RoyalNavy
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreen
import com.aistudio.skripsiku.admin.ui.theme.WarningAmber

@Composable
internal fun ComparisonBadgeCard(
    title: String,
    version: String,
    buildLabel: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.14f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 11.sp, color = Color.White.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(version, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(buildLabel, fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

@Composable
internal fun MissingStagingBuildNotice(
    onOpenWorkflow: () -> Unit,
    onCopyWorkflowWindows: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WarningAmber.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                Text(
                    "Build dev-staging belum tersedia di GitHub",
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    fontSize = 13.sp
                )
            }
            Text(
                "Jalankan workflow \"Build Developer Staging APK\" di GitHub Actions terlebih dahulu, lalu tekan \"Cek Build Tes Terbaru\" atau masukkan URL APK kustom di bawah.",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenWorkflow,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(48.dp)
                        .testTag("open_dev_workflow_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Jalankan Build Tes", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onCopyWorkflowWindows,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("copy_dev_workflow_windows_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = RoyalNavy, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Salin Link", fontSize = 12.sp, color = RoyalNavy, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun StagingDownloadCard(
    title: String,
    subtitle: String,
    url: String,
    installTag: String,
    copyTag: String,
    onInstallAndroid: () -> Unit,
    onCopyWindows: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureCanvas,
        border = BorderStroke(1.dp, HairlineOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontWeight = FontWeight.Bold, color = InkPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                Text(
                    text = url,
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onInstallAndroid,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag(installTag)
                ) {
                    Icon(Icons.Rounded.Android, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Android", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onCopyWindows,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag(copyTag)
                ) {
                    Icon(Icons.Rounded.LaptopWindows, contentDescription = null, tint = RoyalNavy, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = RoyalNavy, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Windows", fontSize = 12.sp, color = RoyalNavy, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun DevStagingDialogs(
    draft: DevStagingConfig,
    showUpdatePreview: Boolean,
    showMaintPreview: Boolean,
    showPromoteConfirm: Boolean,
    testMaint: Boolean,
    testMaintMsg: String,
    onDismissUpdatePreview: () -> Unit,
    onDownloadPreviewApk: (String) -> Unit,
    onDismissMaintPreview: () -> Unit,
    onDismissPromoteConfirm: () -> Unit,
    onConfirmPromote: () -> Unit
) {
    if (showUpdatePreview) {
        AlertDialog(
            onDismissRequest = onDismissUpdatePreview,
            containerColor = PureCanvas,
            title = {
                Text(
                    "Pratinjau: Update Tersedia v${draft.latestVersionName.ifBlank { "1.0-dev" }}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Ini adalah pratinjau dialog yang akan dilihat pengguna saat rilis dipromosikan (Build ${draft.latestVersionCode}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Surface(shape = RoundedCornerShape(12.dp), color = IceCard, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = draft.releaseNotes.ifBlank { "Pembaruan performa, fitur terbaru, dan perbaikan bug." },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismissUpdatePreview()
                        onDownloadPreviewApk(draft.mainApkUrl)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy)
                ) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Unduh APK Tes")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissUpdatePreview) { Text("Tutup") }
            }
        )
    }

    if (showMaintPreview) {
        AlertDialog(
            onDismissRequest = onDismissMaintPreview,
            containerColor = PureCanvas,
            title = { Text("Pratinjau: Mode Pemeliharaan", fontWeight = FontWeight.Bold) },
            text = {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WarningAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (testMaint) "Status Tes: AKTIF" else "Status Tes: NONAKTIF (Simulasi)",
                            fontWeight = FontWeight.Bold,
                            color = WarningAmber,
                            fontSize = 12.sp
                        )
                        Text(
                            text = testMaintMsg.ifBlank { "Sistem sedang dalam pemeliharaan berkala." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPrimary
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = onDismissMaintPreview, colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy)) {
                    Text("Selesai")
                }
            }
        )
    }

    if (showPromoteConfirm) {
        AlertDialog(
            onDismissRequest = onDismissPromoteConfirm,
            containerColor = PureCanvas,
            title = { Text("Promosikan ke Update All?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Build v${draft.latestVersionName.removeSuffix("-dev").ifBlank { "-" }} (Build ${draft.latestVersionCode}) akan dikirim ke semua pengguna aplikasi SkripsiKu Utama.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmPromote,
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                ) { Text("Ya, Promosikan") }
            },
            dismissButton = {
                TextButton(onClick = onDismissPromoteConfirm) { Text("Batal") }
            }
        )
    }
}
