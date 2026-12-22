package com.example.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AcademicDocument
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.MakalahQualityChecker
import com.example.data.model.ReferenceItem
import com.example.data.usage.WordUsageSnapshot
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.MintGlow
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
    wordUsage: WordUsageSnapshot = WordUsageSnapshot(),
    isUnlimitedWordQuota: Boolean = false,
    canUseAiWriter: Boolean = false
) {
    if (activeDoc == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GlassDarkCard {
                Text("Pilih atau buat naskah terlebih dahulu di Beranda.", color = TextOnDark)
                Spacer(Modifier.height(10.dp))
                Button(onClick = onGoDashboard) { Text("Ke Beranda") }
            }
        }
        return
    }

    val currentSec = sections.firstOrNull { it.id == selectedSectionId } ?: sections.firstOrNull()
    var bodyText by remember(currentSec?.id) { mutableStateOf(currentSec?.content.orEmpty()) }
    var aiInstruction by remember { mutableStateOf("") }

    LaunchedEffect(draftAiState) {
        when (draftAiState) {
            is AiTaskState.Streaming -> bodyText = draftAiState.text
            is AiTaskState.Success -> if (draftAiState.text.isNotBlank() && !draftAiState.text.startsWith("Seluruh bagian")) {
                bodyText = draftAiState.text
            }
            else -> Unit
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(activeDoc.title, style = MaterialTheme.typography.titleLarge, color = TextOnDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${activeDoc.parsedDocType.shortLabel} · ${references.size} referensi · ${activeDoc.wordCount} kata", style = MaterialTheme.typography.bodySmall, color = TextMutedOnDark)
                    Spacer(Modifier.height(4.dp))
                    WordUsageCompactPill(snapshot = wordUsage, isUnlimited = isUnlimitedWordQuota)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Pengaturan Naskah", tint = MintGlow)
                }
                IconButton(onClick = onOpenExportPreview) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Pratinjau PDF", tint = MintGlow)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sections.forEach { sec ->
                    FilterChip(
                        selected = sec.id == currentSec?.id,
                        onClick = { onSelectSection(sec.id) },
                        label = { Text(sec.sectionTitle, maxLines = 1) }
                    )
                }
            }
        }

        if (draftAiState is AiTaskState.Loading || draftAiState is AiTaskState.Streaming) {
            item {
                GlassDarkCard {
                    val label = if (draftAiState is AiTaskState.Loading) draftAiState.statusLabel else (draftAiState as AiTaskState.Streaming).statusLabel
                    Text(label, style = MaterialTheme.typography.bodySmall, color = MintGlow)
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = MintGlow)
                }
            }
        } else if (draftAiState is AiTaskState.Error) {
            item {
                GlassDarkCard {
                    Text(draftAiState.message, style = MaterialTheme.typography.bodySmall, color = com.example.ui.theme.CoralInk)
                }
            }
        }

        if (currentSec != null) {
            item {
                FrostedLightCard {
                    Text(currentSec.sectionTitle, style = MaterialTheme.typography.titleMedium, color = InkDarkTeal)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = bodyText,
                        onValueChange = { bodyText = it },
                        placeholder = {
                            Text(
                                if (canUseAiWriter) "Tulis atau gunakan Asisten AI EYD V di bawah..."
                                else "Tulis isi bab di sini..."
                            )
                        },
                        minLines = 10,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("editor_body_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onSaveSection(activeDoc.id, currentSec.id, bodyText, false) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null)
                            Text(" Simpan")
                        }
                        Button(
                            onClick = { onSaveSection(activeDoc.id, currentSec.id, bodyText, true) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Tandai Selesai")
                        }
                    }
                }
            }

            if (canUseAiWriter) {
                item {
                    GlassDarkCard {
                        Text("Asisten Penulisan AI (EYD V)", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = aiInstruction,
                            onValueChange = { aiInstruction = it },
                            placeholder = { Text("Arahan khusus (opsional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onAssistSection(activeDoc, currentSec, aiInstruction) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.ObsidianBlack, contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("assist_section_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                Text(" Tulis Bab")
                            }
                            OutlinedButton(
                                onClick = { onAutoDraftAll(activeDoc, sections) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("auto_draft_all_button")
                            ) {
                                Text("Susun Semua", color = TextOnDark)
                            }
                        }
                    }
                }
            }

            if (activeDoc.parsedDocType == DocumentType.MAKALAH && sections.any { it.content.isNotBlank() }) {
                item {
                    val qualityReport = remember(activeDoc, sections, references) {
                        MakalahQualityChecker.audit(activeDoc, sections, references)
                    }
                    MakalahQualityCard(
                        report = qualityReport,
                        initiallyExpanded = false
                    )
                }
            }
        }
    }
}
