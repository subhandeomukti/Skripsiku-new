package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.firebase.getStoredAppCheckDebugToken
import com.example.data.update.AdminDefaults
import com.example.data.update.AdminSettings
import com.example.data.update.RemoteAppVersion
import com.google.firebase.appcheck.FirebaseAppCheck
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.platform.LocalUriHandler
import com.example.data.model.LecturerRoleRecord
import com.example.data.model.ReportStatus
import com.example.data.model.ReportSubmissionType
import com.example.data.model.RoleAuditLogItem
import com.example.data.model.TemplateReportItem
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.History
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.theme.AccentCobalt
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineBorderStrong
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkMutedTeal
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintGlow
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PillSurfaceNeutral
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfaceSubtle
import android.net.Uri
import com.example.data.firebase.JumpscareConfig
import com.example.data.firebase.UserActivityLog
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark

private enum class AdminSectionTab(val label: String) {
    ALL("Semua"),
    GMAIL_LOGS("Log Gmail"),
    JUMPSCARE("Jumpscare"),
    UPDATE_APK("Update APK"),
    MODERATION_SYSTEM("Admin & Sistem")
}

sealed interface UpdateCheckUiState {
    data object Idle : UpdateCheckUiState
    data object Checking : UpdateCheckUiState
    data class Checked(val version: RemoteAppVersion) : UpdateCheckUiState
    data class Error(val message: String) : UpdateCheckUiState
}

sealed interface UpdateDownloadUiState {
    data object Idle : UpdateDownloadUiState
    data class Downloading(val progress: Float, val downloadedBytes: Long, val totalBytes: Long) : UpdateDownloadUiState
    data class ReadyToInstall(val filePath: String) : UpdateDownloadUiState
    data class PermissionNeeded(val filePath: String) : UpdateDownloadUiState
    data class Error(val message: String) : UpdateDownloadUiState
}

