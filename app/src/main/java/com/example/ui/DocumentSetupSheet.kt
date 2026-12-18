package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Image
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ai.ExtractedCoverMetadata
import com.example.data.model.AcademicDocument
import com.example.data.model.CampusTemplate
import com.example.data.model.CitationMode
import com.example.data.model.CitationStyle
import com.example.data.model.DocumentType
import com.example.data.model.LogoPosition
import com.example.export.ImportedTemplateResult
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkMutedTeal
import com.example.ui.theme.MintGlow
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark
import java.io.File

@Composable
fun DocumentSetupScreen(
    initialDocType: DocumentType,
    existingDoc: AcademicDocument?,
    isExtractingCover: Boolean,
    onExtractCover: (Uri, (ExtractedCoverMetadata) -> Unit) -> Unit,
    onImportTemplate: (Uri, String, (ImportedTemplateResult) -> Unit) -> Unit,
    onSaveLogo: (Uri, String, (String) -> Unit) -> Unit,
    onSubmit: (AcademicDocument) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var docType by remember(existingDoc, initialDocType) {
        mutableStateOf(existingDoc?.parsedDocType ?: initialDocType)
    }
    var title by remember(existingDoc) { mutableStateOf(existingDoc?.title.orEmpty()) }
    var subtitle by remember(existingDoc) { mutableStateOf(existingDoc?.subtitle.orEmpty()) }
    var courseName by remember(existingDoc) { mutableStateOf(existingDoc?.courseName.orEmpty()) }
    var authorName by remember(existingDoc) { mutableStateOf(existingDoc?.authorName.orEmpty()) }
    var nim by remember(existingDoc) { mutableStateOf(existingDoc?.nim.orEmpty()) }
    var lecturerName by remember(existingDoc) { mutableStateOf(existingDoc?.lecturerName.orEmpty()) }
    var studyProgram by remember(existingDoc) { mutableStateOf(existingDoc?.studyProgram.orEmpty()) }
    var faculty by remember(existingDoc) { mutableStateOf(existingDoc?.faculty.orEmpty()) }
    var campusName by remember(existingDoc) { mutableStateOf(existingDoc?.campusName.orEmpty()) }
    var year by remember(existingDoc) { mutableStateOf(existingDoc?.year ?: "2026") }

    var campusTemplate by remember(existingDoc) {
        mutableStateOf(
            existingDoc?.parsedCampusTemplate ?: if (docType == DocumentType.MAKALAH) CampusTemplate.STANDAR_MAKALAH else CampusTemplate.SN_DIKTI
        )
    }
    var citationStyle by remember(existingDoc) { mutableStateOf(existingDoc?.parsedCitationStyle ?: CitationStyle.APA7) }
    var citationMode by remember(existingDoc) { mutableStateOf(existingDoc?.parsedCitationMode ?: CitationMode.IN_TEXT) }
    var logoPosition by remember(existingDoc) { mutableStateOf(existingDoc?.parsedLogoPosition ?: LogoPosition.ABOVE_TITLE) }
    var logoSizeCm by remember(existingDoc) { mutableDoubleStateOf(existingDoc?.logoSizeCm ?: 3.2) }
    var logoLocalPath by remember(existingDoc) { mutableStateOf(existingDoc?.logoLocalPath) }
    var journalColumns by remember(existingDoc) { mutableIntStateOf((existingDoc?.journalColumns ?: 1L).toInt()) }
    var fontName by remember(existingDoc) { mutableStateOf(existingDoc?.fontName ?: "Times New Roman") }
    var fontSizePt by remember(existingDoc) { mutableIntStateOf((existingDoc?.fontSizePt ?: 12L).toInt()) }
    var lineSpacing by remember(existingDoc) { mutableDoubleStateOf(existingDoc?.lineSpacing ?: 1.5) }
    var marginTop by remember(existingDoc) { mutableDoubleStateOf(existingDoc?.marginTopCm ?: 4.0) }
    var marginLeft by remember(existingDoc) { mutableDoubleStateOf(existingDoc?.marginLeftCm ?: 3.0) }
    var marginRight by remember(existingDoc) { mutableDoubleStateOf(existingDoc?.marginRightCm ?: 3.0) }
    var marginBottom by remember(existingDoc) { mutableDoubleStateOf(existingDoc?.marginBottomCm ?: 3.0) }
    var customTemplateAttached by remember(existingDoc) { mutableStateOf(existingDoc?.customTemplateAttached ?: false) }
    var customTemplateName by remember(existingDoc) { mutableStateOf(existingDoc?.customTemplateName) }

    val applyExtractedCover: (ExtractedCoverMetadata) -> Unit = { meta ->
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

    val coverDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onExtractCover(uri, applyExtractedCover)
    }

    val coverPhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onExtractCover(uri, applyExtractedCover)
    }

    val logoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onSaveLogo(uri, existingDoc?.id ?: "draft") { savedPath ->
                logoLocalPath = savedPath
            }
        }
    }

    val templateDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onImportTemplate(uri, existingDoc?.id ?: "draft") { res ->
                customTemplateAttached = true
                customTemplateName = res.fileName
                fontName = res.style.fontName
                fontSizePt = res.style.fontSizePt
                lineSpacing = res.style.lineSpacing
                journalColumns = res.style.journalColumns
                marginTop = res.style.marginTopCm
                marginLeft = res.style.marginLeftCm
                marginRight = res.style.marginRightCm
                marginBottom = res.style.marginBottomCm
                campusTemplate = CampusTemplate.CUSTOM_TEMPLATE
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 760.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = TextOnDark)
                }
                Column {
                    Text(
                        text = if (existingDoc == null) "Buat ${docType.label} Baru" else "Pengaturan & Cover ${docType.label}",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextOnDark
                    )
                    Text(
                        text = docType.shortDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMutedOnDark
                    )
                }
            }

            if (existingDoc == null) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DocumentType.entries.forEach { t ->
                        FilterChip(
                            selected = docType == t,
                            onClick = {
                                docType = t
                                if (t == DocumentType.MAKALAH) {
                                    campusTemplate = CampusTemplate.STANDAR_MAKALAH
                                    marginTop = 4.0; marginLeft = 3.0; marginRight = 3.0; marginBottom = 3.0
                                }
                            },
                            label = { Text(t.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MintGlow,
                                selectedLabelColor = InkDarkTeal,
                                labelColor = TextOnDark
                            )
                        )
                    }
                }
            }

            // Cover Upload & Logo Upload Card (especially for Makalah & Skripsi)
            GlassDarkCard {
                Text(
                    text = if (docType == DocumentType.JURNAL) "Unggah Template Jurnal (.docx / .pdf / .txt)" else "Unggah Cover Otomatis & Logo Kampus",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextOnDark
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (docType == DocumentType.JURNAL) {
                        "Template .docx akan mempertahankan jenis/ukuran font, margin, kolom (1 atau 2 kolom), tabel, header, dan footer saat diekspor ke Word."
                    } else {
                        "Unggah cover (.docx, .pdf, atau foto) agar judul, mata kuliah, NIM, dosen, prodi, dan kampus terisi otomatis."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMutedOnDark
                )
                Spacer(Modifier.height(10.dp))

                if (docType != DocumentType.JURNAL) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                coverDocLauncher.launch(arrayOf(
                                    "application/pdf",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                    "text/plain"
                                ))
                            },
                            enabled = !isExtractingCover,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("File Cover (.docx/.pdf)")
                        }
                        OutlinedButton(
                            onClick = {
                                coverPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            enabled = !isExtractingCover,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Foto Cover")
                        }
                    }
                    if (isExtractingCover) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MintGlow, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Membaca metadata cover dengan AI...", style = MaterialTheme.typography.bodyMedium, color = MintGlow)
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = {
                                logoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (logoLocalPath == null) "Unggah Logo Kampus" else "Ganti Logo Kampus")
                        }
                        if (logoLocalPath != null) {
                            AsyncImage(
                                model = File(logoLocalPath!!),
                                contentDescription = "Pratinjau Logo Kampus",
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }

                    if (logoLocalPath != null) {
                        Spacer(Modifier.height(8.dp))
                        Text("Posisi Logo pada Halaman Cover:", style = MaterialTheme.typography.labelLarge, color = TextOnDark)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LogoPosition.entries.forEach { pos ->
                                FilterChip(
                                    selected = logoPosition == pos,
                                    onClick = { logoPosition = pos },
                                    label = { Text(pos.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MintGlow,
                                        selectedLabelColor = InkDarkTeal,
                                        labelColor = TextOnDark
                                    )
                                )
                            }
                        }
                        Text(
                            text = "Ukuran Logo: ${String.format("%.1f", logoSizeCm)} cm",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMutedOnDark
                        )
                        Slider(
                            value = logoSizeCm.toFloat(),
                            onValueChange = { logoSizeCm = it.toDouble() },
                            valueRange = 1.8f..5.0f,
                            colors = SliderDefaults.colors(thumbColor = MintGlow, activeTrackColor = MintGlow)
                        )
                    }
                }

                if (docType != DocumentType.MAKALAH) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            templateDocLauncher.launch(arrayOf(
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "application/pdf",
                                "text/plain"
                            ))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (customTemplateAttached && !customTemplateName.isNullOrBlank())
                                "Template Aktif: $customTemplateName"
                            else
                                "Unggah Template Kampus/Jurnal (.docx/.pdf/.txt)"
                        )
                    }
                }
            }

            // Metadata Form
            FrostedLightCard {
                Text("Identitas Dokumen & Sampul", style = MaterialTheme.typography.titleMedium, color = InkDarkTeal)
                Spacer(Modifier.height(10.dp))
                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = InkDarkTeal,
                    unfocusedTextColor = InkDarkTeal,
                    focusedBorderColor = DockActivePill,
                    unfocusedBorderColor = InkMutedTeal.copy(alpha = 0.5f),
                    focusedLabelColor = DockActivePill,
                    unfocusedLabelColor = InkMutedTeal
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul Naskah *") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("doc_title_input")
                    )
                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it },
                        label = { Text("Subjudul (Opsional)") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (docType == DocumentType.MAKALAH) {
                        OutlinedTextField(
                            value = courseName,
                            onValueChange = { courseName = it },
                            label = { Text("Mata Kuliah") },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = lecturerName,
                            onValueChange = { lecturerName = it },
                            label = { Text("Dosen Pengampu") },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = authorName,
                            onValueChange = { authorName = it },
                            label = { Text("Nama Mahasiswa") },
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = nim,
                            onValueChange = { nim = it },
                            label = { Text("NIM") },
                            colors = fieldColors,
                            modifier = Modifier.weight(0.75f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = studyProgram,
                            onValueChange = { studyProgram = it },
                            label = { Text("Program Studi") },
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = faculty,
                            onValueChange = { faculty = it },
                            label = { Text("Fakultas") },
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = campusName,
                            onValueChange = { campusName = it },
                            label = { Text("Universitas / Kampus") },
                            colors = fieldColors,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = year,
                            onValueChange = { year = it },
                            label = { Text("Tahun") },
                            colors = fieldColors,
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                }
            }

            // Academic Layout, Campus Presets & Citation Settings
            FrostedLightCard {
                Text("Standar Tata Letak & Sitasi", style = MaterialTheme.typography.titleMedium, color = InkDarkTeal)
                Spacer(Modifier.height(8.dp))

                if (docType == DocumentType.SKRIPSI) {
                    Text("Pedoman Kampus Nasional:", style = MaterialTheme.typography.labelLarge, color = InkDarkTeal)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            CampusTemplate.SN_DIKTI,
                            CampusTemplate.UI,
                            CampusTemplate.UGM,
                            CampusTemplate.ITB,
                            CampusTemplate.UB,
                            CampusTemplate.IPB
                        ).forEach { tpl ->
                            FilterChip(
                                selected = campusTemplate == tpl,
                                onClick = {
                                    campusTemplate = tpl
                                    fontName = tpl.fontName
                                    fontSizePt = tpl.fontSizePt
                                    lineSpacing = tpl.lineSpacing
                                    marginTop = tpl.topCm
                                    marginLeft = tpl.leftCm
                                    marginRight = tpl.rightCm
                                    marginBottom = tpl.bottomCm
                                },
                                label = { Text(tpl.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                if (docType == DocumentType.JURNAL) {
                    Text("Tata Letak Kolom Artikel Jurnal:", style = MaterialTheme.typography.labelLarge, color = InkDarkTeal)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2).forEach { cols ->
                            FilterChip(
                                selected = journalColumns == cols,
                                onClick = { journalColumns = cols },
                                label = { Text("$cols Kolom") }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                Text("Gaya Sitasi & Daftar Pustaka:", style = MaterialTheme.typography.labelLarge, color = InkDarkTeal)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CitationStyle.entries.forEach { st ->
                        FilterChip(
                            selected = citationStyle == st,
                            onClick = { citationStyle = st },
                            label = { Text(st.label) }
                        )
                    }
                }

                Text("Mode Penulisan Sitasi:", style = MaterialTheme.typography.labelLarge, color = InkDarkTeal)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CitationMode.entries.forEach { md ->
                        FilterChip(
                            selected = citationMode == md,
                            onClick = { citationMode = md },
                            label = { Text(md.label) }
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Format Halaman: A4 • Margin ${marginTop.toInt()}-${marginLeft.toInt()}-${marginRight.toInt()}-${marginBottom.toInt()} cm • $fontName ${fontSizePt}pt • Spasi $lineSpacing",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkMutedTeal
                )
            }

            Button(
                onClick = {
                    val finalTitle = title.trim().ifBlank { "${docType.label} Akademik" }
                    val newOrUpdated = (existingDoc ?: AcademicDocument()).copy(
                        docType = docType.name,
                        title = finalTitle,
                        subtitle = subtitle.trim(),
                        courseName = courseName.trim(),
                        authorName = authorName.trim(),
                        nim = nim.trim(),
                        lecturerName = lecturerName.trim(),
                        studyProgram = studyProgram.trim(),
                        faculty = faculty.trim(),
                        campusName = campusName.trim(),
                        year = year.trim().ifBlank { "2026" },
                        campusTemplate = campusTemplate.name,
                        citationStyle = citationStyle.name,
                        citationMode = citationMode.name,
                        logoPosition = logoPosition.name,
                        logoSizeCm = logoSizeCm,
                        journalColumns = journalColumns.toLong(),
                        fontName = fontName,
                        fontSizePt = fontSizePt.toLong(),
                        lineSpacing = lineSpacing,
                        marginTopCm = marginTop,
                        marginLeftCm = marginLeft,
                        marginRightCm = marginRight,
                        marginBottomCm = marginBottom,
                        customTemplateAttached = customTemplateAttached,
                        customTemplateName = customTemplateName,
                        logoLocalPath = logoLocalPath
                    )
                    onSubmit(newOrUpdated)
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = MintGlow, contentColor = InkDarkTeal),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_document_setup_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (existingDoc == null) "Buat ${docType.label} Sekarang" else "Simpan Pengaturan Dokumen",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(90.dp))
        }
    }
}
