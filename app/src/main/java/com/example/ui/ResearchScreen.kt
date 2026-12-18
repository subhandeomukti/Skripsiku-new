package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AcademicDocument
import com.example.data.model.CitationMode
import com.example.data.model.CitationStyle
import com.example.data.model.ReferenceItem
import com.example.data.network.AcademicSearchResult
import com.example.data.network.AcademicSourceFilter
import com.example.data.network.CitationFormatter
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CapsuleSearchBar
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkMutedTeal
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MintSoftBadge
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark

@Composable
fun ResearchScreen(
    activeDoc: AcademicDocument?,
    searchResults: List<AcademicSearchResult>,
    isSearching: Boolean,
    searchError: String?,
    references: List<ReferenceItem>,
    auditState: AiTaskState,
    onSearch: (String, AcademicSourceFilter) -> Unit,
    onSaveSearchResult: (String, AcademicSearchResult) -> Unit,
    onAddManualRef: (String, String, String, String, String, String, String, String) -> Unit,
    onDeleteRef: (String, String) -> Unit,
    onUpdateCitationPrefs: (AcademicDocument) -> Unit,
    onAuditBibliography: (AcademicDocument) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Cari Jurnal DOI, 1 = Daftar Pustaka & Audit
    var query by remember(activeDoc?.id) { mutableStateOf(activeDoc?.title.orEmpty()) }
    var sourceFilter by remember { mutableStateOf(AcademicSourceFilter.ALL) }
    var showManualDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Riset Jurnal & Daftar Pustaka", style = MaterialTheme.typography.headlineMedium, color = TextOnDark)

            // Segmented Switch
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Cari Jurnal SINTA & Global", "Daftar Pustaka (${references.size})").forEachIndexed { idx, label ->
                    val selected = subTab == idx
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable { subTab = idx },
                        shape = RoundedCornerShape(50),
                        color = if (selected) MintGlow else Color(0x45FFFFFF),
                        contentColor = if (selected) InkDarkTeal else TextOnDark
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            }

            if (subTab == 0) {
                CapsuleSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Ketik topik penelitian atau judul jurnal...",
                    testTag = "research_search_bar",
                    onSearchSubmit = { onSearch(query, sourceFilter) }
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AcademicSourceFilter.entries.forEach { flt ->
                        FilterChip(
                            selected = sourceFilter == flt,
                            onClick = { sourceFilter = flt },
                            label = { Text(flt.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MintGlow,
                                selectedLabelColor = InkDarkTeal,
                                labelColor = TextOnDark
                            )
                        )
                    }
                }

                Button(
                    onClick = { onSearch(query, sourceFilter) },
                    enabled = !isSearching && query.isNotBlank(),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = MintGlow, contentColor = InkDarkTeal),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("search_journals_button")
                ) {
                    if (isSearching) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = InkDarkTeal, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Mencari & Memverifikasi DOI...")
                    } else {
                        Text("Cari Jurnal Ilmiah Ber-DOI Aktif", fontWeight = FontWeight.Bold)
                    }
                }

                if (searchError != null) {
                    GlassDarkCard(contentPadding = 12.dp) {
                        Text(searchError, style = MaterialTheme.typography.bodyMedium, color = CoralAlert)
                    }
                }

                searchResults.forEach { item ->
                    FrostedLightCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(shape = RoundedCornerShape(50), color = MintSoftBadge) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = DockActivePill, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("${item.sourceDb} • DOI Aktif", style = MaterialTheme.typography.labelSmall, color = InkDarkTeal)
                                }
                            }
                            Text(item.year.ifBlank { "t.t." }, style = MaterialTheme.typography.labelMedium, color = InkMutedTeal)
                        }

                        Spacer(Modifier.height(6.dp))
                        Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkDarkTeal)
                        Text("${item.authors} • ${item.journalName}", style = MaterialTheme.typography.bodyMedium, color = InkMutedTeal)
                        Text(
                            text = buildString {
                                append("DOI: ${item.doi}")
                                if (item.publisherCity.isNotBlank()) append(" • Kota: ${item.publisherCity}")
                                append(" • Halaman: ${item.pages}")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = InkMutedTeal
                        )

                        if (item.directQuote.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.72f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.FormatQuote, contentDescription = null, tint = DockActivePill, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Kutipan Langsung Sumber", style = MaterialTheme.typography.labelLarge, color = DockActivePill)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "\"${item.directQuote}\"",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontStyle = FontStyle.Italic,
                                        color = InkDarkTeal
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Catatan halaman: ${item.quotePageNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkMutedTeal
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (item.directQuote.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        val firstAuth = item.authors.split(";", ",").firstOrNull()?.trim().orEmpty()
                                        val quoteStr = "\"${item.directQuote}\" ($firstAuth, ${item.year.ifBlank { "t.t." }}; ${item.quotePageNote})"
                                        clipboard.setText(AnnotatedString(quoteStr))
                                        onNotify("Kutipan langsung disalin.")
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Salin Kutipan")
                                }
                            }
                            Button(
                                onClick = {
                                    if (activeDoc != null) {
                                        onSaveSearchResult(activeDoc.id, item)
                                    } else {
                                        onNotify("Pilih atau buat naskah terlebih dahulu.")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Simpan Pustaka")
                            }
                        }
                    }
                }
            } else {
                // Bibliography & AI Audit Tab
                if (activeDoc == null) {
                    FrostedLightCard {
                        Text("Pilih naskah aktif di Beranda untuk mengelola Daftar Pustaka.", color = InkDarkTeal)
                    }
                } else {
                    GlassDarkCard {
                        Text("Pengaturan Gaya Sitasi (${activeDoc.title})", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CitationStyle.entries.forEach { st ->
                                FilterChip(
                                    selected = activeDoc.parsedCitationStyle == st,
                                    onClick = { onUpdateCitationPrefs(activeDoc.copy(citationStyle = st.name)) },
                                    label = { Text(st.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MintGlow,
                                        selectedLabelColor = InkDarkTeal,
                                        labelColor = TextOnDark
                                    )
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CitationMode.entries.forEach { md ->
                                FilterChip(
                                    selected = activeDoc.parsedCitationMode == md,
                                    onClick = { onUpdateCitationPrefs(activeDoc.copy(citationMode = md.name)) },
                                    label = { Text(md.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MintGlow,
                                        selectedLabelColor = InkDarkTeal,
                                        labelColor = TextOnDark
                                    )
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showManualDialog = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = MintGlow, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Tambah Manual", color = TextOnDark)
                            }
                            Button(
                                onClick = { onAuditBibliography(activeDoc) },
                                enabled = auditState !is AiTaskState.Loading && auditState !is AiTaskState.Streaming,
                                colors = ButtonDefaults.buttonColors(containerColor = MintGlow, contentColor = InkDarkTeal),
                                modifier = Modifier.weight(1f).testTag("audit_bibliography_button")
                            ) {
                                Icon(Icons.Rounded.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Audit AI", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // AI Audit Output
                    when (auditState) {
                        is AiTaskState.Loading -> {
                            GlassDarkCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MintGlow, strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(auditState.statusLabel, color = TextOnDark)
                                }
                            }
                        }
                        is AiTaskState.Streaming -> {
                            FrostedLightCard {
                                Text("Hasil Audit Pustaka AI", style = MaterialTheme.typography.titleMedium, color = InkDarkTeal)
                                Spacer(Modifier.height(6.dp))
                                Text(auditState.text, style = MaterialTheme.typography.bodyMedium, color = InkDarkTeal)
                            }
                        }
                        is AiTaskState.Success -> {
                            FrostedLightCard {
                                Text("Hasil Audit Daftar Pustaka AI", style = MaterialTheme.typography.titleMedium, color = InkDarkTeal)
                                Spacer(Modifier.height(6.dp))
                                Text(auditState.text, style = MaterialTheme.typography.bodyMedium, color = InkDarkTeal)
                            }
                        }
                        is AiTaskState.Error -> {
                            GlassDarkCard {
                                Text(auditState.message, color = CoralAlert)
                            }
                        }
                        AiTaskState.Idle -> Unit
                    }

                    if (references.isEmpty()) {
                        FrostedLightCard {
                            Text(
                                "Daftar Pustaka masih kosong. Gunakan tab 'Cari Jurnal SINTA & Global' untuk menambahkan referensi ber-DOI aktif.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkMutedTeal
                            )
                        }
                    } else {
                        references.forEachIndexed { idx, ref ->
                            val formattedBib = CitationFormatter.formatBibliographyEntry(ref, activeDoc.parsedCitationStyle, idx + 1)
                            val formattedInline = CitationFormatter.formatInTextOrFootnote(ref, activeDoc.parsedCitationStyle, activeDoc.parsedCitationMode, idx + 1)
                            FrostedLightCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (ref.doiVerified) MintSoftBadge else AmberSoft
                                    ) {
                                        Text(
                                            text = if (ref.doiVerified) "DOI Aktif • ${ref.sourceDb}" else ref.sourceDb,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkDarkTeal,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            clipboard.setText(AnnotatedString(formattedInline))
                                            onNotify("Sitasi disalin: $formattedInline")
                                        }) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin Sitasi", tint = DockActivePill, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteRef(activeDoc.id, ref.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Referensi", tint = InkMutedTeal, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                Text(formattedBib, style = MaterialTheme.typography.bodyMedium, color = InkDarkTeal)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Format ${activeDoc.parsedCitationMode.label}: $formattedInline",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkMutedTeal
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showManualDialog && activeDoc != null) {
        ManualReferenceDialog(
            onDismiss = { showManualDialog = false },
            onAdd = { title, authors, year, journal, doi, pages, city ->
                onAddManualRef(activeDoc.id, title, authors, year, journal, doi, pages, city)
                showManualDialog = false
            }
        )
    }
}

@Composable
private fun ManualReferenceDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var authors by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("2025") }
    var journal by remember { mutableStateOf("") }
    var doi by remember { mutableStateOf("") }
    var pages by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Referensi Manual + Verifikasi DOI") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul Artikel / Buku *") })
                OutlinedTextField(value = authors, onValueChange = { authors = it }, label = { Text("Penulis (misal: Santoso, B.) *") })
                OutlinedTextField(value = year, onValueChange = { year = it }, label = { Text("Tahun Terbit") }, singleLine = true)
                OutlinedTextField(value = journal, onValueChange = { journal = it }, label = { Text("Nama Jurnal / Penerbit") })
                OutlinedTextField(value = doi, onValueChange = { doi = it }, label = { Text("DOI (misal: 10.1234/...) ") }, singleLine = true)
                OutlinedTextField(value = pages, onValueChange = { pages = it }, label = { Text("Nomor Halaman (kosongkan jika tidak ada)") }, singleLine = true)
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("Kota Penerbit (kosongkan jika tidak ada)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank() && authors.isNotBlank()) onAdd(title, authors, year, journal, doi, pages, city) },
                colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White)
            ) { Text("Simpan & Cek DOI") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
