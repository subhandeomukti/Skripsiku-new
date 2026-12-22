package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.firebase.UserActivityLog
import com.example.data.model.AcademicDocument
import com.example.data.model.DocumentSection
import com.example.ui.theme.AccentCobalt
import com.example.ui.theme.AccentCobaltSoft
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralInk
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineBorderStrong
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintGlow
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PillSurfaceNeutral
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfacePureWhite

@Composable
fun AdminUserDocumentsScreen(
    userLog: UserActivityLog,
    documents: List<AcademicDocument>,
    isLoading: Boolean,
    inspectedDoc: AcademicDocument? = null,
    inspectedSections: List<DocumentSection> = emptyList(),
    isLoadingSections: Boolean = false,
    isSaving: Boolean = false,
    errorMessage: String? = null,
    onSelectDocForEdit: (AcademicDocument) -> Unit = {},
    onCloseDocEditor: () -> Unit = {},
    onSaveDocMetadata: (String, AcademicDocument) -> Unit = { _, _ -> },
    onSaveSection: (String, String, String, String, String, Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteDocument: (String, String) -> Unit,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var pendingDeleteDoc by remember { mutableStateOf<AcademicDocument?>(null) }
    var quickEditMetaDoc by remember { mutableStateOf<AcademicDocument?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ObsidianBlack,
        unfocusedBorderColor = HairlineBorderStrong,
        focusedLabelColor = ObsidianBlack,
        unfocusedLabelColor = InkSecondary,
        focusedTextColor = InkPrimary,
        unfocusedTextColor = InkPrimary,
        cursorColor = ObsidianBlack
    )

    if (inspectedDoc != null) {
        BackHandler { onCloseDocEditor() }
        AdminUserDocumentDetailEditor(
            userLog = userLog,
            doc = inspectedDoc,
            sections = inspectedSections,
            isLoadingSections = isLoadingSections,
            isSaving = isSaving,
            errorMessage = errorMessage,
            fieldColors = fieldColors,
            onSaveMetadata = { updated -> onSaveDocMetadata(userLog.userId, updated) },
            onSaveSection = { secId, secTitle, content, completed ->
                onSaveSection(userLog.userId, inspectedDoc.id, secId, secTitle, content, completed)
            },
            onDeleteDocument = { pendingDeleteDoc = inspectedDoc },
            onBack = onCloseDocEditor
        )
    } else {
        BackHandler { onBack() }

        val filteredDocs = remember(documents, searchQuery) {
            val q = searchQuery.trim().lowercase()
            if (q.isBlank()) documents
            else documents.filter {
                it.title.lowercase().contains(q) ||
                    it.courseName.lowercase().contains(q) ||
                    it.authorName.lowercase().contains(q) ||
                    it.campusName.lowercase().contains(q) ||
                    it.campusTemplate.lowercase().contains(q)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("admin_user_docs_screen"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_user_docs_back")) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali", tint = InkPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kelola Naskah Pengguna",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${userLog.email.ifBlank { userLog.displayName }} · ${documents.size} naskah",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = MintGlow, modifier = Modifier.size(24.dp))
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                item {
                    Surface(
                        color = Color(0xFFFEE2E2),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CoralInk, modifier = Modifier.size(18.dp))
                            Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = CoralInk)
                        }
                    }
                }
            }

            item {
                GlassDarkCard {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = InkSecondary)
                        },
                        placeholder = { Text("Cari judul naskah, penulis, kampus, template…") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("admin_doc_search_input")
                    )
                }
            }

            if (isLoading && filteredDocs.isEmpty()) {
                item {
                    GlassDarkCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LinearProgressIndicator(
                                color = ObsidianBlack,
                                trackColor = PillSurfaceNeutral,
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape)
                            )
                            Text(
                                text = "Memuat daftar naskah pengguna dari Cloud Firestore...",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                }
            } else if (filteredDocs.isEmpty()) {
                item {
                    GlassDarkCard {
                        Text(
                            text = if (documents.isEmpty()) "Pengguna ini belum memiliki naskah dokumen." else "Tidak ada naskah yang cocok dengan kata kunci \"$searchQuery\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                }
            } else {
                items(filteredDocs, key = { it.id }) { doc ->
                    Surface(
                        color = SurfacePureWhite,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth().testTag("admin_doc_item_${doc.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(
                                        text = doc.docType,
                                        containerColor = ObsidianBlack,
                                        contentColor = Color.White
                                    )
                                    if (doc.campusTemplate.isNotBlank()) {
                                        StatusPill(
                                            text = doc.campusTemplate,
                                            containerColor = PillSurfaceNeutral,
                                            contentColor = InkPrimary
                                        )
                                    }
                                }
                                StatusPill(
                                    text = "${doc.wordCount} kata",
                                    containerColor = AccentCobaltSoft,
                                    contentColor = AccentCobalt
                                )
                            }
                            Text(
                                text = doc.title.ifBlank { "Naskah Tanpa Judul" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Penulis: ${doc.authorName.ifBlank { userLog.displayName.ifBlank { "-" } }} · Kampus: ${doc.campusName.ifBlank { "-" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Progres: ${doc.completedSections}/${doc.sectionCount} bagian · Status: ${doc.status}",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { quickEditMetaDoc = doc },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, HairlineBorderStrong),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.height(48.dp).testTag("admin_quick_edit_title_${doc.id}")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Edit Judul", color = InkPrimary, maxLines = 1, fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = { onSelectDocForEdit(doc) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("admin_edit_doc_${doc.id}")
                                ) {
                                    Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Edit Isi Bab", maxLines = 1, fontWeight = FontWeight.Bold)
                                }
                                IconButton(
                                    onClick = { pendingDeleteDoc = doc },
                                    modifier = Modifier.testTag("admin_delete_doc_${doc.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus dokumen",
                                        tint = CoralAlert,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val quickDoc = quickEditMetaDoc
    if (quickDoc != null) {
        var titleDraft by remember(quickDoc.id) { mutableStateOf(quickDoc.title) }
        var authorDraft by remember(quickDoc.id) { mutableStateOf(quickDoc.authorName) }
        var campusDraft by remember(quickDoc.id) { mutableStateOf(quickDoc.campusName) }
        var prodiDraft by remember(quickDoc.id) { mutableStateOf(quickDoc.studyProgram) }
        var yearDraft by remember(quickDoc.id) { mutableStateOf(quickDoc.year) }

        AlertDialog(
            onDismissRequest = { if (!isSaving) quickEditMetaDoc = null },
            title = { Text("Edit Judul & Identitas Naskah", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it },
                        label = { Text("Judul Naskah") },
                        minLines = 2,
                        maxLines = 4,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("admin_dialog_title_input")
                    )
                    OutlinedTextField(
                        value = authorDraft,
                        onValueChange = { authorDraft = it },
                        label = { Text("Nama Penulis") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = prodiDraft,
                        onValueChange = { prodiDraft = it },
                        label = { Text("Program Studi") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = campusDraft,
                        onValueChange = { campusDraft = it },
                        label = { Text("Institusi / Kampus") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = yearDraft,
                        onValueChange = { yearDraft = it },
                        label = { Text("Tahun") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveDocMetadata(
                            userLog.userId,
                            quickDoc.copy(
                                title = titleDraft.trim().ifBlank { quickDoc.title },
                                authorName = authorDraft.trim(),
                                campusName = campusDraft.trim(),
                                studyProgram = prodiDraft.trim(),
                                year = yearDraft.trim().ifBlank { quickDoc.year }
                            )
                        )
                        quickEditMetaDoc = null
                    },
                    enabled = !isSaving && titleDraft.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                    modifier = Modifier.height(48.dp).testTag("admin_dialog_save_title_button")
                ) {
                    Text("Simpan Judul", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { quickEditMetaDoc = null },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Batal", color = InkPrimary)
                }
            }
        )
    }

    val targetDel = pendingDeleteDoc
    if (targetDel != null) {
        AlertDialog(
            onDismissRequest = { if (!isSaving) pendingDeleteDoc = null },
            title = { Text("Hapus Naskah Ini?") },
            text = { Text("Naskah \"${targetDel.title}\" milik ${userLog.email} akan dihapus permanen beserta seluruh bab dan referensinya.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDocument(userLog.userId, targetDel.id)
                        pendingDeleteDoc = null
                    },
                    modifier = Modifier.height(48.dp).testTag("confirm_admin_delete_doc")
                ) {
                    Text("Hapus Permanen", color = CoralAlert, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteDoc = null },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Batal", color = InkPrimary)
                }
            }
        )
    }
}

@Composable
private fun AdminUserDocumentDetailEditor(
    userLog: UserActivityLog,
    doc: AcademicDocument,
    sections: List<DocumentSection>,
    isLoadingSections: Boolean,
    isSaving: Boolean,
    errorMessage: String?,
    fieldColors: androidx.compose.material3.TextFieldColors,
    onSaveMetadata: (AcademicDocument) -> Unit,
    onSaveSection: (String, String, String, Boolean) -> Unit,
    onDeleteDocument: () -> Unit,
    onBack: () -> Unit
) {
    var titleDraft by remember(doc.id, doc.title) { mutableStateOf(doc.title) }
    var authorDraft by remember(doc.id, doc.authorName) { mutableStateOf(doc.authorName) }
    var campusDraft by remember(doc.id, doc.campusName) { mutableStateOf(doc.campusName) }
    var prodiDraft by remember(doc.id, doc.studyProgram) { mutableStateOf(doc.studyProgram) }
    var yearDraft by remember(doc.id, doc.year) { mutableStateOf(doc.year) }
    var statusDraft by remember(doc.id, doc.status) { mutableStateOf(doc.status) }

    var activeSectionId by remember(doc.id, sections.size) {
        mutableStateOf(sections.firstOrNull()?.id.orEmpty())
    }
    val activeSection = remember(sections, activeSectionId) {
        sections.firstOrNull { it.id == activeSectionId } ?: sections.firstOrNull()
    }
    var sectionTitleDraft by remember(activeSection?.id, activeSection?.sectionTitle) {
        mutableStateOf(activeSection?.sectionTitle.orEmpty())
    }
    var sectionContentDraft by remember(activeSection?.id, activeSection?.content) {
        mutableStateOf(activeSection?.content.orEmpty())
    }
    var sectionCompletedDraft by remember(activeSection?.id, activeSection?.completed) {
        mutableStateOf(activeSection?.completed ?: false)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("admin_user_doc_editor_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_doc_editor_back")) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali ke daftar naskah", tint = InkPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Editor Admin · ${doc.docType}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${userLog.email.ifBlank { userLog.displayName }} · ${doc.wordCount} kata",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDeleteDocument,
                    modifier = Modifier.testTag("admin_editor_delete_doc")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus naskah", tint = CoralAlert)
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            item {
                Surface(
                    color = Color(0xFFFEE2E2),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CoralInk, modifier = Modifier.size(18.dp))
                        Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = CoralInk)
                    }
                }
            }
        }

        item {
            GlassDarkCard {
                Text(
                    text = "Judul & Identitas Naskah",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = titleDraft,
                    onValueChange = { titleDraft = it },
                    label = { Text("Judul Naskah *") },
                    minLines = 2,
                    maxLines = 4,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("admin_editor_title_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = authorDraft,
                        onValueChange = { authorDraft = it },
                        label = { Text("Penulis") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = yearDraft,
                        onValueChange = { yearDraft = it },
                        label = { Text("Tahun") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(0.55f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = prodiDraft,
                        onValueChange = { prodiDraft = it },
                        label = { Text("Program Studi") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = campusDraft,
                        onValueChange = { campusDraft = it },
                        label = { Text("Kampus / Institusi") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text("Status Naskah", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("DRAFT", "REVIEW", "COMPLETED").forEach { st ->
                        FilterChip(
                            selected = statusDraft == st,
                            onClick = { statusDraft = st },
                            label = { Text(st, maxLines = 1) },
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
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        onSaveMetadata(
                            doc.copy(
                                title = titleDraft.trim().ifBlank { doc.title },
                                authorName = authorDraft.trim(),
                                campusName = campusDraft.trim(),
                                studyProgram = prodiDraft.trim(),
                                year = yearDraft.trim().ifBlank { doc.year },
                                status = statusDraft
                            )
                        )
                    },
                    enabled = !isSaving && titleDraft.trim().isNotEmpty(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_save_metadata_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.size(8.dp))
                    } else {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                    }
                    Text("Simpan Judul & Identitas", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            GlassDarkCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daftar Bab & Subbab (${sections.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    if (isLoadingSections) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ObsidianBlack)
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (sections.isEmpty()) {
                    Text(
                        text = if (isLoadingSections) "Memuat bab naskah..." else "Dokumen ini belum memiliki bab.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        sections.forEach { sec ->
                            val isSelected = sec.id == activeSection?.id
                            Surface(
                                onClick = { activeSectionId = sec.id },
                                color = if (isSelected) ObsidianBlack else PillSurfaceNeutral,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (isSelected) ObsidianBlack else HairlineBorder),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_sec_chip_${sec.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sec.sectionTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) Color.White else InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${sec.chapterGroup} · ${sec.wordCount} kata",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) Color.White.copy(alpha = 0.78f) else InkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (sec.completed) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Selesai",
                                            tint = if (isSelected) SuccessGreenSoft else SuccessGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (activeSection != null) {
            item {
                GlassDarkCard {
                    Text(
                        text = "Edit Isi Bab Aktif",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    Text(
                        text = "${activeSection.chapterGroup} · Perkiraan ${sectionContentDraft.trim().split(Regex("\\s+")).count { it.isNotBlank() }} kata",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                        modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = sectionTitleDraft,
                        onValueChange = { sectionTitleDraft = it },
                        label = { Text("Judul Bab / Subbab") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("admin_section_title_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = sectionContentDraft,
                        onValueChange = { sectionContentDraft = it },
                        label = { Text("Isi Naskah Bab") },
                        minLines = 8,
                        maxLines = 18,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("admin_section_content_input")
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = sectionCompletedDraft,
                            onCheckedChange = { sectionCompletedDraft = it },
                            colors = CheckboxDefaults.colors(checkedColor = ObsidianBlack),
                            modifier = Modifier.testTag("admin_section_completed_checkbox")
                        )
                        Text(
                            text = "Tandai bagian ini selesai",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            onSaveSection(
                                activeSection.id,
                                sectionTitleDraft.trim().ifBlank { activeSection.sectionTitle },
                                sectionContentDraft,
                                sectionCompletedDraft
                            )
                        },
                        enabled = !isSaving,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCobalt, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_save_section_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Simpan Perubahan Bab", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
