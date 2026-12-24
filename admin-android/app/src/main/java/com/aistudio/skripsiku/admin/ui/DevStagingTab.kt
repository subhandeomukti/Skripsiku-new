package com.aistudio.skripsiku.admin.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LaptopWindows
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.skripsiku.admin.data.AdminConfig
import com.aistudio.skripsiku.admin.data.DevStagingConfig
import com.aistudio.skripsiku.admin.ui.theme.DangerCoral
import com.aistudio.skripsiku.admin.ui.theme.HairlineOutline
import com.aistudio.skripsiku.admin.ui.theme.IceCard
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.PureCanvas
import com.aistudio.skripsiku.admin.ui.theme.RoyalNavy
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreen
import com.aistudio.skripsiku.admin.ui.theme.WarningAmber

@Composable
fun DevStagingTab(
    ui: AdminDashboardUiState,
    isFounder: Boolean,
    onFetchDevBuild: () -> Unit,
    onSaveDevConfig: (DevStagingConfig) -> Unit,
    onPromoteToProduction: (DevStagingConfig) -> Unit,
    onStatusMessage: (String) -> Unit
) {
    if (!isFounder) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PureCanvas)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            FrostCard(containerColor = IceCard, border = BorderStroke(1.dp, HairlineOutline)) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Akses terkunci", tint = DangerCoral, modifier = Modifier.size(44.dp))
                    Text("Khusus Founder", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
                    Text(
                        "Server Tes Developer hanya dapat diakses oleh Founder untuk pratinjau update sebelum dirilis ke publik.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    val context = LocalContext.current
    val dev = ui.devStaging

    var devVersionUrl by remember { mutableStateOf(dev.devVersionUrl) }
    var stagingBranch by remember { mutableStateOf(dev.stagingBranch) }
    var verCode by remember { mutableStateOf(dev.latestVersionCode.toString()) }
    var verName by remember { mutableStateOf(dev.latestVersionName) }
    var mainApkUrl by remember { mutableStateOf(dev.mainApkUrl) }
    var adminApkUrl by remember { mutableStateOf(dev.adminApkUrl) }
    var releaseNotes by remember { mutableStateOf(dev.releaseNotes) }
    var testMaint by remember { mutableStateOf(dev.testMaintenance) }
    var testMaintMsg by remember { mutableStateOf(dev.testMaintenanceMessage) }

    var showUpdatePreview by remember { mutableStateOf(false) }
    var showMaintPreview by remember { mutableStateOf(false) }
    var showPromoteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(dev) {
        devVersionUrl = dev.devVersionUrl.ifBlank { AdminConfig.DEFAULT_DEV_VERSION_URL }
        stagingBranch = dev.stagingBranch.ifBlank { "dev" }
        verCode = dev.latestVersionCode.toString()
        verName = dev.latestVersionName
        mainApkUrl = dev.mainApkUrl.ifBlank { AdminConfig.DEFAULT_DEV_MAIN_APK_URL }
        adminApkUrl = dev.adminApkUrl.ifBlank { AdminConfig.DEFAULT_DEV_ADMIN_APK_URL }
        releaseNotes = dev.releaseNotes
        testMaint = dev.testMaintenance
        testMaintMsg = dev.testMaintenanceMessage.ifBlank {
            "Pratinjau pemeliharaan khusus Founder sebelum rilis publik."
        }
    }

    fun buildDraftConfig(): DevStagingConfig = dev.copy(
        devVersionUrl = devVersionUrl.trim().ifBlank { AdminConfig.DEFAULT_DEV_VERSION_URL },
        stagingBranch = stagingBranch.trim().ifBlank { "dev" },
        latestVersionCode = verCode.toLongOrNull() ?: 0L,
        latestVersionName = verName.trim(),
        mainApkUrl = mainApkUrl.trim().ifBlank { AdminConfig.DEFAULT_DEV_MAIN_APK_URL },
        adminApkUrl = adminApkUrl.trim().ifBlank { AdminConfig.DEFAULT_DEV_ADMIN_APK_URL },
        releaseUrl = dev.releaseUrl.ifBlank { AdminConfig.DEFAULT_DEV_RELEASE_TAG_URL },
        releaseNotes = releaseNotes.trim(),
        testMaintenance = testMaint,
        testMaintenanceMessage = testMaintMsg.trim()
    )

    fun openUrl(url: String, label: String) {
        val clean = url.trim()
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
            onStatusMessage("URL $label belum valid.")
            return
        }
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(clean)))
        }.onFailure {
            onStatusMessage("Tidak dapat membuka browser untuk $label.")
        }
    }

    fun copyUrl(url: String, label: String) {
        val clean = url.trim()
        if (clean.isBlank()) {
            onStatusMessage("Link $label masih kosong.")
            return
        }
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, clean))
        onStatusMessage("$label disalin ke clipboard (siap dibuka di Windows / Emulator).")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureCanvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = RoyalNavy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Science, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text("KHUSUS FOUNDER • SERVER TES", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Text(
                        "Pratinjau & Uji Build Developer",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        "Terisolasi penuh dari pengguna & admin lain. Cek build dari tag dev-staging, uji di Android atau Windows, baru promosikan ke Update All.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ComparisonBadgeCard(
                            title = "Server Tes",
                            version = if (dev.latestVersionCode > 0L) "v${dev.latestVersionName.ifBlank { "1.0.${dev.latestVersionCode}-dev" }}" else "Belum dicek",
                            buildLabel = "Build ${dev.latestVersionCode}",
                            modifier = Modifier.weight(1f)
                        )
                        ComparisonBadgeCard(
                            title = "Publik (Update All)",
                            version = if (ui.updateConfig.latestVersionCode > 0L) "v${ui.updateConfig.latestVersionName.ifBlank { "-" }}" else "Belum rilis",
                            buildLabel = "Build ${ui.updateConfig.latestVersionCode}",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = onFetchDevBuild,
                        enabled = !ui.isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = RoyalNavy),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("fetch_dev_staging_button")
                    ) {
                        if (ui.isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = RoyalNavy)
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("Cek Build Tes Terbaru", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            FrostCard(containerColor = IceCard, border = null) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Uji di Android & Windows", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
                    Text(
                        "Pasang langsung APK tes di HP Android Anda atau salin tautan unduhan langsung untuk dibuka di Emulator / Browser Windows.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )

                    StagingDownloadCard(
                        title = "SkripsiKu Utama Tes",
                        subtitle = "APK utama build staging (dev-staging)",
                        url = mainApkUrl.ifBlank { AdminConfig.DEFAULT_DEV_MAIN_APK_URL },
                        installTag = "install_dev_main_apk_button",
                        copyTag = "copy_dev_main_apk_windows_button",
                        onInstallAndroid = { openUrl(mainApkUrl.ifBlank { AdminConfig.DEFAULT_DEV_MAIN_APK_URL }, "SkripsiKu Utama Tes") },
                        onCopyWindows = { copyUrl(mainApkUrl.ifBlank { AdminConfig.DEFAULT_DEV_MAIN_APK_URL }, "Link SkripsiKu Utama Tes (Windows)") }
                    )

                    StagingDownloadCard(
                        title = "SkripsiKu Admin Tes",
                        subtitle = "APK admin build staging (dev-staging)",
                        url = adminApkUrl.ifBlank { AdminConfig.DEFAULT_DEV_ADMIN_APK_URL },
                        installTag = "install_dev_admin_apk_button",
                        copyTag = "copy_dev_admin_apk_windows_button",
                        onInstallAndroid = { openUrl(adminApkUrl.ifBlank { AdminConfig.DEFAULT_DEV_ADMIN_APK_URL }, "SkripsiKu Admin Tes") },
                        onCopyWindows = { copyUrl(adminApkUrl.ifBlank { AdminConfig.DEFAULT_DEV_ADMIN_APK_URL }, "Link SkripsiKu Admin Tes (Windows)") }
                    )

                    OutlinedButton(
                        onClick = { openUrl(dev.releaseUrl.ifBlank { AdminConfig.DEFAULT_DEV_RELEASE_TAG_URL }, "Rilis dev-staging") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_dev_release_page_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = RoyalNavy, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Buka Halaman Rilis dev-staging", color = RoyalNavy, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            FrostCard(containerColor = IceCard, border = null) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Pratinjau UI & Pengaturan Tes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
                    Text(
                        "Uji tampilan dialog update dan banner pemeliharaan di layar Anda sendiri sebelum mengirim ke pengguna.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showUpdatePreview = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("preview_update_dialog_button")
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, tint = RoyalNavy, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pratinjau Update", color = RoyalNavy, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { showMaintPreview = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("preview_maintenance_banner_button")
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, tint = RoyalNavy, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pratinjau Maint", color = RoyalNavy, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    OutlinedTextField(
                        value = devVersionUrl,
                        onValueChange = { devVersionUrl = it },
                        label = { Text("URL Manifest Server Tes (dev-version.json)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = stagingBranch,
                            onValueChange = { stagingBranch = it },
                            label = { Text("Branch Tes") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = verCode,
                            onValueChange = { verCode = it.filter(Char::isDigit) },
                            label = { Text("Build Code") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = verName,
                        onValueChange = { verName = it },
                        label = { Text("Version Name Tes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = mainApkUrl,
                        onValueChange = { mainApkUrl = it },
                        label = { Text("URL APK Utama Tes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = adminApkUrl,
                        onValueChange = { adminApkUrl = it },
                        label = { Text("URL APK Admin Tes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = releaseNotes,
                        onValueChange = { releaseNotes = it },
                        label = { Text("Catatan Rilis Tes") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Simulasi Maintenance Tes", fontWeight = FontWeight.SemiBold, color = InkPrimary)
                            Text("Hanya tersimpan di Server Tes Founder.", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                        Switch(
                            checked = testMaint,
                            onCheckedChange = { testMaint = it },
                            modifier = Modifier.testTag("dev_test_maintenance_switch")
                        )
                    }
                    OutlinedTextField(
                        value = testMaintMsg,
                        onValueChange = { testMaintMsg = it },
                        label = { Text("Pesan Pratinjau Maintenance") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { onSaveDevConfig(buildDraftConfig()) },
                        enabled = !ui.isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_dev_staging_button")
                    ) {
                        Text("Simpan ke Server Tes", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            FrostCard(
                containerColor = PureCanvas,
                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Promosikan ke Publik", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
                    Text(
                        "Jika pengujian di Android & Windows sudah aman, salin versi & APK Utama Server Tes ke konfigurasi Update All untuk semua pengguna.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Button(
                        onClick = { showPromoteConfirm = true },
                        enabled = !ui.isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("promote_staging_to_prod_button")
                    ) {
                        Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Promosikan Build Tes ke Update All", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showUpdatePreview) {
        val draft = buildDraftConfig()
        AlertDialog(
            onDismissRequest = { showUpdatePreview = false },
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
                        showUpdatePreview = false
                        openUrl(draft.mainApkUrl, "SkripsiKu Utama Tes")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy)
                ) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Unduh APK Tes")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdatePreview = false }) { Text("Tutup") }
            }
        )
    }

    if (showMaintPreview) {
        AlertDialog(
            onDismissRequest = { showMaintPreview = false },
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
                Button(onClick = { showMaintPreview = false }, colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy)) {
                    Text("Selesai")
                }
            }
        )
    }

    if (showPromoteConfirm) {
        val draft = buildDraftConfig()
        AlertDialog(
            onDismissRequest = { showPromoteConfirm = false },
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
                    onClick = {
                        showPromoteConfirm = false
                        onPromoteToProduction(draft)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                ) { Text("Ya, Promosikan") }
            },
            dismissButton = {
                TextButton(onClick = { showPromoteConfirm = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun ComparisonBadgeCard(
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
private fun StagingDownloadCard(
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
