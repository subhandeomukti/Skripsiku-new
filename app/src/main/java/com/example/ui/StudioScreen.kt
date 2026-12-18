package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ai.LayeredDiagramSpec
import com.example.data.model.AcademicDocument
import com.example.data.model.DiagramItem
import com.example.data.model.DiagramType
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.MintGlow
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark

@Composable
fun StudioScreen(
    activeDoc: AcademicDocument?,
    paraphraseState: AiTaskState,
    diagramSpec: LayeredDiagramSpec?,
    savedDiagrams: List<DiagramItem>,
    isGeneratingDiagram: Boolean,
    onParaphrase: (String, String) -> Unit,
    onGenerateDiagram: (String, String, DiagramType) -> Unit,
    onShareSvg: (String, String) -> Unit,
    onNotify: (String) -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var paraMode by remember { mutableStateOf("Akademik EYD V") }
    var diagramTopic by remember { mutableStateOf(activeDoc?.title.orEmpty()) }
    var diagramType by remember { mutableStateOf(DiagramType.KERANGKA_PEMIKIRAN) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Studio Parafrase & Diagram", style = MaterialTheme.typography.headlineMedium, color = TextOnDark)
            Text("Parafrase anti-plagiasi EYD V & pembuat diagram kerangka pemikiran SVG", style = MaterialTheme.typography.bodySmall, color = TextMutedOnDark)
        }

        item {
            FrostedLightCard {
                Text("Parafrase AI Anti-Plagiasi", style = MaterialTheme.typography.titleMedium, color = InkDarkTeal)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Akademik EYD V", "Ringkas", "Formal Mendalam").forEach { mode ->
                        FilterChip(selected = paraMode == mode, onClick = { paraMode = mode }, label = { Text(mode) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Tempel paragraf yang ingin diparafrasekan...") },
                    minLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { if (inputText.isNotBlank()) onParaphrase(inputText, paraMode) else onNotify("Masukkan teks terlebih dahulu.") },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Parafrase Sekarang")
                }
                when (paraphraseState) {
                    is AiTaskState.Loading -> {
                        Spacer(Modifier.height(8.dp))
                        CircularProgressIndicator(color = InkDarkTeal)
                    }
                    is AiTaskState.Success -> {
                        Spacer(Modifier.height(8.dp))
                        Text(paraphraseState.text, style = MaterialTheme.typography.bodyMedium, color = InkDarkTeal)
                    }
                    is AiTaskState.Error -> {
                        Spacer(Modifier.height(8.dp))
                        Text(paraphraseState.message, style = MaterialTheme.typography.bodySmall, color = Color(0xFF991B1B))
                    }
                    else -> Unit
                }
            }
        }

        item {
            GlassDarkCard {
                Text("Studio Diagram Berlapis (SVG)", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(DiagramType.KERANGKA_PEMIKIRAN, DiagramType.ALUR_PENELITIAN).forEach { dt ->
                        FilterChip(selected = diagramType == dt, onClick = { diagramType = dt }, label = { Text(dt.label) })
                    }
                }
                OutlinedTextField(
                    value = diagramTopic,
                    onValueChange = { diagramTopic = it },
                    placeholder = { Text("Topik atau judul diagram...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (activeDoc != null && diagramTopic.isNotBlank()) {
                            onGenerateDiagram(activeDoc.id, diagramTopic, diagramType)
                        } else onNotify("Pilih naskah & isi topik diagram terlebih dahulu.")
                    },
                    enabled = !isGeneratingDiagram,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MintGlow, contentColor = InkDarkTeal),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(if (isGeneratingDiagram) "Menyusun Diagram..." else "Buat Diagram SVG")
                }
                if (diagramSpec != null) {
                    Spacer(Modifier.height(8.dp))
                    Text("${diagramSpec.title} (${diagramSpec.nodesCount} simpul)", color = MintGlow, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(
                        onClick = { onShareSvg(diagramSpec.title, diagramSpec.svgContent) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Bagikan SVG", color = TextOnDark)
                    }
                }
            }
        }

        items(savedDiagrams, key = { it.id }) { diag ->
            GlassDarkCard {
                Text(diag.title, style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                Text("${diag.parsedType.label} · ${diag.nodesCount} simpul", style = MaterialTheme.typography.bodySmall, color = TextMutedOnDark)
                OutlinedButton(onClick = { onShareSvg(diag.title, diag.svgContent) }) {
                    Text("Ekspor SVG", color = MintGlow)
                }
            }
        }
    }
}
