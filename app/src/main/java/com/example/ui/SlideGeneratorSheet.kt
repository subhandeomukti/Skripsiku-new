package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.UploadFile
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AcademicDocument
import com.example.data.model.PresentationSlide
import com.example.data.model.SlideTemplateStyle
import com.example.data.model.StudentDeckPurpose
import com.example.data.model.StudentSlideDeck
import com.example.data.model.TeachingDeck
import androidx.compose.ui.draw.clip
import com.example.export.FileImportHelper
import com.example.export.PptxTemplateTheme
import com.example.export.SlideDeckExporter
import com.example.ui.theme.AccentCobalt
import com.example.ui.theme.AccentCobaltSoft
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PillSurfaceNeutral
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfacePureWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DosenSlideGeneratorScreen(
    initialDeck: TeachingDeck? = null,
    isGenerating: Boolean,
    onGenerateWithAi: suspend (courseName: String, meeting: Int, materialText: String, style: SlideTemplateStyle) -> Result<Pair<String, List<PresentationSlide>>>,
    onSaveDeck: (deck: TeachingDeck, slides: List<PresentationSlide>, versionNote: String, launchLiveRoom: Boolean) -> Unit,
    onExportPptx: (title: String, course: String, slides: List<PresentationSlide>) -> Unit,
    onExportPdf: (title: String, course: String, slides: List<PresentationSlide>) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var courseCode by remember(initialDeck?.id) { mutableStateOf(initialDeck?.courseCode.orEmpty()) }
    var courseName by remember(initialDeck?.id) { mutableStateOf(initialDeck?.courseName.orEmpty()) }
    var meetingNumber by remember(initialDeck?.id) { mutableIntStateOf((initialDeck?.meetingNumber ?: 1L).toInt().coerceIn(1, 16)) }
    var deckTitle by remember(initialDeck?.id) { mutableStateOf(initialDeck?.title.orEmpty()) }
    var templateStyle by remember(initialDeck?.id) { mutableStateOf(initialDeck?.parsedStyle ?: SlideTemplateStyle.CAMPURAN) }
    var isPublished by remember(initialDeck?.id) { mutableStateOf(initialDeck?.isPublished ?: true) }
    var rpsOrTopic by remember { mutableStateOf("") }
    var importedFileLabel by remember { mutableStateOf("") }
    var versionNote by remember { mutableStateOf(if (initialDeck == null) "Draf awal RPS" else "Revisi materi pertemuan") }
    var slides by remember(initialDeck?.id) { mutableStateOf(initialDeck?.parsedSlides.orEmpty()) }
    var busyAi by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bundle = withContext(Dispatchers.IO) { FileImportHelper.readDocumentBundle(context, uri, 18_000) }
                val fallbackTxt = if (bundle == null || bundle.extractedText.isBlank()) {
                    withContext(Dispatchers.IO) { FileImportHelper.extractTextFromCoverUri(context, uri) }
                } else bundle.extractedText

                if (fallbackTxt.isNotBlank()) {
                    rpsOrTopic = fallbackTxt
                    importedFileLabel = bundle?.displayName ?: "Berkas diimpor"
                    onNotify("Materi dari $importedFileLabel berhasil dimuat (${fallbackTxt.length} karakter).")
                } else {
                    importedFileLabel = bundle?.displayName ?: "PDF terpilih"
                    onNotify("PDF/berkas terpilih; tambahkan ringkasan topik jika teks PDF berupa scan gambar.")
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("dosen_ppt_back_button")) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali", tint = InkPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (initialDeck == null) "Generator PPT Bahan Ajar" else "Sunting Bahan Ajar (v${initialDeck.version})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    Text(
                        text = "Alur Satu Pintu: RPS/Materi -> Pratinjau & Edit -> Bank Materi / Mulai Kelas",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
            }
        }

        item {
            FrostedLightCard {
                Text("1. Identitas Pertemuan (1–16)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = courseCode,
                        onValueChange = { courseCode = it },
                        label = { Text("Kode MK") },
                        singleLine = true,
                        modifier = Modifier.weight(0.35f)
                    )
                    OutlinedTextField(
                        value = courseName,
                        onValueChange = { courseName = it },
                        label = { Text("Mata Kuliah") },
                        singleLine = true,
                        modifier = Modifier.weight(0.65f).testTag("dosen_course_name_input")
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = deckTitle,
                    onValueChange = { deckTitle = it },
                    label = { Text("Judul Bahan Ajar (opsional, otomatis dari AI)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text("Pertemuan Ke-$meetingNumber", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..16).forEach { num ->
                        FilterChip(
                            selected = meetingNumber == num,
                            onClick = { meetingNumber = num },
                            label = { Text("P$num") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ObsidianBlack,
                                selectedLabelColor = Color.White,
                                containerColor = PillSurfaceNeutral,
                                labelColor = InkPrimary
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Template Slide Akademik", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SlideTemplateStyle.entries.forEach { st ->
                        FilterChip(
                            selected = templateStyle == st,
                            onClick = { templateStyle = st },
                            label = { Text(st.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentCobalt,
                                selectedLabelColor = Color.White,
                                containerColor = PillSurfaceNeutral,
                                labelColor = InkPrimary
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Text(templateStyle.description, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
            }
        }

        item {
            GlassDarkCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("2. RPS / Silabus / Materi Sumber", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkPrimary)
                    OutlinedButton(
                        onClick = {
                            filePicker.launch(
                                arrayOf(
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                    "application/pdf",
                                    "text/plain"
                                )
                            )
                        },
                        shape = CircleShape,
                        modifier = Modifier.height(48.dp).testTag("dosen_import_rps_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Impor DOCX/TXT")
                    }
                }
                if (importedFileLabel.isNotBlank()) {
                    StatusPill(text = "Sumber: $importedFileLabel", containerColor = AccentCobaltSoft, contentColor = AccentCobalt)
                    Spacer(Modifier.height(6.dp))
                }
                OutlinedTextField(
                    value = rpsOrTopic,
                    onValueChange = { rpsOrTopic = it },
                    label = { Text("Tempel RPS, CPMK, topik pertemuan, atau isi ringkasan...") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("dosen_rps_input")
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (rpsOrTopic.isBlank() && courseName.isBlank()) {
                            onNotify("Isi mata kuliah dan materi/RPS terlebih dahulu.")
                            return@Button
                        }
                        scope.launch {
                            busyAi = true
                            onGenerateWithAi(
                                courseName.ifBlank { deckTitle },
                                meetingNumber,
                                rpsOrTopic.ifBlank { "${courseName.trim()} Pertemuan $meetingNumber" },
                                templateStyle
                            ).onSuccess { (aiTitle, generated) ->
                                if (deckTitle.isBlank()) deckTitle = aiTitle
                                slides = generated
                                onNotify("${generated.size} slide siap ditinjau & diedit sebelum mulai kelas.")
                            }.onFailure { err ->
                                onNotify(err.localizedMessage ?: "Gagal menyusun slide AI.")
                            }
                            busyAi = false
                        }
                    },
                    enabled = !busyAi && !isGenerating,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dosen_generate_slides_button")
                ) {
                    if (busyAi || isGenerating) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.size(8.dp))
                        Text("Menyusun Slide Akademik AI...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Buat Draf Slide Otomatis (AI)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (slides.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("3. Pratinjau & Edit Slide (${slides.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkPrimary)
                    Text("1 Ide Pokok / Slide", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                }
            }

            itemsIndexed(slides, key = { idx, s -> "${idx}_${s.slideNumber}" }) { idx, slide ->
                EditableSlidePreviewCard(
                    index = idx,
                    slide = slide,
                    onUpdate = { updated ->
                        slides = slides.toMutableList().also { it[idx] = updated }
                    }
                )
            }

            item {
                FrostedLightCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Publikasikan ke Mahasiswa", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = InkPrimary)
                            Text("Izinkan mahasiswa membaca materi ini di Bank Materi.", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                        }
                        Switch(checked = isPublished, onCheckedChange = { isPublished = it })
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = versionNote,
                        onValueChange = { versionNote = it },
                        label = { Text("Catatan Versi (Riwayat Bank Materi)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onExportPptx(deckTitle.ifBlank { "Materi_P$meetingNumber" }, courseName, slides) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("export_pptx_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(".PPTX", color = InkPrimary)
                        }
                        OutlinedButton(
                            onClick = { onExportPdf(deckTitle.ifBlank { "Materi_P$meetingNumber" }, courseName, slides) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("export_slide_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("PDF Slide", color = InkPrimary)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val buildDeck = {
                        (initialDeck ?: TeachingDeck()).copy(
                            courseCode = courseCode,
                            courseName = courseName.ifBlank { "Mata Kuliah" },
                            meetingNumber = meetingNumber.toLong(),
                            title = deckTitle.ifBlank { "Pertemuan $meetingNumber — ${courseName.ifBlank { "Bahan Ajar" }}" },
                            templateStyle = templateStyle.name,
                            isPublished = isPublished
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onSaveDeck(buildDeck(), slides, versionNote, false) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("save_teaching_deck_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Simpan", color = InkPrimary)
                        }
                        Button(
                            onClick = { onSaveDeck(buildDeck(), slides, versionNote, true) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White),
                            modifier = Modifier.weight(1.3f).height(48.dp).testTag("start_class_from_deck_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Mulai Kelas!", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(92.dp)) }
    }
}

@Composable
fun StudentSlideGeneratorScreen(
    docs: List<AcademicDocument>,
    existingDeck: StudentSlideDeck? = null,
    onGenerateFromDoc: suspend (AcademicDocument, StudentDeckPurpose) -> Result<Pair<String, List<PresentationSlide>>>,
    onSaveStudentDeck: (StudentSlideDeck, List<PresentationSlide>) -> Unit,
    onExportPptx: (title: String, author: String, slides: List<PresentationSlide>, theme: PptxTemplateTheme) -> Unit,
    onExportPdf: (title: String, author: String, slides: List<PresentationSlide>, theme: PptxTemplateTheme) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedDoc by remember(docs) { mutableStateOf(docs.firstOrNull { it.id == existingDeck?.sourceDocId } ?: docs.firstOrNull()) }
    var purpose by remember(existingDeck?.id) { mutableStateOf(existingDeck?.parsedPurpose ?: StudentDeckPurpose.SEMPRO) }
    var deckTitle by remember(existingDeck?.id) { mutableStateOf(existingDeck?.title.orEmpty()) }
    var slides by remember(existingDeck?.id) { mutableStateOf(existingDeck?.parsedSlides.orEmpty()) }
    var busyAi by remember { mutableStateOf(false) }
    var uploadedTheme by remember { mutableStateOf<PptxTemplateTheme?>(null) }
    var readingTemplate by remember { mutableStateOf(false) }

    val activeTheme = uploadedTheme ?: PptxTemplateTheme.Default

    val pptxTemplatePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                readingTemplate = true
                val extracted = withContext(Dispatchers.IO) {
                    SlideDeckExporter.extractTemplateThemeFromUri(context, uri)
                }
                readingTemplate = false
                if (extracted != null) {
                    uploadedTheme = extracted
                    onNotify("Template \"${extracted.templateName}\" diterapkan (${extracted.fontFamily}).")
                } else {
                    onNotify("File bukan template .pptx yang valid atau ukurannya melebihi 12 MB.")
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("student_ppt_back_button")) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali", tint = InkPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("PPT Otomatis Mahasiswa", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = InkPrimary)
                    Text("Otomatis dari naskah + unggah template .pptx sendiri", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                }
            }
        }

        // Upload Template PPTX Card
        item {
            FrostedLightCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Slideshow, contentDescription = null, tint = AccentCobalt, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Template PowerPoint (.pptx)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkPrimary)
                            Text(
                                text = "Unggah template kampus agar warna & font slide otomatis mengikuti.",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                val custom = uploadedTheme
                if (custom != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfacePureWhite,
                        border = BorderStroke(1.dp, AccentCobalt.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(custom.headerBgHex, custom.accentHex, custom.slideBgHex).forEach { hex ->
                                    val c = remember(hex) {
                                        runCatching { Color(android.graphics.Color.parseColor("#$hex")) }
                                            .getOrDefault(AccentCobalt)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(1.dp, HairlineBorder, CircleShape)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = custom.templateName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Font: ${custom.fontFamily} · Tema aktif",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentCobalt
                                )
                            }
                            IconButton(
                                onClick = { uploadedTheme = null },
                                modifier = Modifier.testTag("student_clear_pptx_template_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus template", tint = InkSecondary)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                OutlinedButton(
                    onClick = {
                        pptxTemplatePicker.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                                "application/octet-stream"
                            )
                        )
                    },
                    enabled = !readingTemplate,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("student_upload_pptx_template_button")
                ) {
                    if (readingTemplate) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = InkPrimary)
                        Spacer(Modifier.size(8.dp))
                        Text("Membaca Template .pptx...", color = InkPrimary)
                    } else {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp), tint = InkPrimary)
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = if (custom == null) "Unggah Template PPT (.pptx)" else "Ganti Template PPT (.pptx)",
                            fontWeight = FontWeight.SemiBold,
                            color = InkPrimary
                        )
                    }
                }
            }
        }

        item {
            FrostedLightCard {
                Text("Pilih Naskah Sendiri", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkPrimary)
                Spacer(Modifier.height(6.dp))
                if (docs.isEmpty()) {
                    Text("Belum ada naskah Skripsi, Makalah, atau Jurnal di akun Anda. Buat naskah terlebih dahulu di Beranda.", style = MaterialTheme.typography.bodySmall, color = CoralAlert)
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        docs.forEach { doc ->
                            FilterChip(
                                selected = selectedDoc?.id == doc.id,
                                onClick = { selectedDoc = doc },
                                label = { Text(doc.title.take(28), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Tujuan Presentasi", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudentDeckPurpose.entries.forEach { p ->
                        FilterChip(
                            selected = purpose == p,
                            onClick = { purpose = p },
                            label = { Text(p.label, maxLines = 1) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Text(purpose.subtitle, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = deckTitle,
                    onValueChange = { deckTitle = it },
                    label = { Text("Judul Presentasi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val doc = selectedDoc
                        if (doc == null) {
                            onNotify("Pilih naskah Anda terlebih dahulu.")
                            return@Button
                        }
                        scope.launch {
                            busyAi = true
                            onGenerateFromDoc(doc, purpose)
                                .onSuccess { (title, list) ->
                                    if (deckTitle.isBlank()) deckTitle = title
                                    slides = list
                                    onNotify("${list.size} slide ${purpose.label} berhasil disusun!")
                                }
                                .onFailure { err ->
                                    onNotify(err.localizedMessage ?: "Gagal menyusun slide mahasiswa.")
                                }
                            busyAi = false
                        }
                    },
                    enabled = !busyAi && selectedDoc != null,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("student_generate_slides_button")
                ) {
                    if (busyAi) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.size(8.dp))
                        Text("Mengubah Naskah ke Slide...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Ubah Naskah Jadi Slide", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (slides.isNotEmpty()) {
            itemsIndexed(slides, key = { idx, _ -> idx }) { idx, slide ->
                EditableSlidePreviewCard(
                    index = idx,
                    slide = slide,
                    onUpdate = { updated ->
                        slides = slides.toMutableList().also { it[idx] = updated }
                    }
                )
            }

            item {
                FrostedLightCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onExportPptx(deckTitle.ifBlank { selectedDoc?.title.orEmpty() }, selectedDoc?.authorName.orEmpty(), slides, activeTheme) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("student_export_pptx_button")
                        ) {
                            Text(if (activeTheme.isCustom) ".PPTX (Template)" else ".PPTX", color = InkPrimary, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onExportPdf(deckTitle.ifBlank { selectedDoc?.title.orEmpty() }, selectedDoc?.authorName.orEmpty(), slides, activeTheme) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("student_export_pdf_button")
                        ) {
                            Text("PDF Slide", color = InkPrimary, maxLines = 1)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val deck = (existingDeck ?: StudentSlideDeck()).copy(
                                sourceDocId = selectedDoc?.id.orEmpty(),
                                sourceDocTitle = selectedDoc?.title.orEmpty(),
                                deckPurpose = purpose.name,
                                title = deckTitle.ifBlank { "${purpose.label}: ${selectedDoc?.title.orEmpty()}" }
                            )
                            onSaveStudentDeck(deck, slides)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_student_slides_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Simpan ke Koleksi Slide Saya", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(92.dp)) }
    }
}

@Composable
private fun EditableSlidePreviewCard(
    index: Int,
    slide: PresentationSlide,
    onUpdate: (PresentationSlide) -> Unit
) {
    var editing by remember { mutableStateOf(false) }
    var titleDraft by remember(slide) { mutableStateOf(slide.title) }
    var bulletsDraft by remember(slide) { mutableStateOf(slide.bullets.joinToString("\n")) }
    var notesDraft by remember(slide) { mutableStateOf(slide.speakerNotes) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfacePureWhite,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = "Slide ${index + 1} · ${slide.parsedLayout.label}",
                    containerColor = AccentCobaltSoft,
                    contentColor = AccentCobalt
                )
                IconButton(onClick = { editing = !editing }) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit slide ${index + 1}", tint = InkPrimary)
                }
            }

            if (!editing) {
                Text(slide.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkPrimary)
                slide.bullets.forEach { b ->
                    Text("• $b", style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                }
                if (slide.speakerNotes.isNotBlank()) {
                    Text("Catatan: ${slide.speakerNotes}", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                }
            } else {
                OutlinedTextField(
                    value = titleDraft,
                    onValueChange = { titleDraft = it },
                    label = { Text("Judul Slide") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bulletsDraft,
                    onValueChange = { bulletsDraft = it },
                    label = { Text("Poin Slide (1 baris per poin)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = { notesDraft = it },
                    label = { Text("Catatan Presenter") },
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onUpdate(
                            slide.copy(
                                title = titleDraft.trim().ifBlank { slide.title },
                                bullets = bulletsDraft.lines().map { it.trim() }.filter { it.isNotBlank() }.take(5),
                                speakerNotes = notesDraft.trim()
                            )
                        )
                        editing = false
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Simpan Perubahan Slide")
                }
            }
        }
    }
}
