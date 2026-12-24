package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.model.LibraryTemplateItem
import com.example.data.model.TemplateCategory
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkMutedTeal
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LuminousBlueGlow
import com.example.ui.theme.LuminousBlueLight
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MintSoftBadge
import com.example.ui.theme.StatusPill
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark

private enum class TemplateSortOrder(val label: String) {
    TERBARU("Terbaru"),
    POPULER("Populer")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateLibraryScreen(
    templates: List<LibraryTemplateItem>,
    myReportsCount: Int,
    onUseTemplate: (LibraryTemplateItem) -> Unit,
    onAskAiAboutTemplate: (LibraryTemplateItem) -> Unit,
    onOpenReportHub: (LibraryTemplateItem?) -> Unit,
    onNotify: (String) -> Unit,
    isDosenOrAdmin: Boolean = false,
    onAutoWriteWithAi: ((LibraryTemplateItem) -> Unit)? = null
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<TemplateCategory?>(null) }
    var selectedInstitution by remember { mutableStateOf("Semua") }
    var sortOrder by remember { mutableStateOf(TemplateSortOrder.POPULER) }
    var previewTemplate by remember { mutableStateOf<LibraryTemplateItem?>(null) }

    val roleFilteredTemplates = remember(templates, isDosenOrAdmin) {
        templates.filter { item ->
            val restricted = item.isDosenOnly ||
                item.parsedCategory == TemplateCategory.RPS_DOSEN ||
                com.example.data.model.AcademicTemplateCatalogHelper.isDosenOnlyTemplateId(item.campusTemplate)
            !restricted || isDosenOrAdmin
        }
    }

    val institutions = remember(roleFilteredTemplates) {
        val unique = roleFilteredTemplates.map { it.institution.trim() }.filter { it.isNotBlank() }.distinct().sorted()
        listOf("Semua") + unique
    }

    val filteredTemplates by remember(roleFilteredTemplates, searchQuery, selectedCategory, selectedInstitution, sortOrder) {
        derivedStateOf {
            val q = searchQuery.trim()
            val list = roleFilteredTemplates.filter { item ->
                val catOk = selectedCategory == null || item.parsedCategory == selectedCategory
                val instOk = selectedInstitution == "Semua" ||
                    item.institution.equals(selectedInstitution, ignoreCase = true)
                val qOk = q.isBlank() ||
                    item.name.contains(q, ignoreCase = true) ||
                    item.description.contains(q, ignoreCase = true) ||
                    item.institution.contains(q, ignoreCase = true) ||
                    item.creatorOrSource.contains(q, ignoreCase = true) ||
                    item.parsedCategory.label.contains(q, ignoreCase = true)
                catOk && instOk && qOk
            }
            when (sortOrder) {
                TemplateSortOrder.POPULER -> list.sortedByDescending { it.popularityScore }
                TemplateSortOrder.TERBARU -> list.sortedWith(
                    compareByDescending<LibraryTemplateItem> { it.updatedAt?.seconds ?: 0L }
                        .thenByDescending { it.createdAt?.seconds ?: 0L }
                        .thenByDescending { if (it.updatedLabel.contains("Desember", true)) 3 else if (it.updatedLabel.contains("November", true)) 2 else 1 }
                        .thenByDescending { it.popularityScore }
                )
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiquidGlassCard(
                shape = RoundedCornerShape(24.dp),
                padding = 16.dp,
                onClick = { onOpenReportHub(null) },
                modifier = Modifier.testTag("open_report_hub_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(com.example.ui.theme.PillSurfaceNeutral),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = "Laporkan atau Usulkan Template",
                            tint = com.example.ui.theme.InkPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Laporkan / Usulkan Template",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = com.example.ui.theme.InkPrimary
                        )
                        Text(
                            text = if (myReportsCount > 0) {
                                "Punya template kampus baru atau menemukan kendala? ($myReportsCount pengajuan)"
                            } else {
                                "Usulkan template kampusmu atau laporkan masalah format template"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedOnDark
                        )
                    }
                }
            }
        }

        item {
            GlassDarkCard(padding = 14.dp) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.LibraryBooks, contentDescription = null, tint = MintGlow, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Perpustakaan Template (${filteredTemplates.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextOnDark
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari nama template, kampus, atau jenis...", color = TextMutedOnDark) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MintGlow) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian", tint = TextMutedOnDark)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = com.example.ui.theme.ObsidianBlack,
                        unfocusedBorderColor = com.example.ui.theme.HairlineBorderStrong,
                        focusedTextColor = com.example.ui.theme.InkPrimary,
                        unfocusedTextColor = com.example.ui.theme.InkPrimary,
                        cursorColor = com.example.ui.theme.ObsidianBlack
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("template_search_input")
                )

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Semua", maxLines = 1) },
                        colors = darkChipColors(),
                        modifier = Modifier.height(48.dp).testTag("tpl_cat_all")
                    )
                    val visibleCategories = TemplateCategory.entries.filter {
                        it != TemplateCategory.RPS_DOSEN || isDosenOrAdmin
                    }
                    visibleCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.shortLabel, maxLines = 1) },
                            colors = darkChipColors(),
                            modifier = Modifier.height(48.dp).testTag("tpl_cat_${cat.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TemplateSortOrder.entries.forEach { order ->
                        FilterChip(
                            selected = sortOrder == order,
                            onClick = { sortOrder = order },
                            label = { Text("Urut: ${order.label}", maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = com.example.ui.theme.ObsidianBlack,
                                selectedLabelColor = Color.White,
                                containerColor = com.example.ui.theme.PillSurfaceNeutral,
                                labelColor = com.example.ui.theme.InkPrimary
                            ),
                            modifier = Modifier.height(48.dp).testTag("tpl_sort_${order.name.lowercase()}")
                        )
                    }
                    institutions.forEach { inst ->
                        FilterChip(
                            selected = selectedInstitution == inst,
                            onClick = { selectedInstitution = inst },
                            label = { Text(inst.take(26), maxLines = 1) },
                            colors = darkChipColors(),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }
        }

        if (filteredTemplates.isEmpty()) {
            item {
                FrostedLightCard {
                    Text(
                        text = "Template tidak ditemukan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkDarkTeal
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Coba ubah kata kunci pencarian atau usulkan template baru agar tim admin bisa menambahkannya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMutedTeal
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onOpenReportHub(null) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Usulkan Template Baru")
                    }
                }
            }
        } else {
            items(filteredTemplates, key = { it.id }) { item ->
                TemplateLibraryCard(
                    item = item,
                    onPreview = { previewTemplate = item },
                    onUse = { onUseTemplate(item) }
                )
            }
        }
    }

    val activePreview = previewTemplate
    if (activePreview != null) {
        TemplateDetailBottomSheet(
            item = activePreview,
            onDismiss = { previewTemplate = null },
            onUse = {
                previewTemplate = null
                onUseTemplate(activePreview)
            },
            onAskAi = {
                previewTemplate = null
                onAskAiAboutTemplate(activePreview)
            },
            onAutoWriteWithAi = if (
                isDosenOrAdmin &&
                onAutoWriteWithAi != null &&
                (com.example.data.model.AcademicTemplateCatalogHelper.isInstitutionalCatalogId(activePreview.campusTemplate) ||
                    com.example.data.model.LaporanPenelitianHelper.isLaporanTemplateId(activePreview.campusTemplate) ||
                    com.example.data.model.IazMakalahHelper.isIazMakalahTemplateId(activePreview.campusTemplate) ||
                    activePreview.campusTemplate == com.example.data.model.BaitulHikmahJournalHelper.TEMPLATE_ID)
            ) {
                {
                    previewTemplate = null
                    onAutoWriteWithAi(activePreview)
                }
            } else null,
            onReportIssue = {
                previewTemplate = null
                onOpenReportHub(activePreview)
            },
            onNotify = onNotify
        )
    }
}

