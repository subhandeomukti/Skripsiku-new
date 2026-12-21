package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AcademicDocument
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.IazMakalahLogoProvider
import com.example.data.model.UserProfile
import com.example.data.prayer.DailyPrayerSchedule
import com.example.data.prayer.PrayerRepository
import com.example.data.prayer.PrayerSettings
import com.example.data.usage.WordUsageSnapshot
import com.example.ui.theme.GlassIconFill
import com.example.ui.theme.GlassSearchBottom
import com.example.ui.theme.GlassSearchTop
import com.example.ui.theme.GlowingActionPill
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LuminousBlue
import com.example.ui.theme.LuminousBlueGlow
import com.example.ui.theme.LuminousBlueLight
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MintSoftBadge
import com.example.ui.theme.StatusPill
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark
import com.example.ui.theme.UnreadDotRed
import kotlinx.coroutines.delay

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
    latestVersionName: String? = null,
    onOpenAppUpdate: () -> Unit = {},
    onOpenAdmin: () -> Unit = {},
    prayerSettings: PrayerSettings = PrayerSettings(),
    prayerSchedule: DailyPrayerSchedule? = null,
    playingAdzanTitle: String? = null,
    onStopAdzan: () -> Unit = {},
    onOpenPrayer: () -> Unit = {},
    onOpenGuide: () -> Unit = {},
    onOpenElicit: () -> Unit = {},
    onOpenIazJournal: () -> Unit = {},
    onOpenIazMakalah: () -> Unit = {},
    onOpenAiAssistant: () -> Unit = {},
    onOpenTemplateLibrary: () -> Unit = {},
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

    val textShadow = remember {
        Shadow(
            color = Color(0x66000000),
            offset = Offset(0f, 2f),
            blurRadius = 6f
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header: Greeting + 3 frosted glass action buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Halo, ${profile?.displayName?.ifBlank { "Mahasiswa" } ?: "Mahasiswa"}",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            shadow = textShadow
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Total $totalWords kata · ${docs.size} naskah akademik",
                        style = MaterialTheme.typography.bodySmall.copy(shadow = textShadow),
                        color = Color(0xFFF1F5F9),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    FrostedHeaderActionButton(
                        icon = Icons.Rounded.HelpOutline,
                        contentDescription = "Panduan Aplikasi",
                        onClick = onOpenGuide,
                        testTag = "open_guide_menu_button"
                    )
                    FrostedHeaderActionButton(
                        icon = Icons.Rounded.Mosque,
                        contentDescription = "Pengingat Sholat",
                        onClick = onOpenPrayer,
                        testTag = "open_prayer_menu_button"
                    )
                    if (isAdmin) {
                        FrostedHeaderActionButton(
                            icon = Icons.Rounded.AdminPanelSettings,
                            contentDescription = "Menu Admin",
                            onClick = onOpenAdmin,
                            showBadgeDot = hasAppUpdate,
                            testTag = "open_admin_menu_button"
                        )
                    }
                    FrostedHeaderActionButton(
                        icon = Icons.Rounded.Logout,
                        contentDescription = "Keluar",
                        onClick = onSignOut,
                        testTag = "sign_out_button"
                    )
                }
            }
        }

        // Translucent frosted glass search pill
        item {
            LiquidGlassSearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Cari judul makalah, jurnal, atau skripsi...",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_docs_input")
            )
        }

        if (hasAppUpdate) {
            item {
                LiquidGlassCard(
                    shape = RoundedCornerShape(24.dp),
                    padding = 12.dp,
                    onClick = onOpenAppUpdate,
                    modifier = Modifier.testTag("dashboard_app_update_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MintGlow),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = "Pembaruan Aplikasi Tersedia",
                                tint = Color(0xFF0A2E2B),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Update SkripsiKu ${latestVersionName?.let { "v$it " } ?: ""}Tersedia",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextOnDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Ketuk untuk pasang pembaruan langsung tanpa hapus aplikasi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MintGlow,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MintGlow
                        )
                    }
                }
            }
        }

        // Prayer Reminder Glass Pill Card
        item {
            LiquidGlassCard(
                shape = RoundedCornerShape(28.dp),
                padding = 12.dp,
                onClick = onOpenPrayer,
                modifier = Modifier.testTag("dashboard_prayer_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.size(44.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(Color(0x40FFFFFF))
                                .border(
                                    width = 1.dp,
                                    color = Color(0x80FFFFFF),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (prayerSettings.remindersEnabled) {
                                    Icons.Rounded.NotificationsActive
                                } else {
                                    Icons.Rounded.Notifications
                                },
                                contentDescription = "Pengingat Sholat",
                                tint = Color.White,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        if (prayerSettings.remindersEnabled) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 1.dp, end = 1.dp)
                                    .size(10.dp)
                                    .background(UnreadDotRed, CircleShape)
                                    .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (!playingAdzanTitle.isNullOrBlank()) {
                                playingAdzanTitle
                            } else if (nextPrayer != null) {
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
                            text = if (!playingAdzanTitle.isNullOrBlank()) {
                                "Suara Adzan sedang diputar · Ketuk Stop untuk berhenti"
                            } else if (nextPrayer != null) {
                                "${prayerSchedule?.locationLabel ?: prayerSettings.city} · ${PrayerRepository.formatCountdown(nextPrayer.remainingMillis)}"
                            } else {
                                "Ketuk untuk memuat jadwal KEMENAG RI & aktifkan adzan"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedOnDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!playingAdzanTitle.isNullOrBlank()) {
                        Button(
                            onClick = onStopAdzan,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFDC2626),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("dashboard_stop_adzan_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "Hentikan Adzan",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.size(4.dp))
                            Text(
                                text = "Stop",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    } else {
                        GlowingActionPill(
                            text = if (prayerSettings.remindersEnabled) "Aktif" else "Atur",
                            active = prayerSettings.remindersEnabled
                        )
                    }
                }
            }
        }

        // Large Frosted Glass Progress Card with Luminous Blue Ring
        item {
            LiquidGlassCard(
                shape = RoundedCornerShape(28.dp),
                padding = 18.dp,
                onClick = if (activeDoc != null) {
                    { onOpenEditor(activeDoc.id) }
                } else {
                    { onOpenNewDoc(DocumentType.MAKALAH) }
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 11.dp.toPx()
                            val inset = stroke / 2f
                            val arcSize = Size(size.width - stroke, size.height - stroke)
                            val topLeft = Offset(inset, inset)
                            // Luminous frosted sky-blue base ring matching the glass mockup
                            drawArc(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color(0x99FFFFFF),
                                        Color(0xB393C5FD),
                                        Color(0xCC3B82F6)
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width, size.height)
                                ),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(stroke, cap = StrokeCap.Round)
                            )
                            if (progress > 0f) {
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        colors = listOf(
                                            LuminousBlueLight,
                                            LuminousBlueGlow,
                                            LuminousBlue,
                                            LuminousBlueLight
                                        )
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = 360f * progress,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                            }
                        }
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeDoc?.title?.ifBlank { "Belum ada naskah aktif" } ?: "Mulai Naskah Pertama",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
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
                            color = TextMutedOnDark
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                if (sections.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    val maxSecWords = (sections.maxOfOrNull { it.wordCount } ?: 1L).coerceAtLeast(1L)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        val barCount = sections.size.coerceAtMost(10)
                        val gap = 8.dp.toPx()
                        val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(6f)
                        for (i in 0 until barCount) {
                            val ratio = (sections[i].wordCount.toFloat() / maxSecWords.toFloat()).coerceIn(0.10f, 1f)
                            val h = size.height * ratio
                            drawRect(
                                color = if (sections[i].completed) LuminousBlueGlow else Color.White.copy(alpha = 0.42f),
                                topLeft = Offset(i * (barW + gap), size.height - h),
                                size = Size(barW, h)
                            )
                        }
                    }
                }
            }
        }

        // AI Word Quota Glass Card
        item {
            WordUsageCard(
                snapshot = wordUsage,
                isUnlimited = isAdmin,
                onExpiredReset = onCheckWordUsageReset
            )
        }

        // SkripsiKu AI Assistant Prominent Shortcut Card
        item {
            LiquidGlassCard(
                shape = RoundedCornerShape(26.dp),
                padding = 14.dp,
                onClick = onOpenAiAssistant,
                modifier = Modifier.testTag("dashboard_skripsiku_ai_card")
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
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(MintGlow, LuminousBlueGlow, LuminousBlue)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Buka SkripsiKu AI",
                            tint = Color(0xFF06252B),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SkripsiKu AI — Asisten Pintar",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Chat serbaguna, baca PDF/DOCX/gambar, & cari sumber asli",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedOnDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    GlowingActionPill(text = "Tanya", active = true)
                }
            }
        }

        // Info Fitur Terbaru (Perpustakaan Template, Report, SkripsiKu AI)
        item {
            LiquidGlassCard(
                darkStyle = true,
                shape = RoundedCornerShape(24.dp),
                padding = 14.dp,
                onClick = onOpenTemplateLibrary,
                modifier = Modifier.testTag("dashboard_latest_features_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatusPill(text = "BARU", containerColor = MintGlow, contentColor = Color(0xFF06252B))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Perpustakaan Template & Report Aktif",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Jelajahi template resmi di Studio atau usulkan format kampusmu",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedOnDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Buka Perpustakaan Template",
                        tint = MintGlow
                    )
                }
            }
        }

        // Subhan Deo Mukti AI Translucent Glass Card
        item {
            LiquidGlassCard(
                shape = RoundedCornerShape(26.dp),
                padding = 14.dp,
                onClick = onOpenElicit,
                modifier = Modifier.testTag("open_elicit_writer_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(38.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Subhan Deo Mukti AI",
                            tint = LuminousBlueLight,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Subhan Deo Mukti AI",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Tulis perintah > 5 pencarian jurnal asli > laporan bersitasi!",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedOnDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }

        // Khusus Mahasiswa Institut KH Abu Zairi — Jurnal Baitul Hikmah (Wajib)
        item {
            LiquidGlassCard(
                shape = RoundedCornerShape(26.dp),
                padding = 13.dp,
                onClick = onOpenIazJournal,
                modifier = Modifier.testTag("open_iaz_journal_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_baitul_hikmah_logo),
                            contentDescription = "Logo Jurnal Baitul Hikmah Institut KH Abu Zairi",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mahasiswa Institut KH Abu Zairi",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Otomatis rapi template wajib Jurnal Baitul Hikmah",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedOnDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    GlowingActionPill(
                        text = "IAZ",
                        active = true
                    )
                }
            }
        }

        // Khusus Mahasiswa Institut KH Abu Zairi — Makalah Wajib (Terhubung Subhan Deo Mukti AI)
        item {
            LiquidGlassCard(
                shape = RoundedCornerShape(26.dp),
                padding = 13.dp,
                onClick = onOpenIazMakalah,
                modifier = Modifier.testTag("open_iaz_makalah_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val logoBmp = IazMakalahLogoProvider.rememberIazMakalahLogoBitmap()
                        if (logoBmp != null) {
                            Image(
                                bitmap = logoBmp,
                                contentDescription = "Logo Makalah Wajib Institut KH Abu Zairi",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Makalah Wajib Institut KH Abu Zairi",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Terhubung Subhan Deo Mukti AI > Cover, Daftar Isi & BAB I-III",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedOnDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    GlowingActionPill(
                        text = "WAJIB",
                        active = true
                    )
                }
            }
        }

        // Create New Document: 3 dark smoked-glass rounded cards
        item {
            Text(
                text = "Buat Dokumen Baru",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    shadow = textShadow
                ),
                color = Color.White
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DocumentType.entries.forEach { type ->
                    LiquidGlassCard(
                        darkStyle = true,
                        shape = RoundedCornerShape(22.dp),
                        padding = 14.dp,
                        onClick = { onOpenNewDoc(type) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_${type.name.lowercase()}_button")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Buat ${type.shortLabel}",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = type.shortLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Document List Header
        item {
            Text(
                text = "Daftar Naskah Anda",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    shadow = textShadow
                ),
                color = Color.White
            )
        }

        if (documentsState is UiState.Loading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = LuminousBlueLight)
                }
            }
        } else if (filtered.isEmpty()) {
            item {
                LiquidGlassCard(
                    darkStyle = true,
                    shape = RoundedCornerShape(26.dp),
                    padding = 16.dp,
                    onClick = { onOpenNewDoc(DocumentType.MAKALAH) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = "Belum ada naskah tersimpan. Ketuk Makalah, Jurnal, atau Skripsi untuk memulai.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedOnDark,
                            lineHeight = 18.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { doc ->
                val isSelected = doc.id == activeDoc?.id
                LiquidGlassCard(
                    darkStyle = true,
                    shape = RoundedCornerShape(24.dp),
                    padding = 16.dp,
                    onClick = {
                        onSelectDocument(doc.id)
                        onOpenEditor(doc.id)
                    },
                    modifier = Modifier.testTag("doc_card_${doc.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusPill(
                            text = doc.parsedDocType.shortLabel,
                            containerColor = if (isSelected) LuminousBlueGlow else MintSoftBadge,
                            contentColor = Color.Black
                        )
                        IconButton(onClick = { onDeleteDocument(doc.id) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus naskah",
                                tint = TextMutedOnDark
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = doc.title.ifBlank { "Tanpa Judul" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${doc.wordCount} kata · ${doc.parsedCitationStyle.label} · ${doc.campusTemplate}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMutedOnDark
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FrostedHeaderActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    showBadgeDot: Boolean = false,
    testTag: String
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(GlassIconFill)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xC2FFFFFF), Color(0x55FFFFFF))
                    ),
                    shape = RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
        if (showBadgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 3.dp)
                    .size(9.dp)
                    .background(UnreadDotRed, CircleShape)
                    .border(1.dp, Color.White, CircleShape)
            )
        }
    }
}

@Composable
private fun LiquidGlassSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(GlassSearchTop, GlassSearchBottom)
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xCCFFFFFF), Color(0x59FFFFFF), Color(0x88FFFFFF))
                ),
                shape = CircleShape
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFF1F5F9),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(MintGlow),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
