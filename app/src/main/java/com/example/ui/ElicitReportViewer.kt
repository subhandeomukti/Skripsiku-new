package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.ai.EvidenceMatrixRow
import com.example.data.model.AbdiUnisapJournalHelper
import com.example.data.model.BaitulHikmahJournalHelper
import com.example.data.model.CitationStyle
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.FigureEntry
import com.example.data.model.FigureHelper
import com.example.data.model.IazMakalahHelper
import com.example.data.model.IchesJournalHelper
import com.example.data.model.LaporanPenelitianHelper
import com.example.data.model.MakalahQualityReport
import com.example.data.model.MakalahStructureHelper
import com.example.data.model.ReferenceItem
import com.example.data.network.AcademicSearchResult
import com.example.data.network.CitationFormatter
import com.example.export.AcademicBlock
import com.example.export.AcademicTextFormatter
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkMutedTeal
import com.example.ui.theme.MintGlow

private val CitationRegex = Regex("\\(([^()\\n]{3,52}?(?:19|20)\\d{2}[a-z]?)\\)|\\[(\\d{1,2})\\]")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElicitReportViewer(
    title: String,
    docType: DocumentType,
    citationStyle: CitationStyle,
    sections: List<DocumentSection>,
    references: List<ReferenceItem>,
    isGenerating: Boolean,
    generatingLabel: String,
    completedSections: Int,
    totalSections: Int,
    onExportPdf: () -> Unit,
    onExportDocx: () -> Unit,
    onOpenEditor: () -> Unit,
    onNotify: (String) -> Unit,
    onClose: () -> Unit,
    evidenceMatrix: List<EvidenceMatrixRow> = emptyList(),
    sourceMetaByKey: Map<String, AcademicSearchResult> = emptyMap(),
    journalTemplateId: String = BaitulHikmahJournalHelper.TEMPLATE_ID,
    includeKataPengantar: Boolean = true,
    makalahQualityReport: MakalahQualityReport? = null
) {
    BackHandler { onClose() }

    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    var selectedRef by remember { mutableStateOf<ReferenceItem?>(null) }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Laporan, 1 = Matriks Bukti

    val fullMetaRefs = remember(references) { references.filter { it.doiVerified && hasFullAbstractMetadata(it) } }
    val abstractOnlyRefs = remember(references) { references.filter { !(it.doiVerified && hasFullAbstractMetadata(it)) } }

    Surface(
        color = Color.White,
        contentColor = Color.Black,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar matching Elicit "Membuat laporan" header
            Surface(
                color = Color(0xFFF8FAFC),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onClose, modifier = Modifier.testTag("report_viewer_back")) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali ke percakapan", tint = Color.Black)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isGenerating) "Membuat laporan..." else "Laporan Penelitian",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isGenerating && totalSections > 0) {
                                    "$completedSections/$totalSections bab · $generatingLabel"
                                } else {
                                    "${docType.shortLabel} · ${references.size} sumber · ${citationStyle.label}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF475569),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                val plainText = buildString {
                                    appendLine(title)
                                    appendLine()
                                    sections
                                        .filter { it.content.isNotBlank() }
                                        .filter { includeKataPengantar || !it.sectionTitle.contains("Kata Pengantar", ignoreCase = true) }
                                        .forEach { sec ->
                                            appendLine(sec.sectionTitle)
                                            appendLine(sec.content)
                                            appendLine()
                                        }
                                    appendLine("Daftar Pustaka")
                                    val isLaporan = docType == DocumentType.SKRIPSI &&
                                        LaporanPenelitianHelper.isLaporanTemplateId(journalTemplateId)
                                    val filterCitedOnly = docType == DocumentType.JURNAL ||
                                        docType == DocumentType.MAKALAH || isLaporan
                                    val copyRefs = if (filterCitedOnly) {
                                        BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
                                    } else references
                                    copyRefs.forEachIndexed { idx, ref ->
                                        appendLine(CitationFormatter.formatBibliography(ref, citationStyle, idx + 1))
                                    }
                                }
                                clipboard.setText(AnnotatedString(plainText))
                                onNotify("Seluruh teks laporan disalin.")
                            },
                            modifier = Modifier.testTag("report_copy_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin teks", tint = Color.Black, modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = onExportPdf,
                            modifier = Modifier.testTag("report_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Ekspor PDF", tint = Color(0xFF0E2D29), modifier = Modifier.size(21.dp))
                        }
                        IconButton(
                            onClick = onExportDocx,
                            modifier = Modifier.testTag("report_docx_button")
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = "Ekspor DOCX", tint = Color(0xFF0E2D29), modifier = Modifier.size(21.dp))
                        }
                        IconButton(
                            onClick = onOpenEditor,
                            modifier = Modifier.testTag("report_open_editor_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Buka di Editor", tint = Color(0xFF0E2D29), modifier = Modifier.size(20.dp))
                        }
                    }
                    if (isGenerating) {
                        val progress = if (totalSections > 0) {
                            (completedSections.toFloat() / totalSections.toFloat()).coerceIn(0.05f, 1f)
                        } else 0.1f
                        LinearProgressIndicator(
                            progress = { progress },
                            color = DockActivePill,
                            trackColor = Color(0xFFE2E8F0),
                            modifier = Modifier.fillMaxWidth().height(3.dp)
                        )
                    }
                    if (evidenceMatrix.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .background(Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                color = if (activeTab == 0) Color.White else Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                                shadowElevation = if (activeTab == 0) 1.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable { activeTab = 0 }
                                    .testTag("report_tab_prose")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Laporan",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Medium,
                                        color = Color.Black
                                    )
                                }
                            }
                            Surface(
                                color = if (activeTab == 1) Color.White else Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                                shadowElevation = if (activeTab == 1) 1.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable { activeTab = 1 }
                                    .testTag("report_tab_matrix")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Matriks Bukti (${evidenceMatrix.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Medium,
                                        color = Color.Black
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (activeTab == 1 && evidenceMatrix.isNotEmpty()) {
                EvidenceMatrixTableView(
                    rows = evidenceMatrix,
                    references = references,
                    sourceMetaByKey = sourceMetaByKey,
                    onSelectRef = { selectedRef = it },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            } else {
            val isCatalogReport = remember(journalTemplateId) {
                com.example.data.model.AcademicTemplateCatalogHelper.isInstitutionalCatalogId(journalTemplateId)
            }
            val isLaporanPenelitian = remember(docType, journalTemplateId) {
                !isCatalogReport && docType == DocumentType.SKRIPSI && LaporanPenelitianHelper.isLaporanTemplateId(journalTemplateId)
            }
            val displayRefs = remember(docType, journalTemplateId, sections, references) {
                val filterCitedOnly = docType == DocumentType.JURNAL ||
                    docType == DocumentType.MAKALAH || isLaporanPenelitian
                if (filterCitedOnly) {
                    BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
                } else references
            }
            // Crisp document body with black font and inline citation pills
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = title.ifBlank { "Laporan Penelitian" },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            lineHeight = 32.sp
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ReportMetaChip(
                                when {
                                    isCatalogReport -> com.example.data.model.AcademicTemplateCatalogHelper.displayNameFor(journalTemplateId)
                                    isLaporanPenelitian -> "Laporan Penelitian"
                                    docType == DocumentType.MAKALAH -> "Makalah (Tanpa Abstrak)"
                                    else -> docType.shortLabel
                                }
                            )
                            ReportMetaChip("EYD V")
                            ReportMetaChip("${references.size} Sumber Asli")
                        }
                        HorizontalDivider(color = Color(0xFFE2E8F0), modifier = Modifier.padding(top = 6.dp))
                    }
                }

                val nonEmptySections = sections.filter { it.content.isNotBlank() }
                if (nonEmptySections.isEmpty() && isGenerating) {
                    item {
                        Text(
                            text = "Sedang menyusun paragraf awal dari sumber terverifikasi...",
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFF475569)
                        )
                    }
                } else {
                    val frontSections = if (docType != DocumentType.JURNAL) {
                        nonEmptySections.filter {
                            it.chapterGroup.equals("AWAL", ignoreCase = true) &&
                                (includeKataPengantar || !it.sectionTitle.contains("Kata Pengantar", ignoreCase = true))
                        }
                    } else emptyList()
                    val bodySections = if (docType != DocumentType.JURNAL) {
                        nonEmptySections.filterNot { it.chapterGroup.equals("AWAL", ignoreCase = true) }
                    } else nonEmptySections

                    // 1. Kata Pengantar
                    items(frontSections, key = { "front_${it.id.ifBlank { it.sectionTitle }}" }) { section ->
                        val isKataPengantar = section.sectionTitle.contains("Kata Pengantar", ignoreCase = true)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isKataPengantar) "Kata Pengantar" else section.sectionTitle.uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                            if (isKataPengantar) {
                                val parts = MakalahStructureHelper.splitKataPengantar(section.content, "", "")
                                parts.bodyParagraphs.split(Regex("\\n{2,}"))
                                    .map { it.trim() }
                                    .filter { it.isNotBlank() }
                                    .forEach { para ->
                                        InlineCitationParagraph(para, references, citationStyle) { ref -> selectedRef = ref }
                                    }
                                Spacer(Modifier.height(10.dp))
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(parts.dateLine, style = MaterialTheme.typography.bodySmall, color = Color.Black)
                                    Spacer(Modifier.height(28.dp))
                                    Text(parts.authorLine, style = MaterialTheme.typography.bodySmall, color = Color.Black)
                                    if (parts.nimLine.isNotBlank()) {
                                        Text(parts.nimLine, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color.Black)
                                    }
                                }
                            } else {
                                section.content.split(Regex("\\n{2,}"))
                                    .map { it.trim() }
                                    .filter { it.isNotBlank() }
                                    .forEach { para ->
                                        InlineCitationParagraph(para, references, citationStyle) { ref -> selectedRef = ref }
                                    }
                            }
                        }
                    }

                    // 2. Daftar Isi tepat setelah Kata Pengantar untuk Makalah & Skripsi
                    if (docType != DocumentType.JURNAL && sections.isNotEmpty()) {
                        item {
                            HorizontalDivider(color = Color(0xFFE2E8F0), modifier = Modifier.padding(vertical = 4.dp))
                            Surface(
                                color = Color(0xFFF8FAFC),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "DAFTAR ISI",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                    MakalahStructureHelper.buildTocEntries(
                                        sections = sections,
                                        hasReferences = displayRefs.isNotEmpty(),
                                        includeKataPengantar = includeKataPengantar
                                    ).forEach { (label, isMajor) ->
                                        Text(
                                            text = if (isMajor) label else "    $label",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isMajor) FontWeight.Bold else FontWeight.Normal,
                                            color = Color.Black
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val detectedFigures = FigureHelper.extractFigures(sections)
                    if (detectedFigures.isNotEmpty()) {
                        item(key = "daftar_gambar_card") {
                            Surface(
                                color = Color(0xFFF0FDFA),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, Color(0xFF99F6E4), RoundedCornerShape(10.dp))
                                    .testTag("daftar_gambar_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Image,
                                            contentDescription = "Daftar Gambar",
                                            tint = Color(0xFF0F766E),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "DAFTAR GAMBAR (${detectedFigures.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F766E)
                                        )
                                    }
                                    detectedFigures.forEach { fig ->
                                        Text(
                                            text = buildAnnotatedString {
                                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("${fig.label}. ") }
                                                append(fig.title)
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF0F172A)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. BAB I, BAB II (2.1+ mengikuti Rumusan Masalah), BAB III
                    itemsIndexed(bodySections, key = { idx, it -> "body_${idx}_${it.id.ifBlank { it.sectionTitle }}" }) { idx, section ->
                        val prevChapter = if (idx > 0) bodySections[idx - 1].chapterGroup else ""
                        val showChapterBanner = section.chapterGroup.isNotBlank() &&
                            section.chapterGroup != prevChapter &&
                            !section.chapterGroup.equals("AWAL", ignoreCase = true)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (showChapterBanner) {
                                HorizontalDivider(color = Color(0xFFE2E8F0), modifier = Modifier.padding(top = 6.dp, bottom = 2.dp))
                                Text(
                                    text = IazMakalahHelper.normalizeChapterGroupTitle(section.chapterGroup),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                            val displaySectionTitle = remember(section.sectionTitle) {
                                MakalahStructureHelper.cleanSubheadingForDisplay(section.sectionTitle)
                            }
                            Text(
                                text = displaySectionTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                            val isJournalAbstract = docType == DocumentType.JURNAL &&
                                BaitulHikmahJournalHelper.isAbstractSection(section)
                            if (isJournalAbstract) {
                                val isAbdi = AbdiUnisapJournalHelper.isAbdiUnisapTemplateId(journalTemplateId)
                                val isIches = IchesJournalHelper.isIchesTemplateId(journalTemplateId)
                                val absParts = remember(section.content, isIches, isAbdi) {
                                    if (isAbdi) {
                                        val au = AbdiUnisapJournalHelper.parseAbstractParts(section.content)
                                        com.example.data.model.BaitulHikmahAbstractParts(
                                            abstractId = au.abstractId,
                                            keywordsId = au.keywords.joinToString("; ")
                                        )
                                    } else {
                                        BaitulHikmahJournalHelper.parseAbstractParts(
                                            rawContent = section.content,
                                            maxWords = if (isIches) IchesJournalHelper.ABSTRACT_MAX_WORDS else 250
                                        )
                                    }
                                }
                                if (absParts.abstractEn.isNotBlank()) {
                                    Text(
                                        text = "Abstract:",
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color.Black,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = absParts.abstractEn,
                                        fontFamily = FontFamily.Serif,
                                        fontStyle = FontStyle.Italic,
                                        fontSize = 13.sp,
                                        lineHeight = 16.sp,
                                        color = Color.Black,
                                        textAlign = TextAlign.Justify,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (absParts.keywordsEn.isNotBlank()) {
                                        Text(
                                            text = buildAnnotatedString {
                                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Keywords: ") }
                                                append(absParts.keywordsEn)
                                            },
                                            fontFamily = FontFamily.Serif,
                                            fontSize = 13.sp,
                                            lineHeight = 16.sp,
                                            color = Color.Black,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                }
                                if (absParts.abstractId.isNotBlank()) {
                                    Text(
                                        text = "Abstrak:",
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color.Black,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = absParts.abstractId,
                                        fontFamily = FontFamily.Serif,
                                        fontStyle = FontStyle.Italic,
                                        fontSize = 13.sp,
                                        lineHeight = 16.sp,
                                        color = Color.Black,
                                        textAlign = TextAlign.Justify,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (absParts.keywordsId.isNotBlank()) {
                                        Text(
                                            text = buildAnnotatedString {
                                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Kata Kunci: ") }
                                                append(absParts.keywordsId)
                                            },
                                            fontFamily = FontFamily.Serif,
                                            fontSize = 13.sp,
                                            lineHeight = 16.sp,
                                            color = Color.Black,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            } else {
                                val strippedContent = remember(section.sectionTitle, section.content) {
                                    IazMakalahHelper.stripLeadingDuplicateTitle(section.sectionTitle, section.content)
                                }
                                val blocks = remember(section.sectionTitle, strippedContent) {
                                    AcademicTextFormatter.filterOutDuplicateHeading(
                                        MakalahStructureHelper.cleanSubheadingForDisplay(section.sectionTitle),
                                        AcademicTextFormatter.parseBlocks(strippedContent)
                                    )
                                }
                                var inFootnoteSection = false
                                var blockIdx = 0
                                while (blockIdx < blocks.size) {
                                    val block = blocks[blockIdx]
                                    when (block) {
                                        is AcademicBlock.Subheading -> Text(
                                            text = block.text,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.Black
                                        )
                                        is AcademicBlock.ListItem -> InlineCitationParagraph(
                                            text = "${block.marker} ${block.text}",
                                            references = references,
                                            citationStyle = citationStyle,
                                            onCitationClick = { ref -> selectedRef = ref }
                                        )
                                        is AcademicBlock.Table -> InlineAcademicTable(
                                            table = block,
                                            isJournal = docType == DocumentType.JURNAL
                                        )
                                        is AcademicBlock.Paragraph -> {
                                            val t = block.text.trim()
                                            val consumedFig = FigureHelper.consumeFigureBlock(blocks, blockIdx)
                                            when {
                                                consumedFig != null -> {
                                                    InlineFigureCard(
                                                        entry = consumedFig.entry,
                                                        sourceLine = consumedFig.sourceLine
                                                    )
                                                    blockIdx = consumedFig.nextBlockIndex
                                                    continue
                                                }
                                                t.startsWith("---") || t.startsWith("–—") || t == "___" -> {
                                                    inFootnoteSection = true
                                                    HorizontalDivider(
                                                        color = Color(0xFF64748B),
                                                        thickness = 1.dp,
                                                        modifier = Modifier
                                                            .fillMaxWidth(0.35f)
                                                            .padding(top = 6.dp, bottom = 2.dp)
                                                    )
                                                }
                                                (inFootnoteSection || docType == DocumentType.MAKALAH) &&
                                                    t.startsWith("[") && Regex("^\\[\\d+]").containsMatchIn(t) -> Text(
                                                    text = t,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontSize = 11.sp,
                                                        lineHeight = 15.sp
                                                    ),
                                                    color = Color(0xFF334155),
                                                    modifier = Modifier.padding(start = 12.dp)
                                                )
                                                else -> InlineCitationParagraph(
                                                    text = block.text,
                                                    references = references,
                                                    citationStyle = citationStyle,
                                                    onCitationClick = { ref -> selectedRef = ref }
                                                )
                                            }
                                        }
                                    }
                                    blockIdx++
                                }
                            }
                        }
                    }
                }

                if (displayRefs.isNotEmpty()) {
                    item {
                        HorizontalDivider(color = Color(0xFFE2E8F0), modifier = Modifier.padding(vertical = 4.dp))
                        Text(
                            text = "Daftar Pustaka",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }

                    itemsIndexed(displayRefs, key = { idx, ref -> "${ref.id}_${ref.doi}_$idx" }) { idx, ref ->
                        val bibSpans = remember(ref, citationStyle, idx) {
                            CitationFormatter.formatBibliographySpans(ref, citationStyle, idx + 1)
                        }
                        val annotatedBib = remember(bibSpans) {
                            buildAnnotatedString {
                                bibSpans.forEach { span ->
                                    if (span.italic) {
                                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(span.text) }
                                    } else {
                                        append(span.text)
                                    }
                                }
                            }
                        }
                        val doiUrl = if (ref.doi.isNotBlank()) "https://doi.org/${ref.doi.trim()}" else ""
                        val meta = sourceMetaByKey[referenceSourceKey(ref)]
                        val oaUrl = meta?.openAccessPdfUrl.orEmpty()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF8FAFC), RoundedCornerShape(10.dp))
                                .clickable { selectedRef = ref }
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = annotatedBib,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Black,
                                lineHeight = 19.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = ref.sourceDb,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF475569)
                                )
                                if ((meta?.citationCount ?: 0) > 0) {
                                    Text(
                                        text = "Dikutip ${meta?.citationCount}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF1D4ED8),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (oaUrl.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier
                                            .clickable {
                                                runCatching { uriHandler.openUri(oaUrl) }
                                                    .onFailure { onNotify("Tidak dapat membuka PDF akses terbuka.") }
                                            }
                                            .padding(vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "PDF Gratis", tint = Color(0xFF047857), modifier = Modifier.size(13.dp))
                                        Text(
                                            text = "PDF Gratis",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF047857),
                                            textDecoration = TextDecoration.Underline,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                if (doiUrl.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier
                                            .clickable {
                                                runCatching { uriHandler.openUri(doiUrl) }
                                                    .onFailure { onNotify("Tidak dapat membuka tautan DOI.") }
                                            }
                                            .padding(vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = "Buka DOI", tint = Color(0xFF0F766E), modifier = Modifier.size(13.dp))
                                        Text(
                                            text = "Buka DOI",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF0F766E),
                                            textDecoration = TextDecoration.Underline,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Transparent "Catatan akses teks lengkap" section matching Elicit video frames 02:00-02:05
                    item {
                        HorizontalDivider(color = Color(0xFFE2E8F0), modifier = Modifier.padding(vertical = 4.dp))
                        Surface(
                            color = Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Info, contentDescription = null, tint = Color(0xFF0E2D29), modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Catatan akses teks lengkap",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                }
                                Text(
                                    text = "Transparansi sumber: ${BuildConfig.APP_DISPLAY_NAME} mengambil metadata publik dan abstrak resmi dari OpenAlex, Semantic Scholar, Crossref, dan SINTA/Garuda (ID). Aplikasi tidak mengarang isi teks penuh di luar data yang tersedia.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF1E293B),
                                    lineHeight = 18.sp
                                )

                                if (fullMetaRefs.isNotEmpty()) {
                                    Text(
                                        text = "DOI terverifikasi & potongan abstrak tersedia (${fullMetaRefs.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF065F46)
                                    )
                                    fullMetaRefs.forEach { r ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF059669), modifier = Modifier.size(14.dp).padding(top = 2.dp))
                                            Text(
                                                text = "${formatShortCitationChip(r, citationStyle, 0)} — ${r.title}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.Black
                                            )
                                        }
                                    }
                                }

                                if (abstractOnlyRefs.isNotEmpty()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "Metadata terbatas / tanpa abstrak atau DOI (${abstractOnlyRefs.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF92400E)
                                    )
                                    abstractOnlyRefs.forEach { r ->
                                        Text(
                                            text = "• ${formatShortCitationChip(r, citationStyle, 0)} — ${r.title} (${r.quotePageNote})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF334155)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (docType == DocumentType.MAKALAH && makalahQualityReport != null && !isGenerating) {
                    item {
                        MakalahQualityCard(
                            report = makalahQualityReport,
                            initiallyExpanded = false
                        )
                    }
                }

                item { Spacer(Modifier.height(36.dp)) }
            }
            }
        }
    }

    selectedRef?.let { ref ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val meta = sourceMetaByKey[referenceSourceKey(ref)]
        ModalBottomSheet(
            onDismissRequest = { selectedRef = null },
            sheetState = sheetState,
            containerColor = Color.White,
            contentColor = Color.Black
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    ReportMetaChip(ref.sourceDb)
                    if (ref.year.isNotBlank()) ReportMetaChip(ref.year)
                    if ((meta?.citationCount ?: 0) > 0) ReportMetaChip("Dikutip ${meta?.citationCount}x")
                    if (ref.doiVerified) {
                        Icon(Icons.Rounded.Verified, contentDescription = "DOI Terverifikasi", tint = Color(0xFF0F766E), modifier = Modifier.size(16.dp))
                        Text("DOI Terverifikasi", style = MaterialTheme.typography.labelSmall, color = Color(0xFF0F766E), fontWeight = FontWeight.Bold)
                    }
                }
                Text(ref.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.Black)
                Text(
                    text = buildString {
                        append(ref.authors.ifBlank { "Anonim" })
                        if (ref.journalName.isNotBlank()) append(" · ${ref.journalName}")
                        if (ref.publisherCity.isNotBlank()) append(" · ${ref.publisherCity}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF334155)
                )
                if (ref.directQuote.isNotBlank()) {
                    Surface(
                        color = Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Abstrak / Kutipan Sumber", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = InkDarkTeal)
                            Text(
                                text = ref.directQuote,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Black,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
                Text(
                    text = ref.quotePageNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF475569)
                )
                val oaUrl = meta?.openAccessPdfUrl.orEmpty()
                if (oaUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            runCatching { uriHandler.openUri(oaUrl) }
                                .onFailure { onNotify("Tidak dapat membuka PDF akses terbuka.") }
                        },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = Color(0xFF047857), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Buka PDF Akses Terbuka", fontWeight = FontWeight.Bold, color = Color(0xFF047857))
                    }
                }
                if (ref.doi.isNotBlank()) {
                    val doiUrl = "https://doi.org/${ref.doi.trim()}"
                    Button(
                        onClick = {
                            runCatching { uriHandler.openUri(doiUrl) }
                                .onFailure { onNotify("Tidak dapat membuka tautan DOI.") }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = InkDarkTeal, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Buka Sumber DOI", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun EvidenceMatrixTableView(
    rows: List<EvidenceMatrixRow>,
    references: List<ReferenceItem>,
    sourceMetaByKey: Map<String, AcademicSearchResult>,
    onSelectRef: (ReferenceItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val hScroll = rememberScrollState()
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Matriks Perbandingan Studi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Text(
                    text = "Diekstrak langsung dari abstrak asli (${rows.size} studi). Geser tabel ke kanan atau ketuk baris untuk melihat abstrak lengkap & tautan sumber.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF475569)
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(hScroll)
                    .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
            ) {
                // Header row
                Row(
                    modifier = Modifier
                        .background(Color(0xFFE8F1FC))
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MatrixCell("Studi & Sitasi", 150.dp, isHeader = true)
                    MatrixCell("Metode", 130.dp, isHeader = true)
                    MatrixCell("Sampel / Konteks", 150.dp, isHeader = true)
                    MatrixCell("Temuan Utama", 260.dp, isHeader = true)
                    MatrixCell("Status Bukti", 120.dp, isHeader = true)
                }
                HorizontalDivider(color = Color(0xFFCBD5E1))
                rows.forEachIndexed { i, row ->
                    val ref = references.getOrNull(row.refIndex - 1)
                    val meta = ref?.let { sourceMetaByKey[referenceSourceKey(it)] }
                    val bg = if (i % 2 == 0) Color.White else Color(0xFFF8FAFC)
                    val citeSuffix = if ((meta?.citationCount ?: 0) > 0) "\nDikutip ${meta?.citationCount}x" else ""
                    Row(
                        modifier = Modifier
                            .background(bg)
                            .clickable(enabled = ref != null) { if (ref != null) onSelectRef(ref) }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        MatrixCell("${row.refIndex}. ${row.citationLabel}$citeSuffix", 150.dp, isBold = true)
                        MatrixCell(row.method, 130.dp)
                        MatrixCell(row.sampleOrContext, 150.dp)
                        MatrixCell(row.keyFinding, 260.dp)
                        MatrixCell(row.limitationOrNote, 120.dp)
                    }
                    if (i < rows.lastIndex) HorizontalDivider(color = Color(0xFFE2E8F0))
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun MatrixCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    isHeader: Boolean = false,
    isBold: Boolean = false
) {
    Text(
        text = text,
        style = if (isHeader) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall,
        fontWeight = if (isHeader || isBold) FontWeight.Bold else FontWeight.Normal,
        color = Color.Black,
        lineHeight = 17.sp,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 6.dp)
    )
}

@Composable
private fun InlineAcademicTable(
    table: AcademicBlock.Table,
    isJournal: Boolean
) {
    val headerBg = if (isJournal) Color(0xFFE9F2E9) else Color(0xFFF1F5F9)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .border(1.dp, Color(0xFF334155), RoundedCornerShape(6.dp))
    ) {
        Row(
            modifier = Modifier
                .background(headerBg)
                .padding(vertical = 8.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            table.headers.forEach { h ->
                MatrixCell(h, 145.dp, isHeader = true)
            }
        }
        HorizontalDivider(color = Color(0xFF334155))
        table.rows.forEachIndexed { rIdx, row ->
            val bg = if (rIdx % 2 == 0) Color.White else Color(0xFFF8FAFC)
            Row(
                modifier = Modifier
                    .background(bg)
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                verticalAlignment = Alignment.Top
            ) {
                table.headers.indices.forEach { cIdx ->
                    MatrixCell(row.getOrElse(cIdx) { "" }, 145.dp)
                }
            }
            if (rIdx < table.rows.lastIndex) HorizontalDivider(color = Color(0xFFCBD5E1))
        }
    }
}

@Composable
private fun ReportMetaChip(label: String) {
    Surface(
        color = Color(0xFFE8F1FC),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InkDarkTeal,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun InlineCitationParagraph(
    text: String,
    references: List<ReferenceItem>,
    citationStyle: CitationStyle,
    onCitationClick: (ReferenceItem) -> Unit
) {
    val inlineMap = mutableMapOf<String, InlineTextContent>()
    val annotated = buildAnnotatedString {
        var lastIndex = 0
        var chipIdx = 0
        for (match in CitationRegex.findAll(text)) {
            if (match.range.first > lastIndex) {
                append(text.substring(lastIndex, match.range.first))
            }
            val rawGroup = (match.groups[1]?.value ?: match.groups[2]?.value).orEmpty()
            val matchedRef = matchReferenceForCitation(rawGroup, references)
            if (matchedRef != null) {
                val id = "cit_${chipIdx++}"
                val chipLabel = formatShortCitationChip(matchedRef, citationStyle, references.indexOf(matchedRef) + 1)
                val approxWidthSp = (chipLabel.length * 6.2f + 16f).coerceIn(36f, 150f).sp
                pushStringAnnotation(tag = "CIT", annotation = "${references.indexOf(matchedRef)}")
                appendInlineContent(id, "[$chipLabel]")
                pop()
                inlineMap[id] = InlineTextContent(
                    Placeholder(
                        width = approxWidthSp,
                        height = 20.sp,
                        placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                    )
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .background(Color(0xFFE8F1FC), RoundedCornerShape(6.dp))
                            .clickable { onCitationClick(matchedRef) }
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = chipLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = InkDarkTeal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                withStyle(SpanStyle(color = InkMutedTeal, fontWeight = FontWeight.Medium)) {
                    append(match.value)
                }
            }
            lastIndex = match.range.last + 1
        }
        if (lastIndex < text.length) {
            append(text.substring(lastIndex))
        }
    }

    Text(
        text = annotated,
        style = MaterialTheme.typography.bodyMedium.copy(
            color = Color.Black,
            lineHeight = 23.sp
        ),
        inlineContent = inlineMap
    )
}

@Composable
fun MakalahQualityCard(
    report: MakalahQualityReport,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false
) {
    var expanded by remember(report) { mutableStateOf(initiallyExpanded) }
    val bgColor = if (report.allPassed) Color(0xFFECFDF5) else Color(0xFFFFFBEB)
    val borderColor = if (report.allPassed) Color(0xFF10B981) else Color(0xFFF59E0B)
    val titleColor = if (report.allPassed) Color(0xFF065F46) else Color(0xFF92400E)
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, borderColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .testTag("makalah_quality_card")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded }
                    .padding(vertical = 6.dp)
            ) {
                Icon(
                    imageVector = if (report.allPassed) Icons.Rounded.Verified else Icons.Rounded.ErrorOutline,
                    contentDescription = if (report.allPassed) "Semua syarat mutu terpenuhi" else "Catatan mutu pedoman makalah",
                    tint = titleColor,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pemeriksaan Mutu Pedoman IAZ",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                    Text(
                        text = report.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF1E293B)
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Tutup rincian" else "Lihat rincian",
                    tint = titleColor
                )
            }
            if (expanded) {
                HorizontalDivider(color = borderColor.copy(alpha = 0.35f), modifier = Modifier.padding(vertical = 6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    report.checks.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (item.passed) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = if (item.passed) "Lulus" else "Perlu perhatian",
                                tint = if (item.passed) Color(0xFF059669) else Color(0xFFD97706),
                                modifier = Modifier.size(16.dp).padding(top = 2.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.Black
                                )
                                Text(
                                    text = item.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF334155)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineFigureCard(
    entry: FigureEntry,
    sourceLine: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFFFFFFFF),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
            .padding(vertical = 2.dp)
            .testTag("inline_figure_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = Color(0xFFF8FAFC),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${entry.label.uppercase()} — ${if (entry.conceptNodes.size >= 2) "SKEMA KONSEPTUAL" else "KERANGKA ILUSTRASI"}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0E7490)
                    )
                    if (entry.conceptNodes.size >= 2) {
                        val colsPerRow = if (entry.conceptNodes.size <= 3) entry.conceptNodes.size else 2
                        val rows = entry.conceptNodes.chunked(colsPerRow)
                        var globalIdx = 0
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rows.forEachIndexed { rIdx, rowNodes ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    rowNodes.forEachIndexed { cIdx, node ->
                                        val isLastNode = globalIdx == entry.conceptNodes.lastIndex
                                        Surface(
                                            color = if (isLastNode) Color(0xFFECFEFF) else Color.White,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .border(
                                                    width = if (isLastNode) 1.5.dp else 1.dp,
                                                    color = if (isLastNode) Color(0xFF0891B2) else Color(0xFF334155),
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                        ) {
                                            Text(
                                                text = node,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0F172A),
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 8.dp)
                                            )
                                        }
                                        if (cIdx < rowNodes.lastIndex) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowForward,
                                                contentDescription = "menuju",
                                                tint = Color(0xFF0E7490),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        globalIdx++
                                    }
                                }
                                if (rIdx < rows.lastIndex) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDownward,
                                        contentDescription = "lanjut ke tahap berikutnya",
                                        tint = Color(0xFF0E7490),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                        if (entry.descriptionLine.isNotBlank()) {
                            Text(
                                text = entry.descriptionLine,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF334155),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
            Text(
                text = entry.rawCaption,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A),
                textAlign = TextAlign.Center
            )
            if (sourceLine.isNotBlank()) {
                Text(
                    text = sourceLine,
                    style = MaterialTheme.typography.labelSmall,
                    fontStyle = FontStyle.Italic,
                    color = Color(0xFF475569),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
