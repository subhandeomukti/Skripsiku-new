package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AcademicDocument
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.UserProfile
import com.example.data.prayer.DailyPrayerSchedule
import com.example.data.prayer.PrayerRepository
import com.example.data.prayer.PrayerSettings
import com.example.data.usage.WordUsageSnapshot
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkMutedTeal
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MintSoftBadge
import com.example.ui.theme.StatusPill
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark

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
    isAdmin: Boolean = false,
    hasAppUpdate: Boolean = false,
    onOpenAdmin: () -> Unit = {},
    prayerSettings: PrayerSettings = PrayerSettings(),
    prayerSchedule: DailyPrayerSchedule? = null,
    onOpenPrayer: () -> Unit = {},
    onOpenElicit: () -> Unit = {},
    wordUsage: WordUsageSnapshot = WordUsageSnapshot(),
    onCheckWordUsageReset: () -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(prayerSchedule) {
        if (prayerSchedule != null) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }
    val nextPrayer = remember(prayerSchedule, nowMillis) {
        prayerSchedule?.let { PrayerRepository.computeNextPrayer(it, nowMillis) }
    }
    val profile = (profileState as? UiState.Success)?.data
    val docs = (documentsState as? UiState.Success)?.data.orEmpty()
    val filtered = remember(docs, query) {
        if (query.isBlank()) docs
        else docs.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.parsedDocType.label.contains(query, ignoreCase = true)
        }
    }
    val activeDoc = docs.firstOrNull { it.id == selectedDocId } ?: docs.firstOrNull()
    val totalWords = docs.sumOf { it.wordCount }
    val progress = if (activeDoc != null && activeDoc.targetWords > 0) {
        (activeDoc.wordCount.toFloat() / activeDoc.targetWords.toFloat()).coerceIn(0f, 1f)
    } else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Halo, ${profile?.displayName?.ifBlank { "Mahasiswa" } ?: "Mahasiswa"}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextOnDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Total $totalWords kata · ${docs.size} naskah akademik",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedOnDark
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenPrayer,
                        modifier = Modifier.testTag("open_prayer_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mosque,
                            contentDescription = "Pengingat Sholat",
                            tint = MintGlow
                        )
                    }
                    if (isAdmin) {
                        Box(contentAlignment = Alignment.Center) {
                            IconButton(
                                onClick = onOpenAdmin,
                                modifier = Modifier.testTag("open_admin_menu_button")
                            ) {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = "Menu Admin", tint = MintGlow)
                            }
                            if (hasAppUpdate) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 10.dp, end = 10.dp)
                                        .size(8.dp)
                                        .background(Color(0xFFEF4444), CircleShape)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(Icons.Rounded.Logout, contentDescription = "Keluar", tint = MintGlow)
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari judul makalah, jurnal, atau skripsi...", color = InkMutedTeal) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = InkMutedTeal) },
                shape = CircleShape,
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFFE8F0ED),
                    unfocusedContainerColor = Color(0xFFE8F0ED),
                    focusedTextColor = InkDarkTeal,
                    unfocusedTextColor = InkDarkTeal,
                    focusedBorderColor = MintGlow,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth().testTag("search_docs_input")
            )
        }

        item {
            GlassDarkCard(
                modifier = Modifier
                    .clickable { onOpenPrayer() }
                    .testTag("dashboard_prayer_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (prayerSettings.remindersEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.Mosque,
                        contentDescription = "Pengingat Sholat",
                        tint = MintGlow,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (nextPrayer != null) {
                                "Sholat Berikutnya: ${nextPrayer.prayer.label} · ${nextPrayer.timeText}"
                            } else {
                                "Pengingat Sholat Harian"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextOnDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (nextPrayer != null) {
                                "${prayerSchedule?.locationLabel ?: prayerSettings.city} · ${PrayerRepository.formatCountdown(nextPrayer.remainingMillis)}"
                            } else {
                                "Ketuk untuk memuat jadwal KEMENAG RI & aktifkan notifikasi"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedOnDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(
                        text = if (prayerSettings.remindersEnabled) "Aktif" else "Atur",
                        containerColor = if (prayerSettings.remindersEnabled) MintGlow else Color.White.copy(alpha = 0.16f),
                        contentColor = if (prayerSettings.remindersEnabled) InkDarkTeal else TextOnDark
                    )
                }
            }
        }

        item {
            FrostedLightCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(modifier = Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 10.dp.toPx()
                            drawArc(
                                color = InkDarkTeal.copy(alpha = 0.12f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = InkDarkTeal,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = Stroke(stroke, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkDarkTeal
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeDoc?.title?.ifBlank { "Belum ada naskah aktif" } ?: "Mulai Naskah Pertama",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkDarkTeal,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (activeDoc != null) {
                                "${activeDoc.wordCount} / ${activeDoc.targetWords} kata · ${activeDoc.completedSections}/${activeDoc.sectionCount} bagian"
                            } else {
                                "Pilih Makalah, Artikel Jurnal, atau Skripsi di bawah."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMutedTeal
                        )
                    }
                }
                if (sections.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    val maxSecWords = (sections.maxOfOrNull { it.wordCount } ?: 1L).coerceAtLeast(1L)
                    Canvas(modifier = Modifier.fillMaxWidth().height(54.dp)) {
                        val barCount = sections.size.coerceAtMost(10)
                        val gap = 8.dp.toPx()
                        val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(6f)
                        for (i in 0 until barCount) {
                            val ratio = (sections[i].wordCount.toFloat() / maxSecWords.toFloat()).coerceIn(0.08f, 1f)
                            val h = size.height * ratio
                            drawRect(
                                color = if (sections[i].completed) InkDarkTeal else InkMutedTeal.copy(alpha = 0.55f),
                                topLeft = Offset(i * (barW + gap), size.height - h),
                                size = Size(barW, h)
                            )
                        }
                    }
                }
            }
        }

        item {
            WordUsageCard(
                snapshot = wordUsage,
                isUnlimited = isAdmin,
                onExpiredReset = onCheckWordUsageReset
            )
        }

        item {
            Button(
                onClick = onOpenElicit,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MintGlow,
                    contentColor = InkDarkTeal
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier.fillMaxWidth().testTag("open_elicit_writer_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(24.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Subhan Deo Mukti AI",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkDarkTeal
                        )
                        Text(
                            text = "Tulis perintah > 5 pencarian jurnal asli > laporan bersitasi",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkDarkTeal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        item {
            Text("Buat Dokumen Baru", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DocumentType.entries.forEach { type ->
                    Button(
                        onClick = { onOpenNewDoc(type) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE8F0ED),
                            contentColor = InkDarkTeal
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f).testTag("new_${type.name.lowercase()}_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(type.shortLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            Text("Daftar Naskah Anda", style = MaterialTheme.typography.titleMedium, color = TextOnDark)
        }

        if (documentsState is UiState.Loading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MintGlow)
                }
            }
        } else if (filtered.isEmpty()) {
            item {
                GlassDarkCard {
                    Text("Belum ada naskah tersimpan. Ketuk Makalah, Jurnal, atau Skripsi untuk memulai.", color = TextMutedOnDark)
                }
            }
        } else {
            items(filtered, key = { it.id }) { doc ->
                val isSelected = doc.id == activeDoc?.id
                GlassDarkCard(
                    modifier = Modifier
                        .clickable {
                            onSelectDocument(doc.id)
                            onOpenEditor(doc.id)
                        }
                        .testTag("doc_card_${doc.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusPill(
                            text = doc.parsedDocType.shortLabel,
                            containerColor = if (isSelected) MintGlow else MintSoftBadge
                        )
                        IconButton(onClick = { onDeleteDocument(doc.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus naskah", tint = TextMutedOnDark)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = doc.title.ifBlank { "Tanpa Judul" },
                        style = MaterialTheme.typography.titleMedium,
                        color = TextOnDark,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${doc.wordCount} kata · ${doc.parsedCitationStyle.label} · ${doc.campusTemplate}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedOnDark
                    )
                }
            }
        }
    }
}
