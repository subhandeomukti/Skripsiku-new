package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.model.AcademicDocument
import com.example.data.model.CitationMode
import com.example.data.model.CitationStyle
import com.example.data.model.DocumentType
import com.example.data.model.IazMakalahHelper
import com.example.data.model.IazMakalahLogoProvider
import com.example.data.model.UserProfile
import com.example.data.network.AcademicSourceFilter
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkMutedTeal
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintGlow
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PillSurfaceNeutral
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark

/**
 * Fitur khusus Template Wajib Makalah Institut KH. Abu Zairi (Bondowoso).
 * Terhubung langsung dengan Deo AI untuk riset sumber asli & penulisan otomatis.
 */
@Composable
fun IazMakalahScreen(
    profile: UserProfile?,
    canUseAiWriter: Boolean = false,
    onGenerateWithAi: (
        metadataDoc: AcademicDocument,
        prompt: String,
        sourceFilter: AcademicSourceFilter,
        refCount: Int,
        reviewFirst: Boolean
    ) -> Unit,
    onCreateManualDraft: (AcademicDocument) -> Unit,
    onOpenTemplateCopy: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var title by remember { mutableStateOf("") }
    var courseName by remember { mutableStateOf("") }
    var lecturerName by remember { mutableStateOf("") }
    var authorName by remember { mutableStateOf(profile?.displayName.orEmpty()) }
    var nim by remember { mutableStateOf(profile?.nim.orEmpty()) }
    var studyProgram by remember {
        mutableStateOf(
            profile?.studyProgram?.takeIf { it.isNotBlank() } ?: IazMakalahHelper.DEFAULT_STUDY_PROGRAM
        )
    }
    var year by remember { mutableStateOf(IazMakalahHelper.DEFAULT_YEAR) }
    var sourceFilter by remember { mutableStateOf(AcademicSourceFilter.ALL) }
    var refCount by remember { mutableIntStateOf(8) }
    var reviewFirst by remember { mutableStateOf(false) }
    var includeKataPengantar by remember { mutableStateOf(true) }
    var citationMode by remember { mutableStateOf(CitationMode.IN_TEXT) }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = PillSurfaceNeutral,
        labelColor = InkPrimary,
        selectedContainerColor = ObsidianBlack,
        selectedLabelColor = Color.White
    )

    val quickTopics = remember {
        listOf(
            "Peran Ekonomi Syariah dalam Pemberdayaan UMKM Lokal",
            "Etika Transaksi Digital Perspektif Hukum Islam",
            "Strategi Literasi Keuangan Syariah Mahasiswa"
        )
    }

    fun buildMetadataDoc(): AcademicDocument = IazMakalahHelper.enforceDefaults(
        AcademicDocument(
            docType = DocumentType.MAKALAH.name,
            title = title.trim().ifBlank { "Makalah Institut KH. Abu Zairi" },
            courseName = courseName.trim(),
            lecturerName = lecturerName.trim(),
            authorName = authorName.trim().ifBlank { profile?.displayName.orEmpty() },
            authorEmail = profile?.email.orEmpty(),
            nim = nim.trim().ifBlank { profile?.nim.orEmpty() },
            studyProgram = studyProgram.trim().ifBlank { IazMakalahHelper.DEFAULT_STUDY_PROGRAM },
            campusName = IazMakalahHelper.AFFILIATION_DEFAULT,
            year = year.trim().ifBlank { IazMakalahHelper.DEFAULT_YEAR },
            campusTemplate = IazMakalahHelper.TEMPLATE_ID,
            citationStyle = CitationStyle.APA7.name,
            citationMode = citationMode.name,
            includeKataPengantar = includeKataPengantar
        ),
        fallbackEmail = profile?.email.orEmpty()
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("iaz_makalah_back_button")) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali", tint = TextOnDark)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Makalah Wajib IAZ",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextOnDark
                )
                Text(
                    text = if (canUseAiWriter) {
                        "Institut KH. Abu Zairi · Terhubung Deo AI"
                    } else {
                        "Institut KH. Abu Zairi · Template Resmi"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MintGlow
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live miniature cover preview matching PDF Page 1
            item {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "MAKALAH",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.Black
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = title.trim().ifBlank { "[JUDUL MAKALAH]" }.uppercase(),
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.Black,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Makalah ini disusun untuk memenuhi tugas mata kuliah:",
                            fontFamily = FontFamily.Serif,
                            fontSize = 10.sp,
                            color = Color.Black,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = courseName.trim().ifBlank { "[NAMA MATA KULIAH]" }.uppercase(),
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            color = Color.Black,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Dosen Pengampu: ${lecturerName.trim().ifBlank { "[NAMA DOSEN]" }}",
                            fontFamily = FontFamily.Serif,
                            fontSize = 10.sp,
                            color = Color.Black,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(10.dp))
                        val selectedLogo = IazMakalahLogoProvider.rememberCampusLogoVariant()
                        val logoBmp = IazMakalahLogoProvider.rememberIazMakalahLogoBitmap(selectedLogo)
                        if (logoBmp != null) {
                            Image(
                                bitmap = logoBmp,
                                contentDescription = "Logo Resmi ${selectedLogo.fullName}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(92.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Disusun oleh:",
                            fontFamily = FontFamily.Serif,
                            fontSize = 10.sp,
                            color = Color.Black
                        )
                        Text(
                            text = authorName.trim().ifBlank { "Nama penulis" },
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            color = Color.Black
                        )
                        Text(
                            text = if (nim.isNotBlank()) "NIM ${nim.trim().uppercase()}" else "NIM PENULIS",
                            fontFamily = FontFamily.Serif,
                            fontSize = 10.sp,
                            color = Color.Black
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "${IazMakalahHelper.formatProdiCoverLine(studyProgram)}\n${IazMakalahHelper.COVER_INSTITUTION}\n${IazMakalahHelper.COVER_CITY}\n${year.trim().ifBlank { IazMakalahHelper.DEFAULT_YEAR }}",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            color = Color.Black,
                            textAlign = TextAlign.Center,
                            lineHeight = 14.sp
                        )
                    }
                }
            }

            // Switcher logo kampus (Institut ↔ STIS AZA)
            item {
                FrostedLightCard(padding = 12.dp) {
                    CampusLogoSwitcher(
                        showLabel = true,
                        showSubtitle = true,
                        modifier = Modifier.testTag("iaz_makalah_logo_switcher")
                    )
                }
            }

            // Cover & Identity form
            item {
                FrostedLightCard(padding = 14.dp) {
                    Text(
                        text = "Data Sampul & Topik Makalah",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkDarkTeal
                    )
                    Text(
                        text = "Otomatis masuk ke Cover, Kata Pengantar (ttd Bondowoso), Daftar Isi, dan ekspor PDF/DOCX.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMutedTeal
                    )
                    Spacer(Modifier.height(8.dp))
                    IazField("Judul Makalah *", title) { title = it }
                    Spacer(Modifier.height(6.dp))
                    Text("Contoh topik cepat:", style = MaterialTheme.typography.labelSmall, color = InkMutedTeal)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickTopics.forEach { sample ->
                            FilterChip(
                                selected = title == sample,
                                onClick = { title = sample },
                                label = { Text(sample, maxLines = 1) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    IazField("Nama Mata Kuliah", courseName) { courseName = it }
                    IazField("Dosen Pengampu", lecturerName) { lecturerName = it }
                    IazField("Nama Penulis", authorName) { authorName = it }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = nim,
                            onValueChange = { nim = it },
                            label = { Text("NIM") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).padding(vertical = 4.dp)
                        )
                        OutlinedTextField(
                            value = year,
                            onValueChange = { year = it },
                            label = { Text("Tahun") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(0.6f).padding(vertical = 4.dp)
                        )
                    }
                    IazField("Program Studi", studyProgram) { studyProgram = it }
                }
            }

            // Template & (khusus Founder/Admin) pengaturan Deo AI
            item {
                GlassDarkCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(34.dp).clip(CircleShape).background(ObsidianBlack)
                        ) {
                            Icon(
                                imageVector = if (canUseAiWriter) Icons.Rounded.AutoAwesome else Icons.Rounded.EditNote,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (canUseAiWriter) "Pengaturan Deo AI" else "Pengaturan Template Makalah",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextOnDark
                            )
                            Text(
                                text = if (canUseAiWriter) {
                                    "Riset jurnal asli > susun otomatis sesuai template wajib IAZ"
                                } else {
                                    "Pilih gaya sitasi lalu buat draf manual atau salin artikelmu ke template"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMutedOnDark
                            )
                        }
                    }
                    if (canUseAiWriter) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AcademicSourceFilter.entries.forEach { src ->
                                FilterChip(
                                    selected = sourceFilter == src,
                                    onClick = { sourceFilter = src },
                                    colors = chipColors,
                                    label = { Text(src.label, maxLines = 1) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(5, 8, 10, 12).forEach { cnt ->
                                FilterChip(
                                    selected = refCount == cnt,
                                    onClick = { refCount = cnt },
                                    colors = chipColors,
                                    label = { Text("$cnt sumber", maxLines = 1) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                            FilterChip(
                                selected = reviewFirst,
                                onClick = { reviewFirst = !reviewFirst },
                                colors = chipColors,
                                label = { Text("Pilih Sumber Dulu", maxLines = 1) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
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
                            modifier = Modifier.height(48.dp).testTag("iaz_mode_intext")
                        )
                        FilterChip(
                            selected = citationMode == CitationMode.FOOTNOTE,
                            onClick = { citationMode = CitationMode.FOOTNOTE },
                            colors = chipColors,
                            label = { Text("Catatan Kaki (Footnote)", maxLines = 1) },
                            modifier = Modifier.height(48.dp).testTag("iaz_mode_footnote")
                        )
                        FilterChip(
                            selected = includeKataPengantar,
                            onClick = { includeKataPengantar = !includeKataPengantar },
                            colors = chipColors,
                            label = { Text("Kata Pengantar (Opsional)", maxLines = 1) },
                            modifier = Modifier.height(48.dp).testTag("iaz_toggle_kata_pengantar")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    val isTitleValid = title.trim().length >= 4
                    if (canUseAiWriter) {
                        Button(
                            onClick = {
                                val doc = buildMetadataDoc()
                                val prompt = "Buatkan makalah berjudul ${doc.title}"
                                onGenerateWithAi(doc, prompt, sourceFilter, refCount, reviewFirst)
                            },
                            enabled = isTitleValid,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF0B6B2E),
                                contentColor = Color.White,
                                disabledContainerColor = HairlineBorder,
                                disabledContentColor = InkSecondary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("iaz_makalah_generate_ai_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("Buat dengan Deo AI", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onCreateManualDraft(buildMetadataDoc()) },
                            enabled = isTitleValid,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("iaz_makalah_manual_draft_button")
                        ) {
                            Icon(Icons.Rounded.EditNote, contentDescription = null, tint = ObsidianBlack, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("Buat Draf Kosong di Editor", color = InkPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Button(
                            onClick = { onCreateManualDraft(buildMetadataDoc()) },
                            enabled = isTitleValid,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ObsidianBlack,
                                contentColor = Color.White,
                                disabledContainerColor = HairlineBorder,
                                disabledContentColor = InkSecondary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("iaz_makalah_manual_draft_button")
                        ) {
                            Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("Buat Draf Kosong di Editor", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onOpenTemplateCopy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("iaz_makalah_open_template_copy_button")
                        ) {
                            Text("Salin Artikel ke Template", color = InkPrimary, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Fitur penulisan otomatis dengan Deo AI dibatasi hanya untuk Founder & Admin. Gunakan Salin Artikel ke Template untuk merapikan naskah milikmu sendiri.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedOnDark
                        )
                    }
                    if (!isTitleValid) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Isi Judul Makalah minimal 4 karakter untuk mulai.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFB45309)
                        )
                    }
                }
            }

            // Structure checklist matching all 8 PDF pages
            item {
                FrostedLightCard(padding = 14.dp) {
                    Text(
                        text = "Struktur Wajib 8 Halaman (Sesuai PDF Resmi)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkDarkTeal
                    )
                    Spacer(Modifier.height(6.dp))
                    val items = listOf(
                        "1. Halaman Sampul berlogo Institut Kiai Haji Abu Zairi",
                        "2. Kata Pengantar (opsional sesuai kebutuhan, ttd Bondowoso)",
                        "3. Daftar Isi pemimpin titik & nomor halaman otomatis",
                        "4. BAB I Pendahuluan (1.1–1.4)",
                        "5. BAB II Pembahasan (2.1, 2.2, 2.3+)",
                        "6. BAB III Penutup (3.1 Kesimpulan tanpa bahasan baru, 3.2 Saran)",
                        "7. Daftar Pustaka (APA 7 alfabetis, hanging indent 1,27 cm, spasi ganda)",
                        "8. Lampiran (opsional, otomatis dihapus jika kosong)"
                    )
                    items.forEach { label ->
                        Row(
                            modifier = Modifier.padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF0B6B2E),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(label, style = MaterialTheme.typography.bodySmall, color = Color.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IazField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    )
}
