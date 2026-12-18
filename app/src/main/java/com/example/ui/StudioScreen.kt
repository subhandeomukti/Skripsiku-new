package com.example.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ai.LayeredDiagramSpec
import com.example.data.model.AcademicDocument
import com.example.data.model.DiagramItem
import com.example.data.model.DiagramType
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.FrostedMintSurface
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkMutedTeal
import com.example.ui.theme.MintGlow
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.TealBottom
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
    onGenerateDiagram: (String?, String, DiagramType) -> Unit,
    onShareSvg: (String, String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Studio Diagram Berlapis, 1 = Parafrase AI

    var diagramTopic by remember(activeDoc?.id) { mutableStateOf(activeDoc?.title.orEmpty()) }
    var diagramType by remember { mutableStateOf(DiagramType.KERANGKA_PEMIKIRAN) }

    var paraInput by remember { mutableStateOf("") }
    var paraMode by remember { mutableStateOf("Baku Akademik (EYD V)") }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Studio Diagram & Parafrase", style = MaterialTheme.typography.headlineMedium, color = TextOnDark)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Studio Diagram Berlapis", "Parafrase Anti-Plagiasi").forEachIndexed { idx, label ->
                    val selected = subTab == idx
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable { subTab = idx },
                        shape = RoundedCornerShape(50),
                        color = if (selected) MintGlow else Color(0x45FFFFFF),
                        contentColor = if (selected) InkDarkTeal else TextOnDark
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            }

            if (subTab == 0) {
                GlassDarkCard {
                    Text("Generator Diagram Kerangka Pemikiran & Alur (SVG)", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = diagramTopic,
                        onValueChange = { diagramTopic = it },
                        label = { Text("Topik / Variabel Penelitian") },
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
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DiagramType.entries.forEach { dt ->
                            FilterChip(
                                selected = diagramType == dt,
                                onClick = { diagramType = dt },
                                label = { Text(dt.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MintGlow,
                                    selectedLabelColor = InkDarkTeal,
                                    labelColor = TextOnDark
                                )
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onGenerateDiagram(activeDoc?.id, diagramTopic, diagramType) },
                        enabled = !isGeneratingDiagram && diagramTopic.isNotBlank(),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = MintGlow, contentColor = InkDarkTeal),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_diagram_button")
                    ) {
                        if (isGeneratingDiagram) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = InkDarkTeal, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Menyusun Diagram Berlapis...")
                        } else {
                            Icon(Icons.Rounded.AccountTree, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Buat Diagram Berlapis AI", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (diagramSpec != null) {
                    FrostedLightCard {
                        Text(diagramSpec.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkDarkTeal)
                        Spacer(Modifier.height(10.dp))
                        LayeredDiagramCanvas(spec = diagramSpec)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(diagramSpec.svgContent))
                                    onNotify("Kode SVG diagram disalin.")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Salin SVG")
                            }
                            Button(
                                onClick = { onShareSvg(diagramSpec.title, diagramSpec.svgContent) },
                                colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Bagikan .SVG")
                            }
                        }
                    }
                }

                if (savedDiagrams.isNotEmpty()) {
                    Text("Diagram Tersimpan (${savedDiagrams.size})", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                    savedDiagrams.forEach { item ->
                        GlassDarkCard(contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium, color = TextOnDark)
                                    Text("${item.parsedDiagramType.label} • ${item.nodesCount} simpul", style = MaterialTheme.typography.labelSmall, color = TextMutedOnDark)
                                }
                                OutlinedButton(onClick = { onShareSvg(item.title, item.svgContent) }) {
                                    Text("Ekspor SVG", color = MintGlow)
                                }
                            }
                        }
                    }
                }
            } else {
                // Parafrase AI Anti-Plagiasi
                FrostedLightCard {
                    Text("Parafrase AI Anti-Plagiasi (EYD V)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkDarkTeal)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Baku Akademik (EYD V)", "Ringkas & Padat", "Parafrase Mendalam").forEach { md ->
                            FilterChip(
                                selected = paraMode == md,
                                onClick = { paraMode = md },
                                label = { Text(md) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = paraInput,
                        onValueChange = { paraInput = it },
                        label = { Text("Tempel paragraf yang ingin diparafrase") },
                        minLines = 5,
                        maxLines = 12,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = InkDarkTeal,
                            unfocusedTextColor = InkDarkTeal,
                            focusedBorderColor = DockActivePill
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("paraphrase_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onParaphrase(paraInput, paraMode) },
                        enabled = paraInput.isNotBlank() && paraphraseState !is AiTaskState.Loading && paraphraseState !is AiTaskState.Streaming,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("paraphrase_button")
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Parafrasekan Sekarang", fontWeight = FontWeight.Bold)
                    }
                }

                when (paraphraseState) {
                    is AiTaskState.Loading -> {
                        GlassDarkCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MintGlow, strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(paraphraseState.statusLabel, color = TextOnDark)
                            }
                        }
                    }
                    is AiTaskState.Streaming -> {
                        FrostedLightCard {
                            Text("Hasil Parafrase (Live)", style = MaterialTheme.typography.titleMedium, color = InkDarkTeal)
                            Spacer(Modifier.height(6.dp))
                            Text(paraphraseState.text, style = MaterialTheme.typography.bodyLarge, color = InkDarkTeal)
                        }
                    }
                    is AiTaskState.Success -> {
                        FrostedLightCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Hasil Parafrase EYD V", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkDarkTeal)
                                OutlinedButton(onClick = {
                                    clipboard.setText(AnnotatedString(paraphraseState.text))
                                    onNotify("Hasil parafrase disalin.")
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Salin")
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(paraphraseState.text, style = MaterialTheme.typography.bodyLarge, color = InkDarkTeal)
                        }
                    }
                    is AiTaskState.Error -> {
                        GlassDarkCard { Text(paraphraseState.message, color = CoralAlert) }
                    }
                    AiTaskState.Idle -> Unit
                }
            }
        }
    }
}

