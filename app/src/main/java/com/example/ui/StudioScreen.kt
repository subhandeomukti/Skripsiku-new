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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.LayeredDiagramSpec
import com.example.data.model.AcademicDocument
import com.example.data.model.DiagramItem
import com.example.data.model.DiagramType
import com.example.data.model.LibraryTemplateItem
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

enum class StudioSubTab(val label: String, val icon: ImageVector) {
    PERPUSTAKAAN("Perpustakaan", Icons.Rounded.LibraryBooks),
    RISET("Riset", Icons.Rounded.MenuBook),
    REFERENSI("Referensi", Icons.Rounded.Verified),
    ALAT_AI("Alat AI", Icons.Rounded.AccountTree)
}

@Composable
fun StudioScreen(
    activeDoc: AcademicDocument?,
    initialSubTab: StudioSubTab = StudioSubTab.PERPUSTAKAAN,
    libraryTemplates: List<LibraryTemplateItem>,
    myReportsCount: Int,
    searchResults: List<AcademicSearchResult>,
    isSearching: Boolean,
    searchError: String?,
    references: List<ReferenceItem>,
    auditState: AiTaskState,
    paraphraseState: AiTaskState,
    diagramSpec: LayeredDiagramSpec?,
    savedDiagrams: List<DiagramItem>,
    isGeneratingDiagram: Boolean,
    onUseTemplate: (LibraryTemplateItem) -> Unit,
    onAskAiAboutTemplate: (LibraryTemplateItem) -> Unit,
    onOpenReportHub: (LibraryTemplateItem?) -> Unit,
    onSearch: (String, AcademicSourceFilter) -> Unit,
    onSaveSearchResult: (String, AcademicSearchResult) -> Unit,
    onAddManualRef: (String, String, String, String, String, String, String, String) -> Unit,
    onDeleteRef: (String, String) -> Unit,
    onUpdateCitationPrefs: (AcademicDocument) -> Unit,
    onAuditBibliography: (AcademicDocument) -> Unit,
    onParaphrase: (String, String) -> Unit,
    onGenerateDiagram: (String, String, DiagramType) -> Unit,
    onShareSvg: (String, String) -> Unit,
    onNotify: (String) -> Unit,
    isDosenOrAdmin: Boolean = false,
    onAutoWriteTemplateWithAi: ((LibraryTemplateItem) -> Unit)? = null
) {
    var selectedTab by remember { mutableStateOf(initialSubTab) }
    LaunchedEffect(initialSubTab) {
        selectedTab = initialSubTab
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)
        ) {
            Text(
                text = "Studio Akademik",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = TextOnDark
            )
            Text(
                text = "Perpustakaan Template, Riset Jurnal, Referensi, Parafrase & Diagram",
                style = MaterialTheme.typography.bodySmall,
                color = TextMutedOnDark
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioSubTab.entries.forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        leadingIcon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(tab.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = com.example.ui.theme.ObsidianBlack,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White,
                            containerColor = com.example.ui.theme.SurfacePureWhite,
                            labelColor = com.example.ui.theme.InkPrimary,
                            iconColor = com.example.ui.theme.InkPrimary
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("studio_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        when (selectedTab) {
            StudioSubTab.PERPUSTAKAAN -> {
                TemplateLibraryScreen(
                    templates = libraryTemplates,
                    myReportsCount = myReportsCount,
                    onUseTemplate = onUseTemplate,
                    onAskAiAboutTemplate = onAskAiAboutTemplate,
                    onOpenReportHub = onOpenReportHub,
                    onNotify = onNotify,
                    isDosenOrAdmin = isDosenOrAdmin,
                    onAutoWriteWithAi = onAutoWriteTemplateWithAi
                )
            }
            StudioSubTab.RISET -> {
                ResearchScreen(
                    activeDoc = activeDoc,
                    searchResults = searchResults,
                    isSearching = isSearching,
                    searchError = searchError,
                    references = references,
                    auditState = auditState,
                    onSearch = onSearch,
                    onSaveSearchResult = onSaveSearchResult,
                    onAddManualRef = onAddManualRef,
                    onDeleteRef = onDeleteRef,
                    onUpdateCitationPrefs = onUpdateCitationPrefs,
                    onAuditBibliography = onAuditBibliography,
                    onNotify = onNotify
                )
            }
            StudioSubTab.REFERENSI -> {
                StudioReferencesOverview(
                    activeDoc = activeDoc,
                    references = references,
                    auditState = auditState,
                    onDeleteRef = onDeleteRef,
                    onAuditBibliography = onAuditBibliography,
                    onGoSearch = { selectedTab = StudioSubTab.RISET },
                    onNotify = onNotify
                )
            }
            StudioSubTab.ALAT_AI -> {
                StudioAiToolsContent(
                    activeDoc = activeDoc,
                    paraphraseState = paraphraseState,
                    diagramSpec = diagramSpec,
                    savedDiagrams = savedDiagrams,
                    isGeneratingDiagram = isGeneratingDiagram,
                    onParaphrase = onParaphrase,
                    onGenerateDiagram = onGenerateDiagram,
                    onShareSvg = onShareSvg,
                    onNotify = onNotify
                )
            }
        }
    }
}

@Composable
private fun StudioReferencesOverview(
    activeDoc: AcademicDocument?,
    references: List<ReferenceItem>,
    auditState: AiTaskState,
    onDeleteRef: (String, String) -> Unit,
    onAuditBibliography: (AcademicDocument) -> Unit,
    onGoSearch: () -> Unit,
    onNotify: (String) -> Unit
) {
    val uriHandler = LocalUriHandler.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FrostedLightCard {
                Text(
                    text = "Manajemen Referensi (${references.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkDarkTeal
                )
                Text(
                    text = if (activeDoc != null) {
                        "Naskah aktif: ${activeDoc.title} · Gaya ${activeDoc.parsedCitationStyle.label}"
                    } else {
                        "Pilih atau buat naskah terlebih dahulu untuk menyimpan daftar pustaka."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMutedTeal
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onGoSearch,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Cari Jurnal", color = InkDarkTeal, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            if (activeDoc != null) onAuditBibliography(activeDoc)
                            else onNotify("Pilih naskah terlebih dahulu.")
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Audit Sitasi AI", maxLines = 1)
                    }
                }
                when (auditState) {
                    is AiTaskState.Loading -> {
                        Spacer(Modifier.height(8.dp))
                        CircularProgressIndicator(color = InkDarkTeal, modifier = Modifier.size(22.dp))
                    }
                    is AiTaskState.Success -> {
                        Spacer(Modifier.height(8.dp))
                        Text(auditState.text, style = MaterialTheme.typography.bodySmall, color = InkDarkTeal)
                    }
                    is AiTaskState.Error -> {
                        Spacer(Modifier.height(8.dp))
                        Text(auditState.message, style = MaterialTheme.typography.bodySmall, color = Color(0xFF991B1B))
                    }
                    else -> Unit
                }
            }
        }

        if (references.isEmpty()) {
            item {
                GlassDarkCard {
                    Text(
                        text = "Belum ada referensi tersimpan pada naskah aktif. Gunakan tab Riset untuk mencari jurnal asli atau menambahkan referensi manual.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedOnDark
                    )
                }
            }
        } else {
            itemsIndexed(references, key = { _, it -> it.id }) { idx, ref ->
                GlassDarkCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(text = ref.year.ifBlank { "n.d." })
                        Row {
                            if (ref.doi.isNotBlank()) {
                                val cleanDoi = ref.doi.trim().removePrefix("https://doi.org/").removePrefix("http://doi.org/").removePrefix("doi:").trim()
                                val link = if (cleanDoi.isNotBlank()) "https://doi.org/$cleanDoi" else ""
                                if (link.isNotBlank()) {
                                    IconButton(onClick = { runCatching { uriHandler.openUri(link) } }) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = "Buka tautan sumber", tint = MintGlow)
                                    }
                                }
                            }
                            if (activeDoc != null) {
                                IconButton(onClick = { onDeleteRef(activeDoc.id, ref.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus referensi", tint = com.example.ui.theme.CoralAlert)
                                }
                            }
                        }
                    }
                    Text(ref.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextOnDark)
                    Spacer(Modifier.height(4.dp))
                    val style = activeDoc?.parsedCitationStyle ?: com.example.data.model.CitationStyle.APA7
                    Text(
                        text = CitationFormatter.formatBibliography(ref, style, idx + 1),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedOnDark
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioAiToolsContent(
    activeDoc: AcademicDocument?,
    paraphraseState: AiTaskState,
    diagramSpec: LayeredDiagramSpec?,
    savedDiagrams: List<DiagramItem>,
    isGeneratingDiagram: Boolean,
    onParaphrase: (String, String) -> Unit,
    onGenerateDiagram: (String, String, DiagramType) -> Unit,
    onShareSvg: (String, String) -> Unit,
    onNotify: (String) -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var paraMode by remember { mutableStateOf("Akademik EYD V") }
    var diagramTopic by remember(activeDoc?.title) { mutableStateOf(activeDoc?.title.orEmpty()) }
    var diagramType by remember { mutableStateOf(DiagramType.KERANGKA_PEMIKIRAN) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FrostedLightCard {
                Text("Parafrase AI Anti-Plagiasi", style = MaterialTheme.typography.titleMedium, color = InkDarkTeal)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Akademik EYD V", "Ringkas", "Formal Mendalam").forEach { mode ->
                        FilterChip(
                            selected = paraMode == mode,
                            onClick = { paraMode = mode },
                            label = { Text(mode, maxLines = 1) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Tempel paragraf yang ingin diparafrasekan...") },
                    minLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { if (inputText.isNotBlank()) onParaphrase(inputText, paraMode) else onNotify("Masukkan teks terlebih dahulu.") },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Parafrase Sekarang")
                }
                when (paraphraseState) {
                    is AiTaskState.Loading -> {
                        Spacer(Modifier.height(8.dp))
                        CircularProgressIndicator(color = InkDarkTeal)
                    }
                    is AiTaskState.Success -> {
                        Spacer(Modifier.height(8.dp))
                        Text(paraphraseState.text, style = MaterialTheme.typography.bodyMedium, color = InkDarkTeal)
                    }
                    is AiTaskState.Error -> {
                        Spacer(Modifier.height(8.dp))
                        Text(paraphraseState.message, style = MaterialTheme.typography.bodySmall, color = Color(0xFF991B1B))
                    }
                    else -> Unit
                }
            }
        }

        item {
            GlassDarkCard {
                Text("Studio Diagram Berlapis (SVG)", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(DiagramType.KERANGKA_PEMIKIRAN, DiagramType.ALUR_PENELITIAN).forEach { dt ->
                        FilterChip(
                            selected = diagramType == dt,
                            onClick = { diagramType = dt },
                            label = { Text(dt.label, maxLines = 1) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = diagramTopic,
                    onValueChange = { diagramTopic = it },
                    placeholder = { Text("Topik atau judul diagram...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (activeDoc != null && diagramTopic.isNotBlank()) {
                            onGenerateDiagram(activeDoc.id, diagramTopic, diagramType)
                        } else onNotify("Pilih naskah & isi topik diagram terlebih dahulu.")
                    },
                    enabled = !isGeneratingDiagram,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.ObsidianBlack, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(if (isGeneratingDiagram) "Menyusun Diagram..." else "Buat Diagram SVG")
                }
                if (diagramSpec != null) {
                    Spacer(Modifier.height(8.dp))
                    Text("${diagramSpec.title} (${diagramSpec.nodesCount} simpul)", color = MintGlow, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(
                        onClick = { onShareSvg(diagramSpec.title, diagramSpec.svgContent) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Bagikan SVG", color = TextOnDark)
                    }
                }
            }
        }

        items(savedDiagrams, key = { it.id }) { diag ->
            GlassDarkCard {
                Text(diag.title, style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                Text("${diag.parsedType.label} · ${diag.nodesCount} simpul", style = MaterialTheme.typography.bodySmall, color = TextMutedOnDark)
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { onShareSvg(diag.title, diag.svgContent) },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Ekspor SVG", color = MintGlow)
                }
            }
        }
    }
}