@Composable
private fun TemplateLibraryCard(
    item: LibraryTemplateItem,
    onPreview: () -> Unit,
    onUse: () -> Unit
) {
    FrostedLightCard(padding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = item.parsedCategory.shortLabel,
                    containerColor = MintSoftBadge,
                    contentColor = InkDarkTeal
                )
                if (item.isBuiltin) {
                    StatusPill(
                        text = if (
                            com.example.data.model.AcademicTemplateCatalogHelper.isInstitutionalCatalogId(item.campusTemplate) ||
                            item.campusTemplate == com.example.data.model.IazMakalahHelper.TEMPLATE_ID ||
                            item.campusTemplate == com.example.data.model.BaitulHikmahJournalHelper.TEMPLATE_ID
                        ) "Wajib IAZ" else "Resmi",
                        containerColor = Color(0xFFDCFCE7),
                        contentColor = Color(0xFF166534)
                    )
                }
                if (item.isDosenOnly || com.example.data.model.AcademicTemplateCatalogHelper.isDosenOnlyTemplateId(item.campusTemplate)) {
                    StatusPill(
                        text = "Khusus Dosen",
                        containerColor = com.example.ui.theme.AccentCobaltSoft,
                        contentColor = com.example.ui.theme.AccentCobalt
                    )
                }
            }
            Text(
                text = item.updatedLabel,
                style = MaterialTheme.typography.labelSmall,
                color = InkMutedTeal
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = item.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = InkDarkTeal,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = item.description,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF1F2937),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Sumber: ${item.creatorOrSource} · ${item.institution}",
            style = MaterialTheme.typography.labelSmall,
            color = InkMutedTeal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = item.formatSummaryText(),
            style = MaterialTheme.typography.labelSmall,
            color = InkDarkTeal,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onPreview,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("preview_tpl_${item.id}")
            ) {
                Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp), tint = InkDarkTeal)
                Spacer(Modifier.size(6.dp))
                Text("Detail", color = InkDarkTeal, maxLines = 1)
            }
            Button(
                onClick = onUse,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
                modifier = Modifier
                    .weight(1.25f)
                    .height(48.dp)
                    .testTag("use_tpl_${item.id}")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Gunakan", maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TemplateDetailBottomSheet(
    item: LibraryTemplateItem,
    onDismiss: () -> Unit,
    onUse: () -> Unit,
    onAskAi: () -> Unit,
    onAutoWriteWithAi: (() -> Unit)? = null,
    onReportIssue: () -> Unit,
    onNotify: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val uriHandler = LocalUriHandler.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = com.example.ui.theme.SurfacePureWhite,
        contentColor = com.example.ui.theme.InkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    StatusPill(
                        text = item.parsedCategory.label,
                        containerColor = com.example.ui.theme.PillSurfaceNeutral,
                        contentColor = com.example.ui.theme.InkPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = com.example.ui.theme.InkPrimary
                    )
                    Text(
                        text = "${item.creatorOrSource} · ${item.institution} · Diperbarui ${item.updatedLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = com.example.ui.theme.InkSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup detail template", tint = com.example.ui.theme.InkSecondary)
                }
            }

            Text(item.description, style = MaterialTheme.typography.bodyMedium, color = com.example.ui.theme.InkPrimary)

            Surface(
                color = com.example.ui.theme.SurfaceSubtle,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, com.example.ui.theme.HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Spesifikasi Format", style = MaterialTheme.typography.labelLarge, color = com.example.ui.theme.InkPrimary, fontWeight = FontWeight.Bold)
                    Text(item.formatSummaryText(), style = MaterialTheme.typography.bodySmall, color = com.example.ui.theme.InkSecondary)
                    if (item.sectionsSummary.isNotBlank()) {
                        HorizontalDivider(color = com.example.ui.theme.HairlineBorder)
                        Text("Struktur Bagian", style = MaterialTheme.typography.labelMedium, color = com.example.ui.theme.InkPrimary, fontWeight = FontWeight.SemiBold)
                        Text(item.sectionsSummary, style = MaterialTheme.typography.bodySmall, color = com.example.ui.theme.InkSecondary)
                    }
                    if (item.rulesSummary.isNotBlank()) {
                        HorizontalDivider(color = com.example.ui.theme.HairlineBorder)
                        Text("Ketentuan Penulisan", style = MaterialTheme.typography.labelMedium, color = com.example.ui.theme.InkPrimary, fontWeight = FontWeight.SemiBold)
                        Text(item.rulesSummary, style = MaterialTheme.typography.bodySmall, color = com.example.ui.theme.InkSecondary)
                    }
                }
            }

            if (item.previewLines.isNotBlank()) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, com.example.ui.theme.HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, tint = InkDarkTeal, modifier = Modifier.size(18.dp))
                            Text("Pratinjau Kerangka Dokumen", style = MaterialTheme.typography.labelLarge, color = InkDarkTeal, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = item.previewLines,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Serif,
                                lineHeight = 19.sp
                            ),
                            color = Color(0xFF111827)
                        )
                    }
                }
            }

            if (item.fileUrl.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        runCatching { uriHandler.openUri(item.fileUrl) }
                            .onFailure { onNotify("Gagal membuka file template.") }
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = com.example.ui.theme.InkPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Buka Berkas Sumber Template", color = com.example.ui.theme.InkPrimary)
                }
            }

            Button(
                onClick = onUse,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.ObsidianBlack, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("detail_use_template_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.size(8.dp))
                Text("Gunakan Template", fontWeight = FontWeight.Bold)
            }

            if (onAutoWriteWithAi != null) {
                Button(
                    onClick = onAutoWriteWithAi,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.AccentCobalt, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("detail_autowrite_ai_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Susun dengan ${BuildConfig.APP_DISPLAY_NAME} AI", fontWeight = FontWeight.Bold)
                }
            }

            OutlinedButton(
                onClick = onAskAi,
                shape = CircleShape,
                border = BorderStroke(1.dp, com.example.ui.theme.HairlineBorderStrong),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("detail_ask_ai_template_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = com.example.ui.theme.InkPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("Tanya ${BuildConfig.APP_DISPLAY_NAME} AI tentang Template", color = com.example.ui.theme.InkPrimary)
            }

            TextButton(
                onClick = onReportIssue,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("detail_report_template_button")
            ) {
                Icon(Icons.Rounded.Flag, contentDescription = null, tint = com.example.ui.theme.CoralAlert, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Laporkan Masalah Template Ini", color = com.example.ui.theme.CoralAlert)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun darkChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = com.example.ui.theme.ObsidianBlack,
    selectedLabelColor = Color.White,
    containerColor = com.example.ui.theme.PillSurfaceNeutral,
    labelColor = com.example.ui.theme.InkPrimary
)
