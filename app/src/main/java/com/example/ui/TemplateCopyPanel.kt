package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.LaunchedEffect
import com.example.data.ai.TemplateCopyResult
import com.example.data.model.LibraryTemplateItem
import com.example.ui.theme.AccentCobalt
import com.example.ui.theme.AccentCobaltSoft
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralInk
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.GlassDarkPanel
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineBorderStrong
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.MintGlow
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PillSurfaceNeutral
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfacePureWhite
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark

private val SUPPORTED_DOC_MIMES = arrayOf(
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "application/pdf",
    "text/plain",
    "application/octet-stream"
)

@Composable
fun TemplateCopyPanel(
    state: TemplateCopyUiState,
    libraryTemplates: List<LibraryTemplateItem>,
    onPickTemplateFile: (Uri) -> Unit,
    onSelectLibraryTemplate: (LibraryTemplateItem) -> Unit,
    onClearTemplate: () -> Unit,
    onPickArticleFile: (Uri) -> Unit,
    onClearArticleFile: () -> Unit,
    onPastedArticleChange: (String) -> Unit,
    onExtraInstructionsChange: (String) -> Unit,
    onRunTemplateCopy: () -> Unit,
    onClearResult: () -> Unit,
    onSaveAndOpenInEditor: (TemplateCopyResult, String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
    isDosenOrAdmin: Boolean = false
) {
    val context = LocalContext.current
    val templatePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onPickTemplateFile(uri) }

    val articlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onPickArticleFile(uri) }

    val listState = rememberLazyListState()
    val hasTemplate = state.templateBundle != null || state.selectedLibraryTemplate != null
    val hasArticle = state.articleBundle != null || state.pastedArticleText.trim().isNotBlank()
    val templateLabel = state.templateBundle?.displayName
        ?: state.selectedLibraryTemplate?.name.orEmpty()

    LaunchedEffect(state.result) {
        if (state.result != null) {
            val targetIdx = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
            listState.animateScrollToItem(targetIdx)
        }
    }

    val quickCommands = listOf(
        "Salin artikel ini ke template laporan menggunakan bahasa pelaporan",
        "Rapikan artikel sesuai template dengan bahasa akademik EYD V",
        "Salin & sesuaikan struktur bab serta pertahankan sitasi APA 7"
    )

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        item {
            Surface(
                color = com.example.ui.theme.SurfacePureWhite,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, com.example.ui.theme.HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(com.example.ui.theme.ObsidianBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Salin ke Template",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Salin & Rapikan ke Template",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextOnDark
                        )
                        Text(
                            text = "Unggah file template + artikel Anda, AI otomatis menata rapi tanpa mengarang data baru.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedOnDark
                        )
                    }
                }
            }
        }

        // Langkah 1: Template
        item {
            StepGlassCard(
                stepNumber = "1",
                title = "File Template Tujuan",
                subtitle = "Unggah .docx, .pdf, atau .txt — atau pilih template dari Perpustakaan.",
                done = hasTemplate
            ) {
                when {
                    state.templateBundle != null -> {
                        val b = state.templateBundle
                        val specs = b.formatSpecsSummary()
                        SelectedFilePill(
                            name = b.displayName,
                            detail = specs.ifBlank { "Format ${b.extension.uppercase()} siap dibaca" },
                            onClear = onClearTemplate,
                            clearTag = "template_copy_clear_template"
                        )
                    }
                    state.selectedLibraryTemplate != null -> {
                        val tpl = state.selectedLibraryTemplate
                        SelectedFilePill(
                            name = tpl.name,
                            detail = tpl.formatSummaryText(),
                            onClear = onClearTemplate,
                            clearTag = "template_copy_clear_template"
                        )
                    }
                    else -> {
                        OutlinedButton(
                            onClick = { templatePicker.launch(SUPPORTED_DOC_MIMES) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, com.example.ui.theme.HairlineBorderStrong),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = com.example.ui.theme.InkPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("template_copy_pick_template")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = com.example.ui.theme.InkPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Unggah File Template (.docx / .pdf / .txt)", fontWeight = FontWeight.SemiBold)
                        }
                        val quickTemplates = libraryTemplates
                            .filter { tpl ->
                                val restricted = tpl.isDosenOnly ||
                                    com.example.data.model.AcademicTemplateCatalogHelper.isDosenOnlyTemplateId(tpl.campusTemplate)
                                !restricted || isDosenOrAdmin
                            }
                            .sortedByDescending { it.isBuiltin }
                            .take(10)
                        if (quickTemplates.isNotEmpty()) {
                            Text(
                                text = "Atau pilih cepat dari Perpustakaan:",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMutedOnDark,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                quickTemplates.forEach { tpl ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { onSelectLibraryTemplate(tpl) },
                                        label = {
                                            Text(
                                                text = tpl.name,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = com.example.ui.theme.PillSurfaceNeutral,
                                            labelColor = com.example.ui.theme.InkPrimary
                                        ),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Langkah 2: Artikel Sumber
        item {
            StepGlassCard(
                stepNumber = "2",
                title = "Artikel yang Mau Dirapikan",
                subtitle = "Unggah file artikel (.docx / .pdf / .txt) atau tempel teks mentah di bawah.",
                done = hasArticle
            ) {
                if (state.articleBundle != null) {
                    val ab = state.articleBundle
                    SelectedFilePill(
                        name = ab.displayName,
                        detail = if (ab.extractedText.isNotBlank()) {
                            "${ab.extractedText.length} karakter berhasil diekstrak"
                        } else {
                            "File PDF siap dibaca langsung oleh AI"
                        },
                        onClear = onClearArticleFile,
                        clearTag = "template_copy_clear_article"
                    )
                } else {
                    OutlinedButton(
                        onClick = { articlePicker.launch(SUPPORTED_DOC_MIMES) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, com.example.ui.theme.HairlineBorderStrong),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = com.example.ui.theme.InkPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("template_copy_pick_article")
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = com.example.ui.theme.InkPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Unggah File Artikel (.docx / .pdf / .txt)", fontWeight = FontWeight.SemiBold)
                    }
                }

                OutlinedTextField(
                    value = state.pastedArticleText,
                    onValueChange = onPastedArticleChange,
                    label = { Text("Atau tempel teks artikel di sini (opsional)") },
                    minLines = 3,
                    maxLines = 6,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ObsidianBlack,
                        unfocusedBorderColor = HairlineBorderStrong,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary,
                        focusedLabelColor = ObsidianBlack,
                        unfocusedLabelColor = InkSecondary,
                        cursorColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("template_copy_paste_input")
                )
            }
        }

        // Live Progress Banner
        if (state.isProcessing) {
            item {
                Surface(
                    color = AccentCobaltSoft,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AccentCobalt.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = AccentCobalt,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = state.statusLabel.ifBlank { "Menyalin & merapikan artikel ke template..." },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = AccentCobalt
                        )
                    }
                }
            }
        }

        // Error Banner
        state.errorMessage?.let { err ->
            item {
                Surface(
                    color = Color(0xFFFEE2E2),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CoralInk, modifier = Modifier.size(18.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralInk,
                            modifier = Modifier.weight(1f)
                        )
                        if (hasTemplate && hasArticle && !state.isProcessing) {
                            OutlinedButton(
                                onClick = onRunTemplateCopy,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, CoralInk.copy(alpha = 0.5f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("template_copy_retry_button")
                            ) {
                                Text("Coba Lagi", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = CoralInk)
                            }
                        }
                    }
                }
            }
        }

        // Hasil Pratinjau
        state.result?.let { mapped ->
            item {
                Surface(
                    color = Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MintGlow.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("template_copy_result_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Selesai", tint = Color(0xFF047857), modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mapped.docTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = InkDarkTeal
                                )
                                Text(
                                    text = buildString {
                                        val docTypeLabel = when (mapped.docType.uppercase()) {
                                            "JURNAL" -> "Jurnal"
                                            "SKRIPSI" -> "Skripsi / Laporan"
                                            else -> "Makalah"
                                        }
                                        append(docTypeLabel)
                                        append(" · ${mapped.sections.size} bagian")
                                        if (mapped.references.isNotEmpty()) append(" · ${mapped.references.size} pustaka")
                                        append(" · ${mapped.formatSummary()}")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF334155)
                                )
                            }
                            IconButton(
                                onClick = onClearResult,
                                modifier = Modifier.testTag("template_copy_reset_result")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Ulangi", tint = InkDarkTeal)
                            }
                        }

                        if (mapped.authorName.isNotBlank() || mapped.coAuthors.isNotBlank()) {
                            Surface(
                                color = Color(0xFFECFEFF),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = buildString {
                                        if (mapped.authorName.isNotBlank()) append("Peneliti: ${mapped.authorName}")
                                        if (mapped.coAuthors.isNotBlank()) {
                                            if (isNotEmpty()) append(" · ")
                                            append("Anggota: ${mapped.coAuthors.substringBefore("|").trim()}")
                                        }
                                        if (mapped.campusName.isNotBlank()) {
                                            if (isNotEmpty()) append(" · ")
                                            append(mapped.campusName)
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkDarkTeal,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }

                        if (mapped.templateSummary.isNotBlank()) {
                            Text(
                                text = mapped.templateSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF1E293B)
                            )
                        }

                        if (mapped.notes.isNotBlank()) {
                            Surface(
                                color = Color(0xFFFFFBEB),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Catatan: ${mapped.notes}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF92400E),
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = Color(0xFFCBD5E1))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            mapped.sections.forEach { sec ->
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        if (sec.chapterGroup.isNotBlank()) {
                                            Text(
                                                text = sec.chapterGroup.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0E7490)
                                            )
                                        }
                                        Text(
                                            text = sec.sectionTitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.Black
                                        )
                                        Text(
                                            text = sec.content.take(360) + if (sec.content.length > 360) "…" else "",
                                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                            color = Color(0xFF1E293B)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText(mapped.docTitle, mapped.toPlainFormattedText()))
                                    onNotify("Hasil rapi disalin ke clipboard.")
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("template_copy_copy_all")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp), tint = InkDarkTeal)
                                Spacer(Modifier.width(6.dp))
                                Text("Salin Semua", color = InkDarkTeal, maxLines = 1)
                            }
                            Button(
                                onClick = { onSaveAndOpenInEditor(mapped, templateLabel) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = InkDarkTeal, contentColor = Color.White),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .heightIn(min = 48.dp)
                                    .testTag("template_copy_save_editor")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Simpan & Buka", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
        }

        // Fixed Bottom AI Command Composer Bar (ketik perintah langsung setelah upload template & artikel)
        Surface(
            color = SurfacePureWhite,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, HairlineBorder),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReadinessTag(label = if (hasTemplate) "Template ✓" else "1. Pilih Template", ready = hasTemplate)
                    ReadinessTag(label = if (hasArticle) "Artikel ✓" else "2. Isi Artikel", ready = hasArticle)
                    quickCommands.forEach { suggestion ->
                        Surface(
                            color = PillSurfaceNeutral,
                            shape = CircleShape,
                            onClick = { onExtraInstructionsChange(suggestion) }
                        ) {
                            Text(
                                text = when {
                                    suggestion.contains("pelaporan", ignoreCase = true) -> "Bahasa pelaporan"
                                    suggestion.contains("EYD V", ignoreCase = true) -> "Akademik EYD V"
                                    else -> "Sesuai APA 7"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = InkPrimary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.extraInstructions,
                        onValueChange = onExtraInstructionsChange,
                        enabled = !state.isProcessing,
                        placeholder = {
                            Text(
                                text = "Ketik perintah (cth: Salin artikel ke template pakai bahasa pelaporan)",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        maxLines = 3,
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceSubtle,
                            unfocusedContainerColor = SurfaceSubtle,
                            focusedBorderColor = ObsidianBlack,
                            unfocusedBorderColor = HairlineBorder,
                            focusedTextColor = InkPrimary,
                            unfocusedTextColor = InkPrimary,
                            cursorColor = ObsidianBlack
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("template_copy_prompt_input")
                    )

                    val canSubmit = hasTemplate && hasArticle && !state.isProcessing
                    IconButton(
                        onClick = onRunTemplateCopy,
                        enabled = canSubmit,
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                if (canSubmit || state.isProcessing) ObsidianBlack else PillSurfaceNeutral,
                                CircleShape
                            )
                            .testTag("template_copy_run_button")
                    ) {
                        if (state.isProcessing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = "Salin artikel sesuai perintah",
                                tint = if (canSubmit) Color.White else InkTertiary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadinessTag(label: String, ready: Boolean) {
    Surface(
        color = if (ready) SuccessGreenSoft else PillSurfaceNeutral,
        shape = CircleShape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (ready) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color(0xFF166534),
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (ready) Color(0xFF166534) else InkSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StepGlassCard(
    stepNumber: String,
    title: String,
    subtitle: String,
    done: Boolean,
    content: @Composable () -> Unit
) {
    Surface(
        color = com.example.ui.theme.SurfacePureWhite,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (done) com.example.ui.theme.ObsidianBlack else com.example.ui.theme.HairlineBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (done) com.example.ui.theme.ObsidianBlack else com.example.ui.theme.PillSurfaceNeutral),
                    contentAlignment = Alignment.Center
                ) {
                    if (done) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Siap",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = stepNumber,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = com.example.ui.theme.InkPrimary
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextOnDark
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedOnDark
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun SelectedFilePill(
    name: String,
    detail: String,
    onClear: () -> Unit,
    clearTag: String
) {
    Surface(
        color = com.example.ui.theme.PillSurfaceNeutral,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, com.example.ui.theme.HairlineBorderStrong),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Description, contentDescription = null, tint = com.example.ui.theme.InkPrimary, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = TextOnDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = com.example.ui.theme.AccentCobalt,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onClear,
                modifier = Modifier.testTag(clearTag)
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Hapus file", tint = TextMutedOnDark)
            }
        }
    }
}
