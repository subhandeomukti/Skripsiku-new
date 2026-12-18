package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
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
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(AcademicSourceFilter.ALL) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Riset Jurnal & Pustaka", style = MaterialTheme.typography.headlineMedium, color = TextOnDark)
            Text("Pencarian nyata OpenAlex, Crossref, & SINTA/Garuda (ID) ber-DOI aktif", style = MaterialTheme.typography.bodySmall, color = TextMutedOnDark)
        }

        item {
            FrostedLightCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Topik penelitian...") },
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AcademicSourceFilter.entries.forEach { f ->
                        FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f.label) })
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
            GlassDarkCard {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    StatusPill(text = if (res.doiVerified) "${res.sourceDb} · DOI Aktif" else res.sourceDb)
                    IconButton(onClick = {
                        if (activeDoc != null) onSaveSearchResult(activeDoc.id, res)
                        else onNotify("Pilih naskah terlebih dahulu di Beranda.")
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Simpan referensi", tint = MintGlow)
                    }
                }
                Text(res.title, style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                Text("${res.authors} (${res.year.ifBlank { "t.t." }}) · ${res.journalName}", style = MaterialTheme.typography.bodySmall, color = TextMutedOnDark)
                if (res.doi.isNotBlank()) Text("DOI: ${res.doi}", style = MaterialTheme.typography.labelSmall, color = MintGlow)
                Text(res.quotePageNote, style = MaterialTheme.typography.labelSmall, color = TextMutedOnDark)
            }
        }

        if (activeDoc != null) {
            item {
                FrostedLightCard {
                    Text("Daftar Pustaka (${references.size})", style = MaterialTheme.typography.titleMedium, color = InkDarkTeal)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CitationStyle.entries.forEach { st ->
                            FilterChip(
                                selected = activeDoc.parsedCitationStyle == st,
                                onClick = { onUpdateCitationPrefs(activeDoc.copy(citationStyle = st.name)) },
                                label = { Text(st.label) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CitationMode.entries.forEach { m ->
                            FilterChip(
                                selected = activeDoc.parsedCitationMode == m,
                                onClick = { onUpdateCitationPrefs(activeDoc.copy(citationMode = m.name)) },
                                label = { Text(m.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { onAuditBibliography(activeDoc) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("Audit Daftar Pustaka AI", color = InkDarkTeal)
                    }
                    if (auditState is AiTaskState.Success) {
                        Spacer(Modifier.height(8.dp))
                        Text(auditState.text, style = MaterialTheme.typography.bodySmall, color = InkMutedTeal)
                    } else if (auditState is AiTaskState.Loading) {
                        Spacer(Modifier.height(8.dp))
                        Text(auditState.statusLabel, style = MaterialTheme.typography.bodySmall, color = InkMutedTeal)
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
                            Text(ref.quotePageNote, style = MaterialTheme.typography.labelSmall, color = MintGlow)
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