@Composable
private fun LayeredDiagramCanvas(spec: LayeredDiagramSpec) {
    val textMeasurer = rememberTextMeasurer()
    val layers = remember(spec) { spec.nodes.groupBy { it.layer }.toSortedMap() }
    val canvasHeight = (layers.size * 105 + 30).coerceAtLeast(240).dp

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = TealBottom,
        modifier = Modifier.fillMaxWidth().height(canvasHeight)
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            val centers = mutableMapOf<String, Pair<Offset, Float>>()
            var rowIdx = 0
            val rowStep = if (layers.isNotEmpty()) size.height / layers.size else size.height
            for ((_, nodes) in layers) {
                val count = nodes.size.coerceAtLeast(1)
                val boxW = ((size.width - (count + 1) * 14f) / count).coerceAtMost(210f)
                val boxH = (rowStep * 0.64f).coerceIn(52f, 82f)
                val gap = (size.width - count * boxW) / (count + 1)
                val y = rowIdx * rowStep + (rowStep - boxH) / 2f

                nodes.forEachIndexed { colIdx, node ->
                    val x = gap + colIdx * (boxW + gap)
                    centers[node.id] = Offset(x + boxW / 2f, y) to boxH
                    drawRoundRect(
                        color = FrostedMintSurface,
                        topLeft = Offset(x, y),
                        size = Size(boxW, boxH),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                    drawRoundRect(
                        color = MintGlow,
                        topLeft = Offset(x, y),
                        size = Size(boxW, boxH),
                        cornerRadius = CornerRadius(14f, 14f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    val measured = textMeasurer.measure(
                        text = node.label,
                        style = TextStyle(
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = InkDarkTeal
                        ),
                        constraints = androidx.compose.ui.unit.Constraints(maxWidth = (boxW - 12f).toInt().coerceAtLeast(20))
                    )
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            x + (boxW - measured.size.width) / 2f,
                            y + (boxH - measured.size.height) / 2f
                        )
                    )
                }
                rowIdx++
            }

            spec.edges.forEach { edge ->
                val from = centers[edge.fromId]
                val to = centers[edge.toId]
                if (from != null && to != null) {
                    val start = Offset(from.first.x, from.first.y + from.second)
                    val end = to.first
                    drawLine(
                        color = MintGlow,
                        start = start,
                        end = end,
                        strokeWidth = 2.dp.toPx()
                    )
                    drawCircle(color = MintGlow, radius = 4.dp.toPx(), center = end)
                }
            }
        }
    }
}
