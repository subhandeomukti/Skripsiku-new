package com.aistudio.skripsiku.admin.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.skripsiku.admin.BuildConfig
import com.aistudio.skripsiku.admin.data.AdminSelfUpdateUiState
import com.aistudio.skripsiku.admin.data.LecturerRoleRecord
import com.aistudio.skripsiku.admin.data.UpdateConfig
import com.aistudio.skripsiku.admin.data.UserActivityRecord
import com.aistudio.skripsiku.admin.data.UserDocSummary
import com.aistudio.skripsiku.admin.ui.theme.DangerCoral
import com.aistudio.skripsiku.admin.ui.theme.HairlineOutline
import com.aistudio.skripsiku.admin.ui.theme.IceCard
import com.aistudio.skripsiku.admin.ui.theme.InkMuted
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.OnCopperDark
import com.aistudio.skripsiku.admin.ui.theme.PureCanvas
import com.aistudio.skripsiku.admin.ui.theme.RoyalNavy
import com.aistudio.skripsiku.admin.ui.theme.SandSurface
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreen
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreenBorder
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreenDot
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreenSoft
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.delay

private fun formatTs(ts: com.google.firebase.Timestamp?): String {
    val date = ts?.toDate() ?: return "-"
    return SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")).format(date)
}

@Composable
fun LecturersTab(
    ui: AdminDashboardUiState,
    searchQuery: String,
    onSetLecturer: (String, String, String, Boolean, String) -> Unit,
    onDeleteRevokedLecturer: (String) -> Unit,
    onDeleteAuditLog: (String) -> Unit,
    onClearAuditLogs: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var inst by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var pendingDeleteLecturer by remember { mutableStateOf<LecturerRoleRecord?>(null) }
    var confirmClearLogs by remember { mutableStateOf(false) }

    val filtered = if (searchQuery.isBlank()) ui.lecturers else ui.lecturers.filter {
        it.email.contains(searchQuery, ignoreCase = true) ||
            it.displayName.contains(searchQuery, ignoreCase = true) ||
            it.institution.contains(searchQuery, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureCanvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(title = "Kelola Hak Akses Dosen (RBAC)") {
                OutlinedTextField(email, { email = it }, label = { Text("Email Google Dosen") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("dosen_email_input"))
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(name, { name = it }, label = { Text("Nama Lengkap & Gelar") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(inst, { inst = it }, label = { Text("Kampus / Fakultas") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(reason, { reason = it }, label = { Text("Alasan perubahan (Audit Log)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            onSetLecturer(email, name, inst, true, reason)
                            reason = ""
                        },
                        enabled = email.isNotBlank() && !ui.isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = OnCopperDark),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("grant_dosen_button")
                    ) { Text("Aktifkan", fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = {
                            onSetLecturer(email, name, inst, false, reason)
                            reason = ""
                        },
                        enabled = email.isNotBlank() && !ui.isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("revoke_dosen_button")
                    ) { Text("Cabut", color = DangerCoral) }
                }
            }
        }
        items(filtered, key = { it.email }) { lec ->
            FrostCard(containerColor = IceCard) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(lec.displayName.ifBlank { lec.email }, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = (if (lec.status == "ACTIVE") SuccessGreen else DangerCoral).copy(alpha = 0.14f)
                        ) {
                            Text(
                                lec.status,
                                color = if (lec.status == "ACTIVE") SuccessGreen else DangerCoral,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(lec.email, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    if (lec.institution.isNotBlank()) Text(lec.institution, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (lec.status == "ACTIVE") {
                            TextButton(
                                onClick = { onSetLecturer(lec.email, lec.displayName, lec.institution, false, "Dicabut dari list") },
                                enabled = !ui.isBusy,
                                modifier = Modifier.height(48.dp)
                            ) { Text("Cabut", color = DangerCoral) }
                        } else {
                            TextButton(
                                onClick = { onSetLecturer(lec.email, lec.displayName, lec.institution, true, "Diaktifkan ulang") },
                                enabled = !ui.isBusy,
                                modifier = Modifier.height(48.dp)
                            ) { Text("Aktifkan", color = RoyalNavy) }
                            TextButton(
                                onClick = { pendingDeleteLecturer = lec },
                                enabled = !ui.isBusy,
                                modifier = Modifier.height(48.dp).testTag("delete_revoked_dosen_button")
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = null, tint = DangerCoral)
                                Text(" Hapus", color = DangerCoral)
                            }
                        }
                    }
                }
            }
        }
        if (ui.auditLogs.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Log Audit RBAC Terbaru",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { confirmClearLogs = true },
                        enabled = !ui.isBusy,
                        modifier = Modifier.height(48.dp).testTag("clear_audit_logs_button")
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = DangerCoral)
                        Text(" Bersihkan", color = DangerCoral)
                    }
                }
            }
            items(ui.auditLogs.take(20), key = { it.id }) { log ->
                FrostCard(containerColor = IceCard, border = null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${log.action} • ${log.targetEmail}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("${log.reason} (${formatTs(log.createdAt)})", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                        IconButton(
                            onClick = { onDeleteAuditLog(log.id) },
                            enabled = !ui.isBusy
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus log audit", tint = DangerCoral)
                        }
                    }
                }
            }
        }
    }

    pendingDeleteLecturer?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteLecturer = null },
            containerColor = IceCard,
            title = { Text("Hapus Data Dosen?") },
            text = { Text("Hapus permanen ${target.displayName.ifBlank { target.email }} (${target.email}) dari daftar hak dosen?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteLecturer = null
                        onDeleteRevokedLecturer(target.email)
                    }
                ) { Text("Hapus", color = DangerCoral, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteLecturer = null }) { Text("Batal") }
            }
        )
    }

    if (confirmClearLogs) {
        AlertDialog(
            onDismissRequest = { confirmClearLogs = false },
            containerColor = IceCard,
            title = { Text("Bersihkan Log Audit?") },
            text = { Text("Semua riwayat Log Audit RBAC akan dihapus permanen. Lanjutkan?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClearLogs = false
                        onClearAuditLogs()
                    }
                ) { Text("Bersihkan", color = DangerCoral, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearLogs = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
fun UsersTab(
    ui: AdminDashboardUiState,
    isFounder: Boolean,
    searchQuery: String,
    onResetQuota: (UserActivityRecord) -> Unit,
    onInspectDocs: (UserActivityRecord) -> Unit,
    onOpenInspectedDoc: (UserActivityRecord, UserDocSummary) -> Unit,
    onCloseInspect: () -> Unit,
    onDeleteLog: (String) -> Unit
) {
    if (!isFounder) {
        Column(modifier = Modifier.fillMaxSize().background(PureCanvas).padding(16.dp)) {
            SectionCard(title = "Khusus Founder") {
                Text("Log aktivitas, reset kuota AI, dan inspeksi naskah hanya dapat diakses oleh akun Founder.", style = MaterialTheme.typography.bodyMedium)
            }
        }
        return
    }
    val filtered = if (searchQuery.isBlank()) ui.userLogs else ui.userLogs.filter {
        it.email.contains(searchQuery, ignoreCase = true) ||
            it.displayName.contains(searchQuery, ignoreCase = true)
    }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    val onlineCount = filtered.count { it.isRecentlyActive(nowMillis) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureCanvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (onlineCount > 0) SuccessGreenSoft else SandSurface,
                    border = BorderStroke(
                        1.dp,
                        if (onlineCount > 0) SuccessGreenBorder else HairlineOutline
                    ),
                    modifier = Modifier.testTag("users_online_summary_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (onlineCount > 0) SuccessGreenDot else InkMuted.copy(alpha = 0.45f))
                        )
                        Text(
                            text = "$onlineCount online",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (onlineCount > 0) SuccessGreen else InkSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = SandSurface,
                    border = BorderStroke(1.dp, HairlineOutline)
                ) {
                    Text(
                        text = "${filtered.size} pengguna",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
        items(filtered, key = { it.userId }) { u ->
            val usageHours = u.totalUsageSeconds / 3600.0
            val isOnline = u.isRecentlyActive(nowMillis)
            val statusLabel = u.formatRelativeStatus(nowMillis)
            FrostCard(
                containerColor = if (isOnline) SuccessGreenSoft.copy(alpha = 0.55f) else IceCard,
                border = BorderStroke(
                    width = if (isOnline) 1.25.dp else 1.dp,
                    color = if (isOnline) SuccessGreenBorder else HairlineOutline
                ),
                modifier = Modifier.testTag("user_log_card_${u.userId}")
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (isOnline) SuccessGreenDot else InkMuted.copy(alpha = 0.35f))
                                    .testTag("user_log_dot_${u.userId}")
                            )
                            Text(
                                text = u.displayName.ifBlank { u.email },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (isOnline) SuccessGreenSoft else SandSurface,
                            border = BorderStroke(
                                1.dp,
                                if (isOnline) SuccessGreenBorder else HairlineOutline
                            ),
                            modifier = Modifier.testTag("user_log_online_badge_${u.userId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (isOnline) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(SuccessGreenDot)
                                    )
                                }
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isOnline) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isOnline) SuccessGreen else InkSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Text(u.email, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    Text(
                        "${u.deviceModel} • ${u.appVersion} • Login: ${u.loginCount}x • Pakai: ${String.format(Locale.US, "%.1f", usageHours)} jam",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text("Kuota AI terpakai: ${u.aiQuotaUsedWords} kata (Reset: ${u.aiQuotaResetCount}x)", style = MaterialTheme.typography.bodySmall, color = RoyalNavy, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { onResetQuota(u) }, shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset kuota AI", tint = RoyalNavy)
                            Text(" Reset Kuota", color = RoyalNavy)
                        }
                        IconButton(onClick = { onInspectDocs(u) }) {
                            Icon(Icons.Rounded.Description, contentDescription = "Lihat naskah pengguna", tint = RoyalNavy)
                        }
                        IconButton(onClick = { onDeleteLog(u.userId) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus log pengguna", tint = DangerCoral)
                        }
                    }
                }
            }
        }
    }

    ui.inspectedUser?.let { target ->
        AlertDialog(
            onDismissRequest = onCloseInspect,
            containerColor = IceCard,
            title = { Text("Naskah: ${target.displayName.ifBlank { target.email }}") },
            text = {
                if (ui.loadingInspectedDocs) {
                    CircularProgressIndicator(color = RoyalNavy)
                } else if (ui.inspectedDocs.isEmpty()) {
                    Text("Pengguna ini belum memiliki naskah tersimpan.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ui.inspectedDocs.take(20).forEach { doc ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = PureCanvas,
                                border = BorderStroke(1.dp, HairlineOutline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onCloseInspect()
                                        onOpenInspectedDoc(target, doc)
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "[${doc.docType}] ${doc.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = RoyalNavy
                                    )
                                    Text(
                                        text = "${doc.wordCount} kata • Ketuk untuk baca lengkap",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = onCloseInspect) { Text("Tutup") } }
        )
    }
}

@Composable
fun TemplatesTab(
    ui: AdminDashboardUiState,
    searchQuery: String,
    onUpdateReport: (String, String, String) -> Unit,
    onDeleteTemplate: (String) -> Unit
) {
    val filteredReports = if (searchQuery.isBlank()) ui.reports else ui.reports.filter {
        it.templateName.contains(searchQuery, ignoreCase = true) ||
            it.institution.contains(searchQuery, ignoreCase = true) ||
            it.submittedByEmail.contains(searchQuery, ignoreCase = true)
    }
    val filteredTemplates = if (searchQuery.isBlank()) ui.templates else ui.templates.filter {
        it.name.contains(searchQuery, ignoreCase = true) ||
            it.institution.contains(searchQuery, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureCanvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Laporan & Usulan Template (${filteredReports.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        if (filteredReports.isEmpty()) {
            item { Text("Belum ada laporan template masuk.", color = InkSecondary) }
        }
        items(filteredReports, key = { it.id }) { rep ->
            FrostCard(containerColor = IceCard) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(rep.templateName.ifBlank { rep.submissionType }, fontWeight = FontWeight.Bold)
                    Text("${rep.institution} • ${rep.category} • Status: ${rep.status}", style = MaterialTheme.typography.bodySmall, color = RoyalNavy, fontWeight = FontWeight.SemiBold)
                    Text(rep.reasonOrDetail, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { onUpdateReport(rep.id, "DISETUJUI", "Disetujui via KALAM Admin") }) { Text("Setujui", color = SuccessGreen) }
                        TextButton(onClick = { onUpdateReport(rep.id, "PERLU_REVISI", "Mohon lengkapi pedoman resmi") }) { Text("Revisi", color = RoyalNavy) }
                        TextButton(onClick = { onUpdateReport(rep.id, "DITOLAK", "Belum memenuhi kriteria") }) { Text("Tolak", color = DangerCoral) }
                    }
                }
            }
        }
        item { Text("Template Cloud Terbit (${filteredTemplates.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(filteredTemplates, key = { it.id }) { tpl ->
            FrostCard(containerColor = IceCard, border = null) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tpl.name, fontWeight = FontWeight.SemiBold)
                        Text("${tpl.institution} • ${tpl.category}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    }
                    IconButton(onClick = { onDeleteTemplate(tpl.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus template", tint = DangerCoral)
                    }
                }
            }
        }
    }
}

@Composable
fun SystemTab(
    ui: AdminDashboardUiState,
    isFounder: Boolean,
    selfUpdate: AdminSelfUpdateUiState,
    onCheckSelfUpdate: () -> Unit,
    onOpenSelfUpdateDialog: () -> Unit,
    onSaveMaintenance: (Boolean, String) -> Unit,
    onSaveFounderMessage: (Boolean, String) -> Unit,
    onClearFounderMessage: () -> Unit,
    onSaveUpdate: (UpdateConfig) -> Unit,
    onUpdateAll: () -> Unit,
    onSetJumpscare: (Boolean) -> Unit
) {
    var founderMsgOn by remember { mutableStateOf(ui.founderMessage.active) }
    var founderMsgText by remember { mutableStateOf(ui.founderMessage.message) }
    var maintOn by remember { mutableStateOf(ui.maintenance.isMaintenance) }
    var maintMsg by remember { mutableStateOf(ui.maintenance.maintenanceMessage) }
    var verCode by remember { mutableStateOf(ui.updateConfig.latestVersionCode.toString()) }
    var verName by remember { mutableStateOf(ui.updateConfig.latestVersionName) }
    var apkUrl by remember { mutableStateOf(ui.updateConfig.apkUrl) }
    var notes by remember { mutableStateOf(ui.updateConfig.releaseNotes) }

    LaunchedEffect(ui.founderMessage.active, ui.founderMessage.message) {
        founderMsgOn = ui.founderMessage.active
        founderMsgText = ui.founderMessage.message
    }
    LaunchedEffect(ui.maintenance.isMaintenance, ui.maintenance.maintenanceMessage) {
        maintOn = ui.maintenance.isMaintenance
        maintMsg = ui.maintenance.maintenanceMessage
    }
    LaunchedEffect(ui.updateConfig.latestVersionCode, ui.updateConfig.apkUrl) {
        verCode = ui.updateConfig.latestVersionCode.toString()
        verName = ui.updateConfig.latestVersionName
        apkUrl = ui.updateConfig.apkUrl
        notes = ui.updateConfig.releaseNotes
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureCanvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val toggleCtx = androidx.compose.ui.platform.LocalContext.current
            val isDark = com.aistudio.skripsiku.admin.ui.theme.AdminThemeController.isDarkMode
            SectionCard(title = "Tampilan (Mode Terang & Gelap)") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = if (isDark) "Mode Gelap Aktif" else "Mode Terang Aktif",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = InkPrimary
                        )
                        Text(
                            text = "Sesuaikan tampilan Soft Neumorphism sesuai kenyamanan mata.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                    Switch(
                        checked = isDark,
                        onCheckedChange = { com.aistudio.skripsiku.admin.ui.theme.AdminThemeController.setDarkMode(toggleCtx, it) },
                        modifier = Modifier.testTag("admin_system_dark_mode_switch")
                    )
                }
            }
        }
        item {
            SectionCard(title = "Update Aplikasi Admin (Otomatis)") {
                Text(
                    text = "Versi terpasang: v${BuildConfig.VERSION_NAME} (Build #${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = InkPrimary
                )
                if (selfUpdate.lastCheckedLabel.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = selfUpdate.lastCheckedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selfUpdate.availableUpdate != null) SuccessGreen else InkSecondary
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onCheckSelfUpdate,
                        enabled = !selfUpdate.isChecking && !selfUpdate.isDownloading,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = OnCopperDark),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("check_admin_self_update_button")
                    ) {
                        Text(
                            text = if (selfUpdate.isChecking) "Memeriksa..." else "Cek Update Admin",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    if (selfUpdate.availableUpdate != null) {
                        OutlinedButton(
                            onClick = onOpenSelfUpdateDialog,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SuccessGreen),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("open_admin_self_update_button")
                        ) {
                            Text("Pasang", color = SuccessGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        if (!isFounder) {
            item {
                SectionCard(title = "Khusus Founder") {
                    Text(
                        text = "Kontrol kata-kata Founder, pemeliharaan global, Update APK Utama, dan Jumpscare hanya dapat diubah oleh akun Founder.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
            }
            return@LazyColumn
        }
        item {
            SectionCard(title = "Kata-kata Founder (Live)") {
                Text(
                    text = "Tampil kecil & rapi di beranda semua pengguna aplikasi utama secara langsung tanpa perlu update APK.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (founderMsgOn) "Tampilkan di Aplikasi Utama" else "Disembunyikan",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Switch(
                        checked = founderMsgOn,
                        onCheckedChange = { founderMsgOn = it },
                        modifier = Modifier.testTag("founder_message_active_switch")
                    )
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = founderMsgText,
                    onValueChange = { if (it.length <= 240) founderMsgText = it },
                    label = { Text("Tulis pesan singkat (${founderMsgText.length}/240)") },
                    placeholder = { Text("Contoh: Semangat menulis hari ini, jangan tunda revisi ya.") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("founder_message_input")
                )
                if (founderMsgText.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Pratinjau di aplikasi utama:", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        color = PureCanvas,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, RoyalNavy.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(
                                text = founderMsgText.trim(),
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                color = RoyalNavy,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "— Pesan Founder",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkSecondary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { onSaveFounderMessage(founderMsgOn, founderMsgText) },
                        enabled = !ui.isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = OnCopperDark),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("save_founder_message_button")
                    ) {
                        Text(if (ui.isBusy) "Menyimpan..." else "Simpan & Tayangkan", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    if (ui.founderMessage.exists) {
                        OutlinedButton(
                            onClick = onClearFounderMessage,
                            enabled = !ui.isBusy,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.5f)),
                            modifier = Modifier.height(48.dp).testTag("clear_founder_message_button")
                        ) {
                            Text("Hapus", color = DangerCoral)
                        }
                    }
                }
            }
        }
        item {
            SectionCard(title = "Pemeliharaan Global") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Aktifkan Mode Maintenance")
                    Switch(checked = maintOn, onCheckedChange = { maintOn = it })
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(maintMsg, { maintMsg = it }, label = { Text("Pesan Banner Maintenance") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onSaveMaintenance(maintOn, maintMsg) },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = OnCopperDark),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_maintenance_button")
                ) {
                    Text("Simpan Pengaturan Maintenance", fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            SectionCard(title = "Update APK Utama (Update All)") {
                Text(
                    text = "Update APK Admin tidak memicu update di HP pengguna. Tekan \"Update All\" hanya ketika Anda siap menyebarkan rilis APK utama terbaru ke semua pengguna.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                Spacer(Modifier.height(6.dp))
                val activeLabel = if (ui.updateConfig.latestVersionCode > 0L) {
                    "Aktif di semua HP: v${ui.updateConfig.latestVersionName} (Build ${ui.updateConfig.latestVersionCode})"
                } else {
                    "Belum ada siaran update global aktif."
                }
                Text(activeLabel, style = MaterialTheme.typography.labelMedium, color = RoyalNavy, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onUpdateAll,
                    enabled = !ui.isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = OnCopperDark),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("broadcast_update_all_button")
                ) {
                    Text(if (ui.isBusy) "Memproses..." else "Update All — Sebarkan ke Semua HP", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(verCode, { verCode = it.filter(Char::isDigit) }, label = { Text("Latest Version Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(verName, { verName = it }, label = { Text("Latest Version Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(apkUrl, { apkUrl = it }, label = { Text("URL Download APK") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(notes, { notes = it }, label = { Text("Catatan Rilis") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        onSaveUpdate(
                            ui.updateConfig.copy(
                                latestVersionCode = verCode.toLongOrNull() ?: 0L,
                                latestVersionName = verName,
                                apkUrl = apkUrl,
                                releaseNotes = notes
                            )
                        )
                    },
                    enabled = !ui.isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_update_button")
                ) { Text("Simpan Konfigurasi Manual", color = RoyalNavy) }
            }
        }
        item {
            SectionCard(title = "Kontrol Jumpscare") {
                Text("Status: ${if (ui.jumpscare.active) "AKTIF" else "NONAKTIF"} • Media: ${ui.jumpscare.mediaType}", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onSetJumpscare(true) },
                        enabled = ui.jumpscare.exists && !ui.isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = DangerCoral, contentColor = OnCopperDark),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Picu", fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = { onSetJumpscare(false) },
                        enabled = ui.jumpscare.exists && !ui.isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Hentikan") }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    FrostCard(containerColor = IceCard, border = null) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}
