package com.aistudio.skripsiku.admin.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LaptopWindows
import androidx.compose.material.icons.rounded.Verified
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
import com.aistudio.skripsiku.admin.ui.theme.NeuInset
import com.aistudio.skripsiku.admin.ui.theme.OnCopperDark
import com.aistudio.skripsiku.admin.ui.theme.PureCanvas
import com.aistudio.skripsiku.admin.ui.theme.RoyalNavy
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreen
import com.aistudio.skripsiku.admin.ui.theme.WarningAmber
import com.aistudio.skripsiku.admin.ui.theme.neuInset

@Composable
internal fun ComparisonBadgeCard(
    title: String,
    version: String,
    buildLabel: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.neuInset(
            cornerRadius = 16.dp,
            depth = 3.dp,
            backgroundColor = NeuInset
        )
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 11.sp, color = InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(version, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(buildLabel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = RoyalNavy)
        }
    }
}

@Composable
internal fun PermanentStagingStatusBanner(
    versionName: String,
    versionCode: Long,
    branch: String,
    sizeMbText: String,
    publishedAt: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SuccessGreen.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.40f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Verified, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                Text(
                    "Tautan Permanen Aktif & Otomatis Sinkron",
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    fontSize = 13.sp
                )
            }
            Text(
                "Build #$versionCode ($versionName) • Branch $branch" +
                    (if (sizeMbText.isNotBlank()) " • $sizeMbText" else "") +
                    (if (publishedAt.isNotBlank()) "\nDiperbarui: ${publishedAt.take(19).replace('T', ' ')}" else ""),
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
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
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = OnCopperDark),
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
internal fun LaptopDevCard(
    title: String,
    subtitle: String,
    laptopUrl: String,
    batUrl: String,
    onOpenBrowser: () -> Unit,
    onCopyLaptopLink: () -> Unit,
    onDownloadBat: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureCanvas,
        border = BorderStroke(1.5.dp, RoyalNavy.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.LaptopWindows, contentDescription = null, tint = RoyalNavy, modifier = Modifier.size(18.dp))
                    Text(title, fontWeight = FontWeight.ExtraBold, color = InkPrimary)
                }
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                Text(
                    text = laptopUrl,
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
                    onClick = onOpenBrowser,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = OnCopperDark),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_laptop_dev_browser_button")
                ) {
                    Icon(Icons.Rounded.LaptopWindows, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Buka Web", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onCopyLaptopLink,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("copy_laptop_dev_url_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = RoyalNavy, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Salin Link", fontSize = 12.sp, color = RoyalNavy, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
            OutlinedButton(
                onClick = onDownloadBat,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("download_laptop_bat_button")
            ) {
                Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = RoyalNavy, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "Unduh Launcher Windows (.bat) • ${batUrl.substringAfterLast('/')}",
                    fontSize = 12.sp,
                    color = RoyalNavy,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
            containerColor = IceCard,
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
                    Surface(shape = RoundedCornerShape(12.dp), color = PureCanvas, modifier = Modifier.fillMaxWidth()) {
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
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = OnCopperDark)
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
            containerColor = IceCard,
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
                Button(onClick = onDismissMaintPreview, colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = OnCopperDark)) {
                    Text("Selesai")
                }
            }
        )
    }

    if (showPromoteConfirm) {
        AlertDialog(
            onDismissRequest = onDismissPromoteConfirm,
            containerColor = IceCard,
            title = { Text("Promosikan ke Update All?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Build v${draft.latestVersionName.removeSuffix("-dev").ifBlank { "-" }} (Build ${draft.latestVersionCode}) akan dikirim ke semua pengguna aplikasi KALAM Utama.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmPromote,
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = OnCopperDark)
                ) { Text("Ya, Promosikan") }
            },
            dismissButton = {
                TextButton(onClick = onDismissPromoteConfirm) { Text("Batal") }
            }
        )
    }
}
