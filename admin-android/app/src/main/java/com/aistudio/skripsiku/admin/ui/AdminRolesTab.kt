package com.aistudio.skripsiku.admin.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aistudio.skripsiku.admin.data.AdminConfig
import com.aistudio.skripsiku.admin.data.AdminRecord
import com.aistudio.skripsiku.admin.ui.theme.CharcoalCard
import com.aistudio.skripsiku.admin.ui.theme.DangerCoral
import com.aistudio.skripsiku.admin.ui.theme.GoldBorderStrong
import com.aistudio.skripsiku.admin.ui.theme.IceCard
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.OnCopperDark
import com.aistudio.skripsiku.admin.ui.theme.PureCanvas
import com.aistudio.skripsiku.admin.ui.theme.RoyalNavy
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreen
import com.aistudio.skripsiku.admin.ui.theme.WarningAmber
import java.util.Locale

@Composable
fun AdminAccountsTab(
    ui: AdminDashboardUiState,
    isFounder: Boolean,
    searchQuery: String,
    onSaveAdminRole: (email: String, tier: String, aiMode: String, requiredHours: Long, note: String) -> Unit,
    onRemoveAdmin: (String) -> Unit
) {
    var emailInput by remember { mutableStateOf("") }
    var selectedTier by remember { mutableStateOf("NEW") }
    var selectedAiMode by remember { mutableStateOf("AUTO") }
    var hoursInput by remember { mutableStateOf(AdminConfig.DEFAULT_REQUIRED_USAGE_HOURS.toString()) }
    var noteInput by remember { mutableStateOf("") }
    var editingAdmin by remember { mutableStateOf<AdminRecord?>(null) }

    val filteredAdmins = if (searchQuery.isBlank()) ui.admins else ui.admins.filter {
        it.email.contains(searchQuery, ignoreCase = true) ||
            it.note.contains(searchQuery, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureCanvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CharcoalCard,
                border = BorderStroke(1.dp, GoldBorderStrong)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = RoyalNavy)
                        Text("Aturan Peran Admin & AI Tak Terbatas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
                    }
                    Text(
                        "• Admin Lama (LEGACY): Otomatis mendapat AI Tak Terbatas.\n" +
                            "• Admin Baru (NEW): Wajib memakai KALAM 45 jam (bisa diubah Founder) untuk membuka AI Tak Terbatas.\n" +
                            "• Founder dapat memindah peran atau mengoverride akses AI kapan saja.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
            }
        }

        if (isFounder) {
            item {
                FrostCard(containerColor = IceCard, border = null) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Tambah atau Atur Peran Admin", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it },
                            label = { Text("Email Google Admin") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_email_input")
                        )
                        Text("Jenis Peran Admin", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FilterChip(
                                selected = selectedTier == "NEW",
                                onClick = { selectedTier = "NEW" },
                                label = { Text("Admin Baru (${hoursInput.ifBlank { "45" }}j)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalNavy,
                                    selectedLabelColor = OnCopperDark
                                ),
                                modifier = Modifier.weight(1f).testTag("tier_new_chip")
                            )
                            FilterChip(
                                selected = selectedTier == "LEGACY",
                                onClick = { selectedTier = "LEGACY" },
                                label = { Text("Admin Lama (Bebas)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalNavy,
                                    selectedLabelColor = OnCopperDark
                                ),
                                modifier = Modifier.weight(1f).testTag("tier_legacy_chip")
                            )
                        }
                        if (selectedTier == "NEW") {
                            OutlinedTextField(
                                value = hoursInput,
                                onValueChange = { hoursInput = it.filter(Char::isDigit).take(4) },
                                label = { Text("Syarat Jam Pemakaian KALAM (Default 45 Jam)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_required_hours_input")
                            )
                        }
                        Text("Kontrol Akses AI Founder", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("AUTO" to "Otomatis", "FORCE_UNLIMITED" to "Buka AI", "FORCE_LIMITED" to "Batasi").forEach { (modeKey, modeLabel) ->
                                FilterChip(
                                    selected = selectedAiMode == modeKey,
                                    onClick = { selectedAiMode = modeKey },
                                    label = { Text(modeLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalNavy,
                                        selectedLabelColor = OnCopperDark
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = noteInput,
                            onValueChange = { noteInput = it.take(200) },
                            label = { Text("Catatan peran (opsional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val hrs = hoursInput.toLongOrNull() ?: AdminConfig.DEFAULT_REQUIRED_USAGE_HOURS
                                onSaveAdminRole(emailInput, selectedTier, selectedAiMode, hrs, noteInput)
                                emailInput = ""
                                noteInput = ""
                            },
                            enabled = emailInput.isNotBlank() && !ui.isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = OnCopperDark),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_admin_button")
                        ) {
                            Text("Simpan Peran Admin", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Daftar Admin Terdaftar (${filteredAdmins.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(filteredAdmins, key = { it.email }) { admin ->
            val isFounderRow = admin.email.equals(AdminConfig.FOUNDER_EMAIL, ignoreCase = true)
            val usageSeconds = ui.userLogs.firstOrNull { it.email.equals(admin.email, ignoreCase = true) }?.totalUsageSeconds ?: 0L
            val usageHours = usageSeconds / 3600.0
            val unlimited = isFounderRow || admin.isUnlimitedAiActive(usageSeconds)
            val progress = if (isFounderRow) 1f else admin.progressFraction(usageSeconds)

            FrostCard(containerColor = IceCard) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (unlimited) IceCard else IceCard,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (unlimited) Icons.Rounded.VerifiedUser else Icons.Rounded.LockClock,
                                        contentDescription = null,
                                        tint = RoyalNavy,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(admin.email, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    when {
                                        isFounderRow -> "Founder Utama • Akses Penuh"
                                        admin.isLegacy -> "Admin Lama (LEGACY) • Ditambah: ${admin.addedByEmail.ifBlank { "-" }}"
                                        else -> "Admin Baru (NEW) • Syarat ${admin.requiredUsageHours} jam"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }

                        if (isFounder && !isFounderRow) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { editingAdmin = admin },
                                    modifier = Modifier.testTag("edit_admin_${admin.email}")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Atur peran ${admin.email}", tint = RoyalNavy)
                                }
                                IconButton(onClick = { onRemoveAdmin(admin.email) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Hapus ${admin.email}", tint = DangerCoral)
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = when {
                                unlimited -> SuccessGreen.copy(alpha = 0.14f)
                                admin.aiAccessMode == "FORCE_LIMITED" -> DangerCoral.copy(alpha = 0.14f)
                                else -> WarningAmber.copy(alpha = 0.14f)
                            }
                        ) {
                            Text(
                                text = when {
                                    isFounderRow -> "Founder • AI Tak Terbatas"
                                    admin.aiAccessMode == "FORCE_UNLIMITED" -> "AI Tak Terbatas (Paksa Founder)"
                                    admin.aiAccessMode == "FORCE_LIMITED" -> "AI Dibatasi Founder"
                                    admin.isLegacy -> "AI Tak Terbatas (Admin Lama)"
                                    unlimited -> "AI Tak Terbatas (Terpenuhi ${admin.requiredUsageHours}j)"
                                    else -> "Terkunci (${String.format(Locale.US, "%.1f", usageHours)} / ${admin.requiredUsageHours} jam)"
                                },
                                color = when {
                                    unlimited -> SuccessGreen
                                    admin.aiAccessMode == "FORCE_LIMITED" -> DangerCoral
                                    else -> WarningAmber
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        if (!isFounderRow) {
                            Surface(shape = RoundedCornerShape(50), color = IceCard) {
                                Text(
                                    if (admin.isLegacy) "Admin Lama" else "Admin Baru",
                                    color = RoyalNavy,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (!isFounderRow && !admin.isLegacy) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(
                                progress = { progress },
                                color = if (unlimited) SuccessGreen else RoyalNavy,
                                trackColor = com.aistudio.skripsiku.admin.ui.theme.NeuInset,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                            Text(
                                text = "Pemakaian KALAM: ${String.format(Locale.US, "%.2f", usageHours)} jam dari ${admin.requiredUsageHours} jam (${(progress * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary
                            )
                        }
                    }

                    if (admin.note.isNotBlank()) {
                        Text("Catatan: ${admin.note}", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                    }
                }
            }
        }
    }

    editingAdmin?.let { target ->
        AdminRoleEditDialog(
            admin = target,
            onSave = { tier, mode, hours, note ->
                onSaveAdminRole(target.email, tier, mode, hours, note)
                editingAdmin = null
            },
            onDismiss = { editingAdmin = null }
        )
    }
}

@Composable
private fun AdminRoleEditDialog(
    admin: AdminRecord,
    onSave: (tier: String, aiMode: String, requiredHours: Long, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var tier by remember { mutableStateOf(admin.adminTier) }
    var aiMode by remember { mutableStateOf(admin.aiAccessMode) }
    var hours by remember { mutableStateOf(admin.requiredUsageHours.toString()) }
    var note by remember { mutableStateOf(admin.note) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = IceCard,
        title = { Text("Atur Peran & AI Admin") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(admin.email, fontWeight = FontWeight.Bold, color = RoyalNavy)
                Text("Jenis Admin", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = tier == "LEGACY",
                        onClick = { tier = "LEGACY" },
                        label = { Text("Admin Lama") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalNavy, selectedLabelColor = OnCopperDark),
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = tier == "NEW",
                        onClick = { tier = "NEW" },
                        label = { Text("Admin Baru") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalNavy, selectedLabelColor = OnCopperDark),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = hours,
                    onValueChange = { hours = it.filter(Char::isDigit).take(4) },
                    label = { Text("Target Jam KALAM") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Override Akses AI", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("AUTO" to "Otomatis", "FORCE_UNLIMITED" to "Tak Terbatas", "FORCE_LIMITED" to "Batasi").forEach { (key, label) ->
                        FilterChip(
                            selected = aiMode == key,
                            onClick = { aiMode = key },
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalNavy, selectedLabelColor = OnCopperDark),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(200) },
                    label = { Text("Catatan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedHours = hours.toLongOrNull() ?: AdminConfig.DEFAULT_REQUIRED_USAGE_HOURS
                    onSave(tier, aiMode, parsedHours, note)
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = OnCopperDark)
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
