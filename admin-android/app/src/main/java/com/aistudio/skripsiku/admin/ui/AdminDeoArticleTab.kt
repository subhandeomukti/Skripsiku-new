package com.aistudio.skripsiku.admin.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.skripsiku.admin.data.AdminAcademicRef
import com.aistudio.skripsiku.admin.data.AdminArticleLength
import com.aistudio.skripsiku.admin.data.AdminArticleStyle
import com.aistudio.skripsiku.admin.data.AdminSourceFilter
import com.aistudio.skripsiku.admin.data.clearPinnedDebugToken
import com.aistudio.skripsiku.admin.data.getStoredAppCheckDebugToken
import com.aistudio.skripsiku.admin.data.isCiDebugTokenEmbedded
import com.aistudio.skripsiku.admin.data.isManualDebugTokenPinned
import com.aistudio.skripsiku.admin.data.savePermanentDebugToken
import com.aistudio.skripsiku.admin.export.AdminArticleExporter
import com.aistudio.skripsiku.admin.ui.theme.CharcoalBase
import com.aistudio.skripsiku.admin.ui.theme.CharcoalCard
import com.aistudio.skripsiku.admin.ui.theme.CharcoalElevated
import com.aistudio.skripsiku.admin.ui.theme.CharcoalSoft
import com.aistudio.skripsiku.admin.ui.theme.DangerCoral
import com.aistudio.skripsiku.admin.ui.theme.GoldBorderStrong
import com.aistudio.skripsiku.admin.ui.theme.GoldBright
import com.aistudio.skripsiku.admin.ui.theme.GoldLine
import com.aistudio.skripsiku.admin.ui.theme.GoldMain
import com.aistudio.skripsiku.admin.ui.theme.GoldSubtle
import com.aistudio.skripsiku.admin.ui.theme.IceCard
import com.aistudio.skripsiku.admin.ui.theme.InkMuted
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import androidx.compose.ui.graphics.Color
import com.aistudio.skripsiku.admin.ui.theme.NeuInset
import com.aistudio.skripsiku.admin.ui.theme.NeuSurface
import com.aistudio.skripsiku.admin.ui.theme.OnCopperDark
import com.aistudio.skripsiku.admin.ui.theme.PlayfairDisplayFamily
import com.aistudio.skripsiku.admin.ui.theme.PlusJakartaSansFamily
import com.aistudio.skripsiku.admin.ui.theme.neuInset
import com.aistudio.skripsiku.admin.ui.theme.neuRaised
import com.aistudio.skripsiku.admin.ui.theme.PureCanvas
import com.aistudio.skripsiku.admin.ui.theme.SpotlightDarkBottom
import com.aistudio.skripsiku.admin.ui.theme.SpotlightDarkMid
import com.aistudio.skripsiku.admin.ui.theme.SpotlightDarkTop
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreen
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreenBorder
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreenSoft

