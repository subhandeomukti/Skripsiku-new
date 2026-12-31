package com.aistudio.skripsiku.admin.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Visibility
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
import com.aistudio.skripsiku.admin.data.UserDocumentEntry
import com.aistudio.skripsiku.admin.ui.theme.CharcoalCard
import com.aistudio.skripsiku.admin.ui.theme.DangerCoral
import com.aistudio.skripsiku.admin.ui.theme.GoldBorderStrong
import com.aistudio.skripsiku.admin.ui.theme.HairlineOutline
import com.aistudio.skripsiku.admin.ui.theme.IceCard
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.NeuSurface
import com.aistudio.skripsiku.admin.ui.theme.OnCopperDark
import com.aistudio.skripsiku.admin.ui.theme.PureCanvas
import com.aistudio.skripsiku.admin.ui.theme.RoyalNavy
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreen
import com.aistudio.skripsiku.admin.ui.theme.WarningAmber
import com.aistudio.skripsiku.admin.ui.theme.neuRaised
import java.util.Locale

@Composable
fun DevStagingTab(
    ui: AdminDashboardUiState,
    isFounder: Boolean,
    onAutoRefreshDevBuild: () -> Unit,
    onFetchDevBuild: () -> Unit,
    onSaveDevConfig: (DevStagingConfig) -> Unit,
    onPromoteToProduction: (DevStagingConfig) -> Unit,
    onRefreshUserDocs: () -> Unit,
    onOpenUserDoc: (UserDocumentEntry) -> Unit,
    onDeleteAdminLoginLog: (String) -> Unit,
    onClearAdminLoginLogs: () -> Unit,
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
    var laptopDevUrl by remember { mutableStateOf(dev.laptopDevUrl) }
    var laptopBatUrl by remember { mutableStateOf(dev.laptopBatUrl) }
    var mainApkUrl by remember { mutableStateOf(dev.mainApkUrl) }
    var adminApkUrl by remember { mutableStateOf(dev.adminApkUrl) }
    var releaseNotes by remember { mutableStateOf(dev.releaseNotes) }
    var testMaint by remember { mutableStateOf(dev.testMaintenance) }
    var testMaintMsg by remember { mutableStateOf(dev.testMaintenanceMessage) }

    var showOptionalApkCards by remember { mutableStateOf(false) }
    var showAdvancedFields by remember { mutableStateOf(false) }
    var showUpdatePreview by remember { mutableStateOf(false) }
    var showMaintPreview by remember { mutableStateOf(false) }
    var showPromoteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(isFounder) {
        onAutoRefreshDevBuild()
    }

    LaunchedEffect(dev) {
        devVersionUrl = dev.devVersionUrl.ifBlank { AdminConfig.DEFAULT_DEV_VERSION_URL }
        stagingBranch = dev.stagingBranch.ifBlank { AdminConfig.DEFAULT_DEV_BRANCH }
        verCode = (if (dev.latestVersionCode > 0L) dev.latestVersionCode else AdminConfig.DEFAULT_DEV_VERSION_CODE).toString()
        verName = dev.latestVersionName.ifBlank { AdminConfig.DEFAULT_DEV_VERSION_NAME }
        laptopDevUrl = dev.laptopDevUrl.ifBlank { AdminConfig.DEFAULT_DEV_LAPTOP_URL }
        laptopBatUrl = dev.laptopBatUrl.ifBlank { AdminConfig.DEFAULT_DEV_LAPTOP_BAT_URL }
        mainApkUrl = dev.mainApkUrl.ifBlank { AdminConfig.DEFAULT_DEV_MAIN_APK_URL }
        adminApkUrl = dev.adminApkUrl.ifBlank { AdminConfig.DEFAULT_DEV_ADMIN_APK_URL }
        releaseNotes = dev.releaseNotes.ifBlank { AdminConfig.DEFAULT_DEV_NOTES }
        testMaint = dev.testMaintenance
        testMaintMsg = dev.testMaintenanceMessage.ifBlank {
            "Pratinjau pemeliharaan khusus Founder sebelum rilis publik."
        }
    }

    fun buildDraftConfig(): DevStagingConfig = dev.copy(
        devVersionUrl = devVersionUrl.trim().ifBlank { AdminConfig.DEFAULT_DEV_VERSION_URL },
        stagingBranch = stagingBranch.trim().ifBlank { AdminConfig.DEFAULT_DEV_BRANCH },
        latestVersionCode = verCode.toLongOrNull() ?: AdminConfig.DEFAULT_DEV_VERSION_CODE,
        latestVersionName = verName.trim().ifBlank { AdminConfig.DEFAULT_DEV_VERSION_NAME },
        laptopDevUrl = laptopDevUrl.trim().ifBlank { AdminConfig.DEFAULT_DEV_LAPTOP_URL },
        laptopBatUrl = laptopBatUrl.trim().ifBlank { AdminConfig.DEFAULT_DEV_LAPTOP_BAT_URL },
        mainApkUrl = mainApkUrl.trim().ifBlank { AdminConfig.DEFAULT_DEV_MAIN_APK_URL },
        adminApkUrl = adminApkUrl.trim().ifBlank { AdminConfig.DEFAULT_DEV_ADMIN_APK_URL },
        releaseUrl = dev.releaseUrl.ifBlank { AdminConfig.DEFAULT_DEV_RELEASE_TAG_URL },
        releaseNotes = releaseNotes.trim().ifBlank { AdminConfig.DEFAULT_DEV_NOTES },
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
        onStatusMessage("$label disalin ke clipboard (siap dibuka di Laptop / Chrome / Edge).")
    }

    val activeVersionCode = if (dev.latestVersionCode > 0L) dev.latestVersionCode else AdminConfig.DEFAULT_DEV_VERSION_CODE
    val activeVersionName = dev.latestVersionName.ifBlank { AdminConfig.DEFAULT_DEV_VERSION_NAME }
    val sizeMbText = if (dev.sizeBytes > 0L) {
        String.format(Locale.US, "%.1f MB", dev.sizeBytes / (1024.0 * 1024.0))
    } else {
        ""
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
                color = NeuSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .neuRaised(cornerRadius = 22.dp, elevation = 5.dp, backgroundColor = NeuSurface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = RoyalNavy.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, GoldBorderStrong)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Science, contentDescription = null, tint = RoyalNavy, modifier = Modifier.size(14.dp))
                            Text("KHUSUS FOUNDER • LINK PERMANEN", color = RoyalNavy, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Text(
                        "Pratinjau & Uji Build Developer",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkPrimary
                    )
                    Text(
                        "Semua tautan dev-staging sudah tersimpan permanen dan otomatis sinkron setiap kali menu ini dibuka.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ComparisonBadgeCard(
                            title = "Server Tes",
                            version = "v$activeVersionName",
                            buildLabel = "Build $activeVersionCode",
                            modifier = Modifier.weight(1f)
                        )
                        ComparisonBadgeCard(
                            title = "Publik (Update All)",
                            version = if (ui.updateConfig.latestVersionCode > 0L) "v${ui.updateConfig.latestVersionName.ifBlank { "-" }}" else "Belum rilis",
                            buildLabel = "Build ${ui.updateConfig.latestVersionCode}",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onFetchDevBuild,
                            enabled = !ui.isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = OnCopperDark),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("fetch_dev_staging_button")
                        ) {
                            if (ui.isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = OnCopperDark)
                                Spacer(Modifier.width(6.dp))
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                            }
                            Text("Segarkan Build", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { openUrl(AdminConfig.DEFAULT_DEV_WORKFLOW_URL, "GitHub Actions Build Tes") },
                            border = BorderStroke(1.dp, GoldBorderStrong),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_dev_workflow_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Build Baru", color = InkPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            UserDocumentsLogCard(
                docs = ui.allUserDocuments,
                isLoading = ui.loadingAllUserDocuments,
                onRefresh = onRefreshUserDocs,
                onOpenDoc = onOpenUserDoc
            )
        }

        item {
            AdminLoginLogsCard(
                logs = ui.adminLoginLogs,
                isBusy = ui.isBusy,
                onDeleteLog = onDeleteAdminLoginLog,
                onClearAll = onClearAdminLoginLogs
            )
        }

        item {
            FrostCard(containerColor = IceCard, border = null) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Kalam (Dev) — Khusus di Laptop", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
                    PermanentStagingStatusBanner(
                        versionName = activeVersionName,
                        versionCode = activeVersionCode,
                        branch = stagingBranch.ifBlank { AdminConfig.DEFAULT_DEV_BRANCH },
                        sizeMbText = sizeMbText,
                        publishedAt = dev.publishedAt.ifBlank { AdminConfig.DEFAULT_DEV_PUBLISHED_AT }
                    )

                    val activeLaptopUrl = laptopDevUrl.ifBlank { AdminConfig.DEFAULT_DEV_LAPTOP_URL }
                    val activeBatUrl = laptopBatUrl.ifBlank { AdminConfig.DEFAULT_DEV_LAPTOP_BAT_URL }
                    LaptopDevCard(
                        title = "Kalam (Dev) — Aplikasi Laptop",
                        subtitle = "Buka di Chrome/Edge Laptop lalu klik Pasang di Laptop, atau jalankan launcher Windows.",
                        laptopUrl = activeLaptopUrl,
                        batUrl = activeBatUrl,
                        onOpenBrowser = { openUrl(activeLaptopUrl, "Kalam (Dev) Laptop") },
                        onCopyLaptopLink = { copyUrl(activeLaptopUrl, "Link Kalam (Dev) Laptop") },
                        onDownloadBat = { openUrl(activeBatUrl, "Launcher Windows Kalam Dev (.bat)") }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clickable { showOptionalApkCards = !showOptionalApkCards },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "APK Android Opsional (Jika Perlu Uji di HP)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = RoyalNavy
                        )
                        Icon(
                            if (showOptionalApkCards) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Tampilkan APK Android opsional",
                            tint = RoyalNavy
                        )
                    }

                    AnimatedVisibility(visible = showOptionalApkCards) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            StagingDownloadCard(
                                title = "Kalam (Dev Utama APK)",
                                subtitle = "Opsional untuk HP Android (nama aplikasi: Kalam)",
                                url = mainApkUrl.ifBlank { AdminConfig.DEFAULT_DEV_MAIN_APK_URL },
                                installTag = "install_dev_main_apk_button",
                                copyTag = "copy_dev_main_apk_windows_button",
                                onInstallAndroid = { openUrl(mainApkUrl.ifBlank { AdminConfig.DEFAULT_DEV_MAIN_APK_URL }, "Kalam (Dev Utama)") },
                                onCopyWindows = { copyUrl(mainApkUrl.ifBlank { AdminConfig.DEFAULT_DEV_MAIN_APK_URL }, "Link Kalam Dev APK") }
                            )

                            StagingDownloadCard(
                                title = "Kalam Admin (Dev APK)",
                                subtitle = "Opsional untuk HP Android (nama aplikasi: Kalam Admin)",
                                url = adminApkUrl.ifBlank { AdminConfig.DEFAULT_DEV_ADMIN_APK_URL },
                                installTag = "install_dev_admin_apk_button",
                                copyTag = "copy_dev_admin_apk_windows_button",
                                onInstallAndroid = { openUrl(adminApkUrl.ifBlank { AdminConfig.DEFAULT_DEV_ADMIN_APK_URL }, "Kalam Admin (Dev)") },
                                onCopyWindows = { copyUrl(adminApkUrl.ifBlank { AdminConfig.DEFAULT_DEV_ADMIN_APK_URL }, "Link Kalam Admin Dev APK") }
                            )
                        }
                    }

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
                        Text("Buka Halaman Rilis dev-staging", color = RoyalNavy, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                    Text("Pratinjau UI & Simulasi Maintenance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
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

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clickable { showAdvancedFields = !showAdvancedFields },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Pengaturan URL & Data Lanjutan (Opsional)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = RoyalNavy
                        )
                        Icon(
                            if (showAdvancedFields) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Buka pengaturan lanjutan",
                            tint = RoyalNavy
                        )
                    }

                    AnimatedVisibility(visible = showAdvancedFields) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = devVersionUrl,
                                onValueChange = { devVersionUrl = it },
                                label = { Text("URL Manifest Server Tes (dev-version.json)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                value = laptopDevUrl,
                                onValueChange = { laptopDevUrl = it },
                                label = { Text("URL Kalam (Dev) Laptop") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = laptopBatUrl,
                                onValueChange = { laptopBatUrl = it },
                                label = { Text("URL Launcher Windows (.bat)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = mainApkUrl,
                                onValueChange = { mainApkUrl = it },
                                label = { Text("URL APK Utama Tes (Opsional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = adminApkUrl,
                                onValueChange = { adminApkUrl = it },
                                label = { Text("URL APK Admin Tes (Opsional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = releaseNotes,
                                onValueChange = { releaseNotes = it },
                                label = { Text("Catatan Rilis Tes") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = testMaintMsg,
                                onValueChange = { testMaintMsg = it },
                                label = { Text("Pesan Pratinjau Maintenance") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TextButton(
                                    onClick = {
                                        devVersionUrl = AdminConfig.DEFAULT_DEV_VERSION_URL
                                        stagingBranch = AdminConfig.DEFAULT_DEV_BRANCH
                                        laptopDevUrl = AdminConfig.DEFAULT_DEV_LAPTOP_URL
                                        laptopBatUrl = AdminConfig.DEFAULT_DEV_LAPTOP_BAT_URL
                                        mainApkUrl = AdminConfig.DEFAULT_DEV_MAIN_APK_URL
                                        adminApkUrl = AdminConfig.DEFAULT_DEV_ADMIN_APK_URL
                                        onStatusMessage("Dikembalikan ke tautan permanen GitHub dev-staging.")
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Reset Permanen", color = RoyalNavy)
                                }
                                Button(
                                    onClick = { onSaveDevConfig(buildDraftConfig()) },
                                    enabled = !ui.isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = OnCopperDark),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("save_dev_staging_button")
                                ) {
                                    Text("Simpan", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            FrostCard(
                containerColor = IceCard,
                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Promosikan ke Publik", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
                    Text(
                        "Jika pengujian KALAM (Dev) di Laptop sudah aman, kirim pembaruan ini ke Update All untuk semua pengguna KALAM.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Button(
                        onClick = { showPromoteConfirm = true },
                        enabled = !ui.isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = OnCopperDark),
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

    val draft = buildDraftConfig()
    DevStagingDialogs(
        draft = draft,
        showUpdatePreview = showUpdatePreview,
        showMaintPreview = showMaintPreview,
        showPromoteConfirm = showPromoteConfirm,
        testMaint = testMaint,
        testMaintMsg = testMaintMsg,
        onDismissUpdatePreview = { showUpdatePreview = false },
        onDownloadPreviewApk = { url -> openUrl(url.ifBlank { AdminConfig.DEFAULT_DEV_MAIN_APK_URL }, "Kalam (Dev Utama)") },
        onDismissMaintPreview = { showMaintPreview = false },
        onDismissPromoteConfirm = { showPromoteConfirm = false },
        onConfirmPromote = {
            showPromoteConfirm = false
            onPromoteToProduction(draft)
        }
    )
}
