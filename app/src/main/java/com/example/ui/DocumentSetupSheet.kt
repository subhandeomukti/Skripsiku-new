package com.example.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.ExtractedCoverMetadata
import com.example.data.firebase.CloudFileInfo
import com.example.data.model.AbdiUnisapJournalHelper
import com.example.data.model.AcademicDocument
import com.example.data.model.BaitulHikmahJournalHelper
import com.example.data.model.CitationMode
import com.example.data.model.DefaultTemplates
import com.example.data.model.DocumentType
import com.example.data.model.IazMakalahHelper
import com.example.data.model.IazMakalahLogoProvider
import com.example.data.model.IchesJournalHelper
import com.example.data.model.LaporanPenelitianHelper
import com.example.data.model.LogoPosition
import com.example.export.ImportedTemplateResult
import androidx.compose.foundation.BorderStroke
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralInk
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkMutedTeal
import com.example.ui.theme.MintGlow
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PillSurfaceNeutral
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark
import java.io.File

@Composable
fun DocumentSetupScreen(
    initialDocType: DocumentType,
    existingDoc: AcademicDocument?,
    isExtractingCover: Boolean,
    uploadState: FileUploadState,
    cloudFiles: List<CloudFileInfo>,
    isLoadingCloudFiles: Boolean,
    onLoadCloudFiles: (String) -> Unit,
    onDeleteCloudFile: (String, CloudFileInfo) -> Unit,
    onClearUploadState: () -> Unit,
    onExtractCover: (Uri, String, (ExtractedCoverMetadata) -> Unit) -> Unit,
    onImportTemplate: (Uri, String, (ImportedTemplateResult) -> Unit) -> Unit,
    onSaveLogo: (Uri, String, (String) -> Unit) -> Unit,
    onSubmit: (AcademicDocument) -> Unit,
    onCancel: () -> Unit,
    isDosenOrAdmin: Boolean = false
) {
    val docType = existingDoc?.parsedDocType ?: initialDocType
    val storageKey = remember(existingDoc?.id) {
        existingDoc?.id?.takeIf { it.isNotBlank() } ?: "draft_${System.currentTimeMillis()}"
    }

    LaunchedEffect(storageKey) {
        onClearUploadState()
        onLoadCloudFiles(storageKey)
    }

    var title by remember { mutableStateOf(existingDoc?.title.orEmpty()) }
    var courseName by remember { mutableStateOf(existingDoc?.courseName.orEmpty()) }
    var authorName by remember { mutableStateOf(existingDoc?.authorName.orEmpty()) }
    var authorEmail by remember { mutableStateOf(existingDoc?.authorEmail.orEmpty()) }
    var nim by remember { mutableStateOf(existingDoc?.nim.orEmpty()) }
    var lecturerName by remember { mutableStateOf(existingDoc?.lecturerName.orEmpty()) }
    var studyProgram by remember { mutableStateOf(existingDoc?.studyProgram.orEmpty()) }
    var faculty by remember { mutableStateOf(existingDoc?.faculty.orEmpty()) }
    var campusName by remember {
        mutableStateOf(
            existingDoc?.campusName?.ifBlank {
                when (docType) {
                    DocumentType.JURNAL -> BaitulHikmahJournalHelper.AFFILIATION_DEFAULT
                    DocumentType.MAKALAH -> IazMakalahHelper.AFFILIATION_DEFAULT
                    else -> ""
                }
            } ?: when (docType) {
                DocumentType.JURNAL -> BaitulHikmahJournalHelper.AFFILIATION_DEFAULT
                DocumentType.MAKALAH -> IazMakalahHelper.AFFILIATION_DEFAULT
                else -> ""
            }
        )
    }
    var year by remember { mutableStateOf(existingDoc?.year.orEmpty().ifBlank { "2026" }) }
    var campusTemplate by remember {
        mutableStateOf(
            existingDoc?.campusTemplate.orEmpty().let { initial ->
                if (!isDosenOrAdmin && com.example.data.model.AcademicTemplateCatalogHelper.isDosenOnlyTemplateId(initial)) {
                    ""
                } else {
                    initial
                }
            }.ifBlank {
                when (docType) {
                    DocumentType.JURNAL -> BaitulHikmahJournalHelper.TEMPLATE_ID
                    DocumentType.MAKALAH -> IazMakalahHelper.TEMPLATE_ID
                    else -> "SN-Dikti"
                }
            }
        )
    }
    var includeKataPengantar by remember { mutableStateOf(existingDoc?.includeKataPengantar ?: true) }
    var citationMode by remember { mutableStateOf(existingDoc?.parsedCitationMode ?: CitationMode.IN_TEXT) }
    var logoPosition by remember { mutableStateOf(existingDoc?.parsedLogoPosition ?: LogoPosition.ABOVE_TITLE) }
    var logoSizeCm by remember { mutableDoubleStateOf(existingDoc?.logoSizeCm ?: 3.0) }
    var logoLocalPath by remember { mutableStateOf(existingDoc?.logoLocalPath.orEmpty()) }
    var customTemplateAttached by remember { mutableStateOf(existingDoc?.customTemplateAttached ?: false) }
    var customTemplateName by remember { mutableStateOf(existingDoc?.customTemplateName.orEmpty()) }
    var journalColumns by remember { mutableLongStateOf(existingDoc?.journalColumns ?: 1L) }
    var marginTopText by remember { mutableStateOf((existingDoc?.marginTopCm ?: if (docType == DocumentType.JURNAL) 2.5 else 4.0).toString()) }
    var marginLeftText by remember { mutableStateOf((existingDoc?.marginLeftCm ?: if (docType == DocumentType.JURNAL) 2.5 else 3.0).toString()) }
    var marginRightText by remember { mutableStateOf((existingDoc?.marginRightCm ?: if (docType == DocumentType.JURNAL) 2.5 else 3.0).toString()) }
    var marginBottomText by remember { mutableStateOf((existingDoc?.marginBottomCm ?: if (docType == DocumentType.JURNAL) 2.5 else 3.0).toString()) }

    val logoPreviewBitmap = remember(logoLocalPath) {
        logoLocalPath.takeIf { it.isNotBlank() }?.let { path ->
            val file = File(path)
            if (file.exists()) runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull() else null
        }
    }

    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onExtractCover(uri, storageKey) { meta ->
                if (meta.title.isNotBlank()) title = meta.title
                if (meta.courseName.isNotBlank()) courseName = meta.courseName
                if (meta.authorName.isNotBlank()) authorName = meta.authorName
                if (meta.nim.isNotBlank()) nim = meta.nim
                if (meta.lecturerName.isNotBlank()) lecturerName = meta.lecturerName
                if (meta.studyProgram.isNotBlank()) studyProgram = meta.studyProgram
                if (meta.faculty.isNotBlank()) faculty = meta.faculty
                if (meta.campusName.isNotBlank()) campusName = meta.campusName
                if (meta.year.isNotBlank()) year = meta.year
            }
        }
    }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onSaveLogo(uri, storageKey) { path ->
                logoLocalPath = path
            }
        }
    }

    val templatePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onImportTemplate(uri, storageKey) { res ->
                customTemplateAttached = true
                customTemplateName = res.displayName
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = if (existingDoc == null || existingDoc.id.isBlank()) "Buat ${docType.label}" else "Pengaturan ${docType.label}",
                style = MaterialTheme.typography.headlineMedium,
                color = TextOnDark
            )
            Text(text = docType.description, style = MaterialTheme.typography.bodySmall, color = TextMutedOnDark)
        }

        if (docType == DocumentType.MAKALAH) {
            item {
                val isIazMakalahSelected = IazMakalahHelper.isIazMakalahTemplateId(campusTemplate)
                val isProposalOrPkmSelected = com.example.data.model.AcademicTemplateCatalogHelper.isInstitutionalCatalogId(campusTemplate) &&
                    !com.example.data.model.AcademicTemplateCatalogHelper.isDosenOnlyTemplateId(campusTemplate)
                FrostedLightCard(padding = 14.dp) {
                    Text(
                        text = "Pilih Template Makalah / Proposal",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkDarkTeal
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !isIazMakalahSelected && !isProposalOrPkmSelected,
                            onClick = { campusTemplate = "SN-Dikti" },
                            label = { Text("Standar (SN-Dikti)", maxLines = 1) },
                            modifier = Modifier.height(48.dp)
                        )
                        FilterChip(
                            selected = isIazMakalahSelected,
                            onClick = {
                                campusTemplate = IazMakalahHelper.TEMPLATE_ID
                                if (campusName.isBlank()) campusName = IazMakalahHelper.AFFILIATION_DEFAULT
                                if (studyProgram.isBlank()) studyProgram = IazMakalahHelper.DEFAULT_STUDY_PROGRAM
                            },
                            label = { Text("Wajib IAZ", maxLines = 1) },
                            modifier = Modifier.height(48.dp).testTag("template_chip_iaz_makalah")
                        )
                        FilterChip(
                            selected = campusTemplate == com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_PENELITIAN_TEMPLATE_ID,
                            onClick = {
                                campusTemplate = com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_PENELITIAN_TEMPLATE_ID
                                campusName = com.example.data.model.AcademicTemplateCatalogHelper.INSTITUTION_LP2M_IKHAS
                            },
                            label = { Text("Wajib IAZ: Proposal Penelitian", maxLines = 1) },
                            modifier = Modifier.height(48.dp).testTag("template_chip_makalah_proposal_penelitian")
                        )
                        FilterChip(
                            selected = campusTemplate == com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_PKM_TEMPLATE_ID,
                            onClick = {
                                campusTemplate = com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_PKM_TEMPLATE_ID
                                campusName = com.example.data.model.AcademicTemplateCatalogHelper.INSTITUTION_LP2M_STIS
                            },
                            label = { Text("Wajib IAZ: Proposal PKM", maxLines = 1) },
                            modifier = Modifier.height(48.dp).testTag("template_chip_makalah_proposal_pkm")
                        )
                    }
                    if (isIazMakalahSelected) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Template Wajib Institut KH. Abu Zairi",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0B6B2E)
                                )
                                Text(
                                    text = "Cover berlogo resmi, Kata Pengantar (opsional, ttd Bondowoso), Daftar Isi, BAB I-III, Daftar Pustaka APA 7 & Lampiran opsional.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Black
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = citationMode == CitationMode.IN_TEXT,
                            onClick = { citationMode = CitationMode.IN_TEXT },
                            label = { Text("Sitasi Dalam Teks (Bodynote)", maxLines = 1) },
                            modifier = Modifier.height(48.dp).testTag("setup_mode_intext")
                        )
                        FilterChip(
                            selected = citationMode == CitationMode.FOOTNOTE,
                            onClick = { citationMode = CitationMode.FOOTNOTE },
                            label = { Text("Catatan Kaki (Footnote)", maxLines = 1) },
                            modifier = Modifier.height(48.dp).testTag("setup_mode_footnote")
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    FilterChip(
                        selected = includeKataPengantar,
                        onClick = { includeKataPengantar = !includeKataPengantar },
                        label = {
                            Text(
                                if (includeKataPengantar) "Sertakan Kata Pengantar (Opsional: Aktif)"
                                else "Tanpa Kata Pengantar (Langsung Daftar Isi)",
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.height(48.dp).testTag("toggle_kata_pengantar_setup")
                    )
                }
            }
        }

        if (docType == DocumentType.SKRIPSI) {
            item {
                val isLaporanSelected = LaporanPenelitianHelper.isLaporanTemplateId(campusTemplate)
                val isCatalogSelected = com.example.data.model.AcademicTemplateCatalogHelper.isInstitutionalCatalogId(campusTemplate)
                val isRpsSelected = com.example.data.model.AcademicTemplateCatalogHelper.isRpsObeTemplateId(campusTemplate) && isDosenOrAdmin
                FrostedLightCard(padding = 14.dp) {
                    Text(
                        text = if (isDosenOrAdmin) "Pilih Template Skripsi, Proposal, Laporan & RPS Dosen" else "Pilih Template Skripsi, Proposal & Laporan",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkDarkTeal
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !isLaporanSelected && !isCatalogSelected,
                            onClick = {
                                if (isLaporanSelected || isCatalogSelected) campusTemplate = "SN-Dikti"
                            },
                            label = { Text("Skripsi Standar", maxLines = 1) },
                            modifier = Modifier.height(48.dp)
                        )
                        FilterChip(
                            selected = isLaporanSelected,
                            onClick = {
                                campusTemplate = LaporanPenelitianHelper.TEMPLATE_ID
                                if (campusName.isBlank()) campusName = LaporanPenelitianHelper.DEFAULT_INSTITUTION
                                if (studyProgram.isBlank()) studyProgram = LaporanPenelitianHelper.DEFAULT_PRODI
                            },
                            label = { Text("Laporan Penelitian (STIS / LP2M)", maxLines = 1) },
                            modifier = Modifier.height(48.dp).testTag("template_chip_laporan_penelitian")
                        )
                        FilterChip(
                            selected = campusTemplate == com.example.data.model.AcademicTemplateCatalogHelper.LAPORAN_PKM_TEMPLATE_ID,
                            onClick = {
                                campusTemplate = com.example.data.model.AcademicTemplateCatalogHelper.LAPORAN_PKM_TEMPLATE_ID
                                campusName = com.example.data.model.AcademicTemplateCatalogHelper.INSTITUTION_STIS_IAZ
                            },
                            label = { Text("Wajib IAZ: Laporan PKM", maxLines = 1) },
                            modifier = Modifier.height(48.dp).testTag("template_chip_laporan_pkm_iaz")
                        )
                        FilterChip(
                            selected = campusTemplate == com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_SKRIPSI_TEMPLATE_ID,
                            onClick = {
                                campusTemplate = com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_SKRIPSI_TEMPLATE_ID
                                campusName = com.example.data.model.AcademicTemplateCatalogHelper.INSTITUTION_STIS_IAZ
                            },
                            label = { Text("Wajib IAZ: Proposal Skripsi", maxLines = 1) },
                            modifier = Modifier.height(48.dp).testTag("template_chip_proposal_skripsi_iaz")
                        )
                        FilterChip(
                            selected = campusTemplate == com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_PENELITIAN_TEMPLATE_ID,
                            onClick = {
                                campusTemplate = com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_PENELITIAN_TEMPLATE_ID
                                campusName = com.example.data.model.AcademicTemplateCatalogHelper.INSTITUTION_LP2M_IKHAS
                            },
                            label = { Text("Wajib IAZ: Proposal Penelitian", maxLines = 1) },
                            modifier = Modifier.height(48.dp).testTag("template_chip_proposal_penelitian_ikhas")
                        )
                        FilterChip(
                            selected = campusTemplate == com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_PKM_TEMPLATE_ID,
                            onClick = {
                                campusTemplate = com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_PKM_TEMPLATE_ID
                                campusName = com.example.data.model.AcademicTemplateCatalogHelper.INSTITUTION_LP2M_STIS
                            },
                            label = { Text("Wajib IAZ: Proposal PKM", maxLines = 1) },
                            modifier = Modifier.height(48.dp).testTag("template_chip_proposal_pkm_iaz")
                        )
                        if (isDosenOrAdmin) {
                            FilterChip(
                                selected = isRpsSelected,
                                onClick = {
                                    campusTemplate = com.example.data.model.AcademicTemplateCatalogHelper.RPS_OBE_DOSEN_TEMPLATE_ID
                                    campusName = com.example.data.model.AcademicTemplateCatalogHelper.INSTITUTION_IKHAS
                                    if (faculty.isBlank()) faculty = "Fakultas Ekonomi dan Bisnis Islam"
                                    if (studyProgram.isBlank()) studyProgram = "Program Studi Ekonomi Syariah (S1)"
                                    if (courseName.isBlank()) courseName = "Ekonomi Kepesantrenan"
                                    if (title.isBlank()) title = "Perangkat Pembelajaran OBE — Ekonomi Kepesantrenan"
                                },
                                label = { Text("Wajib IAZ: RPS OBE (Dosen)", maxLines = 1) },
                                modifier = Modifier.height(48.dp).testTag("template_chip_rps_obe_dosen")
                            )
                        }
                    }
                    if (isLaporanSelected || isCatalogSelected) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isCatalogSelected) {
                                        com.example.data.model.AcademicTemplateCatalogHelper.displayNameFor(campusTemplate)
                                    } else {
                                        "Template Laporan Penelitian (Format PDF Resmi)"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isRpsSelected) com.example.ui.theme.AccentCobalt else Color(0xFF1E3A8A)
                                )
                                Text(
                                    text = when (campusTemplate) {
                                        com.example.data.model.AcademicTemplateCatalogHelper.RPS_OBE_DOSEN_TEMPLATE_ID ->
                                            "Template Wajib Institut KH. Abu Zairi (Khusus Dosen): Kontrak Kuliah (CPL 1–4), Analisis Pembelajaran, Matriks RPS 16 Minggu (100%), Referensi APA, Rubrik CPMK & RTM PjBL."
                                        com.example.data.model.AcademicTemplateCatalogHelper.LAPORAN_PKM_TEMPLATE_ID ->
                                            "Template Wajib Institut KH. Abu Zairi: Cover PKM · Lembar Pengesahan LP2M · Placeholder SK & Surat Selesai · Kata Pengantar · BAB I–IV lengkap."
                                        com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_SKRIPSI_TEMPLATE_ID ->
                                            "Template Wajib Institut KH. Abu Zairi: Cover Proposal · Kop & Surat Keterangan Layak Seminar Proposal · BAB I · BAB II (Tabel Penelitian Terdahulu 6 kolom) · BAB III."
                                        com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_PENELITIAN_TEMPLATE_ID ->
                                            "Template Wajib Institut KH. Abu Zairi (LP2M, A–M): Analisis Situasi, Teori, Masalah, Metode, Evaluasi, Tabel Jadwal Bulan I–IV & Anggaran."
                                        com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_PKM_TEMPLATE_ID ->
                                            "Template Wajib Institut KH. Abu Zairi (LP2M, A–P): Analisis, Metode, Evaluasi, Tabel Jadwal Bulan I–IV, Anggaran 6 Komponen, & Tim Pelaksana."
                                        else ->
                                            "Cover Tabel Tim Peneliti · Halaman Pengesahan LP2M · Kata Pengantar · Daftar Isi Romawi/Arab · Abstrak & Abstract · BAB I–VI · Daftar Pustaka & Lampiran."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Black
                                )
                            }
                        }
                    }
                }
            }
        }

        if (docType == DocumentType.JURNAL) {
            item {
                val isAbdiSelected = AbdiUnisapJournalHelper.isAbdiUnisapTemplateId(campusTemplate)
                val isIchesSelected = IchesJournalHelper.isIchesTemplateId(campusTemplate)
                FrostedLightCard(padding = 14.dp) {
                    Text(
                        text = "Pilih Template Jurnal",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkDarkTeal
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !isIchesSelected && !isAbdiSelected,
                            onClick = {
                                campusTemplate = BaitulHikmahJournalHelper.TEMPLATE_ID
                                if (campusName.isBlank() ||
                                    campusName == IchesJournalHelper.AFFILIATION_DEFAULT ||
                                    campusName == AbdiUnisapJournalHelper.AFFILIATION_DEFAULT
                                ) {
                                    campusName = BaitulHikmahJournalHelper.AFFILIATION_DEFAULT
                                }
                            },
                            label = { Text("Baitul Hikmah", maxLines = 1) },
                            modifier = Modifier.height(48.dp).testTag("template_chip_baitul_hikmah")
                        )
                        FilterChip(
                            selected = isIchesSelected,
                            onClick = {
                                campusTemplate = IchesJournalHelper.TEMPLATE_ID
                                if (campusName == BaitulHikmahJournalHelper.AFFILIATION_DEFAULT ||
                                    campusName == AbdiUnisapJournalHelper.AFFILIATION_DEFAULT
                                ) {
                                    campusName = IchesJournalHelper.AFFILIATION_DEFAULT
                                }
                            },
                            label = { Text("ICHES", maxLines = 1) },
                            modifier = Modifier.height(48.dp).testTag("template_chip_iches")
                        )
                        FilterChip(
                            selected = isAbdiSelected,
                            onClick = {
                                campusTemplate = AbdiUnisapJournalHelper.TEMPLATE_ID
                                if (campusName == BaitulHikmahJournalHelper.AFFILIATION_DEFAULT ||
                                    campusName == IchesJournalHelper.AFFILIATION_DEFAULT
                                ) {
                                    campusName = AbdiUnisapJournalHelper.AFFILIATION_DEFAULT
                                }
                            },
                            label = { Text("ABDI UNISAP", maxLines = 1) },
                            modifier = Modifier.height(48.dp).testTag("template_chip_abdi_unisap")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    when {
                        isAbdiSelected -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = Color(0xFFE0F2F1),
                                    shape = RoundedCornerShape(8.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF00798C)),
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "ABDI\nUNISAP",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF00798C),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Template: ABDI UNISAP",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF00798C)
                                    )
                                    Text(
                                        text = "Jurnal Pengabdian · Times New Roman 11 pt spasi 1,15 · Info Artikel + Abstrak ID 150–200 kata · Penutup naratif · Pernyataan AI/Kontribusi/Pendanaan/Konflik · APA 7",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Black
                                    )
                                }
                            }
                        }
                        isIchesSelected -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = Color(0xFFE8F5E9),
                                    shape = RoundedCornerShape(8.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF1B5E20)),
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "ICHES",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1B5E20)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Template: ICHES Conference",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1B5E20)
                                    )
                                    Text(
                                        text = "Cambria 12 pt · Abstrak EN/ID 150–200 kata italic 1 spasi · Struktur A, B, C (1–2), D · Innote APA · 4.000–6.000 kata",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Black
                                    )
                                }
                            }
                        }
                        else -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_baitul_hikmah_logo),
                                    contentDescription = "Logo Jurnal Baitul Hikmah",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(56.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Template: Jurnal Baitul Hikmah",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF005C00)
                                    )
                                    Text(
                                        text = "Institut KH Abu Zairi, Bondowoso · E-ISSN/P-ISSN · Abstract EN & ID · Sitasi APA 7 · Target 5.000–7.000 kata",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Black
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { campusName = BaitulHikmahJournalHelper.AFFILIATION_DEFAULT },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Gunakan Afiliasi Institut KH Abu Zairi", color = Color(0xFF005C00), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        item {
            GlassDarkCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = MintGlow, modifier = Modifier.size(20.dp))
                    Text("Unggah ke Firebase Storage", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                }
                Text(
                    text = "Logo, cover, dan template disinkronkan aman per akun ke Firebase Storage.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedOnDark,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (docType == DocumentType.MAKALAH || docType == DocumentType.SKRIPSI) {
                        OutlinedButton(
                            onClick = { coverPicker.launch(arrayOf("image/*", "application/pdf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("upload_cover_button")
                        ) {
                            if (isExtractingCover) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MintGlow, strokeWidth = 2.dp)
                            else Text("Baca Cover", color = TextOnDark)
                        }
                        OutlinedButton(
                            onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("upload_logo_button")
                        ) {
                            Text(if (logoLocalPath.isNotBlank()) "Ganti Logo" else "Logo Kampus", color = TextOnDark)
                        }
                    }
                }
                if (logoPreviewBitmap != null) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            bitmap = logoPreviewBitmap,
                            contentDescription = "Pratinjau logo kampus",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp))
                        )
                        Text("Logo kampus terpasang & siap ekspor", style = MaterialTheme.typography.bodySmall, color = MintGlow)
                    }
                }
                if (docType != DocumentType.MAKALAH) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { templatePicker.launch(arrayOf("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "text/plain", "application/pdf")) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("upload_template_button")
                    ) {
                        Text(if (customTemplateAttached) "Template: $customTemplateName" else "Unggah Template (.docx / .pdf / .txt)", color = TextOnDark)
                    }
                }
                when (uploadState) {
                    is FileUploadState.Idle -> Unit
                    is FileUploadState.Uploading -> {
                        Spacer(Modifier.height(10.dp))
                        Text("${uploadState.label} ${(uploadState.progress * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = MintGlow)
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { uploadState.progress.coerceIn(0f, 1f) },
                            color = ObsidianBlack,
                            trackColor = PillSurfaceNeutral,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                        )
                    }
                    is FileUploadState.Success -> {
                        Spacer(Modifier.height(10.dp))
                        Surface(color = MintGlow.copy(alpha = 0.1f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = MintGlow, modifier = Modifier.size(18.dp))
                                Text(uploadState.message, style = MaterialTheme.typography.bodySmall, color = TextOnDark)
                            }
                        }
                    }
                    is FileUploadState.Error -> {
                        Spacer(Modifier.height(10.dp))
                        Surface(color = Color(0xFFFEE2E2), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CoralInk, modifier = Modifier.size(18.dp))
                                Text(uploadState.message, style = MaterialTheme.typography.bodySmall, color = CoralInk)
                            }
                        }
                    }
                }
                if (isLoadingCloudFiles || cloudFiles.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Berkas di Firebase Storage (${cloudFiles.size})", style = MaterialTheme.typography.labelMedium, color = TextMutedOnDark)
                    if (isLoadingCloudFiles) {
                        LinearProgressIndicator(
                            color = ObsidianBlack,
                            trackColor = PillSurfaceNeutral,
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(4.dp).clip(CircleShape)
                        )
                    } else {
                        Spacer(Modifier.height(6.dp))
                        cloudFiles.forEach { file ->
                            Surface(
                                color = SurfaceSubtle,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 10.dp, top = 4.dp, bottom = 4.dp, end = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Description, contentDescription = null, tint = MintGlow, modifier = Modifier.size(18.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(file.name, style = MaterialTheme.typography.bodySmall, color = TextOnDark, maxLines = 1)
                                        Text(formatFileSize(file.sizeBytes), style = MaterialTheme.typography.labelSmall, color = TextMutedOnDark)
                                    }
                                    IconButton(
                                        onClick = { onDeleteCloudFile(storageKey, file) },
                                        modifier = Modifier.testTag("delete_cloud_file_button")
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus ${file.name} dari cloud", tint = CoralAlert, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                if (docType == DocumentType.JURNAL) {
                    Spacer(Modifier.height(8.dp))
                    val tplName = when {
                        AbdiUnisapJournalHelper.isAbdiUnisapTemplateId(campusTemplate) ->
                            "ABDI UNISAP (Times New Roman 11 pt, spasi 1,15, APA 7)"
                        IchesJournalHelper.isIchesTemplateId(campusTemplate) ->
                            "ICHES (Cambria 12 pt, 1 spasi, innote APA)"
                        else ->
                            "Jurnal Baitul Hikmah (Book Antiqua 11 pt, APA 7)"
                    }
                    Text(
                        text = "Tata letak 1 kolom A4 & sitasi APA dikunci otomatis sesuai template $tplName.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MintGlow
                    )
                }
            }
        }

        item {
            FrostedLightCard {
                val isLaporanActive = docType == DocumentType.SKRIPSI && LaporanPenelitianHelper.isLaporanTemplateId(campusTemplate)
                SetupField(if (isLaporanActive) "Judul Penelitian *" else "Judul Naskah *", title) { title = it }
                if (docType == DocumentType.MAKALAH) {
                    SetupField("Mata Kuliah", courseName) { courseName = it }
                    SetupField("Dosen Pengampu", lecturerName) { lecturerName = it }
                }
                if (isLaporanActive) {
                    SetupField("Anggota Tim (Nama | NIDN/NIM | Jabatan)", courseName) { courseName = it }
                    SetupField("Ketua LP2M (Nama, Gelar | NIDN)", lecturerName) { lecturerName = it }
                }
                SetupField(if (isLaporanActive) "Nama Ketua Peneliti, Gelar" else "Nama Mahasiswa / Penulis", authorName) { authorName = it }
                if (docType == DocumentType.JURNAL || isLaporanActive) {
                    SetupField(if (isLaporanActive) "Email Peneliti" else "Email Korespondensi", authorEmail) { authorEmail = it }
                }
                SetupField(if (isLaporanActive) "NIDN / NUPTK / NIM Ketua" else "NIM", nim) { nim = it }
                SetupField(if (isLaporanActive) "Institusi / Program Studi" else "Program Studi", studyProgram) { studyProgram = it }
                SetupField(if (isLaporanActive) "Jabatan Fungsional / Status" else "Fakultas", faculty) { faculty = it }
                SetupField(if (isLaporanActive) "Nama Sekolah Tinggi / Universitas" else "Kampus / Universitas", campusName) { campusName = it }
                SetupField("Tahun", year) { year = it }

                if (docType == DocumentType.MAKALAH || docType == DocumentType.SKRIPSI) {
                    Spacer(Modifier.height(8.dp))
                    CampusLogoSwitcher(
                        showLabel = true,
                        showSubtitle = true,
                        modifier = Modifier.testTag("setup_campus_logo_switcher")
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Posisi Logo Kampus", style = MaterialTheme.typography.labelLarge, color = InkDarkTeal)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LogoPosition.entries.forEach { pos ->
                            FilterChip(
                                selected = logoPosition == pos,
                                onClick = { logoPosition = pos },
                                label = { Text(pos.label, maxLines = 1) }
                            )
                        }
                    }
                    Text("Ukuran Logo: ${"%.1f".format(logoSizeCm)} cm", style = MaterialTheme.typography.bodySmall, color = InkDarkTeal)
                    Slider(
                        value = logoSizeCm.toFloat(),
                        onValueChange = { logoSizeCm = it.toDouble() },
                        valueRange = 1.5f..5.5f
                    )
                }

                if (docType == DocumentType.SKRIPSI && !isLaporanActive) {
                    Text("Pedoman Kampus", style = MaterialTheme.typography.labelLarge, color = InkDarkTeal)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DefaultTemplates.campusPresets.take(3).forEach { preset ->
                            FilterChip(
                                selected = campusTemplate == preset.id,
                                onClick = { campusTemplate = preset.id },
                                label = { Text(preset.id) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DefaultTemplates.campusPresets.drop(3).forEach { preset ->
                            FilterChip(
                                selected = campusTemplate == preset.id,
                                onClick = { campusTemplate = preset.id },
                                label = { Text(preset.id) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Kertas & Margin (cm)", style = MaterialTheme.typography.labelLarge, color = InkDarkTeal)
                    if (docType != DocumentType.JURNAL) {
                        OutlinedButton(
                            onClick = {
                                marginTopText = "4.0"
                                marginLeftText = "3.0"
                                marginRightText = "3.0"
                                marginBottomText = "3.0"
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Reset 4-3-3-3", color = InkDarkTeal)
                        }
                    }
                }
                Text(
                    text = if (docType == DocumentType.JURNAL) {
                        "Ukuran kertas & margin mengikuti template jurnal asli bila diunggah (bawaan: A4 21 × 29,7 cm)."
                    } else {
                        "Ukuran kertas: A4 (21 × 29,7 cm). Standar makalah: atas 4 cm, kiri 3 cm, kanan 3 cm, bawah 3 cm."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMutedTeal
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = marginTopText,
                        onValueChange = { marginTopText = it },
                        label = { Text("Atas") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = marginLeftText,
                        onValueChange = { marginLeftText = it },
                        label = { Text("Kiri") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = marginRightText,
                        onValueChange = { marginRightText = it },
                        label = { Text("Kanan") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = marginBottomText,
                        onValueChange = { marginBottomText = it },
                        label = { Text("Bawah") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("Batal", color = InkDarkTeal)
                    }
                    Button(
                        onClick = {
                            val preset = DefaultTemplates.campusPresets.firstOrNull { it.id == campusTemplate }
                                ?: DefaultTemplates.campusPresets.first()
                            val rawDoc = (existingDoc ?: AcademicDocument()).copy(
                                docType = docType.name,
                                title = title.ifBlank { "Naskah ${docType.shortLabel}" },
                                courseName = courseName,
                                authorName = authorName,
                                authorEmail = authorEmail,
                                nim = nim,
                                lecturerName = lecturerName,
                                studyProgram = studyProgram,
                                faculty = faculty,
                                campusName = campusName,
                                year = year,
                                campusTemplate = preset.id,
                                includeKataPengantar = includeKataPengantar,
                                citationMode = citationMode.name,
                                logoPosition = logoPosition.name,
                                logoSizeCm = logoSizeCm,
                                logoLocalPath = logoLocalPath,
                                journalColumns = journalColumns,
                                customTemplateAttached = customTemplateAttached,
                                customTemplateName = customTemplateName,
                                marginTopCm = marginTopText.replace(",", ".").toDoubleOrNull()?.coerceIn(1.0, 6.0) ?: preset.marginTopCm,
                                marginLeftCm = marginLeftText.replace(",", ".").toDoubleOrNull()?.coerceIn(1.0, 6.0) ?: preset.marginLeftCm,
                                marginRightCm = marginRightText.replace(",", ".").toDoubleOrNull()?.coerceIn(1.0, 6.0) ?: preset.marginRightCm,
                                marginBottomCm = marginBottomText.replace(",", ".").toDoubleOrNull()?.coerceIn(1.0, 6.0) ?: preset.marginBottomCm,
                                fontName = existingDoc?.fontName?.takeIf { existingDoc.id.isBlank() && it.isNotBlank() } ?: preset.fontName,
                                fontSizePt = existingDoc?.fontSizePt?.takeIf { existingDoc.id.isBlank() && it in 10L..14L } ?: preset.fontSizePt,
                                lineSpacing = existingDoc?.lineSpacing?.takeIf { existingDoc.id.isBlank() && it in 1.0..2.5 } ?: preset.lineSpacing,
                                targetWords = existingDoc?.targetWords ?: DefaultTemplates.defaultTargetWords(docType)
                            )
                            val safeTemplateId = if (!isDosenOrAdmin && com.example.data.model.AcademicTemplateCatalogHelper.isDosenOnlyTemplateId(preset.id)) {
                                "SN-Dikti"
                            } else {
                                preset.id
                            }
                            val doc = when {
                                com.example.data.model.AcademicTemplateCatalogHelper.isInstitutionalCatalogId(safeTemplateId) ->
                                    com.example.data.model.AcademicTemplateCatalogHelper.enforceDefaults(safeTemplateId, rawDoc.copy(campusTemplate = safeTemplateId), authorEmail)
                                docType == DocumentType.MAKALAH && IazMakalahHelper.isIazMakalahTemplateId(safeTemplateId) ->
                                    IazMakalahHelper.enforceDefaults(rawDoc, authorEmail)
                                docType == DocumentType.SKRIPSI && LaporanPenelitianHelper.isLaporanTemplateId(safeTemplateId) ->
                                    LaporanPenelitianHelper.enforceDefaults(rawDoc, authorEmail)
                                docType == DocumentType.JURNAL && AbdiUnisapJournalHelper.isAbdiUnisapTemplateId(safeTemplateId) ->
                                    AbdiUnisapJournalHelper.enforceDefaults(rawDoc, authorEmail)
                                docType == DocumentType.JURNAL && IchesJournalHelper.isIchesTemplateId(safeTemplateId) ->
                                    IchesJournalHelper.enforceDefaults(rawDoc, authorEmail)
                                docType == DocumentType.JURNAL ->
                                    BaitulHikmahJournalHelper.enforceDefaults(rawDoc, authorEmail)
                                else -> rawDoc
                            }
                            onSubmit(doc)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("save_document_setup_button")
                    ) {
                        Text("Simpan")
                    }
                }
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    return if (kb < 1024.0) "${"%.0f".format(kb)} KB" else "${"%.2f".format(kb / 1024.0)} MB"
}

@Composable
private fun SetupField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    )
}
