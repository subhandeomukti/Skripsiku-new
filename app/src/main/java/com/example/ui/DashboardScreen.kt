package com.example.ui

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AcademicDocument
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentStatus
import com.example.data.model.DocumentType
import com.example.data.model.UserProfile
import com.example.ui.theme.ActivityWaveChart
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CapsuleSearchBar
import com.example.ui.theme.CircularProgressRing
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
import com.example.ui.theme.WordCountBarChart

@Composable
fun DashboardScreen(
    profileState: UiState<UserProfile?>,
    documentsState: UiState<List<AcademicDocument>>,
    selectedDocId: String?,
    sections: List<DocumentSection>,
    onSelectDocument: (String) -> Unit,
    onOpenEditor: (String) -> Unit,
    onOpenNewDoc: (DocumentType) -> Unit,
    onDeleteDocument: (String) -> Unit,
    onUpdateProfile: (String, String, String, String, Long) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterType by remember { mutableStateOf<DocumentType?>(null) }
    var showProfileDialog by remember { mutableStateOf(false) }

    val profile = (profileState as? UiState.Success)?.data
    val docs = (documentsState as? UiState.Success)?.data.orEmpty()
    val filteredDocs = remember(docs, searchQuery, filterType) {
        docs.filter { doc ->
            val matchesType = filterType == null || doc.parsedDocType == filterType
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                doc.title.lowercase().contains(q) ||
                doc.campusName.lowercase().contains(q) ||
                doc.courseName.lowercase().contains(q)
            matchesType && matchesQuery
        }
    }

    val activeDoc = docs.firstOrNull { it.id == selectedDocId } ?: docs.firstOrNull()
    val totalWords = docs.sumOf { it.wordCount }.toInt()
    val completedChapters = if (activeDoc != null && activeDoc.sectionCount > 0) {
        activeDoc.completedSections.toFloat() / activeDoc.sectionCount.toFloat()
    } else 0f
    val progressPct = (completedChapters * 100).toInt()

    val barData = remember(sections, docs) {
        if (sections.isNotEmpty()) {
            sections.take(6).map { sec ->
                val short = sec.sectionTitle.split(" ").firstOrNull()?.take(6) ?: "Bab"
                short to sec.wordCount.toInt()
            }
        } else {
            docs.take(5).map { d -> d.parsedDocType.label.take(7) to d.wordCount.toInt() }
        }
    }

    val wavePoints = remember(sections, docs) {
        val raw = if (sections.isNotEmpty()) {
            sections.map { (it.wordCount.toFloat() + 10f) }
        } else {
            listOf(120f, 340f, 290f, 520f, 480f, 690f, (totalWords.toFloat().coerceAtLeast(100f)))
        }
        if (raw.size >= 2) raw else listOf(10f, 40f, 25f, 65f)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Brand Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF193631),
                            modifier = Modifier
                                .size(46.dp)
                                .border(1.5.dp, MintGlow.copy(alpha = 0.7f), CircleShape)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_skripsiku_mark_1797595747502),
                                contentDescription = "Ikon SkripsiKu",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "SkripsiKu",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextOnDark
                            )
                            Text(
                                text = "Halo, ${profile?.displayName ?: "Mahasiswa"} • EYD V",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMutedOnDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showProfileDialog = true },
                            modifier = Modifier.testTag("profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "Profil Akademik",
                                tint = TextOnDark
                            )
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Keluar Akun",
                                tint = MintGlow
                            )
                        }
                    }
                }
            }

            // Capsule Search Bar
            item {
                CapsuleSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Cari judul makalah, jurnal, skripsi, atau kampus...",
                    testTag = "dashboard_search_bar"
                )
            }

            // Analytics Summary Cards (Progress Ring + Word Bars + Activity Wave)
            item {
                FrostedLightCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Progres Naskah Aktif",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkDarkTeal
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = activeDoc?.title ?: "Belum ada naskah dipilih",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkMutedTeal,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatBadge(label = "${docs.size} Naskah")
                                StatBadge(label = "$totalWords Kata")
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        CircularProgressRing(
                            progress = completedChapters,
                            label = "$progressPct%",
                            subLabel = "Bab Selesai"
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassDarkCard(modifier = Modifier.weight(1f), contentPadding = 14.dp) {
                        Text(
                            text = "Kata per Bagian",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextOnDark
                        )
                        Spacer(Modifier.height(10.dp))
                        WordCountBarChart(bars = barData)
                    }
                    GlassDarkCard(modifier = Modifier.weight(1f), contentPadding = 14.dp) {
                        Text(
                            text = "Gelombang Aktivitas",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextOnDark
                        )
                        Spacer(Modifier.height(10.dp))
                        ActivityWaveChart(points = wavePoints)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Target: ${profile?.dailyWordGoal ?: 500} kata/hari",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedOnDark
                        )
                    }
                }
            }

            // Three Separated Document Creation Flows
            item {
                Text(
                    text = "Buat Dokumen Baru (3 Alur Terpisah)",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextOnDark
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CreateDocTypeCard(
                        title = "Makalah",
                        subtitle = "Tanpa Abstrak • Cover & Logo • A4 4-3-3-3",
                        icon = Icons.Rounded.Description,
                        onClick = { onOpenNewDoc(DocumentType.MAKALAH) },
                        testTag = "create_makalah_card"
                    )
                    CreateDocTypeCard(
                        title = "Artikel Jurnal",
                        subtitle = "Abstrak-IMRAD • Template 1/2 Kolom",
                        icon = Icons.AutoMirrored.Rounded.Article,
                        onClick = { onOpenNewDoc(DocumentType.JURNAL) },
                        testTag = "create_jurnal_card"
                    )
                    CreateDocTypeCard(
                        title = "Skripsi Lengkap",
                        subtitle = "SN-Dikti, UI, UGM, ITB, UB, IPB",
                        icon = Icons.Rounded.MenuBook,
                        onClick = { onOpenNewDoc(DocumentType.SKRIPSI) },
                        testTag = "create_skripsi_card"
                    )
                }
            }

            // Filter Pills
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChipPill("Semua", filterType == null) { filterType = null }
                    DocumentType.entries.forEach { type ->
                        FilterChipPill(type.label, filterType == type) { filterType = type }
                    }
                }
            }

            // Document List
            when (documentsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MintGlow)
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        GlassDarkCard {
                            Text(
                                text = documentsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CoralAlert
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    if (filteredDocs.isEmpty()) {
                        item {
                            FrostedLightCard {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoStories,
                                        contentDescription = null,
                                        tint = InkMutedTeal,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "Belum Ada Naskah Tersimpan",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkDarkTeal
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Pilih Makalah, Artikel Jurnal, atau Skripsi di atas untuk mulai menyusun dengan AI EYD V dan referensi DOI aktif.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkMutedTeal
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredDocs, key = { it.id }) { doc ->
                            val isSelected = doc.id == activeDoc?.id
                            DocumentListCard(
                                doc = doc,
                                isSelected = isSelected,
                                onClick = {
                                    onSelectDocument(doc.id)
                                    onOpenEditor(doc.id)
                                },
                                onDelete = { onDeleteDocument(doc.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        ProfileEditDialog(
            profile = profile,
            onDismiss = { showProfileDialog = false },
            onSave = { name, univ, prodi, nim, goal ->
                onUpdateProfile(name, univ, prodi, nim, goal)
                showProfileDialog = false
            }
        )
    }
}

@Composable
private fun StatBadge(label: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = DockActivePill.copy(alpha = 0.1f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = InkDarkTeal,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun CreateDocTypeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .width(196.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(22.dp),
        color = FrostedMintCardColor,
        contentColor = InkDarkTeal,
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = DockActivePill,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = MintGlow, modifier = Modifier.size(18.dp))
                    }
                }
                Icon(Icons.Rounded.Add, contentDescription = "Buat $title", tint = DockActivePill)
            }
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = InkMutedTeal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private val FrostedMintCardColor = Color(0xFFE8F0ED)

@Composable
private fun FilterChipPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) MintGlow else Color(0x55FFFFFF),
        contentColor = if (selected) InkDarkTeal else TextOnDark
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun DocumentListCard(
    doc: AcademicDocument,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = when (doc.parsedStatus) {
        DocumentStatus.COMPLETED -> MintSoftBadge
        DocumentStatus.REVIEW -> AmberSoft
        DocumentStatus.DRAFT -> Color(0xFFDCE7E3)
    }

    FrostedLightCard(
        onClick = onClick,
        modifier = Modifier.then(
            if (isSelected) Modifier.border(2.dp, MintGlow, RoundedCornerShape(24.dp)) else Modifier
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(shape = RoundedCornerShape(50), color = DockActivePill) {
                Text(
                    text = doc.parsedDocType.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MintGlow,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(50), color = statusColor) {
                    Text(
                        text = doc.parsedStatus.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkDarkTeal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus Naskah",
                        tint = InkMutedTeal,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = doc.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = InkDarkTeal,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = buildString {
                if (doc.campusName.isNotBlank()) append("${doc.campusName} • ")
                append("${doc.completedSections}/${doc.sectionCount} bagian • ${doc.wordCount} kata")
            },
            style = MaterialTheme.typography.bodyMedium,
            color = InkMutedTeal
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.EditNote, contentDescription = null, tint = DockActivePill, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Buka Editor & Asisten AI",
                style = MaterialTheme.typography.labelLarge,
                color = DockActivePill
            )
        }
    }
}

@Composable
private fun ProfileEditDialog(
    profile: UserProfile?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Long) -> Unit
) {
    var name by remember(profile) { mutableStateOf(profile?.displayName.orEmpty()) }
    var univ by remember(profile) { mutableStateOf(profile?.university.orEmpty()) }
    var prodi by remember(profile) { mutableStateOf(profile?.studyProgram.orEmpty()) }
    var nim by remember(profile) { mutableStateOf(profile?.nim.orEmpty()) }
    var goal by remember(profile) { mutableStateOf((profile?.dailyWordGoal ?: 500L).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Profil Akademik Mahasiswa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Lengkap") }, singleLine = true)
                OutlinedTextField(value = nim, onValueChange = { nim = it }, label = { Text("NIM / NPM") }, singleLine = true)
                OutlinedTextField(value = prodi, onValueChange = { prodi = it }, label = { Text("Program Studi") }, singleLine = true)
                OutlinedTextField(value = univ, onValueChange = { univ = it }, label = { Text("Universitas / Kampus") }, singleLine = true)
                OutlinedTextField(value = goal, onValueChange = { goal = it.filter { ch -> ch.isDigit() } }, label = { Text("Target Kata Harian") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(name, univ, prodi, nim, goal.toLongOrNull() ?: 500L)
                },
                colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White)
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
