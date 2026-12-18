package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ai.ExtractedCoverMetadata
import com.example.data.model.AcademicDocument
import com.example.data.model.DefaultTemplates
import com.example.data.model.DocumentType
import com.example.data.model.LogoPosition
import com.example.export.ImportedTemplateResult
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark

@Composable
fun DocumentSetupScreen(
    initialDocType: DocumentType,
    existingDoc: AcademicDocument?,
    isExtractingCover: Boolean,
    onExtractCover: (Uri, (ExtractedCoverMetadata) -> Unit) -> Unit,
    onImportTemplate: (Uri, String, (ImportedTemplateResult) -> Unit) -> Unit,
    onSaveLogo: (Uri, String, (String) -> Unit) -> Unit,
    onSubmit: (AcademicDocument) -> Unit,
    onCancel: () -> Unit
) {
    val docType = existingDoc?.parsedDocType ?: initialDocType
    var title by remember { mutableStateOf(existingDoc?.title.orEmpty()) }
    var courseName by remember { mutableStateOf(existingDoc?.courseName.orEmpty()) }
    var authorName by remember { mutableStateOf(existingDoc?.authorName.orEmpty()) }
    var nim by remember { mutableStateOf(existingDoc?.nim.orEmpty()) }
    var lecturerName by remember { mutableStateOf(existingDoc?.lecturerName.orEmpty()) }
    var studyProgram by remember { mutableStateOf(existingDoc?.studyProgram.orEmpty()) }
    var faculty by remember { mutableStateOf(existingDoc?.faculty.orEmpty()) }
    var campusName by remember { mutableStateOf(existingDoc?.campusName.orEmpty()) }
    var year by remember { mutableStateOf(existingDoc?.year.orEmpty().ifBlank { "2026" }) }
    var campusTemplate by remember { mutableStateOf(existingDoc?.campusTemplate.orEmpty().ifBlank { "SN-Dikti" }) }
    var logoPosition by remember { mutableStateOf(existingDoc?.parsedLogoPosition ?: LogoPosition.ABOVE_TITLE) }
    var logoSizeCm by remember { mutableDoubleStateOf(existingDoc?.logoSizeCm ?: 3.0) }
    var logoLocalPath by remember { mutableStateOf(existingDoc?.logoLocalPath.orEmpty()) }
    var customTemplateAttached by remember { mutableStateOf(existingDoc?.customTemplateAttached ?: false) }
    var customTemplateName by remember { mutableStateOf(existingDoc?.customTemplateName.orEmpty()) }
    var journalColumns by remember { mutableLongStateOf(existingDoc?.journalColumns ?: 1L) }

    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onExtractCover(uri) { meta ->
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
            onSaveLogo(uri, existingDoc?.id ?: "new_${System.currentTimeMillis()}") { path ->
                logoLocalPath = path
            }
        }
    }

    val templatePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onImportTemplate(uri, existingDoc?.id ?: "tpl_${System.currentTimeMillis()}") { res ->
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
                text = if (existingDoc == null) "Buat ${docType.label}" else "Pengaturan ${docType.label}",
                style = MaterialTheme.typography.headlineMedium,
                color = TextOnDark
            )
            Text(text = docType.description, style = MaterialTheme.typography.bodySmall, color = TextMutedOnDark)
        }

        item {
            GlassDarkCard {
                Text("Unggah Cover / Logo / Template", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (docType == DocumentType.MAKALAH || docType == DocumentType.SKRIPSI) {
                        OutlinedButton(
                            onClick = { coverPicker.launch(arrayOf("image/*", "application/pdf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isExtractingCover) CircularProgressIndicator(strokeWidth = 2.dp)
                            else Text("Baca Cover")
                        }
                        OutlinedButton(
                            onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (logoLocalPath.isNotBlank()) "Ganti Logo" else "Logo Kampus")
                        }
                    }
                }
                if (docType != DocumentType.MAKALAH) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { templatePicker.launch(arrayOf("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "text/plain", "application/pdf")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (customTemplateAttached) "Template: $customTemplateName" else "Unggah Template (.docx / .pdf / .txt)")
                    }
                }
                if (docType == DocumentType.JURNAL) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = journalColumns == 1L, onClick = { journalColumns = 1L }, label = { Text("1 Kolom") })
                        FilterChip(selected = journalColumns == 2L, onClick = { journalColumns = 2L }, label = { Text("2 Kolom") })
                    }
                }
            }
        }

        item {
            FrostedLightCard {
                SetupField("Judul Naskah *", title) { title = it }
                if (docType == DocumentType.MAKALAH) {
                    SetupField("Mata Kuliah", courseName) { courseName = it }
                    SetupField("Dosen Pengampu", lecturerName) { lecturerName = it }
                }
                SetupField("Nama Mahasiswa / Penulis", authorName) { authorName = it }
                SetupField("NIM", nim) { nim = it }
                SetupField("Program Studi", studyProgram) { studyProgram = it }
                SetupField("Fakultas", faculty) { faculty = it }
                SetupField("Kampus / Universitas", campusName) { campusName = it }
                SetupField("Tahun", year) { year = it }

                if (docType == DocumentType.MAKALAH || docType == DocumentType.SKRIPSI) {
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

                if (docType == DocumentType.SKRIPSI) {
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

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("Batal", color = InkDarkTeal)
                    }
                    Button(
                        onClick = {
                            val preset = DefaultTemplates.campusPresets.firstOrNull { it.id == campusTemplate }
                                ?: DefaultTemplates.campusPresets.first()
                            val doc = (existingDoc ?: AcademicDocument()).copy(
                                docType = docType.name,
                                title = title.ifBlank { "Naskah ${docType.shortLabel}" },
                                courseName = courseName,
                                authorName = authorName,
                                nim = nim,
                                lecturerName = lecturerName,
                                studyProgram = studyProgram,
                                faculty = faculty,
                                campusName = campusName,
                                year = year,
                                campusTemplate = preset.id,
                                logoPosition = logoPosition.name,
                                logoSizeCm = logoSizeCm,
                                logoLocalPath = logoLocalPath,
                                journalColumns = journalColumns,
                                customTemplateAttached = customTemplateAttached,
                                customTemplateName = customTemplateName,
                                marginTopCm = preset.marginTopCm,
                                marginLeftCm = preset.marginLeftCm,
                                marginRightCm = preset.marginRightCm,
                                marginBottomCm = preset.marginBottomCm,
                                fontName = preset.fontName,
                                fontSizePt = preset.fontSizePt,
                                lineSpacing = preset.lineSpacing,
                                targetWords = existingDoc?.targetWords ?: DefaultTemplates.defaultTargetWords(docType)
                            )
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