@Composable
fun AdminDeoArticleTab(
    viewModel: AdminArticleViewModel,
    snackbarHostState: SnackbarHostState
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showTokenDialog by remember { mutableStateOf(false) }

    LaunchedEffect(ui.infoMessage) {
        val msg = ui.infoMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeInfo()
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = GoldMain,
        unfocusedBorderColor = Color.Transparent,
        focusedLabelColor = GoldBright,
        unfocusedLabelColor = InkSecondary,
        focusedTextColor = InkPrimary,
        unfocusedTextColor = InkPrimary,
        cursorColor = GoldMain,
        focusedContainerColor = NeuInset,
        unfocusedContainerColor = NeuInset
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureCanvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Soft Light Neumorphism Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .neuRaised(cornerRadius = 24.dp, elevation = 6.dp, backgroundColor = NeuSurface)
                    .clip(RoundedCornerShape(24.dp))
                    .background(NeuSurface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .neuInset(cornerRadius = 50.dp, depth = 2.dp, backgroundColor = NeuInset)
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = GoldMain,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "KHUSUS ARTIKEL  •  SINTA & JURNAL",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp,
                                    color = GoldBright
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .neuRaised(cornerRadius = 24.dp, elevation = 4.dp, backgroundColor = NeuSurface)
                                .clip(CircleShape)
                                .background(NeuSurface)
                                .clickable { showTokenDialog = true }
                                .testTag("deo_appcheck_token_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Key,
                                contentDescription = "Kelola Debug Token App Check",
                                tint = GoldMain,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Text(
                        text = "Deo AI Artikel",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.4).sp,
                        color = InkPrimary
                    )
                    Text(
                        text = "Khusus menyusun artikel ilmiah, jurnal, dan opini berbasis referensi asli dari SINTA/Garuda (ID), OpenAlex, Semantic Scholar, dan Crossref.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        // 2. Article Topic & Style Card
        item {
            FrostCard(containerColor = IceCard, border = BorderStroke(1.dp, GoldLine)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Topik & Format Artikel",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    OutlinedTextField(
                        value = ui.topic,
                        onValueChange = viewModel::onTopicChange,
                        label = { Text("Judul / Topik Artikel") },
                        placeholder = { Text("Contoh: Transformasi digital perbankan syariah di Indonesia") },
                        minLines = 2,
                        maxLines = 3,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deo_article_topic_input")
                    )

                    Text(
                        text = "Gaya Artikel",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AdminArticleStyle.entries.forEach { style ->
                            val selected = ui.style == style
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.onStyleChange(style) },
                                label = { Text(style.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = CharcoalSoft,
                                    labelColor = InkSecondary,
                                    selectedContainerColor = GoldMain,
                                    selectedLabelColor = OnCopperDark
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = GoldLine,
                                    selectedBorderColor = GoldBright
                                ),
                                modifier = Modifier.testTag("deo_style_${style.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = "Panjang Artikel",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AdminArticleLength.entries.forEach { len ->
                            val selected = ui.length == len
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.onLengthChange(len) },
                                label = {
                                    Text(
                                        len.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = CharcoalSoft,
                                    labelColor = InkSecondary,
                                    selectedContainerColor = GoldMain,
                                    selectedLabelColor = OnCopperDark
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = GoldLine,
                                    selectedBorderColor = GoldBright
                                ),
                                modifier = Modifier.testTag("deo_length_${len.name.lowercase()}")
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GoldSubtle,
                        border = BorderStroke(1.dp, GoldLine),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (ui.length.isMultiStageLong) {
                                "Mode Jurnal Lengkap (6 tahap): Abstrak Bahasa Indonesia & Inggris (tanpa sitasi), target 5.000–7.000 kata, dan Daftar Pustaka APA 7 otomatis."
                            } else {
                                "Otomatis menyertakan Abstrak Bahasa Indonesia & Inggris (tanpa sitasi) serta Daftar Pustaka APA 7."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldBright,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }

                    OutlinedTextField(
                        value = ui.extraInstruction,
                        onValueChange = viewModel::onExtraInstructionChange,
                        label = { Text("Catatan fokus penulisan (opsional)") },
                        placeholder = { Text("Contoh: Tekankan konteks pesantren atau regulasi OJK") },
                        singleLine = false,
                        maxLines = 3,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deo_extra_instruction_input")
                    )
                }
            }
        }

        // 3. Academic Reference Search Card (SINTA/Garuda, OpenAlex, Semantic Scholar, Crossref)
        item {
            FrostCard(containerColor = IceCard, border = BorderStroke(1.dp, GoldLine)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.MenuBook,
                                contentDescription = null,
                                tint = GoldMain,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Referensi Ilmiah",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary
                            )
                        }
                        if (ui.selectedRefIds.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = SuccessGreenSoft,
                                border = BorderStroke(1.dp, SuccessGreenBorder)
                            ) {
                                Text(
                                    text = "${ui.selectedRefIds.size} dipilih",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SuccessGreen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AdminSourceFilter.entries.forEach { src ->
                            val selected = ui.sourceFilter == src
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.onSourceFilterChange(src) },
                                label = { Text(src.label, maxLines = 1, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = CharcoalSoft,
                                    labelColor = InkSecondary,
                                    selectedContainerColor = if (src == AdminSourceFilter.SINTA) SuccessGreen else GoldMain,
                                    selectedLabelColor = OnCopperDark
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = GoldLine,
                                    selectedBorderColor = if (src == AdminSourceFilter.SINTA) SuccessGreen else GoldBright
                                ),
                                modifier = Modifier.testTag("deo_src_${src.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = ui.refSearchQuery,
                        onValueChange = viewModel::onRefQueryChange,
                        label = { Text("Kata kunci khusus (opsional)") },
                        placeholder = { Text("Kosongkan untuk pakai topik artikel") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deo_ref_query_input")
                    )

                    OutlinedButton(
                        onClick = viewModel::searchReferences,
                        enabled = !ui.isSearchingRefs && !ui.isGenerating,
                        border = BorderStroke(1.dp, GoldBorderStrong),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("deo_search_refs_button")
                    ) {
                        if (ui.isSearchingRefs) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = GoldBright
                            )
                        } else {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (ui.isSearchingRefs) "Mencari Jurnal..." else "Cari Referensi SINTA & Jurnal",
                            color = GoldBright,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (ui.references.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${ui.references.size} sumber ditemukan",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { viewModel.selectAllTopReferences(6) }) {
                                    Text("Pilih 6", color = GoldBright, fontSize = 12.sp)
                                }
                                TextButton(onClick = viewModel::clearSelectedReferences) {
                                    Text("Reset", color = InkSecondary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Reference Items List
        items(ui.references, key = { it.id }) { ref ->
            ReferenceSelectCard(
                ref = ref,
                selected = ref.id in ui.selectedRefIds,
                onToggle = { viewModel.toggleReference(ref.id) },
                onOpenLink = {
                    val target = ref.bestUrl
                    if (target.startsWith("http")) {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                        }.onFailure {
                            viewModel.showInfo("Tidak dapat membuka tautan sumber.")
                        }
                    }
                }
            )
        }

        // 4. Primary Action Button (Generate or Stop)
        item {
            if (ui.isGenerating || ui.isSearchingRefs) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = GoldSubtle,
                    border = BorderStroke(1.dp, GoldBorderStrong),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = GoldBright
                            )
                            Text(
                                text = ui.statusLabel.ifBlank { "Memproses..." },
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldBright,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = viewModel::stopActiveTask,
                                modifier = Modifier.testTag("deo_stop_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Stop,
                                    contentDescription = "Hentikan proses",
                                    tint = DangerCoral
                                )
                            }
                        }
                        if (ui.isGenerating && ui.length.isMultiStageLong) {
                            val progress = (ui.wordCount.toFloat() / ui.length.minWords.toFloat()).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { progress },
                                color = GoldMain,
                                trackColor = NeuInset,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                            Text(
                                text = "Tahap ${(ui.currentStageIndex + 1).coerceAtMost(ui.totalStageCount)}/${ui.totalStageCount} • ${ui.wordCount} / ${ui.length.wordTarget}",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary
                            )
                        }
                    }
                }
            }

            if (!ui.isGenerating) {
                Button(
                    onClick = viewModel::generateArticle,
                    enabled = !ui.isSearchingRefs,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldMain,
                        contentColor = OnCopperDark
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("deo_generate_article_button")
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (ui.selectedRefIds.isNotEmpty()) {
                            "Buat Artikel (${ui.selectedRefIds.size} Referensi)"
                        } else {
                            "Cari Referensi & Buat Artikel"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // 5. Status / Error Banner (amber with Continue for partial output, red for blocking errors)
        ui.errorMessage?.let { err ->
            item {
                val isPartial = ui.isPartialResult && !ui.isAppCheckError
                val cardBg = if (isPartial) GoldSubtle else DangerCoral.copy(alpha = 0.14f)
                val cardBorder = if (isPartial) GoldBorderStrong else DangerCoral.copy(alpha = 0.45f)
                val iconTint = if (isPartial) GoldBright else DangerCoral
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isPartial) Icons.Rounded.Info else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary,
                                lineHeight = 18.sp
                            )
                        }
                        if (isPartial) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = viewModel::continueArticle,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GoldMain,
                                        contentColor = OnCopperDark
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("deo_continue_article_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Lanjutkan", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = viewModel::generateArticle,
                                    border = BorderStroke(1.dp, GoldBorderStrong),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("deo_restart_article_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = GoldBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Buat Ulang", color = GoldBright, fontSize = 12.sp, maxLines = 1)
                                }
                            }
                        } else if (ui.isAppCheckError) {
                            val token = getStoredAppCheckDebugToken(context)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!token.isNullOrBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            copyToClipboard(context, "App Check Debug Token", token)
                                            viewModel.showInfo("Debug Token disalin.")
                                        },
                                        border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.6f)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.ContentCopy,
                                            contentDescription = null,
                                            tint = InkPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Salin Token", color = InkPrimary, fontSize = 12.sp, maxLines = 1)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { showTokenDialog = true },
                                    border = BorderStroke(1.dp, GoldBorderStrong),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Key,
                                        contentDescription = null,
                                        tint = GoldBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pin Permanen", color = GoldBright, fontSize = 12.sp, maxLines = 1)
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = viewModel::generateArticle,
                                border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("deo_retry_article_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = InkPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Coba Lagi", color = InkPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // 6. Generated Article Output Card
        if (ui.generatedArticle.isNotBlank()) {
            item {
                FrostCard(
                    containerColor = CharcoalElevated,
                    border = BorderStroke(1.dp, GoldBorderStrong)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Hasil Artikel Deo AI",
                                    fontFamily = PlayfairDisplayFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GoldBright
                                )
                                Text(
                                    text = "${ui.wordCount} kata • ${ui.usedReferences.size} referensi terverifikasi",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = GoldSubtle,
                                border = BorderStroke(1.dp, GoldBorderStrong)
                            ) {
                                Text(
                                    text = ui.style.label,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldBright,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = GoldLine)

                        SelectionContainer {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ui.generatedArticle.lines().forEach { rawLine ->
                                    val line = rawLine.trimEnd()
                                    when {
                                        line.isBlank() -> Spacer(Modifier.height(4.dp))
                                        line.startsWith("### ") -> Text(
                                            text = line.removePrefix("### ").trim(),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = GoldBright,
                                            modifier = Modifier.padding(top = 6.dp)
                                        )
                                        line.startsWith("## ") -> Text(
                                            text = line.removePrefix("## ").trim(),
                                            fontFamily = PlayfairDisplayFamily,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = GoldMain,
                                            modifier = Modifier.padding(top = 8.dp)
                                        )
                                        line.startsWith("# ") -> Text(
                                            text = line.removePrefix("# ").trim(),
                                            fontFamily = PlayfairDisplayFamily,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = InkPrimary,
                                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                                        )
                                        line.startsWith("- ") || line.startsWith("* ") -> Text(
                                            text = parseInlineMarkdown("• ${line.drop(2).trim()}"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkPrimary,
                                            lineHeight = 22.sp,
                                            modifier = Modifier.padding(start = 6.dp)
                                        )
                                        else -> Text(
                                            text = parseInlineMarkdown(line),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkPrimary,
                                            lineHeight = 22.sp
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = GoldLine)

                        // Unduh PDF & Word (.docx)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.exportArticlePdf(context) },
                                enabled = !ui.isGenerating && !ui.isExporting,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldMain,
                                    contentColor = OnCopperDark,
                                    disabledContainerColor = CharcoalSoft,
                                    disabledContentColor = InkMuted
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("deo_export_pdf_button")
                            ) {
                                Icon(
                                    Icons.Rounded.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (ui.isExporting) "Menyimpan..." else "Unduh PDF",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = { viewModel.exportArticleDocx(context) },
                                enabled = !ui.isGenerating && !ui.isExporting,
                                border = BorderStroke(1.dp, GoldBorderStrong),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("deo_export_word_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Unduh Word",
                                    color = GoldBright,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        ui.lastExportedFile?.let { exported ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SuccessGreenSoft,
                                border = BorderStroke(1.dp, SuccessGreenBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.FolderOpen,
                                        contentDescription = null,
                                        tint = SuccessGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${exported.formatLabel} siap dibuka",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SuccessGreen
                                        )
                                        Text(
                                            text = exported.displayLocation,
                                            fontSize = 10.sp,
                                            color = InkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            AdminArticleExporter.openExportedFile(context, exported)
                                                .onFailure {
                                                    viewModel.showInfo("Tidak ada aplikasi pembuka ${exported.formatLabel}.")
                                                }
                                        },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Buka", color = SuccessGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    IconButton(
                                        onClick = {
                                            AdminArticleExporter.shareExportedFile(context, exported)
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.Share,
                                            contentDescription = "Bagikan file",
                                            tint = SuccessGreen,
                                            modifier = Modifier.size(18.dp)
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
                                    copyToClipboard(context, "Artikel Deo AI", ui.generatedArticle)
                                    viewModel.showInfo("Artikel disalin ke clipboard.")
                                },
                                border = BorderStroke(1.dp, GoldLine),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("deo_copy_article_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Salin", color = InkPrimary, fontSize = 12.sp, maxLines = 1)
                            }
                            if (ui.usedReferences.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        val bib = viewModel.formatSelectedBibliography()
                                        copyToClipboard(context, "Daftar Pustaka APA 7", bib)
                                        viewModel.showInfo("Daftar pustaka APA 7 disalin.")
                                    },
                                    border = BorderStroke(1.dp, SuccessGreenBorder),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .height(48.dp)
                                        .testTag("deo_copy_bib_button")
                                ) {
                                    Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pustaka", color = SuccessGreen, fontSize = 12.sp, maxLines = 1)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, ui.topic.ifBlank { "Artikel Deo AI" })
                                        putExtra(Intent.EXTRA_TEXT, ui.generatedArticle)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Bagikan Artikel"))
                                },
                                border = BorderStroke(1.dp, GoldLine),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("deo_share_article_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Bagikan artikel", tint = InkPrimary, modifier = Modifier.size(16.dp))
                            }
                        }

                        Text(
                            text = "Deo AI merujuk pada metadata publik & abstrak resmi SINTA/Garuda, OpenAlex, Semantic Scholar, dan Crossref tanpa mengarang sitasi fiktif. Periksa kembali sebelum publikasi.",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }

    if (showTokenDialog) {
        val ciEmbedded = remember { isCiDebugTokenEmbedded() }
        var manualPinned by remember { mutableStateOf(isManualDebugTokenPinned(context)) }
        var activeToken by remember { mutableStateOf(getStoredAppCheckDebugToken(context).orEmpty()) }
        var tokenInput by remember { mutableStateOf("") }

        val statusTitle = when {
            manualPinned -> "Token manual dipin permanen di HP ini"
            ciEmbedded -> "Token permanen otomatis disematkan dari GitHub Secret"
            else -> "Menggunakan token acak lokal (Secret CI belum diisi)"
        }
        val statusAccent = when {
            manualPinned || ciEmbedded -> SuccessGreen
            else -> GoldBright
        }
        val statusBg = when {
            manualPinned || ciEmbedded -> SuccessGreenSoft
            else -> GoldSubtle
        }
        val statusBorder = when {
            manualPinned || ciEmbedded -> SuccessGreenBorder
            else -> GoldBorderStrong
        }

        AlertDialog(
            onDismissRequest = { showTokenDialog = false },
            containerColor = CharcoalCard,
            titleContentColor = InkPrimary,
            textContentColor = InkSecondary,
            shape = RoundedCornerShape(22.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "App Check Debug Token",
                        fontFamily = PlayfairDisplayFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        color = InkPrimary
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = statusBg,
                        border = BorderStroke(1.dp, statusBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = statusAccent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }

                    if (activeToken.isNotBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Token aktif saat ini:",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = NeuInset,
                                border = BorderStroke(1.dp, GoldLine),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                SelectionContainer {
                                    Text(
                                        text = activeToken,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = InkPrimary,
                                        lineHeight = 16.sp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    copyToClipboard(context, "App Check Debug Token", activeToken)
                                    viewModel.showInfo("Debug token aktif disalin.")
                                },
                                border = BorderStroke(1.dp, GoldBorderStrong),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("deo_dialog_copy_token_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Salin Token Aktif", color = GoldBright, fontSize = 12.sp)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = { Text("Tempel Token Terdaftar (Firebase)") },
                        placeholder = { Text("Contoh: xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx", fontSize = 11.sp, color = InkMuted) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deo_dialog_token_input")
                    )

                    Text(
                        text = "Agar permanen di setiap reinstall/build baru, simpan token yang sama di GitHub Secret FIREBASE_APPCHECK_DEBUG_TOKEN (atau FIREBASE_ADMIN_APPCHECK_DEBUG_TOKEN) dan daftarkan di Firebase Console > App Check > Apps > com.aistudio.skripsiku.admin > Manage debug tokens.",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                        lineHeight = 16.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val saved = savePermanentDebugToken(context, tokenInput)
                        if (saved) {
                            manualPinned = true
                            activeToken = getStoredAppCheckDebugToken(context).orEmpty()
                            tokenInput = ""
                            showTokenDialog = false
                            viewModel.showInfo("Token disimpan permanen. Tutup & buka ulang KALAM Admin agar aktif.")
                        } else {
                            viewModel.showInfo("Token tidak valid (minimal 16 karakter).")
                        }
                    },
                    enabled = tokenInput.trim().length >= 16,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldMain,
                        contentColor = OnCopperDark,
                        disabledContainerColor = CharcoalElevated,
                        disabledContentColor = InkMuted
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("deo_dialog_save_token_button")
                ) {
                    Text("Simpan Permanen", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (manualPinned) {
                        TextButton(
                            onClick = {
                                clearPinnedDebugToken(context)
                                manualPinned = false
                                activeToken = getStoredAppCheckDebugToken(context).orEmpty()
                                showTokenDialog = false
                                viewModel.showInfo("Pin manual dihapus. Tutup & buka ulang aplikasi.")
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("deo_dialog_reset_token_button")
                        ) {
                            Text("Reset", color = DangerCoral, fontSize = 12.sp)
                        }
                    }
                    TextButton(
                        onClick = { showTokenDialog = false },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("deo_dialog_close_token_button")
                    ) {
                        Text("Tutup", color = InkSecondary, fontSize = 12.sp)
                    }
                }
            }
        )
    }
}

@Composable
private fun ReferenceSelectCard(
    ref: AdminAcademicRef,
    selected: Boolean,
    onToggle: () -> Unit,
    onOpenLink: () -> Unit
) {
    val isSinta = ref.sourceDb.startsWith("SINTA")
    val refBg = if (selected) GoldSubtle else NeuSurface
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (selected) Modifier.neuInset(cornerRadius = 18.dp, depth = 3.dp, backgroundColor = refBg)
                else Modifier.neuRaised(cornerRadius = 18.dp, elevation = 4.dp, backgroundColor = refBg)
            )
            .clip(RoundedCornerShape(18.dp))
            .background(refBg)
            .clickable(onClick = onToggle)
            .testTag("deo_ref_card_${ref.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (selected) "Referensi dipilih" else "Pilih referensi",
                    tint = if (selected) GoldBright else InkMuted,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(20.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = ref.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = InkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${ref.authors} • ${ref.year.ifBlank { "t.t." }}${if (ref.journalName.isNotBlank()) " • ${ref.journalName}" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (ref.bestUrl.isNotBlank()) {
                    IconButton(onClick = onOpenLink) {
                        Icon(
                            Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Buka tautan jurnal",
                            tint = GoldMain,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isSinta) SuccessGreenSoft else CharcoalSoft,
                    border = BorderStroke(1.dp, if (isSinta) SuccessGreenBorder else GoldLine)
                ) {
                    Text(
                        text = ref.sourceDb,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSinta) SuccessGreen else GoldBright,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (ref.doiVerified) {
                    Surface(
                        shape = CircleShape,
                        color = SuccessGreenSoft,
                        border = BorderStroke(1.dp, SuccessGreenBorder.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(11.dp))
                            Text("DOI", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                        }
                    }
                }
                if (ref.citationCount > 0) {
                    Text(
                        text = "${ref.citationCount} sitasi",
                        fontSize = 10.5.sp,
                        color = InkSecondary
                    )
                }
            }

            if (ref.directQuote.isNotBlank() && !ref.directQuote.startsWith("Kutipan langsung belum tersedia")) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(CharcoalBase.copy(alpha = 0.55f))
                        .border(1.dp, GoldLine, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "\"${ref.directQuote}\"",
                        style = MaterialTheme.typography.labelSmall,
                        fontStyle = FontStyle.Italic,
                        color = InkSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun parseInlineMarkdown(text: String): AnnotatedString = buildAnnotatedString {
    val inlineRegex = Regex("""\*\*(.+?)\*\*|\*([^\*\n]+?)\*""")
    var cursor = 0
    for (match in inlineRegex.findAll(text)) {
        if (match.range.first > cursor) {
            append(text.substring(cursor, match.range.first))
        }
        val boldText = match.groups[1]?.value
        val italicText = match.groups[2]?.value
        when {
            boldText != null -> withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = GoldBright)) {
                append(boldText)
            }
            italicText != null -> withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = InkPrimary)) {
                append(italicText)
            }
        }
        cursor = match.range.last + 1
    }
    if (cursor < text.length) {
        append(text.substring(cursor))
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
}
