package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CitationStyle
import com.example.data.model.DocumentType
import com.example.data.network.AcademicSourceFilter
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkMutedTeal
import com.example.ui.theme.MintGlow
import com.example.ui.theme.StatusPill
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark

@Composable
fun ElicitAutoWriterScreen(
    state: ElicitPipelineState,
    defaultCampus: String,
    onSearchRefsFirst: (String, AcademicSourceFilter, Int) -> Unit,
    onToggleSelectRef: (String) -> Unit,
    onStartAutoWrite: (
        title: String,
        docType: DocumentType,
        citationStyle: CitationStyle,
        filter: AcademicSourceFilter,
        targetCount: Int,
        campusName: String,
        lecturerName: String,
        courseName: String,
        reuseReviewedSelection: Boolean
    ) -> Unit,
    onCancel: () -> Unit,
    onReset: () -> Unit,
    onOpenCreatedDoc: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var title by remember { mutableStateOf("") }
    var docType by remember { mutableStateOf(DocumentType.MAKALAH) }
    var sourceFilter by remember { mutableStateOf(AcademicSourceFilter.ALL) }
    var refCount by remember { mutableIntStateOf(8) }
    var citationStyle by remember { mutableStateOf(CitationStyle.APA7) }
    var campusName by remember(defaultCampus) { mutableStateOf(defaultCampus) }
    var lecturerName by remember { mutableStateOf("") }
    var courseName by remember { mutableStateOf("") }

    val darkFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MintGlow,
        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
        focusedLabelColor = MintGlow,
        unfocusedLabelColor = TextMutedOnDark,
        focusedTextColor = TextOnDark,
        unfocusedTextColor = TextOnDark,
        cursorColor = MintGlow
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("elicit_back_button")) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali", tint = TextOnDark)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Riset & Tulis Otomatis", style = MaterialTheme.typography.headlineMedium, color = TextOnDark)
                    Text(
                        text = "Ala Elicit: cari jurnal asli dulu, lalu susun semua bab",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedOnDark
                    )
                }
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MintGlow, modifier = Modifier.size(26.dp))
            }
        }

        item {
            FrostedLightCard {
                Text(
                    text = "Judul Makalah atau Artikel Jurnal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkDarkTeal
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    enabled = !state.isRunning,
                    placeholder = { Text("Contoh: Pengaruh Literasi Digital terhadap Prestasi Belajar Mahasiswa") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("elicit_title_input")
                )

                Spacer(Modifier.height(10.dp))
                Text("Jenis Dokumen", style = MaterialTheme.typography.labelLarge, color = InkDarkTeal)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(DocumentType.MAKALAH, DocumentType.JURNAL).forEach { type ->
                        FilterChip(
                            selected = docType == type,
                            enabled = !state.isRunning,
                            onClick = { docType = type },
                            label = {
                                Text(
                                    if (type == DocumentType.MAKALAH) "Makalah (Tanpa Abstrak)" else "Artikel Jurnal",
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("Sumber Jurnal Asli", style = MaterialTheme.typography.labelLarge, color = InkDarkTeal)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AcademicSourceFilter.entries.forEach { src ->
                        FilterChip(
                            selected = sourceFilter == src,
                            enabled = !state.isRunning,
                            onClick = { sourceFilter = src },
                            label = { Text(src.label, maxLines = 1) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("Jumlah Referensi & Gaya Sitasi", style = MaterialTheme.typography.labelLarge, color = InkDarkTeal)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5, 8, 12).forEach { count ->
                        FilterChip(
                            selected = refCount == count,
                            enabled = !state.isRunning,
                            onClick = { refCount = count },
                            label = { Text("$count jurnal", maxLines = 1) }
                        )
                    }
                    CitationStyle.entries.forEach { style ->
                        FilterChip(
                            selected = citationStyle == style,
                            enabled = !state.isRunning,
                            onClick = { citationStyle = style },
                            label = { Text(style.label, maxLines = 1) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "A4 (21 × 29,7 cm) · Margin default 4-3-3-3 cm · Bahasa baku EYD V",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMutedTeal
                )

                Spacer(Modifier.height(12.dp))
                if (state.isRunning) {
                    Button(
                        onClick = onCancel,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("elicit_cancel_button")
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Hentikan Proses", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onSearchRefsFirst(title, sourceFilter, refCount) },
                            enabled = title.trim().length >= 5,
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.weight(1f).height(50.dp).testTag("elicit_search_first_button")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Cari Dulu", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = {
                                onStartAutoWrite(
                                    title, docType, citationStyle, sourceFilter, refCount,
                                    campusName, lecturerName, courseName, false
                                )
                            },
                            enabled = title.trim().length >= 5,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                            modifier = Modifier.weight(1.25f).height(50.dp).testTag("elicit_run_all_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Cari & Tulis", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            GlassDarkCard {
                Text("Identitas Cover (Opsional)", style = MaterialTheme.typography.titleSmall, color = TextOnDark)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = campusName,
                    onValueChange = { campusName = it },
                    label = { Text("Nama Kampus") },
                    singleLine = true,
                    colors = darkFieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = courseName,
                        onValueChange = { courseName = it },
                        label = { Text("Mata Kuliah") },
                        singleLine = true,
                        colors = darkFieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lecturerName,
                        onValueChange = { lecturerName = it },
                        label = { Text("Dosen") },
                        singleLine = true,
                        colors = darkFieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (state.stage != ElicitStage.IDLE) {
            item {
                GlassDarkCard {
                    Text("Progres Riset & Penulisan", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                    Spacer(Modifier.height(8.dp))

                    val step1Done = state.foundResults.isNotEmpty() || state.stage.ordinal >= ElicitStage.CREATING_DOC.ordinal
                    val step2Done = state.stage.ordinal >= ElicitStage.SAVING_REFS.ordinal && state.createdDocId.isNotBlank()
                    val step3Done = state.stage.ordinal >= ElicitStage.WRITING_SECTIONS.ordinal
                    val step4Done = state.stage == ElicitStage.DONE

                    ElicitStepRow("1. Cari referensi asli (OpenAlex/Crossref/SINTA)", step1Done, state.stage == ElicitStage.SEARCHING_REFS)
                    ElicitStepRow("2. Buat struktur ${docType.shortLabel} (A4, 4-3-3-3 cm)", step2Done, state.stage == ElicitStage.CREATING_DOC)
                    ElicitStepRow("3. Simpan ${state.selectedKeys.size} referensi terverifikasi", step3Done, state.stage == ElicitStage.SAVING_REFS)
                    ElicitStepRow(
                        label = if (state.totalSections > 0) {
                            "4. Tulis otomatis EYD V (${state.completedSectionsCount}/${state.totalSections} bab)"
                        } else {
                            "4. Tulis seluruh bab otomatis (EYD V)"
                        },
                        done = step4Done,
                        active = state.stage == ElicitStage.WRITING_SECTIONS
                    )

                    if (state.stage == ElicitStage.WRITING_SECTIONS && state.totalSections > 0) {
                        Spacer(Modifier.height(8.dp))
                        val progress = (state.currentSectionIndex.toFloat() / state.totalSections.toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { progress },
                            color = MintGlow,
                            trackColor = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                        )
                    }

                    if (state.statusText.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(state.statusText, style = MaterialTheme.typography.bodySmall, color = MintGlow)
                    }

                    if (state.keywordsUsed.isNotBlank()) {
                        Text(
                            text = "Kata kunci pencarian: ${state.keywordsUsed}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedOnDark
                        )
                    }

                    if (state.streamingSnippet.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.streamingSnippet,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextOnDark,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (state.stage == ElicitStage.ERROR && !state.errorMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(18.dp))
                            Text(state.errorMessage, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFCA5A5))
                        }
                    }

                    if (state.failedSections.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Perlu dilengkapi di Editor: ${state.failedSections.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFDE68A)
                        )
                    }

                    if (state.stage == ElicitStage.DONE && state.createdDocId.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onReset,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Buat Baru", color = TextOnDark)
                            }
                            Button(
                                onClick = { onOpenCreatedDoc(state.createdDocId) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = MintGlow, contentColor = InkDarkTeal),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("elicit_open_editor_button")
                            ) {
                                Text("Buka Editor", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (state.foundResults.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = MintGlow, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Referensi Terverifikasi (${state.selectedKeys.size}/${state.foundResults.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextOnDark
                        )
                    }
                    if (state.stage == ElicitStage.REVIEW_REFS) {
                        Button(
                            onClick = {
                                onStartAutoWrite(
                                    title, docType, citationStyle, sourceFilter, refCount,
                                    campusName, lecturerName, courseName, true
                                )
                            },
                            enabled = state.selectedKeys.isNotEmpty(),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = MintGlow, contentColor = InkDarkTeal),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(48.dp).testTag("elicit_write_selected_button")
                        ) {
                            Text("Susun (${state.selectedKeys.size})", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            items(state.foundResults, key = { elicitResultKey(it) }) { item ->
                val key = elicitResultKey(item)
                val selected = key in state.selectedKeys
                val canToggle = state.stage == ElicitStage.REVIEW_REFS

                FrostedLightCard(
                    padding = 14.dp,
                    modifier = if (canToggle) Modifier.clickable { onToggleSelectRef(key) } else Modifier
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (canToggle) {
                            Checkbox(
                                checked = selected,
                                onCheckedChange = { onToggleSelectRef(key) },
                                colors = CheckboxDefaults.colors(checkedColor = DockActivePill)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = item.sourceDb,
                                    containerColor = InkDarkTeal.copy(alpha = 0.08f),
                                    contentColor = InkDarkTeal
                                )
                                if (item.year.isNotBlank()) {
                                    StatusPill(
                                        text = item.year,
                                        containerColor = MintGlow.copy(alpha = 0.55f),
                                        contentColor = InkDarkTeal
                                    )
                                }
                                if (item.doiVerified) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = "DOI Terverifikasi",
                                        tint = DockActivePill,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InkDarkTeal
                            )
                            Text(
                                text = buildString {
                                    append(item.authors)
                                    if (item.journalName.isNotBlank()) append(" · ${item.journalName}")
                                    if (item.publisherCity.isNotBlank()) append(" · ${item.publisherCity}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMutedTeal
                            )
                            if (item.abstractSnippet.isNotBlank()) {
                                Text(
                                    text = "\"${item.abstractSnippet}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = FontStyle.Italic,
                                    color = InkDarkTeal,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = buildString {
                                    append(item.quotePageNote)
                                    if (item.doi.isNotBlank()) append(" · DOI: ${item.doi}")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMutedTeal
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ElicitStepRow(label: String, done: Boolean, active: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when {
            active -> CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MintGlow, strokeWidth = 2.dp)
            done -> Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MintGlow, modifier = Modifier.size(18.dp))
            else -> Icon(Icons.Rounded.RadioButtonUnchecked, contentDescription = null, tint = TextMutedOnDark, modifier = Modifier.size(18.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (done || active) TextOnDark else TextMutedOnDark,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
