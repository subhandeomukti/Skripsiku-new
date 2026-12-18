package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.model.AcademicDocument
import com.example.data.model.DefaultTemplates
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.ReferenceItem
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkMutedTeal
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MintSoftBadge
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark

@Composable
fun EditorScreen(
    activeDoc: AcademicDocument?,
    sections: List<DocumentSection>,
    references: List<ReferenceItem>,
    selectedSectionId: String?,
    draftAiState: AiTaskState,
    onSelectSection: (String) -> Unit,
    onSaveSection: (String, String, String, Boolean) -> Unit,
    onAssistSection: (AcademicDocument, DocumentSection, String) -> Unit,
    onAutoDraftAll: (AcademicDocument, List<DocumentSection>) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenExportPreview: () -> Unit,
    onGoDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeDoc == null) {
        Box(
            modifier = modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            FrostedLightCard(modifier = Modifier.widthIn(max = 460.dp)) {
                Text("Belum Ada Dokumen Aktif", style = MaterialTheme.typography.titleLarge, color = InkDarkTeal)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Pilih atau buat dokumen baru terlebih dahulu di Beranda.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMutedTeal
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onGoDashboard,
                    colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White)
                ) {
                    Text("Ke Beranda")
                }
            }
        }
        return
    }

    val orderedSections = remember(sections) { sections.sortedBy { it.orderIndex } }
    val activeSection = remember(orderedSections, selectedSectionId) {
        orderedSections.firstOrNull { it.id == selectedSectionId } ?: orderedSections.firstOrNull()
    }

    var editorText by remember(activeSection?.id, activeSection?.content) {
        mutableStateOf(activeSection?.content.orEmpty())
    }
    var isCompleted by remember(activeSection?.id, activeSection?.completed) {
        mutableStateOf(activeSection?.completed ?: false)
    }
    var aiInstruction by remember { mutableStateOf("") }

    // Update editor preview live while AI streams into current section
    LaunchedEffect(draftAiState) {
        if (draftAiState is AiTaskState.Streaming && activeSection != null) {
            if (draftAiState.statusLabel.contains(activeSection.sectionTitle, ignoreCase = true) ||
                !draftAiState.statusLabel.contains("otomatis", ignoreCase = true)
            ) {
                editorText = draftAiState.text
            }
        }
    }

    val isAiBusy = draftAiState is AiTaskState.Loading || draftAiState is AiTaskState.Streaming

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Document Header Bar
            GlassDarkCard(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${activeDoc.parsedDocType.label} • ${activeDoc.parsedCitationStyle.label} (${activeDoc.parsedCitationMode.label})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MintGlow
                        )
                        Text(
                            text = activeDoc.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextOnDark,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${references.size} Referensi DOI • ${activeDoc.wordCount} kata total",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedOnDark
                        )
                    }
                    Row {
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Pengaturan Cover & Tata Letak", tint = TextOnDark)
                        }
                        IconButton(onClick = onOpenExportPreview) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Pratinjau PDF & Ekspor", tint = MintGlow)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Auto Draft Whole Document Button
                Button(
                    onClick = { onAutoDraftAll(activeDoc, orderedSections) },
                    enabled = !isAiBusy && orderedSections.isNotEmpty(),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = MintGlow, contentColor = InkDarkTeal),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("auto_draft_all_button")
                ) {
                    if (isAiBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = InkDarkTeal, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        val lbl = when (draftAiState) {
                            is AiTaskState.Loading -> draftAiState.statusLabel
                            is AiTaskState.Streaming -> draftAiState.statusLabel
                            else -> "Memproses..."
                        }
                        Text(lbl, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else {
                        Icon(Icons.Rounded.Bolt, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Pembuatan Otomatis Seluruh Naskah (AI + DOI Aktif)", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (draftAiState is AiTaskState.Error) {
                GlassDarkCard(contentPadding = 12.dp) {
                    Text(draftAiState.message, style = MaterialTheme.typography.bodyMedium, color = CoralAlert)
                }
            }

            // Chapter / Subchapter Navigation Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                orderedSections.forEach { sec ->
                    val selected = sec.id == activeSection?.id
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectSection(sec.id) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) Color(0xFFE8F0ED) else Color(0x45FFFFFF),
                        contentColor = if (selected) InkDarkTeal else TextOnDark
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (sec.completed) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Selesai",
                                    tint = if (selected) DockActivePill else MintGlow,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = sec.sectionTitle,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Active Section Editor
            if (activeSection != null) {
                val guidance = remember(activeDoc.parsedDocType, activeSection.sectionTitle) {
                    DefaultTemplates.sectionsFor(activeDoc.parsedDocType)
                        .firstOrNull { it.sectionTitle == activeSection.sectionTitle }
                        ?.guidanceHint
                        ?: "Tulis dengan Bahasa Indonesia baku (EYD V) dalam paragraf yang seimbang tanpa simbol Markdown."
                }

                FrostedLightCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeSection.chapterGroup,
                                style = MaterialTheme.typography.labelMedium,
                                color = InkMutedTeal
                            )
                            Text(
                                text = activeSection.sectionTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = InkDarkTeal
                            )
                        }
                        Surface(shape = RoundedCornerShape(50), color = MintSoftBadge) {
                            Text(
                                text = "${DefaultTemplates.countWords(editorText)} kata",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkDarkTeal,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = guidance,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMutedTeal
                    )
                    Spacer(Modifier.height(10.dp))

                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = InkDarkTeal,
                        unfocusedTextColor = InkDarkTeal,
                        focusedBorderColor = DockActivePill,
                        unfocusedBorderColor = InkMutedTeal.copy(alpha = 0.45f)
                    )

                    OutlinedTextField(
                        value = editorText,
                        onValueChange = { editorText = it },
                        placeholder = { Text("Tulis isi ${activeSection.sectionTitle} di sini atau gunakan Asisten Bab AI di bawah...") },
                        colors = fieldColors,
                        minLines = 10,
                        maxLines = 24,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("section_editor_field")
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { isCompleted = !isCompleted }
                        ) {
                            Checkbox(
                                checked = isCompleted,
                                onCheckedChange = { isCompleted = it }
                            )
                            Text("Tandai Bab Selesai", style = MaterialTheme.typography.bodyMedium, color = InkDarkTeal)
                        }
                        Button(
                            onClick = { onSaveSection(activeDoc.id, activeSection.id, editorText, isCompleted) },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                            modifier = Modifier.height(48.dp).testTag("save_section_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Simpan Bab")
                        }
                    }
                }

                // Per-Chapter AI Writing Assistant
                GlassDarkCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MintGlow)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Asisten Bab AI (EYD V & Referensi DOI)",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextOnDark
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = aiInstruction,
                        onValueChange = { aiInstruction = it },
                        label = { Text("Arahan khusus bab ini (opsional)") },
                        placeholder = { Text("Contoh: Fokuskan pada analisis metode kuantitatif & penelitian 2023-2025") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextOnDark,
                            unfocusedTextColor = TextOnDark,
                            focusedBorderColor = MintGlow,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.4f),
                            focusedLabelColor = MintGlow,
                            unfocusedLabelColor = TextMutedOnDark
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onAssistSection(activeDoc, activeSection, aiInstruction) },
                        enabled = !isAiBusy,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("assist_chapter_button")
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = MintGlow)
                        Spacer(Modifier.width(8.dp))
                        Text("Susun / Lengkapi '${activeSection.sectionTitle}' dengan AI", color = TextOnDark)
                    }
                }
            }
        }
    }
}
