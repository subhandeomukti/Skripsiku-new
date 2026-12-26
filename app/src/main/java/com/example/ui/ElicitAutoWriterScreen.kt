package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.IazMakalahLogoProvider
import com.example.data.model.AbdiUnisapJournalHelper
import com.example.data.model.AcademicTemplateCatalogHelper
import com.example.data.model.BaitulHikmahJournalHelper
import com.example.data.model.CitationMode
import com.example.data.model.CitationStyle
import com.example.data.model.DocumentType
import com.example.data.model.IazMakalahHelper
import com.example.data.model.IchesJournalHelper
import com.example.data.model.LaporanPenelitianHelper
import com.example.data.network.AcademicSourceFilter
import com.example.data.usage.WordUsageSnapshot
import com.example.ui.theme.AccentCobalt
import com.example.ui.theme.AccentCobaltSoft
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkMutedTeal
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.MintGlow
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PillSurfaceNeutral
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SurfacePureWhite
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark

@Composable
fun ElicitAutoWriterScreen(
    state: ElicitPipelineState,
    wordUsage: WordUsageSnapshot,
    isUnlimitedWordQuota: Boolean = false,
    defaultIazJournalMode: Boolean = false,
    defaultIazMakalahMode: Boolean = false,
    preselectedTemplateId: String? = null,
    isDosenOrAdmin: Boolean = false,
    defaultCampus: String,
    onSendPrompt: (
        prompt: String,
        docType: DocumentType,
        citationStyle: CitationStyle,
        filter: AcademicSourceFilter,
        targetCount: Int,
        campusName: String,
        reviewFirst: Boolean,
        journalTemplateId: String,
        includeKataPengantar: Boolean,
        citationMode: CitationMode
    ) -> Unit,
    onToggleSelectRef: (String) -> Unit,
    onProceedSelectedRefs: (campusName: String) -> Unit,
    onOpenReportViewer: () -> Unit,
    onCloseReportViewer: () -> Unit,
    onExportPdf: (String) -> Unit,
    onExportDocx: (String) -> Unit,
    onCancel: () -> Unit,
    onReset: () -> Unit,
    onOpenCreatedDoc: (String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit,
    embeddedInSkripsiAi: Boolean = false
) {
    if (state.showReportViewer) {
        ElicitReportViewer(
            title = state.cleanTitle.ifBlank { state.rawPrompt },
            docType = state.docType,
            citationStyle = state.citationStyle,
            sections = state.reportSections,
            references = state.savedReferences,
            isGenerating = state.isRunning,
            generatingLabel = state.currentSectionTitle.ifBlank { state.statusText },
            completedSections = state.completedSectionsCount,
            totalSections = state.totalSections,
            onExportPdf = { if (state.createdDocId.isNotBlank()) onExportPdf(state.createdDocId) },
            onExportDocx = { if (state.createdDocId.isNotBlank()) onExportDocx(state.createdDocId) },
            onOpenEditor = { if (state.createdDocId.isNotBlank()) onOpenCreatedDoc(state.createdDocId) },
            onNotify = onNotify,
            onClose = onCloseReportViewer,
            evidenceMatrix = state.evidenceMatrix,
            sourceMetaByKey = state.sourceMetaByKey,
            journalTemplateId = state.journalTemplateId,
            includeKataPengantar = state.reportSections.any {
                it.sectionTitle.contains("Kata Pengantar", ignoreCase = true) && it.content.isNotBlank()
            },
            makalahQualityReport = state.makalahQualityReport
        )
        return
    }

    if (!embeddedInSkripsiAi) {
        BackHandler { onBack() }
    }

    var promptInput by remember { mutableStateOf("") }
    var docType by remember(defaultIazJournalMode, defaultIazMakalahMode, preselectedTemplateId, isDosenOrAdmin) {
        mutableStateOf(
            when {
                !preselectedTemplateId.isNullOrBlank() &&
                    AcademicTemplateCatalogHelper.isInstitutionalCatalogId(preselectedTemplateId) &&
                    (!AcademicTemplateCatalogHelper.isDosenOnlyTemplateId(preselectedTemplateId) || isDosenOrAdmin) ->
                    DocumentType.SKRIPSI
                defaultIazJournalMode -> DocumentType.JURNAL
                else -> DocumentType.MAKALAH
            }
        )
    }
    var sourceFilter by remember { mutableStateOf(AcademicSourceFilter.ALL) }
    var refCount by remember(defaultIazJournalMode) { mutableIntStateOf(if (defaultIazJournalMode) 10 else 8) }
    var citationStyle by remember(defaultIazJournalMode) { mutableStateOf(CitationStyle.APA7) }
    var journalTemplateId by remember(defaultIazJournalMode, defaultIazMakalahMode, preselectedTemplateId, isDosenOrAdmin) {
        mutableStateOf(
            when {
                !preselectedTemplateId.isNullOrBlank() &&
                    AcademicTemplateCatalogHelper.isInstitutionalCatalogId(preselectedTemplateId) &&
                    (!AcademicTemplateCatalogHelper.isDosenOnlyTemplateId(preselectedTemplateId) || isDosenOrAdmin) ->
                    preselectedTemplateId
                defaultIazJournalMode -> BaitulHikmahJournalHelper.TEMPLATE_ID
                else -> IazMakalahHelper.TEMPLATE_ID
            }
        )
    }
    var reviewFirst by remember { mutableStateOf(false) }
    var includeKataPengantar by remember { mutableStateOf(true) }
    var citationMode by remember { mutableStateOf(CitationMode.IN_TEXT) }

    val isIazMakalahSelected = docType == DocumentType.MAKALAH && IazMakalahHelper.isIazMakalahTemplateId(journalTemplateId)
    val isAbdiSelected = docType == DocumentType.JURNAL && AbdiUnisapJournalHelper.isAbdiUnisapTemplateId(journalTemplateId)
    val isIchesSelected = docType == DocumentType.JURNAL && IchesJournalHelper.isIchesTemplateId(journalTemplateId)
    val isCatalogSelected = docType == DocumentType.SKRIPSI && AcademicTemplateCatalogHelper.isInstitutionalCatalogId(journalTemplateId)
    val isRpsObeSelected = isCatalogSelected && AcademicTemplateCatalogHelper.isRpsObeTemplateId(journalTemplateId) && isDosenOrAdmin
    val isLaporanPenelitianSelected = !isCatalogSelected && docType == DocumentType.SKRIPSI && LaporanPenelitianHelper.isLaporanTemplateId(journalTemplateId)
    val effectiveCampus = when {
        isRpsObeSelected -> AcademicTemplateCatalogHelper.INSTITUTION_IKHAS
        isCatalogSelected -> AcademicTemplateCatalogHelper.INSTITUTION_STIS_IAZ
        isLaporanPenelitianSelected -> defaultCampus.ifBlank { LaporanPenelitianHelper.DEFAULT_INSTITUTION }
        isIazMakalahSelected -> IazMakalahHelper.AFFILIATION_DEFAULT
        isAbdiSelected && defaultCampus.isBlank() -> AbdiUnisapJournalHelper.AFFILIATION_DEFAULT
        isIchesSelected && defaultCampus.isBlank() -> IchesJournalHelper.AFFILIATION_DEFAULT
        docType == DocumentType.JURNAL && defaultCampus.isBlank() -> BaitulHikmahJournalHelper.AFFILIATION_DEFAULT
        defaultIazJournalMode && !isIchesSelected && !isAbdiSelected -> BaitulHikmahJournalHelper.AFFILIATION_DEFAULT
        else -> defaultCampus
    }

    val listState = rememberLazyListState()
    LaunchedEffect(state.messages.size, state.agentSteps.size, state.stage) {
        if (state.messages.isNotEmpty() || state.agentSteps.isNotEmpty()) {
            val target = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
            listState.animateScrollToItem(target)
        }
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = PillSurfaceNeutral,
        labelColor = InkPrimary,
        selectedContainerColor = ObsidianBlack,
        selectedLabelColor = Color.White
    )

    val quickPrompts = remember(defaultIazJournalMode, docType, isIazMakalahSelected, isLaporanPenelitianSelected, journalTemplateId) {
        when {
            isRpsObeSelected -> listOf(
                "Buatkan perangkat pembelajaran RPS berbasis OBE untuk mata kuliah Ekonomi Kepesantrenan",
                "Buatkan perangkat pembelajaran RPS berbasis OBE untuk mata kuliah Fikih Muamalah Kontemporer",
                "Buatkan perangkat pembelajaran RPS berbasis OBE untuk mata kuliah Hukum Ekonomi Syariah"
            )
            isCatalogSelected && journalTemplateId == AcademicTemplateCatalogHelper.LAPORAN_PKM_TEMPLATE_ID -> listOf(
                "Buatkan laporan kegiatan PKM berjudul Pendampingan Literasi Keuangan Syariah bagi UMKM Desa",
                "Buatkan laporan kegiatan PKM berjudul Penguatan Tata Kelola Wakaf Produktif di Lingkungan Pesantren"
            )
            isCatalogSelected && journalTemplateId == AcademicTemplateCatalogHelper.PROPOSAL_SKRIPSI_TEMPLATE_ID -> listOf(
                "Buatkan proposal skripsi berjudul Implementasi Akad Murabahah pada Pembiayaan UMKM Syariah",
                "Buatkan proposal skripsi berjudul Peran Literasi Keuangan Syariah terhadap Keputusan Penggunaan Paylater"
            )
            isCatalogSelected && journalTemplateId == AcademicTemplateCatalogHelper.PROPOSAL_PENELITIAN_TEMPLATE_ID -> listOf(
                "Buatkan proposal penelitian LP2M berjudul Digitalisasi Ekonomi Pesantren di Kabupaten Bondowoso",
                "Buatkan proposal penelitian LP2M berjudul Efektivitas Mediasi Sengketa Ekonomi Syariah"
            )
            isCatalogSelected && journalTemplateId == AcademicTemplateCatalogHelper.PROPOSAL_PKM_TEMPLATE_ID -> listOf(
                "Buatkan proposal PKM LP2M berjudul Pelatihan Pencatatan Keuangan Digital bagi Pelaku UMKM Halal",
                "Buatkan proposal PKM LP2M berjudul Edukasi Perlindungan Konsumen Transaksi Digital Syariah"
            )
            isLaporanPenelitianSelected -> listOf(
                "Buatkan laporan penelitian berjudul Perlindungan Hukum Anak di Era Digital",
                "Buatkan laporan penelitian berjudul Efektivitas Mediasi Perkara Ekonomi Syariah di Pengadilan Agama",
                "Buatkan laporan penelitian berjudul Implementasi Pengelolaan Zakat Produktif Berbasis Pemberdayaan UMKM"
            )
            defaultIazJournalMode || docType == DocumentType.JURNAL -> listOf(
                "Buatkan artikel jurnal hukum ekonomi syariah tentang transaksi paylater di kalangan mahasiswa",
                "Buatkan artikel jurnal fikih kontemporer tentang akad murabahah pada perbankan syariah",
                "Buatkan artikel jurnal tentang literasi keuangan syariah mahasiswa Indonesia"
            )
            isIazMakalahSelected -> listOf(
                "Buatkan makalah berjudul Peran Ekonomi Syariah dalam Pemberdayaan UMKM Lokal",
                "Buatkan makalah berjudul Etika Transaksi Digital Perspektif Hukum Islam",
                "Buatkan makalah berjudul Strategi Literasi Keuangan Syariah Mahasiswa"
            )
            else -> listOf(
                "Buatkan saya makalah yang berjudul pengaruh AI di era mahasiswa",
                "Buatkan artikel jurnal tentang literasi digital mahasiswa Indonesia",
                "Buatkan makalah dampak media sosial terhadap kesehatan mental remaja"
            )
        }
    }

    Column(
        modifier = if (embeddedInSkripsiAi) {
            Modifier.fillMaxSize()
        } else {
            Modifier.fillMaxSize().imePadding()
        }
    ) {
        if (embeddedInSkripsiAi) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (state.cleanTitle.isNotBlank()) {
                        Text(
                            text = state.cleanTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextOnDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    WordUsageCompactPill(
                        snapshot = wordUsage,
                        isUnlimited = isUnlimitedWordQuota
                    )
                }
                if (state.stage != ElicitStage.IDLE) {
                    IconButton(onClick = onReset, modifier = Modifier.testTag("elicit_new_chat_button")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Sesi riset baru", tint = MintGlow)
                    }
                }
            }
        } else {
            // Standalone header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("elicit_back_button")) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali", tint = TextOnDark)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.cleanTitle.isNotBlank()) state.cleanTitle else "Riset Otomatis · Deo AI",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextOnDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    WordUsageCompactPill(
                        snapshot = wordUsage,
                        isUnlimited = isUnlimitedWordQuota,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                if (state.stage != ElicitStage.IDLE) {
                    IconButton(onClick = onReset, modifier = Modifier.testTag("elicit_new_chat_button")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Percakapan baru", tint = MintGlow)
                    }
                }
            }
        }

        // Scrollable chat thread
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.stage == ElicitStage.IDLE && state.messages.isEmpty()) {
                item {
                    Spacer(Modifier.height(10.dp))
                    GlassDarkCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(40.dp).background(ObsidianBlack, CircleShape)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tulis makalah atau jurnal otomatis", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextOnDark)
                                Text(
                                    "Cukup tulis perintah atau judul. AI akan melakukan beberapa pencarian jurnal asli, menyaring sumber, lalu menyusun laporan lengkap bersitasi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMutedOnDark
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Opsi Cepat", style = MaterialTheme.typography.labelMedium, color = MintGlow)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(DocumentType.MAKALAH, DocumentType.JURNAL).forEach { t ->
                                FilterChip(
                                    selected = docType == t,
                                    onClick = {
                                        docType = t
                                        if (t == DocumentType.JURNAL) {
                                            citationStyle = CitationStyle.APA7
                                            if (refCount < 10) refCount = 10
                                            if (IazMakalahHelper.isIazMakalahTemplateId(journalTemplateId) ||
                                                LaporanPenelitianHelper.isLaporanTemplateId(journalTemplateId) ||
                                                AcademicTemplateCatalogHelper.isInstitutionalCatalogId(journalTemplateId)
                                            ) {
                                                journalTemplateId = BaitulHikmahJournalHelper.TEMPLATE_ID
                                            }
                                        } else {
                                            citationStyle = CitationStyle.APA7
                                            if (!IazMakalahHelper.isIazMakalahTemplateId(journalTemplateId) && journalTemplateId != "SN-Dikti") {
                                                journalTemplateId = IazMakalahHelper.TEMPLATE_ID
                                            }
                                        }
                                    },
                                    colors = chipColors,
                                    label = {
                                        Text(
                                            text = if (t == DocumentType.MAKALAH) "Makalah (Tanpa Abstrak)" else "Jurnal Ilmiah",
                                            maxLines = 1
                                        )
                                    }
                                )
                            }
                            FilterChip(
                                selected = isLaporanPenelitianSelected,
                                onClick = {
                                    docType = DocumentType.SKRIPSI
                                    journalTemplateId = LaporanPenelitianHelper.TEMPLATE_ID
                                    citationStyle = CitationStyle.APA7
                                    includeKataPengantar = true
                                    if (refCount < 10) refCount = 10
                                },
                                colors = chipColors,
                                label = { Text("Laporan Penelitian", maxLines = 1) },
                                modifier = Modifier.testTag("elicit_template_laporan_penelitian")
                            )
                            FilterChip(
                                selected = reviewFirst,
                                onClick = { reviewFirst = !reviewFirst },
                                colors = chipColors,
                                label = { Text("Pilih Sumber Dulu", maxLines = 1) }
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Template Wajib Institut KH. Abu Zairi:",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                AcademicTemplateCatalogHelper.LAPORAN_PKM_TEMPLATE_ID to "Laporan PKM",
                                AcademicTemplateCatalogHelper.PROPOSAL_SKRIPSI_TEMPLATE_ID to "Proposal Skripsi",
                                AcademicTemplateCatalogHelper.PROPOSAL_PENELITIAN_TEMPLATE_ID to "Proposal Penelitian",
                                AcademicTemplateCatalogHelper.PROPOSAL_PKM_TEMPLATE_ID to "Proposal PKM"
                            ).forEach { (tplId, label) ->
                                FilterChip(
                                    selected = isCatalogSelected && journalTemplateId == tplId,
                                    onClick = {
                                        docType = DocumentType.SKRIPSI
                                        journalTemplateId = tplId
                                        citationStyle = CitationStyle.APA7
                                        includeKataPengantar = tplId == AcademicTemplateCatalogHelper.LAPORAN_PKM_TEMPLATE_ID
                                        if (refCount < 8) refCount = 8
                                    },
                                    colors = chipColors,
                                    label = { Text(label, maxLines = 1) },
                                    modifier = Modifier.height(48.dp).testTag("elicit_tpl_${tplId.lowercase()}")
                                )
                            }
                            if (isDosenOrAdmin) {
                                FilterChip(
                                    selected = isRpsObeSelected,
                                    onClick = {
                                        docType = DocumentType.SKRIPSI
                                        journalTemplateId = AcademicTemplateCatalogHelper.RPS_OBE_DOSEN_TEMPLATE_ID
                                        citationStyle = CitationStyle.APA7
                                        includeKataPengantar = false
                                    },
                                    colors = chipColors,
                                    label = { Text("RPS OBE (Dosen)", maxLines = 1) },
                                    modifier = Modifier.height(48.dp).testTag("elicit_tpl_rps_obe_dosen")
                                )
                            }
                        }
                        if (isCatalogSelected) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = Color.White.copy(alpha = 0.96f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val selectedLogo = IazMakalahLogoProvider.rememberCampusLogoVariant()
                                    val logoBmp = IazMakalahLogoProvider.rememberIazMakalahLogoBitmap(selectedLogo)
                                    if (logoBmp != null) {
                                        Image(
                                            bitmap = logoBmp,
                                            contentDescription = "Logo ${selectedLogo.fullName}",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(44.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = AcademicTemplateCatalogHelper.displayNameFor(journalTemplateId),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isRpsObeSelected) AccentCobalt else Color(0xFF0B6B2E)
                                        )
                                        Text(
                                            text = when (journalTemplateId) {
                                                AcademicTemplateCatalogHelper.RPS_OBE_DOSEN_TEMPLATE_ID ->
                                                    "Khusus Dosen/Admin: AI menyusun Kontrak Kuliah (CPL 1–4), Analisis Pembelajaran, Identitas RPS, Matriks 16 Minggu (100%), Referensi APA, Rubrik 0–100 & RTM PjBL."
                                                AcademicTemplateCatalogHelper.LAPORAN_PKM_TEMPLATE_ID ->
                                                    "Cover PKM, Lembar Pengesahan LP2M, placeholder SK/Surat Selesai, Kata Pengantar & BAB I–IV otomatis."
                                                AcademicTemplateCatalogHelper.PROPOSAL_SKRIPSI_TEMPLATE_ID ->
                                                    "Cover Proposal, Kop & Surat Keterangan Sempro, BAB I–III termasuk Tabel Penelitian Terdahulu 6 kolom."
                                                AcademicTemplateCatalogHelper.PROPOSAL_PENELITIAN_TEMPLATE_ID ->
                                                    "Struktur LP2M A–M lengkap, Jadwal Kerja Bulan I–IV, Rencana Anggaran & Daftar Pustaka APA 7."
                                                AcademicTemplateCatalogHelper.PROPOSAL_PKM_TEMPLATE_ID ->
                                                    "Struktur LP2M A–P lengkap, Jadwal Bulan I–IV, Anggaran 6 komponen, Tim Pelaksana & APA 7."
                                                else -> ""
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.Black
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            CampusLogoSwitcher(
                                showLabel = false,
                                modifier = Modifier.testTag("elicit_catalog_logo_switcher")
                            )
                        }
                        if (isLaporanPenelitianSelected) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = Color.White.copy(alpha = 0.96f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val selectedLogo = IazMakalahLogoProvider.rememberCampusLogoVariant()
                                    val logoBmp = IazMakalahLogoProvider.rememberIazMakalahLogoBitmap(selectedLogo)
                                    if (logoBmp != null) {
                                        Image(
                                            bitmap = logoBmp,
                                            contentDescription = "Logo ${selectedLogo.fullName}",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(44.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Template Laporan Penelitian (STIS / LP2M)",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0B6B2E)
                                        )
                                        Text(
                                            text = "Cover Tim Peneliti, Halaman Pengesahan LP2M, Kata Pengantar, Daftar Isi (Romawi & Arab), Abstrak & Abstract, BAB I–VI (Tabel 1.1 & Bagan Kerangka Berfikir), APA 7 & Lampiran 1.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.Black
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            CampusLogoSwitcher(
                                showLabel = false,
                                modifier = Modifier.testTag("elicit_laporan_logo_switcher")
                            )
                        }
                        if (docType == DocumentType.MAKALAH) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = isIazMakalahSelected,
                                    onClick = {
                                        journalTemplateId = IazMakalahHelper.TEMPLATE_ID
                                        citationStyle = CitationStyle.APA7
                                    },
                                    colors = chipColors,
                                    label = { Text("Makalah Wajib IAZ", maxLines = 1) },
                                    modifier = Modifier.testTag("elicit_template_iaz_makalah")
                                )
                                FilterChip(
                                    selected = !isIazMakalahSelected,
                                    onClick = { journalTemplateId = "SN-Dikti" },
                                    colors = chipColors,
                                    label = { Text("Makalah Standar", maxLines = 1) }
                                )
                                FilterChip(
                                    selected = includeKataPengantar,
                                    onClick = { includeKataPengantar = !includeKataPengantar },
                                    colors = chipColors,
                                    label = { Text("Kata Pengantar (Opsional)", maxLines = 1) },
                                    modifier = Modifier.testTag("elicit_toggle_kata_pengantar")
                                )
                            }
                            if (isIazMakalahSelected) {
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    color = Color.White.copy(alpha = 0.96f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        val selectedLogo = IazMakalahLogoProvider.rememberCampusLogoVariant()
                                        val logoBmp = IazMakalahLogoProvider.rememberIazMakalahLogoBitmap(selectedLogo)
                                        if (logoBmp != null) {
                                            Image(
                                                bitmap = logoBmp,
                                                contentDescription = "Logo ${selectedLogo.fullName}",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.size(44.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Makalah Wajib Institut KH. Abu Zairi",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0B6B2E)
                                            )
                                            Text(
                                                text = "Cover resmi berlogo IAZ, Kata Pengantar (ttd Bondowoso), Daftar Isi, BAB I-III, Daftar Pustaka APA 7 & Lampiran opsional.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.Black
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                CampusLogoSwitcher(
                                    showLabel = false,
                                    modifier = Modifier.testTag("elicit_makalah_logo_switcher")
                                )
                            }
                        }
                        if (docType == DocumentType.JURNAL) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = !isIchesSelected && !isAbdiSelected,
                                    onClick = { journalTemplateId = BaitulHikmahJournalHelper.TEMPLATE_ID },
                                    colors = chipColors,
                                    label = { Text("Template: Baitul Hikmah", maxLines = 1) },
                                    modifier = Modifier.testTag("elicit_template_baitul_hikmah")
                                )
                                FilterChip(
                                    selected = isIchesSelected,
                                    onClick = { journalTemplateId = IchesJournalHelper.TEMPLATE_ID },
                                    colors = chipColors,
                                    label = { Text("Template: ICHES", maxLines = 1) },
                                    modifier = Modifier.testTag("elicit_template_iches")
                                )
                                FilterChip(
                                    selected = isAbdiSelected,
                                    onClick = { journalTemplateId = AbdiUnisapJournalHelper.TEMPLATE_ID },
                                    colors = chipColors,
                                    label = { Text("Template: ABDI UNISAP", maxLines = 1) },
                                    modifier = Modifier.testTag("elicit_template_abdi_unisap")
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                color = Color.White.copy(alpha = 0.96f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                when {
                                    isAbdiSelected -> {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                color = Color(0xFFE0F2F1),
                                                shape = RoundedCornerShape(8.dp),
                                                border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF00798C)),
                                                modifier = Modifier.size(44.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "ABDI",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF00798C)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "ABDI UNISAP: Jurnal Pengabdian Kepada Masyarakat",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF00798C)
                                                )
                                                Text(
                                                    text = "Times New Roman 11 pt spasi 1,15, Info Artikel + Abstrak ID 150–200 kata, Penutup naratif, Pernyataan AI/Kontribusi/Pendanaan/Konflik, APA 7. Siap ekspor PDF, DOCX & HTML.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.Black
                                                )
                                            }
                                        }
                                    }
                                    isIchesSelected -> {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                color = Color(0xFFE8F5E9),
                                                shape = RoundedCornerShape(8.dp),
                                                border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF1B5E20)),
                                                modifier = Modifier.size(44.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "ICHES",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF1B5E20)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "ICHES: International Conference on Humanity Education & Social",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF1B5E20)
                                                )
                                                Text(
                                                    text = "Cambria 12 pt, Abstract EN & ID 150–200 kata italic 1 spasi, struktur A/B/C(1–2)/D, innote APA, 4.000–6.000 kata. Siap ekspor PDF, DOCX & HTML.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.Black
                                                )
                                            }
                                        }
                                    }
                                    else -> {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.img_baitul_hikmah_logo),
                                                contentDescription = "Logo Jurnal Baitul Hikmah",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.size(44.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Khusus Institut KH Abu Zairi · Template Jurnal Baitul Hikmah",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF005C00)
                                                )
                                                Text(
                                                    text = "Jurnal Baitul Hikmah (E-ISSN/P-ISSN, Abstract EN & ID, APA 7 wajib, header ganda hijau, CC BY-NC-ND). Otomatis rapi siap ekspor PDF & DOCX.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.Black
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AcademicSourceFilter.entries.forEach { src ->
                                FilterChip(
                                    selected = sourceFilter == src,
                                    onClick = { sourceFilter = src },
                                    colors = chipColors,
                                    label = { Text(src.label, maxLines = 1) }
                                )
                            }
                            listOf(5, 8, 10, 12).forEach { cnt ->
                                FilterChip(
                                    selected = refCount == cnt,
                                    onClick = { refCount = cnt },
                                    colors = chipColors,
                                    label = { Text("$cnt sumber", maxLines = 1) }
                                )
                            }
                            if (docType != DocumentType.JURNAL && !isLaporanPenelitianSelected && !isCatalogSelected) {
                                CitationStyle.entries.forEach { style ->
                                    FilterChip(
                                        selected = citationStyle == style,
                                        onClick = { citationStyle = style },
                                        colors = chipColors,
                                        label = { Text(style.label, maxLines = 1) }
                                    )
                                }
                            } else {
                                FilterChip(
                                    selected = true,
                                    onClick = {},
                                    colors = chipColors,
                                    label = { Text("APA 7 (Wajib)", maxLines = 1) }
                                )
                            }
                        }
                        if (docType == DocumentType.MAKALAH) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = citationMode == CitationMode.IN_TEXT,
                                    onClick = { citationMode = CitationMode.IN_TEXT },
                                    colors = chipColors,
                                    label = { Text("Sitasi Dalam Teks (Bodynote)", maxLines = 1) },
                                    modifier = Modifier.testTag("elicit_mode_intext")
                                )
                                FilterChip(
                                    selected = citationMode == CitationMode.FOOTNOTE,
                                    onClick = { citationMode = CitationMode.FOOTNOTE },
                                    colors = chipColors,
                                    label = { Text("Catatan Kaki (Footnote)", maxLines = 1) },
                                    modifier = Modifier.testTag("elicit_mode_footnote")
                                )
                                FilterChip(
                                    selected = includeKataPengantar,
                                    onClick = { includeKataPengantar = !includeKataPengantar },
                                    colors = chipColors,
                                    label = { Text("Kata Pengantar (Opsional)", maxLines = 1) },
                                    modifier = Modifier.testTag("elicit_toggle_kp")
                                )
                            }
                        }
                    }
                }

                item {
                    Text("Contoh perintah:", style = MaterialTheme.typography.labelMedium, color = TextMutedOnDark)
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        quickPrompts.forEach { sample ->
                            Surface(
                                color = SurfacePureWhite,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        promptInput = sample
                                        onSendPrompt(sample, docType, citationStyle, sourceFilter, refCount, effectiveCampus, reviewFirst, journalTemplateId, includeKataPengantar, citationMode)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MintGlow, modifier = Modifier.size(16.dp))
                                    Text(sample, style = MaterialTheme.typography.bodySmall, color = TextOnDark)
                                }
                            }
                        }
                    }
                }
            }

            // Conversational messages
            items(state.messages, key = { it.id }) { msg ->
                if (msg.role == ElicitMessageRole.USER) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            color = ObsidianBlack,
                            shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
                            modifier = Modifier.widthIn(max = 290.dp)
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                } else if (msg.isReportCard) {
                    // Compact Report Preview Card matching video frame 01:43
                    FrostedLightCard(
                        padding = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenReportViewer() }
                            .testTag("elicit_report_preview_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(40.dp).background(ObsidianBlack, RoundedCornerShape(10.dp))
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = msg.reportTitle.ifBlank { state.cleanTitle },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = InkDarkTeal,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Laporan · ${msg.reportDocType.shortLabel} · ${msg.reportRefCount} sumber · ${msg.reportWordCount} kata",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMutedTeal
                                )
                            }
                        }
                        if (msg.reportSnippet.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = msg.reportSnippet,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Black,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = onOpenReportViewer,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = InkDarkTeal, contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("elicit_read_report_button")
                            ) {
                                Text("Baca Laporan", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { if (state.createdDocId.isNotBlank()) onOpenCreatedDoc(state.createdDocId) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("elicit_open_editor_button")
                            ) {
                                Text("Buka Editor", color = InkDarkTeal, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        val isIazMakalahReport = msg.reportDocType == DocumentType.MAKALAH &&
                            IazMakalahHelper.isIazMakalahTemplateId(state.journalTemplateId)
                        val isLaporanReport = msg.reportDocType == DocumentType.SKRIPSI &&
                            LaporanPenelitianHelper.isLaporanTemplateId(state.journalTemplateId)
                        if ((msg.reportDocType == DocumentType.JURNAL || isIazMakalahReport || isLaporanReport) && state.createdDocId.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            val readyLabel = when {
                                isLaporanReport ->
                                    "Template Laporan Penelitian (STIS / LP2M) siap diekspor:"
                                isIazMakalahReport ->
                                    "Template Wajib Makalah Institut KH. Abu Zairi siap diekspor:"
                                AbdiUnisapJournalHelper.isAbdiUnisapTemplateId(state.journalTemplateId) ->
                                    "Template ABDI UNISAP siap diekspor:"
                                IchesJournalHelper.isIchesTemplateId(state.journalTemplateId) ->
                                    "Template ICHES Conference siap diekspor:"
                                else ->
                                    "Template Jurnal Baitul Hikmah (Institut KH Abu Zairi) siap diekspor:"
                            }
                            Text(
                                text = readyLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF005C00)
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { onExportPdf(state.createdDocId) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF006B00), contentColor = Color.White),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("elicit_export_iaz_pdf_button")
                                ) {
                                    Text("Ekspor PDF", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onExportDocx(state.createdDocId) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("elicit_export_iaz_docx_button")
                                ) {
                                    Text("Ekspor DOCX", color = Color(0xFF005C00), fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                        Surface(
                            color = SurfacePureWhite,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.widthIn(max = 310.dp)
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextOnDark,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            // Live Elicit agent thinking & multi-search steps block
            if (state.agentSteps.isNotEmpty()) {
                item {
                    GlassDarkCard {
                        Text(
                            text = if (state.isRunning) "Berpikir & Memproses..." else "Rencana & Langkah Riset",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MintGlow
                        )
                        Spacer(Modifier.height(8.dp))
                        state.agentSteps.forEach { step ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                when (step.status) {
                                    ElicitStepStatus.ACTIVE -> CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp).padding(top = 2.dp),
                                        color = MintGlow,
                                        strokeWidth = 2.dp
                                    )
                                    ElicitStepStatus.DONE -> Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MintGlow,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    ElicitStepStatus.ERROR -> Icon(
                                        Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = CoralAlert,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    ElicitStepStatus.PENDING -> Icon(
                                        Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = TextMutedOnDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = step.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (step.status == ElicitStepStatus.ACTIVE) FontWeight.Bold else FontWeight.Medium,
                                        color = if (step.status == ElicitStepStatus.PENDING) TextMutedOnDark else TextOnDark
                                    )
                                    if (step.detail.isNotBlank()) {
                                        Text(
                                            text = step.detail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMutedOnDark
                                        )
                                    }
                                }
                            }
                        }

                        if (state.searchBatches.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Pencarian ${state.completedSearches}/${state.totalSearches} · Menyaring ${state.totalScreenedCount} sumber",
                                style = MaterialTheme.typography.labelSmall,
                                color = MintGlow
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                state.searchBatches.forEach { batch ->
                                    Surface(
                                        color = if (batch.done) AccentCobaltSoft else PillSurfaceNeutral,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = if (batch.done) "${batch.label} (${batch.foundCount})" else batch.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (batch.done) AccentCobalt else InkSecondary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (state.stage == ElicitStage.WRITING_SECTIONS && state.totalSections > 0) {
                            Spacer(Modifier.height(8.dp))
                            val progress = (state.currentSectionIndex.toFloat() / state.totalSections.toFloat()).coerceIn(0.05f, 1f)
                            LinearProgressIndicator(
                                progress = { progress },
                                color = ObsidianBlack,
                                trackColor = PillSurfaceNeutral,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = onOpenReportViewer,
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Lihat Laporan Langsung", color = ObsidianBlack, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (state.streamingSnippet.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = SurfaceSubtle,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = state.streamingSnippet,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkPrimary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (state.stage == ElicitStage.ERROR && !state.errorMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(state.errorMessage, style = MaterialTheme.typography.bodySmall, color = CoralAlert)
                        }

                        if (state.failedSections.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = Color(0xFFFEF3C7),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Perlu dilengkapi di Editor:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFB45309)
                                    )
                                    state.failedSections.forEach { secTitle ->
                                        Text(
                                            text = "• $secTitle",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF92400E)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Optional interactive source-review list when user enabled "Pilih Sumber Dulu"
            if (state.stage == ElicitStage.REVIEW_REFS && state.foundResults.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = MintGlow, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Pilih Sumber (${state.selectedKeys.size}/${state.foundResults.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextOnDark
                            )
                        }
                        Button(
                            onClick = { onProceedSelectedRefs(defaultCampus) },
                            enabled = state.selectedKeys.isNotEmpty(),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                            modifier = Modifier.height(48.dp).testTag("elicit_write_selected_button")
                        ) {
                            Text("Susun (${state.selectedKeys.size})", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                items(state.foundResults, key = { elicitResultKey(it) }) { item ->
                    val key = elicitResultKey(item)
                    val selected = key in state.selectedKeys
                    FrostedLightCard(
                        padding = 12.dp,
                        modifier = Modifier.clickable { onToggleSelectRef(key) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Checkbox(
                                checked = selected,
                                onCheckedChange = { onToggleSelectRef(key) },
                                colors = CheckboxDefaults.colors(checkedColor = DockActivePill)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    StatusPill(item.sourceDb, InkDarkTeal.copy(alpha = 0.08f), InkDarkTeal)
                                    if (item.year.isNotBlank()) StatusPill(item.year, AccentCobaltSoft, AccentCobalt)
                                    if (item.citationCount > 0) StatusPill("Dikutip ${item.citationCount}x", Color(0xFFDBEAFE), Color(0xFF1E3A8A))
                                    if (item.openAccessPdfUrl.isNotBlank()) StatusPill("PDF Gratis", Color(0xFFD1FAE5), Color(0xFF065F46))
                                    if (item.doiVerified) Icon(Icons.Rounded.Verified, contentDescription = "DOI Terverifikasi", tint = DockActivePill, modifier = Modifier.size(15.dp))
                                }
                                Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkDarkTeal)
                                Text(
                                    text = "${item.authors}${if (item.journalName.isNotBlank()) " · ${item.journalName}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMutedTeal
                                )
                                if (item.abstractSnippet.isNotBlank()) {
                                    Text(
                                        text = "\"${item.abstractSnippet}\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontStyle = FontStyle.Italic,
                                        color = Color.Black,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fixed bottom chat composer matching Elicit AI prompt / follow-up bar
        Surface(
            color = SurfacePureWhite,
            shape = if (embeddedInSkripsiAi) RoundedCornerShape(24.dp) else RoundedCornerShape(0.dp),
            border = BorderStroke(1.dp, HairlineBorder),
            shadowElevation = if (embeddedInSkripsiAi) 4.dp else 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    enabled = !state.isRunning,
                    placeholder = {
                        Text(
                            text = if (state.createdDocId.isNotBlank()) {
                                "Tanyakan atau perbarui makalah..."
                            } else {
                                "Contoh: Buatkan saya makalah berjudul..."
                            },
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceSubtle,
                        unfocusedContainerColor = SurfaceSubtle,
                        focusedBorderColor = ObsidianBlack,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary,
                        cursorColor = ObsidianBlack
                    ),
                    modifier = Modifier.weight(1f).testTag("elicit_title_input")
                )

                if (state.isRunning) {
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color(0xFFDC2626), CircleShape)
                            .testTag("elicit_cancel_button")
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Hentikan proses", tint = Color.White)
                    }
                } else {
                    IconButton(
                        onClick = {
                            val clean = promptInput.trim()
                            if (clean.length >= 4) {
                                promptInput = ""
                                onSendPrompt(clean, docType, citationStyle, sourceFilter, refCount, effectiveCampus, reviewFirst, journalTemplateId, includeKataPengantar, citationMode)
                            }
                        },
                        enabled = promptInput.trim().length >= 4,
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                if (promptInput.trim().length >= 4) ObsidianBlack else PillSurfaceNeutral,
                                CircleShape
                            )
                            .testTag("elicit_run_all_button")
                    ) {
                        Icon(
                            Icons.Rounded.ArrowUpward,
                            contentDescription = "Kirim perintah",
                            tint = if (promptInput.trim().length >= 4) Color.White else InkTertiary
                        )
                    }
                }
            }
        }
    }
}
