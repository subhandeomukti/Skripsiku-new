package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LibraryTemplateItem
import com.example.data.model.ReportProblemType
import com.example.data.model.ReportStatus
import com.example.data.model.ReportSubmissionType
import com.example.data.model.TemplateCategory
import com.example.data.model.TemplateReportItem
import com.example.export.FileImportHelper
import com.example.ui.theme.AccentCobalt
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkMutedTeal
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.MintGlow
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfacePureWhite
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark
import kotlinx.coroutines.launch

private enum class ReportTab(val label: String) {
    USULAN("Usulkan Baru"),
    MASALAH("Laporkan Masalah"),
    RIWAYAT("Riwayat Saya")
}

@Composable
fun TemplateReportScreen(
    templates: List<LibraryTemplateItem>,
    myReports: List<TemplateReportItem>,
    initialTargetTemplate: LibraryTemplateItem?,
    onCheckWithAi: suspend (
        submissionTypeLabel: String,
        templateName: String,
        institution: String,
        categoryLabel: String,
        description: String,
        detail: String,
        hasAttachment: Boolean
    ) -> Result<String>,
    onSubmitReport: suspend (
        report: TemplateReportItem,
        attachmentUri: Uri?,
        screenshotUri: Uri?,
        onProgress: (Float) -> Unit
    ) -> Result<String>,
    onResubmitRevision: suspend (
        reportId: String,
        templateName: String,
        institution: String,
        description: String,
        reasonOrDetail: String
    ) -> Result<Unit>,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()

    var activeTab by remember(initialTargetTemplate) {
        mutableStateOf(if (initialTargetTemplate != null) ReportTab.MASALAH else ReportTab.USULAN)
    }

    // Usulan template baru fields
    var propName by remember { mutableStateOf("") }
    var propInstitution by remember { mutableStateOf("") }
    var propCategory by remember { mutableStateOf(TemplateCategory.MAKALAH) }
    var propDescription by remember { mutableStateOf("") }
    var propReason by remember { mutableStateOf("") }
    var propFileUri by remember { mutableStateOf<Uri?>(null) }
    var propFileName by remember { mutableStateOf("") }
    var propImageUri by remember { mutableStateOf<Uri?>(null) }
    var propImageName by remember { mutableStateOf("") }

    // Laporkan masalah template fields
    var selectedTemplate by remember(initialTargetTemplate) {
        mutableStateOf(initialTargetTemplate ?: templates.firstOrNull())
    }
    var problemType by remember { mutableStateOf(ReportProblemType.FORMAT_TIDAK_SESUAI) }
    var issueDetail by remember { mutableStateOf("") }
    var issueScreenshotUri by remember { mutableStateOf<Uri?>(null) }
    var issueScreenshotName by remember { mutableStateOf("") }

    // AI completeness helper & submission state
    var isCheckingAi by remember { mutableStateOf(false) }
    var aiFeedback by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var uploadProgress by remember { mutableFloatStateOf(0f) }

    // Revision dialog
    var revisingReport by remember { mutableStateOf<TemplateReportItem?>(null) }
    var revName by remember { mutableStateOf("") }
    var revInst by remember { mutableStateOf("") }
    var revDesc by remember { mutableStateOf("") }
    var revDetail by remember { mutableStateOf("") }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            propFileUri = uri
            propFileName = FileImportHelper.queryDisplayName(context, uri).ifBlank { "template_baru.pdf" }
        }
    }
    val propImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            propImageUri = uri
            propImageName = FileImportHelper.queryDisplayName(context, uri).ifBlank { "pratinjau.jpg" }
        }
    }
    val issueScreenshotPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            issueScreenshotUri = uri
            issueScreenshotName = FileImportHelper.queryDisplayName(context, uri).ifBlank { "screenshot.jpg" }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("report_back_button")) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali", tint = TextOnDark)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Report & Usulan Template",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextOnDark
                    )
                    Text(
                        text = "Semua pengajuan diverifikasi admin sebelum dipublikasikan",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedOnDark
                    )
                }
                Icon(Icons.Rounded.Flag, contentDescription = null, tint = MintGlow, modifier = Modifier.size(26.dp))
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportTab.entries.forEach { tab ->
                    val label = if (tab == ReportTab.RIWAYAT && myReports.isNotEmpty()) {
                        "${tab.label} (${myReports.size})"
                    } else tab.label
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = {
                            activeTab = tab
                            aiFeedback = ""
                        },
                        label = { Text(label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ObsidianBlack,
                            selectedLabelColor = Color.White,
                            containerColor = SurfacePureWhite,
                            labelColor = InkPrimary
                        ),
                        modifier = Modifier.height(48.dp).testTag("report_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        when (activeTab) {
            ReportTab.USULAN -> {
                item {
                    FrostedLightCard {
                        Text(
                            text = "Usulkan Template Baru",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkDarkTeal
                        )
                        Text(
                            text = "Bagikan pedoman makalah, jurnal, atau skripsi kampusmu untuk ditinjau admin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMutedTeal
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = propName,
                            onValueChange = { propName = it },
                            label = { Text("Nama template *") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("report_prop_name_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = propInstitution,
                            onValueChange = { propInstitution = it },
                            label = { Text("Asal institusi / kampus *") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("report_prop_inst_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("Kategori Dokumen", style = MaterialTheme.typography.labelLarge, color = InkDarkTeal)
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TemplateCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = propCategory == cat,
                                    onClick = { propCategory = cat },
                                    label = { Text(cat.shortLabel, maxLines = 1) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = propDescription,
                            onValueChange = { propDescription = it },
                            label = { Text("Deskripsi singkat format template *") },
                            placeholder = { Text("Contoh: margin, font, spasi, susunan BAB, gaya sitasi...") },
                            minLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("report_prop_desc_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = propReason,
                            onValueChange = { propReason = it },
                            label = { Text("Alasan / catatan tambahan") },
                            minLines = 2,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    docPicker.launch(
                                        arrayOf(
                                            "application/pdf",
                                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                            "application/msword"
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("report_pick_file_button")
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp), tint = InkDarkTeal)
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    text = if (propFileName.isBlank()) "PDF / DOCX" else propFileName.take(14),
                                    color = InkDarkTeal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    propImagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("report_pick_image_button")
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp), tint = InkDarkTeal)
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    text = if (propImageName.isBlank()) "Gambar (Opsional)" else propImageName.take(12),
                                    color = InkDarkTeal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (propFileUri != null || propImageUri != null) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (propFileUri != null) {
                                    AttachmentRemovableChip(propFileName) {
                                        propFileUri = null
                                        propFileName = ""
                                    }
                                }
                                if (propImageUri != null) {
                                    AttachmentRemovableChip(propImageName) {
                                        propImageUri = null
                                        propImageName = ""
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    isCheckingAi = true
                                    onCheckWithAi(
                                        ReportSubmissionType.USULAN_TEMPLATE.label,
                                        propName,
                                        propInstitution,
                                        propCategory.label,
                                        propDescription,
                                        propReason,
                                        propFileUri != null || propImageUri != null
                                    ).onSuccess { msg ->
                                        aiFeedback = msg
                                    }.onFailure { err ->
                                        onNotify(err.localizedMessage ?: "Gagal menjalankan pemeriksaan AI.")
                                    }
                                    isCheckingAi = false
                                }
                            },
                            enabled = !isCheckingAi && !isSubmitting,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("report_ai_check_button")
                        ) {
                            if (isCheckingAi) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = InkDarkTeal)
                                Spacer(Modifier.size(8.dp))
                                Text("Memeriksa dengan AI...", color = InkDarkTeal)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = DockActivePill, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Cek Kelengkapan dengan AI", color = InkDarkTeal)
                            }
                        }

                        if (aiFeedback.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = Color(0xFFE0F2FE),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF7DD3FC)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Saran Awal SkripsiKu AI", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = InkDarkTeal)
                                    Spacer(Modifier.height(4.dp))
                                    Text(aiFeedback, style = MaterialTheme.typography.bodySmall, color = Color(0xFF0F172A))
                                }
                            }
                        }

                        if (isSubmitting) {
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { uploadProgress.coerceIn(0f, 1f) },
                                color = DockActivePill,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                            )
                            Text("Mengirim pengajuan... ${(uploadProgress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = InkMutedTeal)
                        }

                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (propName.isBlank() || propInstitution.isBlank() || propDescription.isBlank()) {
                                    onNotify("Lengkapi nama template, institusi, dan deskripsi terlebih dahulu.")
                                    return@Button
                                }
                                scope.launch {
                                    isSubmitting = true
                                    uploadProgress = 0.08f
                                    val draft = TemplateReportItem(
                                        submissionType = ReportSubmissionType.USULAN_TEMPLATE.name,
                                        templateName = propName.trim(),
                                        institution = propInstitution.trim(),
                                        category = propCategory.name,
                                        description = propDescription.trim(),
                                        reasonOrDetail = propReason.trim(),
                                        aiHint = aiFeedback.take(1400)
                                    )
                                    onSubmitReport(draft, propFileUri, propImageUri) { p ->
                                        uploadProgress = p
                                    }.onSuccess {
                                        propName = ""
                                        propInstitution = ""
                                        propDescription = ""
                                        propReason = ""
                                        propFileUri = null
                                        propFileName = ""
                                        propImageUri = null
                                        propImageName = ""
                                        aiFeedback = ""
                                        activeTab = ReportTab.RIWAYAT
                                        onNotify("Usulan template dikirim & menunggu pemeriksaan admin.")
                                    }.onFailure { err ->
                                        onNotify(err.localizedMessage ?: "Gagal mengirim usulan template.")
                                    }
                                    isSubmitting = false
                                }
                            },
                            enabled = !isSubmitting,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("report_submit_proposal_button")
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("Kirim Usulan ke Admin", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            ReportTab.MASALAH -> {
                item {
                    FrostedLightCard {
                        Text(
                            text = "Laporkan Masalah Template",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkDarkTeal
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Pilih Template yang Bermasalah", style = MaterialTheme.typography.labelLarge, color = InkDarkTeal)
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            templates.forEach { tpl ->
                                FilterChip(
                                    selected = selectedTemplate?.id == tpl.id,
                                    onClick = { selectedTemplate = tpl },
                                    label = { Text(tpl.name.take(22), maxLines = 1) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Jenis Masalah", style = MaterialTheme.typography.labelLarge, color = InkDarkTeal)
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ReportProblemType.entries.forEach { pt ->
                                FilterChip(
                                    selected = problemType == pt,
                                    onClick = { problemType = pt },
                                    label = { Text(pt.label, maxLines = 1) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = issueDetail,
                            onValueChange = { issueDetail = it },
                            label = { Text("Penjelasan detail masalah *") },
                            placeholder = { Text("Jelaskan bagian yang salah atau tidak sesuai...") },
                            minLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("report_issue_detail_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                issueScreenshotPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("report_pick_screenshot_button")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp), tint = InkDarkTeal)
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = if (issueScreenshotName.isBlank()) "Lampirkan Screenshot (Opsional)" else issueScreenshotName,
                                color = InkDarkTeal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    isCheckingAi = true
                                    val tpl = selectedTemplate
                                    onCheckWithAi(
                                        ReportSubmissionType.LAPORAN_MASALAH.label,
                                        tpl?.name.orEmpty(),
                                        tpl?.institution.orEmpty(),
                                        tpl?.parsedCategory?.label ?: TemplateCategory.LAINNYA.label,
                                        problemType.label,
                                        issueDetail,
                                        issueScreenshotUri != null
                                    ).onSuccess { msg ->
                                        aiFeedback = msg
                                    }.onFailure { err ->
                                        onNotify(err.localizedMessage ?: "Gagal memeriksa laporan dengan AI.")
                                    }
                                    isCheckingAi = false
                                }
                            },
                            enabled = !isCheckingAi && !isSubmitting,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = DockActivePill, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (isCheckingAi) "Memeriksa..." else "Bantu Klasifikasi dengan AI", color = InkDarkTeal)
                        }
                        if (aiFeedback.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = Color(0xFFE0F2FE),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(aiFeedback, style = MaterialTheme.typography.bodySmall, color = Color(0xFF0F172A), modifier = Modifier.padding(12.dp))
                            }
                        }
                        if (isSubmitting) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { uploadProgress.coerceIn(0f, 1f) },
                                color = DockActivePill,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val tpl = selectedTemplate
                                if (tpl == null) {
                                    onNotify("Pilih template yang dilaporkan.")
                                    return@Button
                                }
                                if (issueDetail.isBlank()) {
                                    onNotify("Tuliskan penjelasan detail masalah.")
                                    return@Button
                                }
                                scope.launch {
                                    isSubmitting = true
                                    uploadProgress = 0.1f
                                    val draft = TemplateReportItem(
                                        submissionType = ReportSubmissionType.LAPORAN_MASALAH.name,
                                        targetTemplateId = tpl.id,
                                        targetTemplateName = tpl.name,
                                        templateName = tpl.name,
                                        institution = tpl.institution,
                                        category = tpl.category,
                                        problemType = problemType.name,
                                        description = problemType.label,
                                        reasonOrDetail = issueDetail.trim(),
                                        aiHint = aiFeedback.take(1400)
                                    )
                                    onSubmitReport(draft, null, issueScreenshotUri) { p ->
                                        uploadProgress = p
                                    }.onSuccess {
                                        issueDetail = ""
                                        issueScreenshotUri = null
                                        issueScreenshotName = ""
                                        aiFeedback = ""
                                        activeTab = ReportTab.RIWAYAT
                                        onNotify("Laporan masalah berhasil dikirim ke admin.")
                                    }.onFailure { err ->
                                        onNotify(err.localizedMessage ?: "Gagal mengirim laporan.")
                                    }
                                    isSubmitting = false
                                }
                            },
                            enabled = !isSubmitting,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("report_submit_issue_button")
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("Kirim Laporan Masalah", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            ReportTab.RIWAYAT -> {
                if (myReports.isEmpty()) {
                    item {
                        GlassDarkCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = MintGlow)
                                Text(
                                    text = "Belum ada pengajuan atau laporan yang kamu kirim.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMutedOnDark
                                )
                            }
                        }
                    }
                } else {
                    items(myReports, key = { it.id }) { rep ->
                        GlassDarkCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = rep.parsedSubmissionType.label,
                                    containerColor = ObsidianBlack,
                                    contentColor = Color.White
                                )
                                StatusPill(
                                    text = rep.parsedStatus.label,
                                    containerColor = reportStatusBg(rep.parsedStatus),
                                    contentColor = reportStatusFg(rep.parsedStatus)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = rep.templateName.ifBlank { rep.targetTemplateName },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary
                            )
                            Text(
                                text = "${rep.institution} · ${rep.parsedCategory.shortLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AccentCobalt
                            )
                            if (rep.description.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(rep.description, style = MaterialTheme.typography.bodySmall, color = TextOnDark)
                            }
                            if (rep.reasonOrDetail.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(rep.reasonOrDetail, style = MaterialTheme.typography.bodySmall, color = TextMutedOnDark)
                            }
                            if (rep.attachmentUrl.isNotBlank()) {
                                TextButton(onClick = { runCatching { uriHandler.openUri(rep.attachmentUrl) } }) {
                                    Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = AccentCobalt, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text(rep.attachmentName.ifBlank { "Lampiran Dokumen" }, color = AccentCobalt)
                                }
                            }
                            if (rep.screenshotUrl.isNotBlank()) {
                                TextButton(onClick = { runCatching { uriHandler.openUri(rep.screenshotUrl) } }) {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = AccentCobalt, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text(rep.screenshotName.ifBlank { "Lampiran Gambar" }, color = AccentCobalt)
                                }
                            }
                            if (rep.adminNote.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Surface(
                                    color = SurfaceSubtle,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, HairlineBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Catatan Admin", style = MaterialTheme.typography.labelSmall, color = Color(0xFFB45309), fontWeight = FontWeight.Bold)
                                        Text(rep.adminNote, style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                                    }
                                }
                            }
                            if (rep.parsedStatus == ReportStatus.PERLU_REVISI) {
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        revisingReport = rep
                                        revName = rep.templateName
                                        revInst = rep.institution
                                        revDesc = rep.description
                                        revDetail = rep.reasonOrDetail
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Perbaiki & Kirim Ulang", fontWeight = FontWeight.Bold)
                                }
                            }
                            if (rep.publishedTemplateId.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                    Text("Sudah tayang di Perpustakaan Template", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val revTarget = revisingReport
    if (revTarget != null) {
        AlertDialog(
            onDismissRequest = { revisingReport = null },
            title = { Text("Perbaiki Pengajuan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = revName, onValueChange = { revName = it }, label = { Text("Nama template") }, singleLine = true)
                    OutlinedTextField(value = revInst, onValueChange = { revInst = it }, label = { Text("Institusi") }, singleLine = true)
                    OutlinedTextField(value = revDesc, onValueChange = { revDesc = it }, label = { Text("Deskripsi") }, minLines = 2)
                    OutlinedTextField(value = revDetail, onValueChange = { revDetail = it }, label = { Text("Detail / perbaikan") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            onResubmitRevision(revTarget.id, revName, revInst, revDesc, revDetail)
                                .onSuccess {
                                    revisingReport = null
                                    onNotify("Revisi dikirim ulang dan menunggu pemeriksaan admin.")
                                }
                                .onFailure { err ->
                                    onNotify(err.localizedMessage ?: "Gagal mengirim ulang revisi.")
                                }
                        }
                    }
                ) {
                    Text("Kirim Ulang")
                }
            },
            dismissButton = {
                TextButton(onClick = { revisingReport = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun AttachmentRemovableChip(name: String, onRemove: () -> Unit) {
    Surface(
        color = Color(0xFFE0F2FE),
        shape = CircleShape,
        modifier = Modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(name.take(18), style = MaterialTheme.typography.labelSmall, color = InkDarkTeal, maxLines = 1)
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Close, contentDescription = "Hapus lampiran", tint = InkDarkTeal, modifier = Modifier.size(16.dp))
            }
        }
    }
}

internal fun reportStatusBg(status: ReportStatus): Color = when (status) {
    ReportStatus.MENUNGGU -> Color(0xFFFEF3C7)
    ReportStatus.DIPERIKSA -> Color(0xFFDBEAFE)
    ReportStatus.DISETUJUI -> Color(0xFFDCFCE7)
    ReportStatus.DITOLAK -> Color(0xFFFEE2E2)
    ReportStatus.PERLU_REVISI -> Color(0xFFFFEDD5)
}

internal fun reportStatusFg(status: ReportStatus): Color = when (status) {
    ReportStatus.MENUNGGU -> Color(0xFF92400E)
    ReportStatus.DIPERIKSA -> Color(0xFF1E40AF)
    ReportStatus.DISETUJUI -> Color(0xFF166534)
    ReportStatus.DITOLAK -> Color(0xFF991B1B)
    ReportStatus.PERLU_REVISI -> Color(0xFF9A3412)
}
