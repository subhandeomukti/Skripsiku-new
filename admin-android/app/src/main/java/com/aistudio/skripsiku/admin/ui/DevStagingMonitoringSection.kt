package com.aistudio.skripsiku.admin.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aistudio.skripsiku.admin.data.AdminLoginLog
import com.aistudio.skripsiku.admin.data.UserDocumentEntry
import com.aistudio.skripsiku.admin.data.UserDocumentFullContent
import com.aistudio.skripsiku.admin.ui.theme.DangerCoral
import com.aistudio.skripsiku.admin.ui.theme.GoldBorderStrong
import com.aistudio.skripsiku.admin.ui.theme.GoldBright
import com.aistudio.skripsiku.admin.ui.theme.GoldMain
import com.aistudio.skripsiku.admin.ui.theme.GoldSubtle
import com.aistudio.skripsiku.admin.ui.theme.HairlineOutline
import com.aistudio.skripsiku.admin.ui.theme.IceCard
import com.aistudio.skripsiku.admin.ui.theme.InkMuted
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.NeuBase
import com.aistudio.skripsiku.admin.ui.theme.NeuInset
import com.aistudio.skripsiku.admin.ui.theme.NeuSurface
import com.aistudio.skripsiku.admin.ui.theme.OnCopperDark
import com.aistudio.skripsiku.admin.ui.theme.PlusJakartaSansFamily
import com.aistudio.skripsiku.admin.ui.theme.PureCanvas
import com.aistudio.skripsiku.admin.ui.theme.RoyalNavy
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreen
import com.aistudio.skripsiku.admin.ui.theme.WarningAmber
import com.aistudio.skripsiku.admin.ui.theme.neuInset
import com.aistudio.skripsiku.admin.ui.theme.neuRaised
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private fun formatShortDateTime(ts: Timestamp?): String {
    val date = ts?.toDate() ?: return "Waktu belum tercatat"
    return SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")).format(date)
}

private fun formatFullDateTime(ts: Timestamp?): String {
    val date = ts?.toDate() ?: return "Waktu belum tercatat"
    return SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.forLanguageTag("id-ID")).format(date)
}

private fun docTypeLabel(type: String): String = when (type.uppercase()) {
    "JURNAL" -> "Jurnal / Artikel"
    "MAKALAH" -> "Makalah"
    "SKRIPSI" -> "Skripsi"
    else -> type.ifBlank { "Dokumen" }
}

private fun docStatusLabel(status: String): String = when (status.uppercase()) {
    "COMPLETED" -> "Selesai"
    "REVIEW" -> "Proses"
    else -> "Draf"
}