@Composable
fun AdminScreen(
    currentUserEmail: String,
    currentUserId: String,
    isFounder: Boolean = false,
    authProviderLabel: String,
    firestoreDatabaseId: String,
    storageBucketLabel: String,
    totalDocs: Int,
    totalWords: Long,
    adminSettings: AdminSettings,
    activeUpdateUrl: String = adminSettings.updateUrl,
    cloudAdminEmails: Set<String> = emptySet(),
    isUpdatingCloudAdmin: Boolean = false,
    userLogs: List<UserActivityLog> = emptyList(),
    resettingQuotaUserId: String? = null,
    onResetUserQuota: (UserActivityLog) -> Unit = {},
    onOpenUserDocuments: (UserActivityLog) -> Unit = {},
    onDeleteUserLog: (String) -> Unit = {},
    updateCheckState: UpdateCheckUiState,
    updateDownloadState: UpdateDownloadUiState,
    onCheckUpdate: () -> Unit,
    onDownloadAndInstall: (RemoteAppVersion) -> Unit,
    onOpenInstallPermission: () -> Unit,
    onInstallDownloaded: (String) -> Unit,
    onSaveUpdateUrl: (String) -> Unit,
    onResetUpdateUrl: () -> Unit,
    onAddAdminEmail: (String) -> Unit,
    onRemoveAdminEmail: (String) -> Unit,
    templateReports: List<TemplateReportItem> = emptyList(),
    onUpdateReportStatus: (String, ReportStatus, String) -> Unit = { _, _, _ -> },
    onPublishReportAsTemplate: (TemplateReportItem, String) -> Unit = { _, _ -> },
    isMaintenanceActive: Boolean = false,
    initialMaintenanceMessage: String = "",
    onSaveMaintenanceMode: (Boolean, String) -> Unit = { _, _ -> },
    lecturerRoles: List<LecturerRoleRecord> = emptyList(),
    roleAuditLogs: List<RoleAuditLogItem> = emptyList(),
    isUpdatingLecturerRole: Boolean = false,
    onSetLecturerRole: (email: String, name: String, inst: String, active: Boolean, reason: String) -> Unit = { _, _, _, _, _ -> },
    onDeleteLecturerRole: (email: String) -> Unit = {},
    jumpscareConfig: JumpscareConfig? = null,
    isUploadingJumpscare: Boolean = false,
    jumpscareUploadProgress: Float = 0f,
    jumpscareUploadStatus: String = "",
    isTriggeringJumpscare: Boolean = false,
    onUploadJumpscareMedia: (Uri, Boolean, String, Int, Boolean, Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onTriggerJumpscareNow: (String, Int, Boolean, Boolean) -> Unit = { _, _, _, _ -> },
    onStopJumpscare: () -> Unit = {},
    onDeleteJumpscareMedia: () -> Unit = {},
    onPreviewJumpscareLocal: (JumpscareConfig) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val uriHandler = LocalUriHandler.current
    var selectedSectionTab by remember { mutableStateOf(AdminSectionTab.ALL) }
    var reportFilter by remember { mutableStateOf<ReportStatus?>(null) }
    var moderatingReport by remember { mutableStateOf<TemplateReportItem?>(null) }
    var modNoteDraft by remember { mutableStateOf("") }
    var maintenanceActiveDraft by remember(isMaintenanceActive) { mutableStateOf(isMaintenanceActive) }
    var maintenanceMsgDraft by remember(initialMaintenanceMessage) { mutableStateOf(initialMaintenanceMessage) }
    var lecturerEmailDraft by remember { mutableStateOf("") }
    var lecturerNameDraft by remember { mutableStateOf("") }
    var lecturerInstDraft by remember { mutableStateOf("") }
    var lecturerReasonDraft by remember { mutableStateOf("") }
    var lecturerInputError by remember { mutableStateOf<String?>(null) }
    var pendingDeleteLecturer by remember { mutableStateOf<LecturerRoleRecord?>(null) }

    val context = LocalContext.current
    var urlDraft by remember(activeUpdateUrl) { mutableStateOf(activeUpdateUrl) }
    var newAdminDraft by remember { mutableStateOf("") }
    var adminInputError by remember { mutableStateOf<String?>(null) }
    var debugToken by remember { mutableStateOf<String?>(null) }
    var copiedToken by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (BuildConfig.DEBUG) {
            debugToken = getStoredAppCheckDebugToken(context)
            if (debugToken.isNullOrBlank()) {
                runCatching { FirebaseAppCheck.getInstance().getAppCheckToken(false) }
                    .getOrNull()
                    ?.addOnCompleteListener {
                        debugToken = getStoredAppCheckDebugToken(context)
                    }
            }
        }
    }

    val latestVersion = (updateCheckState as? UpdateCheckUiState.Checked)?.version
    val hasUpdate = latestVersion?.isUpdateAvailable == true
    val remoteAdmins = latestVersion?.adminEmails.orEmpty()

    val darkFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ObsidianBlack,
        unfocusedBorderColor = HairlineBorderStrong,
        focusedLabelColor = ObsidianBlack,
        unfocusedLabelColor = InkSecondary,
        focusedTextColor = InkPrimary,
        unfocusedTextColor = InkPrimary,
        cursorColor = ObsidianBlack
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali", tint = TextOnDark)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isFounder) {
                            Image(
                                painter = painterResource(R.drawable.ic_founder_crown),
                                contentDescription = "Mahkota Founder",
                                modifier = Modifier
                                    .size(26.dp)
                                    .testTag("founder_crown_header")
                            )
                        }
                        Text(
                            text = if (isFounder) "Menu Founder" else "Menu Admin",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextOnDark
                        )
                    }
                    Text(
                        text = if (isFounder) {
                            "Kontrol penuh Founder, log pengguna, update APK & RBAC"
                        } else {
                            "Manajemen Role Dosen & moderasi report/usulan"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedOnDark
                    )
                }
                if (isFounder) {
                    StatusPill(
                        text = "Founder",
                        containerColor = AmberSoft,
                        contentColor = AmberGold
                    )
                } else {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = "Admin", tint = MintGlow, modifier = Modifier.size(28.dp))
                }
            }
        }

        if (isFounder) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminSectionTab.entries.forEach { tab ->
                        val label = if (tab == AdminSectionTab.GMAIL_LOGS) {
                            "${tab.label} (${userLogs.size})"
                        } else {
                            tab.label
                        }
                        FilterChip(
                            selected = selectedSectionTab == tab,
                            onClick = { selectedSectionTab = tab },
                            label = { Text(label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ObsidianBlack,
                                selectedLabelColor = Color.White,
                                containerColor = PillSurfaceNeutral,
                                labelColor = InkPrimary
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("admin_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }

        if (isFounder && (selectedSectionTab == AdminSectionTab.ALL || selectedSectionTab == AdminSectionTab.GMAIL_LOGS)) {
            item {
                AdminUserActivitySection(
                    userLogs = userLogs,
                    resettingQuotaUserId = resettingQuotaUserId,
                    onResetUserQuota = onResetUserQuota,
                    onOpenUserDocuments = onOpenUserDocuments,
                    onDeleteUserLog = onDeleteUserLog
                )
            }
        }

        if (isFounder && (selectedSectionTab == AdminSectionTab.ALL || selectedSectionTab == AdminSectionTab.JUMPSCARE)) {
            item {
                FounderJumpscareCard(
                    config = jumpscareConfig,
                    isUploading = isUploadingJumpscare,
                    uploadProgress = jumpscareUploadProgress,
                    uploadStatusText = jumpscareUploadStatus,
                    isTriggering = isTriggeringJumpscare,
                    onUploadMedia = onUploadJumpscareMedia,
                    onTriggerNow = onTriggerJumpscareNow,
                    onStopActive = onStopJumpscare,
                    onDeleteMedia = onDeleteJumpscareMedia,
                    onPreviewLocal = onPreviewJumpscareLocal
                )
            }
        }

        if (isFounder && (selectedSectionTab == AdminSectionTab.ALL || selectedSectionTab == AdminSectionTab.UPDATE_APK)) {
        item {
            FrostedLightCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = InkDarkTeal)
                        Text("Pembaruan APK", style = MaterialTheme.typography.titleLarge, color = InkDarkTeal)
                    }
                    when {
                        hasUpdate -> StatusPill(text = "Update Tersedia", containerColor = Color(0xFFFEE2E2), contentColor = Color(0xFF991B1B))
                        latestVersion != null -> StatusPill(text = "Sudah Terbaru", containerColor = SuccessGreenSoft, contentColor = Color(0xFF166534))
                        else -> StatusPill(text = "Belum Dicek", containerColor = PillSurfaceNeutral, contentColor = InkPrimary)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = InkDarkTeal.copy(alpha = 0.06f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Terinstal di HP", style = MaterialTheme.typography.labelSmall, color = InkMutedTeal)
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkDarkTeal
                            )
                            Text("Build #${BuildConfig.VERSION_CODE}", style = MaterialTheme.typography.bodySmall, color = InkMutedTeal)
                        }
                    }
                    Surface(
                        color = InkDarkTeal.copy(alpha = 0.06f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Terbaru di Server", style = MaterialTheme.typography.labelSmall, color = InkMutedTeal)
                            Text(
                                text = latestVersion?.let { "v${it.versionName}" } ?: "—",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkDarkTeal
                            )
                            Text(
                                text = latestVersion?.let { "Build #${it.versionCode}" } ?: "Ketuk Cek Update",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMutedTeal
                            )
                        }
                    }
                }

                if (latestVersion != null) {
                    Spacer(Modifier.height(10.dp))
                    if (latestVersion.releaseNotes.isNotBlank()) {
                        Text("Catatan Rilis: ${latestVersion.releaseNotes}", style = MaterialTheme.typography.bodySmall, color = InkDarkTeal)
                    }
                    if (latestVersion.publishedAt.isNotBlank()) {
                        Text("Diterbitkan: ${latestVersion.publishedAt}", style = MaterialTheme.typography.labelSmall, color = InkMutedTeal)
                    }
                    if (latestVersion.sha256.isNotBlank()) {
                        Text(
                            text = "SHA-256: ${latestVersion.sha256.take(24)}…",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMutedTeal
                        )
                    }
                }

                if (updateCheckState is UpdateCheckUiState.Error) {
                    Spacer(Modifier.height(10.dp))
                    Surface(color = Color(0xFFFEE2E2), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = Color(0xFF991B1B), modifier = Modifier.size(18.dp))
                            Text(updateCheckState.message, style = MaterialTheme.typography.bodySmall, color = Color(0xFF991B1B))
                        }
                    }
                }

                when (updateDownloadState) {
                    is UpdateDownloadUiState.Idle -> Unit
                    is UpdateDownloadUiState.Downloading -> {
                        Spacer(Modifier.height(12.dp))
                        val mbDone = "%.1f".format(updateDownloadState.downloadedBytes / (1024.0 * 1024.0))
                        val mbTotal = if (updateDownloadState.totalBytes > 0L) {
                            " / ${"%.1f".format(updateDownloadState.totalBytes / (1024.0 * 1024.0))} MB"
                        } else ""
                        Text(
                            text = "Mengunduh APK… ${(updateDownloadState.progress * 100).toInt()}% ($mbDone$mbTotal)",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkDarkTeal
                        )
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { updateDownloadState.progress.coerceIn(0f, 1f) },
                            color = DockActivePill,
                            trackColor = InkDarkTeal.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                        )
                    }
                    is UpdateDownloadUiState.ReadyToInstall -> {
                        Spacer(Modifier.height(10.dp))
                        Surface(color = Color(0xFFDCFCE7), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF166534), modifier = Modifier.size(18.dp))
                                Text("APK terverifikasi SHA-256 dan siap dipasang.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF166534))
                            }
                        }
                    }
                    is UpdateDownloadUiState.PermissionNeeded -> {
                        Spacer(Modifier.height(10.dp))
                        Surface(color = Color(0xFFFEF3C7), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Izinkan ${BuildConfig.APP_DISPLAY_NAME} memasang aplikasi dari sumber ini di Pengaturan Android, lalu ketuk Pasang Ulang.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF92400E)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = onOpenInstallPermission, modifier = Modifier.height(48.dp)) {
                                        Text("Buka Izin", color = Color(0xFF92400E))
                                    }
                                    Button(
                                        onClick = { onInstallDownloaded(updateDownloadState.filePath) },
                                        colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Pasang Ulang")
                                    }
                                }
                            }
                        }
                    }
                    is UpdateDownloadUiState.Error -> {
                        Spacer(Modifier.height(10.dp))
                        Surface(color = Color(0xFFFEE2E2), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = updateDownloadState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF991B1B),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onCheckUpdate,
                        enabled = updateCheckState !is UpdateCheckUiState.Checking &&
                            updateDownloadState !is UpdateDownloadUiState.Downloading,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("check_update_button")
                    ) {
                        if (updateCheckState is UpdateCheckUiState.Checking) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MintGlow, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Cek Update", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (latestVersion != null && hasUpdate) {
                        Button(
                            onClick = {
                                when (updateDownloadState) {
                                    is UpdateDownloadUiState.ReadyToInstall ->
                                        onInstallDownloaded(updateDownloadState.filePath)
                                    is UpdateDownloadUiState.PermissionNeeded ->
                                        onInstallDownloaded(updateDownloadState.filePath)
                                    else ->
                                        onDownloadAndInstall(latestVersion)
                                }
                            },
                            enabled = updateDownloadState !is UpdateDownloadUiState.Downloading,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF166534), contentColor = Color.White),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("download_install_update_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            val label = when (updateDownloadState) {
                                is UpdateDownloadUiState.ReadyToInstall -> "Pasang"
                                is UpdateDownloadUiState.PermissionNeeded -> "Pasang"
                                else -> "Unduh"
                            }
                            Text(label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        }

        if (!isFounder || selectedSectionTab == AdminSectionTab.ALL || selectedSectionTab == AdminSectionTab.MODERATION_SYSTEM) {
        item {
            GlassDarkCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = MintGlow, modifier = Modifier.size(20.dp))
                    Text("Akses Admin", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                }
                Text(
                    text = if (isFounder) {
                        "Email Gmail admin yang ditambahkan di sini otomatis tersimpan ke Cloud Firestore dan hanya mendapat akses Manajemen Role Dosen & Moderasi Report/Usulan."
                    } else {
                        "Daftar Founder & Admin yang terdaftar (hanya lihat). Penambahan atau penghapusan Admin hanya dapat dilakukan oleh Founder."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedOnDark,
                    modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                )

                val allAdmins = remember(cloudAdminEmails, remoteAdmins, adminSettings.extraAdminEmails) {
                    (AdminDefaults.BUILTIN_ADMINS + cloudAdminEmails + remoteAdmins + adminSettings.extraAdminEmails).sorted()
                }
                allAdmins.forEach { email ->
                    val isBuiltIn = email == AdminDefaults.PRIMARY_ADMIN_EMAIL
                    val isFromCloud = email in cloudAdminEmails
                    val isFromRemote = email in remoteAdmins
                    val canRemove = isFounder && !isBuiltIn && (isFromCloud || email in adminSettings.extraAdminEmails)
                    Surface(
                        color = SurfaceSubtle,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (isBuiltIn) 1.5.dp else 1.dp,
                            color = if (isBuiltIn) AmberGold.copy(alpha = 0.65f) else HairlineBorder
                        ),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isBuiltIn) {
                                Image(
                                    painter = painterResource(R.drawable.ic_founder_crown),
                                    contentDescription = "Mahkota Founder",
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(20.dp)
                                        .testTag("founder_crown_admin_list")
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(email, style = MaterialTheme.typography.bodySmall, fontWeight = if (isBuiltIn) FontWeight.Bold else FontWeight.Normal, color = TextOnDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = when {
                                        isBuiltIn -> "Founder Utama (Akses Penuh)"
                                        isFromCloud -> "Admin · RBAC Dosen & Moderasi Report"
                                        isFromRemote -> "Dari server version.json"
                                        else -> "Admin perangkat ini"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isBuiltIn) AmberGold else AccentCobalt
                                )
                            }
                            if (canRemove) {
                                IconButton(
                                    onClick = { onRemoveAdminEmail(email) },
                                    enabled = !isUpdatingCloudAdmin,
                                    modifier = Modifier.testTag("remove_admin_email_button")
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Hapus admin $email", tint = CoralAlert, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                if (isFounder) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newAdminDraft,
                        onValueChange = {
                            newAdminDraft = it
                            adminInputError = null
                        },
                        label = { Text("Email admin baru") },
                        singleLine = true,
                        colors = darkFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_email_input")
                    )
                    if (!adminInputError.isNullOrBlank()) {
                        Text(adminInputError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = CoralAlert, modifier = Modifier.padding(top = 4.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val clean = newAdminDraft.trim().lowercase()
                            if (!Patterns.EMAIL_ADDRESS.matcher(clean).matches()) {
                                adminInputError = "Format email admin tidak valid."
                            } else {
                                onAddAdminEmail(clean)
                                newAdminDraft = ""
                            }
                        },
                        enabled = !isUpdatingCloudAdmin,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_admin_email_button")
                    ) {
                        if (isUpdatingCloudAdmin) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(Modifier.size(8.dp))
                            Text("Menyinkronkan ke Cloud…", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Tambah Email Admin", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            GlassDarkCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = MintGlow, modifier = Modifier.size(20.dp))
                    Text("Manajemen Role & RBAC Dosen (${lecturerRoles.count { it.isActive }} Aktif)", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                }
                Text(
                    text = "Khusus Founder & Admin: tetapkan atau cabut akun Dosen di Cloud Firestore. Pastikan email sama persis dengan Gmail yang dipakai masuk di APK/Web; menu Dosen otomatis aktif setelah akun Dosen masuk ulang atau memuat ulang beranda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedOnDark,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )

                lecturerRoles.forEach { lr ->
                    Surface(
                        color = SurfaceSubtle,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${lr.displayName.ifBlank { lr.email }} · ${lr.email}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = TextOnDark)
                                Text(
                                    text = "${lr.institution.ifBlank { "Institusi" }} · Status: ${if (lr.isActive) "AKTIF (DOSEN)" else "DICABUT"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (lr.isActive) AccentCobalt else CoralAlert
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onSetLecturerRole(
                                            lr.email,
                                            lr.displayName,
                                            lr.institution,
                                            !lr.isActive,
                                            if (lr.isActive) "Pencabutan hak dosen oleh admin" else "Pengaktifan kembali hak dosen"
                                        )
                                    },
                                    enabled = !isUpdatingLecturerRole,
                                    shape = CircleShape,
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(if (lr.isActive) "Cabut" else "Aktifkan", color = if (lr.isActive) CoralAlert else AccentCobalt)
                                }
                                if (!lr.isActive) {
                                    IconButton(
                                        onClick = { pendingDeleteLecturer = lr },
                                        enabled = !isUpdatingLecturerRole,
                                        modifier = Modifier.testTag("delete_lecturer_role_${lr.email}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = "Hapus ${lr.email}",
                                            tint = CoralAlert,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = lecturerEmailDraft,
                    onValueChange = { lecturerEmailDraft = it; lecturerInputError = null },
                    label = { Text("Email Gmail Dosen") },
                    singleLine = true,
                    colors = darkFieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_lecturer_email_input")
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lecturerNameDraft,
                        onValueChange = { lecturerNameDraft = it },
                        label = { Text("Nama & Gelar") },
                        singleLine = true,
                        colors = darkFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lecturerInstDraft,
                        onValueChange = { lecturerInstDraft = it },
                        label = { Text("Kampus / Prodi") },
                        singleLine = true,
                        colors = darkFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = lecturerReasonDraft,
                    onValueChange = { lecturerReasonDraft = it },
                    label = { Text("Catatan Audit Role (mis. SK Mengajar 2026)") },
                    singleLine = true,
                    colors = darkFieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!lecturerInputError.isNullOrBlank()) {
                    Text(lecturerInputError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = CoralAlert, modifier = Modifier.padding(top = 4.dp))
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val clean = lecturerEmailDraft.trim().lowercase()
                        if (!Patterns.EMAIL_ADDRESS.matcher(clean).matches()) {
                            lecturerInputError = "Format email dosen tidak valid."
                        } else {
                            onSetLecturerRole(
                                clean,
                                lecturerNameDraft.trim().ifBlank { clean.substringBefore("@") },
                                lecturerInstDraft.trim().ifBlank { "Perguruan Tinggi" },
                                true,
                                lecturerReasonDraft.trim().ifBlank { "Penetapan akun Dosen oleh Admin" }
                            )
                            lecturerEmailDraft = ""
                            lecturerNameDraft = ""
                            lecturerInstDraft = ""
                            lecturerReasonDraft = ""
                        }
                    },
                    enabled = !isUpdatingLecturerRole,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_lecturer_role_button")
                ) {
                    Text(if (isUpdatingLecturerRole) "Menyimpan RBAC Dosen..." else "Tetapkan Akun Sebagai Dosen", fontWeight = FontWeight.Bold)
                }

                if (roleAuditLogs.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = MintGlow, modifier = Modifier.size(16.dp))
                        Text("Audit Log Perubahan Role (${roleAuditLogs.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = TextOnDark)
                    }
                    Spacer(Modifier.height(4.dp))
                    roleAuditLogs.take(8).forEach { log ->
                        Text(
                            text = "• ${log.action} -> ${log.targetEmail} oleh ${log.actorEmail} (${log.reason})",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedOnDark,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }

        item {
            GlassDarkCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Flag, contentDescription = null, tint = MintGlow, modifier = Modifier.size(20.dp))
                        Text("Moderasi Report & Usulan (${templateReports.size})", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                    }
                }
                Text(
                    text = "Usulan template baru hanya muncul di Perpustakaan setelah kamu menyetujui dan menekan Publikasikan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedOnDark,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = reportFilter == null,
                        onClick = { reportFilter = null },
                        label = { Text("Semua (${templateReports.size})", maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ObsidianBlack,
                            selectedLabelColor = Color.White,
                            containerColor = PillSurfaceNeutral,
                            labelColor = InkPrimary
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                    ReportStatus.entries.forEach { st ->
                        val count = templateReports.count { it.parsedStatus == st }
                        FilterChip(
                            selected = reportFilter == st,
                            onClick = { reportFilter = if (reportFilter == st) null else st },
                            label = { Text("${st.label} ($count)", maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ObsidianBlack,
                                selectedLabelColor = Color.White,
                                containerColor = PillSurfaceNeutral,
                                labelColor = InkPrimary
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                val filteredReps = templateReports.filter { reportFilter == null || it.parsedStatus == reportFilter }
                if (filteredReps.isEmpty()) {
                    Text(
                        text = "Tidak ada laporan / usulan pada filter ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedOnDark
                    )
                } else {
                    filteredReps.take(25).forEach { rep ->
                        Surface(
                            color = SurfaceSubtle,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(
                                        text = if (rep.parsedSubmissionType == ReportSubmissionType.USULAN_TEMPLATE) "Usulan" else "Masalah",
                                        containerColor = ObsidianBlack,
                                        contentColor = Color.White
                                    )
                                    StatusPill(
                                        text = rep.parsedStatus.label,
                                        containerColor = reportStatusBg(rep.parsedStatus),
                                        contentColor = reportStatusFg(rep.parsedStatus)
                                    )
                                }
                                Text(
                                    text = rep.templateName.ifBlank { rep.targetTemplateName },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextOnDark
                                )
                                Text(
                                    text = "${rep.institution} · ${rep.parsedCategory.shortLabel} · dari ${rep.submittedByEmail.ifBlank { rep.submittedByName }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentCobalt
                                )
                                if (rep.description.isNotBlank()) {
                                    Text(rep.description, style = MaterialTheme.typography.bodySmall, color = TextOnDark)
                                }
                                if (rep.reasonOrDetail.isNotBlank()) {
                                    Text(rep.reasonOrDetail, style = MaterialTheme.typography.bodySmall, color = TextMutedOnDark)
                                }
                                if (rep.aiHint.isNotBlank()) {
                                    Text("Catatan Awal AI: ${rep.aiHint.take(220)}", style = MaterialTheme.typography.labelSmall, color = AccentCobalt)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (rep.attachmentUrl.isNotBlank()) {
                                        TextButton(onClick = { runCatching { uriHandler.openUri(rep.attachmentUrl) } }) {
                                            Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = AccentCobalt, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("File", color = AccentCobalt)
                                        }
                                    }
                                    if (rep.screenshotUrl.isNotBlank()) {
                                        TextButton(onClick = { runCatching { uriHandler.openUri(rep.screenshotUrl) } }) {
                                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = AccentCobalt, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("Gambar", color = AccentCobalt)
                                        }
                                    }
                                }
                                if (rep.adminNote.isNotBlank()) {
                                    Text("Catatan Admin: ${rep.adminNote}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFB45309))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            moderatingReport = rep
                                            modNoteDraft = rep.adminNote
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Text("Ubah Status", color = TextOnDark, maxLines = 1)
                                    }
                                    if (rep.parsedSubmissionType == ReportSubmissionType.USULAN_TEMPLATE && rep.publishedTemplateId.isBlank()) {
                                        Button(
                                            onClick = { onPublishReportAsTemplate(rep, rep.adminNote.ifBlank { "Disetujui & dipublikasikan ke Perpustakaan Template." }) },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("Publikasikan", maxLines = 1, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        if (isFounder && (selectedSectionTab == AdminSectionTab.ALL || selectedSectionTab == AdminSectionTab.UPDATE_APK)) {
        item {
            GlassDarkCard {
                Text("Sumber version.json (Sinkron ke Semua HP)", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                Text(
                    text = "Endpoint HTTPS yang dicek otomatis di semua HP pengguna via Cloud Firestore (/app_config/update) & fallback GitHub Releases.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedOnDark,
                    modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
                )
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    label = { Text("URL version.json") },
                    singleLine = true,
                    colors = darkFieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_update_url_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            urlDraft = AdminDefaults.DEFAULT_VERSION_URL
                            onResetUpdateUrl()
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Default", color = TextOnDark)
                    }
                    Button(
                        onClick = { onSaveUpdateUrl(urlDraft) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("save_update_url_button")
                    ) {
                        Text("Simpan & Sinkron")
                    }
                }
            }
        }

        if (selectedSectionTab == AdminSectionTab.ALL || selectedSectionTab == AdminSectionTab.UPDATE_APK) {
        item {
            GlassDarkCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Build, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(20.dp))
                    Text("Mode Maintenance Server (Matikan Fitur Perangkat Lain)", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                }
                Text(
                    text = "Jika diaktifkan, seluruh perangkat pengguna lain langsung terhubung dan tidak dapat mengakses fitur aplikasi (hanya melihat surat pengumuman maintenance). Khusus akun subhandeomukti@gmail.com tetap dapat mengakses aplikasi secara penuh dan menu admin ini untuk menonaktifkan maintenance sewaktu-waktu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedOnDark,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Status Maintenance", style = MaterialTheme.typography.bodyMedium, color = TextOnDark, fontWeight = FontWeight.Bold)
                    androidx.compose.material3.Switch(
                        checked = maintenanceActiveDraft,
                        onCheckedChange = { maintenanceActiveDraft = it },
                        modifier = Modifier.testTag("admin_maintenance_switch")
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = maintenanceMsgDraft,
                    onValueChange = { maintenanceMsgDraft = it },
                    label = { Text("Pesan / Alasan Maintenance") },
                    colors = darkFieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_maintenance_msg_input")
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onSaveMaintenanceMode(maintenanceActiveDraft, maintenanceMsgDraft) },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_maintenance_button")
                ) {
                    Text("Terapkan ke Semua Perangkat", fontWeight = FontWeight.Bold)
                }
            }
        }
        }
        }

        if (isFounder && (selectedSectionTab == AdminSectionTab.ALL || selectedSectionTab == AdminSectionTab.MODERATION_SYSTEM)) {
        item {
            GlassDarkCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = MintGlow, modifier = Modifier.size(20.dp))
                    Text("Diagnostik Sistem", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                }
                Spacer(Modifier.height(8.dp))
                DiagnosticRow("Email Admin", currentUserEmail)
                DiagnosticRow("Provider Login", authProviderLabel)
                DiagnosticRow("UID", currentUserId.take(16) + "…")
                DiagnosticRow("Package ID", BuildConfig.APPLICATION_ID)
                DiagnosticRow("Firestore DB", firestoreDatabaseId)
                DiagnosticRow("Storage Bucket", storageBucketLabel)
                DiagnosticRow("Naskah Akun Ini", "$totalDocs dokumen · $totalWords kata")
                if (BuildConfig.DEBUG) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = SurfaceSubtle,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Token Debug App Check (Perangkat Ini)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MintGlow
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = debugToken ?: "Belum tersedia — jalankan 1x fitur AI lalu buka kembali halaman ini.",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = if (!debugToken.isNullOrBlank()) FontFamily.Monospace else FontFamily.Default,
                                color = TextOnDark
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Jika AI menampilkan \"Firebase App Check token is invalid\", salin token ini ke Firebase Console > App Check > Apps > Manage debug tokens.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMutedOnDark
                            )
                            if (!debugToken.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                TextButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("App Check Debug Token", debugToken))
                                        copiedToken = true
                                    },
                                    modifier = Modifier.testTag("copy_appcheck_token_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Salin Token App Check",
                                        tint = MintGlow,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.size(6.dp))
                                    Text(
                                        text = if (copiedToken) "Token tersalin" else "Salin Debug Token",
                                        color = MintGlow
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    val targetMod = moderatingReport
    if (targetMod != null) {
        AlertDialog(
            onDismissRequest = { moderatingReport = null },
            title = { Text("Tinjau Pengajuan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = targetMod.templateName.ifBlank { targetMod.targetTemplateName },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = modNoteDraft,
                        onValueChange = { modNoteDraft = it },
                        label = { Text("Catatan / alasan admin") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            ReportStatus.DIPERIKSA,
                            ReportStatus.DISETUJUI,
                            ReportStatus.PERLU_REVISI,
                            ReportStatus.DITOLAK
                        ).forEach { st ->
                            Button(
                                onClick = {
                                    onUpdateReportStatus(targetMod.id, st, modNoteDraft.trim())
                                    moderatingReport = null
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = reportStatusBg(st),
                                    contentColor = reportStatusFg(st)
                                ),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(st.label, maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { moderatingReport = null }) { Text("Tutup") }
            }
        )
    }

    val deleteTargetLecturer = pendingDeleteLecturer
    if (deleteTargetLecturer != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteLecturer = null },
            title = { Text("Hapus Data Dosen?") },
            text = {
                Text("Hapus permanen \"${deleteTargetLecturer.email}\" dari daftar RBAC Dosen?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteLecturerRole(deleteTargetLecturer.email)
                        pendingDeleteLecturer = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = Color.White),
                    modifier = Modifier.height(48.dp).testTag("confirm_delete_lecturer_role_button")
                ) {
                    Text("Hapus", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteLecturer = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextMutedOnDark)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = TextOnDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}
