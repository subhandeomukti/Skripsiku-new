package com.aistudio.skripsiku.admin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.skripsiku.admin.data.AdminConfig
import com.aistudio.skripsiku.admin.data.UpdateConfig
import com.aistudio.skripsiku.admin.data.UserActivityRecord
import java.text.SimpleDateFormat
import java.util.Locale

private fun formatTs(ts: com.google.firebase.Timestamp?): String {
    val date = ts?.toDate() ?: return "-"
    return SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")).format(date)
}

@Composable
fun AdminAccountsTab(
    ui: AdminDashboardUiState,
    isFounder: Boolean,
    onAddAdmin: (String) -> Unit,
    onRemoveAdmin: (String) -> Unit
) {
    var emailInput by remember { mutableStateOf("") }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StatsOverviewCard(
                admins = ui.admins.size,
                activeLecturers = ui.lecturers.count { it.status == "ACTIVE" },
                users = ui.userLogs.size,
                pendingReports = ui.reports.count { it.status == "MENUNGGU" }
            )
        }
        if (isFounder) {
            item {
                SectionCard(title = "Tambah Gmail Admin") {
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("Email Google Admin") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_email_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            onAddAdmin(emailInput)
                            emailInput = ""
                        },
                        enabled = emailInput.isNotBlank() && !ui.isBusy,
                        modifier = Modifier.fillMaxWidth().testTag("add_admin_button")
                    ) { Text("Tetapkan sebagai Admin") }
                }
            }
        }
        item {
            Text("Daftar Admin Terdaftar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(ui.admins, key = { it.email }) { admin ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(admin.email, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (admin.email == AdminConfig.FOUNDER_EMAIL) "Founder Utama" else "Ditambahkan: ${admin.addedByEmail.ifBlank { "-" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isFounder && admin.email != AdminConfig.FOUNDER_EMAIL) {
                        IconButton(onClick = { onRemoveAdmin(admin.email) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus admin", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LecturersTab(
    ui: AdminDashboardUiState,
    onSetLecturer: (String, String, String, Boolean, String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var inst by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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
                        modifier = Modifier.weight(1f).testTag("grant_dosen_button")
                    ) { Text("Aktifkan") }
                    OutlinedButton(
                        onClick = {
                            onSetLecturer(email, name, inst, false, reason)
                            reason = ""
                        },
                        enabled = email.isNotBlank() && !ui.isBusy,
                        modifier = Modifier.weight(1f).testTag("revoke_dosen_button")
                    ) { Text("Cabut", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
        items(ui.lecturers, key = { it.email }) { lec ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(lec.displayName.ifBlank { lec.email }, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(
                            lec.status,
                            color = if (lec.status == "ACTIVE") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(lec.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (lec.institution.isNotBlank()) Text(lec.institution, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onSetLecturer(lec.email, lec.displayName, lec.institution, true, "Diaktifkan ulang") }) { Text("Aktifkan") }
                        TextButton(onClick = { onSetLecturer(lec.email, lec.displayName, lec.institution, false, "Dicabut dari list") }) { Text("Cabut", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
        if (ui.auditLogs.isNotEmpty()) {
            item { Text("Log Audit RBAC Terbaru", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            items(ui.auditLogs.take(20), key = { it.id }) { log ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        Text("${log.action} • ${log.targetEmail}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("${log.reason} (${formatTs(log.createdAt)})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun UsersTab(
    ui: AdminDashboardUiState,
    isFounder: Boolean,
    onResetQuota: (UserActivityRecord) -> Unit,
    onInspectDocs: (UserActivityRecord) -> Unit,
    onCloseInspect: () -> Unit,
    onDeleteLog: (String) -> Unit
) {
    if (!isFounder) {
        SectionCard(title = "Khusus Founder") {
            Text("Log aktivitas, reset kuota AI, dan inspeksi naskah hanya dapat diakses oleh akun Founder.", style = MaterialTheme.typography.bodyMedium)
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(ui.userLogs, key = { it.userId }) { u ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(u.displayName.ifBlank { u.email }, fontWeight = FontWeight.Bold)
                    Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${u.deviceModel} • ${u.appVersion} • Login: ${u.loginCount}x", style = MaterialTheme.typography.bodySmall)
                    Text("Kuota AI terpakai: ${u.aiQuotaUsedWords} kata (Reset: ${u.aiQuotaResetCount}x)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { onResetQuota(u) }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset kuota AI")
                            Spacer(Modifier.height(0.dp))
                            Text(" Reset Kuota")
                        }
                        IconButton(onClick = { onInspectDocs(u) }) {
                            Icon(Icons.Rounded.Description, contentDescription = "Lihat naskah pengguna")
                        }
                        IconButton(onClick = { onDeleteLog(u.userId) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus log pengguna", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    ui.inspectedUser?.let { target ->
        AlertDialog(
            onDismissRequest = onCloseInspect,
            title = { Text("Naskah: ${target.displayName.ifBlank { target.email }}") },
            text = {
                if (ui.loadingInspectedDocs) {
                    CircularProgressIndicator()
                } else if (ui.inspectedDocs.isEmpty()) {
                    Text("Pengguna ini belum memiliki naskah tersimpan.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ui.inspectedDocs.take(12).forEach { doc ->
                            Text("• [${doc.docType}] ${doc.title} (${doc.wordCount} kata)", style = MaterialTheme.typography.bodySmall)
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
    onUpdateReport: (String, String, String) -> Unit,
    onDeleteTemplate: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Laporan & Usulan Template", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        if (ui.reports.isEmpty()) {
            item { Text("Belum ada laporan template masuk.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(ui.reports, key = { it.id }) { rep ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(rep.templateName.ifBlank { rep.submissionType }, fontWeight = FontWeight.Bold)
                    Text("${rep.institution} • ${rep.category} • Status: ${rep.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    Text(rep.reasonOrDetail, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { onUpdateReport(rep.id, "DISETUJUI", "Disetujui via SkripsiKu Admin") }) { Text("Setujui") }
                        TextButton(onClick = { onUpdateReport(rep.id, "PERLU_REVISI", "Mohon lengkapi pedoman resmi") }) { Text("Revisi") }
                        TextButton(onClick = { onUpdateReport(rep.id, "DITOLAK", "Belum memenuhi kriteria") }) { Text("Tolak", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
        item { Text("Template Cloud Terbit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(ui.templates, key = { it.id }) { tpl ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tpl.name, fontWeight = FontWeight.SemiBold)
                        Text("${tpl.institution} • ${tpl.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteTemplate(tpl.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus template", tint = MaterialTheme.colorScheme.error)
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
    onSaveMaintenance: (Boolean, String) -> Unit,
    onSaveUpdate: (UpdateConfig) -> Unit,
    onUpdateAll: () -> Unit,
    onSetJumpscare: (Boolean) -> Unit
) {
    if (!isFounder) {
        SectionCard(title = "Khusus Founder") {
            Text("Kontrol pemeliharaan global, Update APK, dan Jumpscare hanya dapat diubah oleh akun Founder.")
        }
        return
    }
    var maintOn by remember { mutableStateOf(ui.maintenance.isMaintenance) }
    var maintMsg by remember { mutableStateOf(ui.maintenance.maintenanceMessage) }
    var verCode by remember { mutableStateOf(ui.updateConfig.latestVersionCode.toString()) }
    var verName by remember { mutableStateOf(ui.updateConfig.latestVersionName) }
    var apkUrl by remember { mutableStateOf(ui.updateConfig.apkUrl) }
    var notes by remember { mutableStateOf(ui.updateConfig.releaseNotes) }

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
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(title = "Pemeliharaan Global") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Aktifkan Mode Maintenance")
                    Switch(checked = maintOn, onCheckedChange = { maintOn = it })
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(maintMsg, { maintMsg = it }, label = { Text("Pesan Banner Maintenance") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Button(onClick = { onSaveMaintenance(maintOn, maintMsg) }, modifier = Modifier.fillMaxWidth().testTag("save_maintenance_button")) {
                    Text("Simpan Pengaturan Maintenance")
                }
            }
        }
        item {
            SectionCard(title = "Update APK Utama (Update All)") {
                Text(
                    text = "Update APK Admin tidak memicu update di HP pengguna. Tekan \"Update All\" hanya ketika Anda siap menyebarkan rilis APK utama terbaru ke semua pengguna.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                val activeLabel = if (ui.updateConfig.latestVersionCode > 0L) {
                    "Aktif di semua HP: v${ui.updateConfig.latestVersionName} (Build ${ui.updateConfig.latestVersionCode})"
                } else {
                    "Belum ada siaran update global aktif."
                }
                Text(activeLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onUpdateAll,
                    enabled = !ui.isBusy,
                    modifier = Modifier.fillMaxWidth().testTag("broadcast_update_all_button")
                ) {
                    Text(if (ui.isBusy) "Memproses..." else "Update All — Sebarkan Rilis Terbaru ke Semua HP")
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
                    modifier = Modifier.fillMaxWidth().testTag("save_update_button")
                ) { Text("Simpan Konfigurasi Manual") }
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
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f)
                    ) { Text("Picu") }
                    OutlinedButton(
                        onClick = { onSetJumpscare(false) },
                        enabled = ui.jumpscare.exists && !ui.isBusy,
                        modifier = Modifier.weight(1f)
                    ) { Text("Hentikan") }
                }
            }
        }
    }
}

@Composable
private fun StatsOverviewCard(admins: Int, activeLecturers: Int, users: Int, pendingReports: Int) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            StatMini("Admin", admins.toString())
            StatMini("Dosen", activeLecturers.toString())
            StatMini("Pengguna", users.toString())
            StatMini("Laporan", pendingReports.toString())
        }
    }
}

@Composable
private fun StatMini(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}