@Composable
internal fun UserDocumentsLogCard(
    docs: List<UserDocumentEntry>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onOpenDoc: (UserDocumentEntry) -> Unit
) {
    var searchText by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("ALL") }
    var showAll by remember { mutableStateOf(false) }

    val filtered = remember(docs, searchText, selectedType) {
        docs.filter { entry ->
            val matchType = selectedType == "ALL" || entry.docType.equals(selectedType, ignoreCase = true)
            val q = searchText.trim()
            val matchQuery = q.isBlank() ||
                entry.title.contains(q, ignoreCase = true) ||
                entry.ownerName.contains(q, ignoreCase = true) ||
                entry.ownerEmail.contains(q, ignoreCase = true) ||
                entry.authorName.contains(q, ignoreCase = true)
            matchType && matchQuery
        }
    }
    val visible = if (showAll) filtered else filtered.take(8)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = NeuSurface,
        modifier = Modifier
            .fillMaxWidth()
            .neuRaised(cornerRadius = 22.dp, elevation = 5.dp, backgroundColor = NeuSurface)
            .testTag("founder_user_docs_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = GoldSubtle,
                        border = BorderStroke(1.dp, GoldBorderStrong)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = GoldBright, modifier = Modifier.size(12.dp))
                            Text("KHUSUS FOUNDER • LOG NASKAH", color = GoldBright, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = "Artikel & Jurnal Pengguna (${filtered.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkPrimary
                    )
                    Text(
                        text = "Ketuk judul untuk membaca seluruh isi artikel, bab, dan daftar pustaka.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !isLoading,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("refresh_founder_user_docs_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = RoyalNavy)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Segarkan artikel pengguna", tint = RoyalNavy)
                    }
                }
            }

            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                placeholder = { Text("Cari judul, penulis, atau email...", fontSize = 13.sp, color = InkMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = NeuInset,
                    unfocusedContainerColor = NeuInset,
                    focusedBorderColor = RoyalNavy.copy(alpha = 0.6f),
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .neuInset(cornerRadius = 14.dp, depth = 2.dp, backgroundColor = NeuInset)
                    .testTag("founder_user_docs_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val filters = listOf("ALL" to "Semua", "JURNAL" to "Jurnal", "MAKALAH" to "Makalah", "SKRIPSI" to "Skripsi")
                filters.forEach { (key, label) ->
                    val selected = selectedType == key
                    FilterChip(
                        selected = selected,
                        onClick = { selectedType = key },
                        label = { Text(label, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalNavy.copy(alpha = 0.16f),
                            selectedLabelColor = RoyalNavy,
                            containerColor = PureCanvas,
                            labelColor = InkSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = HairlineOutline,
                            selectedBorderColor = RoyalNavy.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.testTag("founder_docs_filter_${key.lowercase()}")
                    )
                }
            }

            if (isLoading && docs.isEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = RoyalNavy)
                    Spacer(Modifier.width(10.dp))
                    Text("Memuat artikel & jurnal pengguna...", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                }
            } else if (visible.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NeuInset,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (docs.isEmpty()) {
                            "Belum ada artikel, makalah, atau jurnal yang tersimpan dari pengguna."
                        } else {
                            "Tidak ada judul yang cocok dengan pencarian/filter ini."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    visible.forEach { entry ->
                        UserDocumentItemRow(entry = entry, onClick = { onOpenDoc(entry) })
                    }
                }
                if (filtered.size > 8) {
                    TextButton(
                        onClick = { showAll = !showAll },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("founder_docs_toggle_all_button")
                    ) {
                        Icon(
                            if (showAll) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = RoyalNavy
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (showAll) "Tampilkan Lebih Sedikit" else "Lihat Semua (${filtered.size} naskah)",
                            color = RoyalNavy,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserDocumentItemRow(
    entry: UserDocumentEntry,
    onClick: () -> Unit
) {
    val badgeColor = when (entry.docType.uppercase()) {
        "JURNAL" -> RoyalNavy
        "SKRIPSI" -> SuccessGreen
        else -> WarningAmber
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureCanvas,
        border = BorderStroke(1.dp, HairlineOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("founder_user_doc_item_${entry.docId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = badgeColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = docTypeLabel(entry.docType).uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = (if (entry.status == "COMPLETED") SuccessGreen else InkMuted).copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = docStatusLabel(entry.status),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (entry.status == "COMPLETED") SuccessGreen else InkSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = entry.title.ifBlank { "Naskah Tanpa Judul" },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${entry.ownerName.ifBlank { "Pengguna" }} • ${entry.ownerEmail.ifBlank { "-" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${entry.wordCount} kata • ${entry.sectionCount} bagian • ${formatShortDateTime(entry.updatedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(RoyalNavy.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = "Baca isi lengkap",
                    tint = RoyalNavy,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun AdminLoginLogsCard(
    logs: List<AdminLoginLog>,
    isBusy: Boolean,
    onDeleteLog: (String) -> Unit,
    onClearAll: () -> Unit
) {
    var showAll by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val visible = if (showAll) logs else logs.take(10)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = NeuSurface,
        modifier = Modifier
            .fillMaxWidth()
            .neuRaised(cornerRadius = 22.dp, elevation = 5.dp, backgroundColor = NeuSurface)
            .testTag("founder_admin_login_logs_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = RoyalNavy.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, GoldBorderStrong)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = RoyalNavy, modifier = Modifier.size(12.dp))
                            Text("KHUSUS FOUNDER • AUDIT LOGIN", color = RoyalNavy, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = "Log Login APK Admin (${logs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkPrimary
                    )
                    Text(
                        text = "Tercatat otomatis setiap kali Founder atau Admin membuka & login ke KALAM Admin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                if (logs.isNotEmpty()) {
                    IconButton(
                        onClick = { confirmClear = true },
                        enabled = !isBusy,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("clear_admin_login_logs_button")
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Bersihkan log login admin", tint = DangerCoral)
                    }
                }
            }

            if (logs.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NeuInset,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Belum ada riwayat login APK Admin tercatat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    visible.forEach { log ->
                        val isFounderRole = log.role.equals("FOUNDER", ignoreCase = true)
                        val roleColor = if (isFounderRole) GoldBright else RoyalNavy
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PureCanvas,
                            border = BorderStroke(1.dp, HairlineOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = roleColor.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = if (isFounderRole) "FOUNDER" else "ADMIN",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = roleColor,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = log.displayName.ifBlank { log.adminEmail },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = log.adminEmail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoyalNavy,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${log.deviceModel.ifBlank { "Android" }} • ${log.appVersion.ifBlank { "-" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary
                                    )
                                    Text(
                                        text = formatFullDateTime(log.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkMuted
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteLog(log.id) },
                                    enabled = !isBusy,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Hapus log login", tint = DangerCoral, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                if (logs.size > 10) {
                    TextButton(
                        onClick = { showAll = !showAll },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_login_logs_toggle_all_button")
                    ) {
                        Icon(
                            if (showAll) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = RoyalNavy
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (showAll) "Tampilkan Lebih Sedikit" else "Lihat Semua (${logs.size} log)",
                            color = RoyalNavy,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = IceCard,
            title = { Text("Bersihkan Log Login Admin?", fontWeight = FontWeight.Bold, color = InkPrimary) },
            text = { Text("Seluruh riwayat login perangkat APK Admin akan dihapus permanen. Lanjutkan?", color = InkSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        onClearAll()
                    }
                ) { Text("Bersihkan", color = DangerCoral, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Batal", color = InkSecondary) }
            }
        )
    }
}

@Composable
internal fun UserDocumentFullReaderDialog(
    entry: UserDocumentEntry,
    detail: UserDocumentFullContent?,
    isLoading: Boolean,
    isExporting: Boolean,
    onExportPdf: () -> Unit,
    onExportDocx: () -> Unit,
    onStatusMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    fun copyAll() {
        val full = detail?.let {
            val body = it.toMarkdownBody()
            val bib = it.toBibliographyMarkdown()
            if (bib.isNotBlank()) "$body\n\n$bib" else body
        } ?: return
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(entry.title, full))
        onStatusMessage("Seluruh isi artikel/jurnal disalin ke clipboard.")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(PureCanvas)
                .testTag("founder_doc_full_reader_dialog"),
            color = PureCanvas
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NeuBase)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .neuRaised(cornerRadius = 24.dp, elevation = 4.dp, backgroundColor = NeuSurface)
                            .clip(CircleShape)
                            .background(NeuSurface)
                            .clickable(onClick = onDismiss)
                            .testTag("close_founder_doc_reader_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Tutup pembaca", tint = InkPrimary, modifier = Modifier.size(20.dp))
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = docTypeLabel(entry.docType),
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Khusus Founder • ${entry.wordCount} kata",
                            fontSize = 11.sp,
                            color = GoldBright,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .neuRaised(cornerRadius = 24.dp, elevation = 4.dp, backgroundColor = NeuSurface)
                            .clip(CircleShape)
                            .background(NeuSurface)
                            .clickable(enabled = detail != null, onClick = ::copyAll)
                            .testTag("copy_founder_doc_reader_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "Salin semua isi",
                            tint = if (detail != null) RoyalNavy else InkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                HorizontalDivider(color = HairlineOutline)

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = RoyalNavy)
                            Text("Memuat seluruh isi artikel & referensi...", color = InkSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                } else {
                    SelectionContainer {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = NeuSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .neuRaised(cornerRadius = 18.dp, elevation = 4.dp, backgroundColor = NeuSurface)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = entry.title.ifBlank { "Naskah Tanpa Judul" },
                                            fontFamily = PlusJakartaSansFamily,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = InkPrimary
                                        )
                                        if (entry.subtitle.isNotBlank()) {
                                            Text(entry.subtitle, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                                        }
                                        HorizontalDivider(color = HairlineOutline, modifier = Modifier.padding(vertical = 4.dp))
                                        Text(
                                            text = "Pemilik: ${entry.ownerName.ifBlank { "-" }} (${entry.ownerEmail.ifBlank { "-" }})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = RoyalNavy,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        val metaLine = listOfNotNull(
                                            entry.authorName.takeIf { it.isNotBlank() }?.let { "Penulis: $it" },
                                            entry.campusName.takeIf { it.isNotBlank() },
                                            entry.studyProgram.takeIf { it.isNotBlank() },
                                            entry.year.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ")
                                        if (metaLine.isNotBlank()) {
                                            Text(metaLine, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                        }
                                        Text(
                                            text = "Gaya: ${entry.citationStyle} • Status: ${docStatusLabel(entry.status)} • Update: ${formatShortDateTime(entry.updatedAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkMuted
                                        )
                                        if (detail != null && detail.sections.isNotEmpty()) {
                                            Spacer(Modifier.height(6.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = onExportPdf,
                                                    enabled = !isExporting,
                                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = OnCopperDark),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("export_founder_doc_pdf_button")
                                                ) {
                                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Unduh PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                                OutlinedButton(
                                                    onClick = onExportDocx,
                                                    enabled = !isExporting,
                                                    border = BorderStroke(1.dp, GoldBorderStrong),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("export_founder_doc_docx_button")
                                                ) {
                                                    Icon(Icons.Rounded.Download, contentDescription = null, tint = RoyalNavy, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Unduh Word", fontSize = 12.sp, color = RoyalNavy, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            val sections = detail?.sections.orEmpty()
                            if (sections.isEmpty()) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = NeuInset,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Belum ada isi bab/bagian yang tertulis di naskah ini.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkSecondary,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                }
                            } else {
                                items(sections, key = { it.id }) { sec ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = NeuSurface,
                                        border = BorderStroke(1.dp, HairlineOutline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = sec.chapterGroup.ifBlank { "BAGIAN ${sec.orderIndex + 1}" }.uppercase(),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 1.sp,
                                                    color = GoldBright
                                                )
                                                Text(
                                                    text = "${sec.wordCount} kata" + if (sec.completed) " • Selesai" else "",
                                                    fontSize = 10.5.sp,
                                                    color = if (sec.completed) SuccessGreen else InkMuted,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            Text(
                                                text = sec.sectionTitle.ifBlank { "Subbab ${sec.orderIndex + 1}" },
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = InkPrimary
                                            )
                                            Text(
                                                text = sec.content.trim().ifBlank { "(Belum ada isi teks pada bagian ini.)" },
                                                style = MaterialTheme.typography.bodyMedium,
                                                lineHeight = 22.sp,
                                                color = if (sec.content.isBlank()) InkMuted else InkPrimary
                                            )
                                        }
                                    }
                                }
                            }

                            val refs = detail?.references.orEmpty()
                            if (refs.isNotEmpty()) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = NeuSurface,
                                        border = BorderStroke(1.dp, GoldBorderStrong),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(Icons.Rounded.Description, contentDescription = null, tint = RoyalNavy, modifier = Modifier.size(18.dp))
                                                Text(
                                                    text = "Daftar Referensi (${refs.size})",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = InkPrimary
                                                )
                                            }
                                            refs.forEachIndexed { idx, ref ->
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = "${idx + 1}. ${ref.authors} (${ref.year.ifBlank { "n.d." }})",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = InkPrimary
                                                        )
                                                        if (ref.doiVerified) {
                                                            Icon(Icons.Rounded.Verified, contentDescription = "DOI terverifikasi", tint = SuccessGreen, modifier = Modifier.size(14.dp))
                                                        }
                                                    }
                                                    Text(ref.title, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                                    val pub = listOfNotNull(
                                                        ref.journalName.takeIf { it.isNotBlank() },
                                                        ref.sourceDb.takeIf { it.isNotBlank() },
                                                        ref.doi.takeIf { it.isNotBlank() }?.let { "DOI: $it" }
                                                    ).joinToString(" • ")
                                                    if (pub.isNotBlank()) {
                                                        Text(pub, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                                    }
                                                }
                                                if (idx < refs.lastIndex) {
                                                    HorizontalDivider(color = HairlineOutline.copy(alpha = 0.6f))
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
        }
    }
}
