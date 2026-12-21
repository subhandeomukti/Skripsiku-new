package com.example.ui

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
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
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkMutedTeal
import com.example.ui.theme.MintGlow
import com.example.ui.theme.StatusPill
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
    onNotify: (String) -> Unit
) {
    val uriHandler = LocalUriHandler.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(AcademicSourceFilter.ALL) }
    var showManualForm by remember { mutableStateOf(false) }

    var mTitle by remember { mutableStateOf("") }
    var mAuthors by remember { mutableStateOf("") }
    var mYear by remember { mutableStateOf("") }
    var mJournal by remember { mutableStateOf("") }
    var mDoi by remember { mutableStateOf("") }
    var mPages by remember { mutableStateOf("") }
    var mCity by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Riset Jurnal & Pustaka", style = MaterialTheme.typography.headlineMedium, color = TextOnDark)
            Text("Pencarian paralel OpenAlex, Semantic Scholar, Crossref & SINTA/Garuda (ID)", style = MaterialTheme.typography.bodySmall, color = TextMutedOnDark)
        }

        item {
            FrostedLightCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Topik atau judul penelitian...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("research_query_input")
                    )
                    Button(
                        onClick = { if (query.isNotBlank()) onSearch(query, filter) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                        modifier = Modifier.height(50.dp).testTag("research_search_button")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Cari Jurnal")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AcademicSourceFilter.entries.forEach { f ->
                        FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f.label, maxLines = 1) })
                    }
                }
            }
        }

        if (isSearching) {
            item {
                Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                    CircularProgressIndicator(color = MintGlow)
                }
            }
        } else if (!searchError.isNullOrBlank()) {
            item { GlassDarkCard { Text(searchError, color = TextMutedOnDark) } }
        }

        items(searchResults) { res ->
            val cityLabel = if (res.publisherCity.isNotBlank()) {
                "Kota penerbit: ${res.publisherCity}"
            } else {
                "Kota penerbit: belum tersedia pada metadata sumber"
            }
            GlassDarkCard {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState())
                    ) {
                        StatusPill(text = if (res.doiVerified) "${res.sourceDb} · DOI Aktif" else res.sourceDb)
                        if (res.citationCount > 0) {
                            StatusPill(text = "Dikutip ${res.citationCount}x")
                        }
                        if (res.openAccessPdfUrl.isNotBlank()) {
                            StatusPill(text = "PDF Gratis")
                        }
                    }
                    IconButton(onClick = {
                        if (activeDoc != null) onSaveSearchResult(activeDoc.id, res)
                        else onNotify("Pilih naskah terlebih dahulu di Beranda.")
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Simpan referensi", tint = MintGlow)
                    }
                }
                Text(res.title, style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                Text(
                    "${res.authors} · Tahun: ${res.year.ifBlank { "belum tersedia" }} · ${res.journalName.ifBlank { "Jurnal Ilmiah" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedOnDark
                )
                Text(cityLabel, style = MaterialTheme.typography.labelSmall, color = TextMutedOnDark)
                if (res.doi.isNotBlank()) {
                    Text("DOI: ${res.doi}", style = MaterialTheme.typography.labelSmall, color = MintGlow)
                }
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = com.example.ui.theme.SurfaceSubtle,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = if (res.fullAbstract.length >= 120) "Ringkasan abstrak sumber:" else "Kutipan langsung:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MintGlow,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (res.abstractSnippet.startsWith("Kutipan langsung belum tersedia")) res.abstractSnippet else "“${res.abstractSnippet}”",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = TextOnDark
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(res.quotePageNote, style = MaterialTheme.typography.labelSmall, color = TextMutedOnDark)
                    }
                }
                if (res.doi.isNotBlank() || res.openAccessPdfUrl.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (res.openAccessPdfUrl.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    runCatching { uriHandler.openUri(res.openAccessPdfUrl) }
                                        .onFailure { onNotify("Tidak dapat membuka PDF akses terbuka.") }
                                }
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = MintGlow, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Buka PDF", color = MintGlow, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (res.doi.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    runCatching { uriHandler.openUri("https://doi.org/${res.doi.trim()}") }
                                        .onFailure { onNotify("Tidak dapat membuka tautan DOI.") }
                                }
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = MintGlow, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Buka DOI", color = MintGlow, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        if (activeDoc != null) {
            item {
                FrostedLightCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daftar Pustaka (${references.size})", style = MaterialTheme.typography.titleMedium, color = InkDarkTeal)
                        TextButton(onClick = { showManualForm = !showManualForm }) {
                            Icon(
                                imageVector = if (showManualForm) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = InkDarkTeal
                            )
                            Text("Manual", color = InkDarkTeal)
                        }
                    }

                    if (showManualForm) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = mTitle, onValueChange = { mTitle = it }, label = { Text("Judul artikel/buku *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(4.dp))
                        OutlinedTextField(value = mAuthors, onValueChange = { mAuthors = it }, label = { Text("Penulis *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = mYear, onValueChange = { mYear = it }, label = { Text("Tahun") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = mCity, onValueChange = { mCity = it }, label = { Text("Kota penerbit") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = mJournal, onValueChange = { mJournal = it }, label = { Text("Jurnal/Penerbit") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = mPages, onValueChange = { mPages = it }, label = { Text("Halaman") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(4.dp))
                        OutlinedTextField(value = mDoi, onValueChange = { mDoi = it }, label = { Text("DOI (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (mTitle.isNotBlank() && mAuthors.isNotBlank()) {
                                    onAddManualRef(activeDoc.id, mTitle.trim(), mAuthors.trim(), mYear.trim(), mJournal.trim(), mDoi.trim(), mPages.trim(), mCity.trim())
                                    mTitle = ""; mAuthors = ""; mYear = ""; mJournal = ""; mDoi = ""; mPages = ""; mCity = ""
                                    showManualForm = false
                                } else {
                                    onNotify("Judul dan penulis wajib diisi.")
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Simpan Referensi Manual")
                        }
                        Spacer(Modifier.height(10.dp))
                    }

                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CitationStyle.entries.forEach { st ->
                            FilterChip(
                                selected = activeDoc.parsedCitationStyle == st,
                                onClick = { onUpdateCitationPrefs(activeDoc.copy(citationStyle = st.name)) },
                                label = { Text(st.label, maxLines = 1) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CitationMode.entries.forEach { m ->
                            FilterChip(
                                selected = activeDoc.parsedCitationMode == m,
                                onClick = { onUpdateCitationPrefs(activeDoc.copy(citationMode = m.name)) },
                                label = { Text(m.label, maxLines = 1) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { onAuditBibliography(activeDoc) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("Audit Daftar Pustaka AI", color = InkDarkTeal)
                    }
                    if (auditState is AiTaskState.Success) {
                        Spacer(Modifier.height(8.dp))
                        Text(auditState.text, style = MaterialTheme.typography.bodySmall, color = InkDarkTeal)
                    } else if (auditState is AiTaskState.Loading) {
                        Spacer(Modifier.height(8.dp))
                        Text(auditState.statusLabel, style = MaterialTheme.typography.bodySmall, color = InkMutedTeal)
                    } else if (auditState is AiTaskState.Error) {
                        Spacer(Modifier.height(8.dp))
                        Text(auditState.message, style = MaterialTheme.typography.bodySmall, color = Color(0xFF991B1B))
                    }
                }
            }

            items(references, key = { it.id }) { ref ->
                GlassDarkCard {
                    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                CitationFormatter.formatBibliography(ref, activeDoc.parsedCitationStyle, 1),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextOnDark
                            )
                            Text(
                                text = "Kota penerbit: ${ref.publisherCity.ifBlank { "belum tersedia" }} · ${ref.quotePageNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MintGlow
                            )
                            if (ref.directQuote.isNotBlank() && !ref.directQuote.startsWith("Kutipan langsung belum tersedia")) {
                                Text(
                                    text = "“${ref.directQuote}”",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontStyle = FontStyle.Italic,
                                    color = TextMutedOnDark
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteRef(activeDoc.id, ref.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus pustaka", tint = TextMutedOnDark)
                        }
                    }
                }
            }
        }
    }
}
