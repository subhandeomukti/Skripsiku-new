package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
import com.example.BuildConfig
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
import com.example.ui.theme.AccentCobalt
import com.example.ui.theme.AccentCobaltSoft
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CharcoalTile
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PillSurfaceNeutral
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfacePureWhite
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.UnreadDotRed
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale

import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.CoPresent
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Videocam
import com.example.data.model.TeachingDeck
import com.example.data.model.UserRole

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
    isFounder: Boolean = false,
    userRole: UserRole = UserRole.MAHASISWA,
    hasAppUpdate: Boolean = false,
    latestVersionName: String? = null,
    onOpenAppUpdate: () -> Unit = {},
    prayerSettings: PrayerSettings = PrayerSettings(),
    prayerSchedule: DailyPrayerSchedule? = null,
    playingAdzanTitle: String? = null,
    onStopAdzan: () -> Unit = {},
    onOpenPrayer: () -> Unit = {},
    onOpenGuide: () -> Unit = {},
    onOpenIazJournal: () -> Unit = {},
    onOpenIazMakalah: () -> Unit = {},
    onOpenAiAssistant: () -> Unit = {},
    onOpenTemplateLibrary: () -> Unit = {},
    onOpenTemplateCopy: () -> Unit = {},
    onOpenLaporanPenelitian: () -> Unit = {},
    onOpenClassroomHub: () -> Unit = {},
    onOpenClassroomHubTab: (ClassroomTab) -> Unit = { onOpenClassroomHub() },
    onOpenDosenPpt: () -> Unit = {},
    onOpenDosenRpsTemplate: () -> Unit = {},
    onOpenMandatoryIazTemplate: (String) -> Unit = {},
    onAutoWriteMandatoryIazTemplate: (String) -> Unit = {},
    onOpenStudentPpt: () -> Unit = {},
    onOpenCrossPlatformPortal: () -> Unit = {},
    liveRoomsCount: Int = 0,
    activeLiveRoomTitle: String = "",
    myTeachingDecks: List<TeachingDeck> = emptyList(),
    pendingGuidanceCount: Int = 0,
    wordUsage: WordUsageSnapshot = WordUsageSnapshot(),
    isUnlimitedWordQuota: Boolean = isAdmin,
    adminAiProgressNote: String = "",
    onCheckWordUsageReset: () -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var selectedFilterType by remember { mutableStateOf<DocumentType?>(null) }
    var showBahanAjarFilter by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(prayerSchedule, wordUsage.windowStartMillis, wordUsage.usedWords) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMillis = current
            if (wordUsage.isExpired(current)) {
                onCheckWordUsageReset()
            }
            delay(if (prayerSchedule != null) 1000L else 15_000L)
        }
    }

    val nextPrayer = remember(prayerSchedule, nowMillis) {
        prayerSchedule?.let { PrayerRepository.computeNextPrayer(it, nowMillis) }
    }
    val profile = (profileState as? UiState.Success)?.data
    val docs = (documentsState as? UiState.Success)?.data.orEmpty()
    val filtered = remember(docs, query, selectedFilterType) {
        docs.filter { doc ->
            val typeOk = selectedFilterType == null || doc.parsedDocType == selectedFilterType
            val qOk = query.isBlank() ||
                doc.title.contains(query, ignoreCase = true) ||
                doc.parsedDocType.label.contains(query, ignoreCase = true)
            typeOk && qOk
        }
    }
    val activeDoc = docs.firstOrNull { it.id == selectedDocId } ?: docs.firstOrNull()
    val totalWords = docs.sumOf { it.wordCount }
    val progress = if (activeDoc != null && activeDoc.targetWords > 0) {
        (activeDoc.wordCount.toFloat() / activeDoc.targetWords.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val isDosenView = userRole.isDosenOrAdmin
    val filteredDecks = remember(myTeachingDecks, query) {
        myTeachingDecks.filter { d ->
            query.isBlank() ||
                d.title.contains(query, ignoreCase = true) ||
                d.courseName.contains(query, ignoreCase = true)
        }
    }
    val latestDeck = myTeachingDecks.firstOrNull()
    val formatter = remember { NumberFormat.getNumberInstance(Locale("id", "ID")) }
    val usedWords = wordUsage.effectiveUsedWords(nowMillis)
    val docRows = remember(filtered) { filtered.chunked(2) }
    val deckRows = remember(filteredDecks) { filteredDecks.chunked(2) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Minimalist Top Header (Brand Mark + Greeting + Status + Utility Actions)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(ObsidianBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_skripsiku_mark),
                            contentDescription = "Logo ${BuildConfig.APP_DISPLAY_NAME}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isFounder) {
                                Image(
                                    painter = painterResource(R.drawable.ic_founder_crown),
                                    contentDescription = "Mahkota Founder",
                                    modifier = Modifier
                                        .size(20.dp)
                                        .testTag("dashboard_founder_crown")
                                )
                            }
                            Text(
                                text = "Halo, ${profile?.displayName?.ifBlank { if (isFounder) "Founder" else userRole.label } ?: if (isFounder) "Founder" else userRole.label}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isFounder -> AmberGold
                                            userRole.isDosenOrAdmin -> AccentCobalt
                                            else -> SuccessGreen
                                        }
                                    )
                            )
                            Text(
                                text = if (isDosenView) {
                                    val rolePrefix = when {
                                        isFounder -> "FOUNDER"
                                        isAdmin -> "ADMIN"
                                        else -> userRole.label.uppercase()
                                    }
                                    "$rolePrefix · TERVERIFIKASI · ${myTeachingDecks.size} PPT"
                                } else {
                                    "MAHASISWA · ${docs.size} NASKAH · ${formatter.format(totalWords)} KATA"
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.5.sp,
                                color = if (isFounder) AmberGold else InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    if (!isDosenView) {
                        HeaderIconAction(
                            icon = Icons.Rounded.Videocam,
                            contentDescription = "Gabung Kelas",
                            onClick = { onOpenClassroomHubTab(ClassroomTab.RUANG) },
                            testTag = "header_join_class_button"
                        )
                    }
                    HeaderIconAction(
                        icon = Icons.Rounded.HelpOutline,
                        contentDescription = "Panduan Aplikasi",
                        onClick = onOpenGuide,
                        testTag = "open_guide_menu_button"
                    )
                    HeaderIconAction(
                        icon = Icons.Rounded.Mosque,
                        contentDescription = "Pengingat Sholat",
                        onClick = onOpenPrayer,
                        testTag = "open_prayer_menu_button"
                    )
                    HeaderIconAction(
                        icon = Icons.Rounded.Logout,
                        contentDescription = "Keluar",
                        onClick = onSignOut,
                        testTag = "sign_out_button"
                    )
                }
            }
        }

        // Optional App Update Alert Strip
        if (hasAppUpdate) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SurfacePureWhite,
                    border = BorderStroke(1.dp, AccentCobalt.copy(alpha = 0.35f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAppUpdate)
                        .testTag("dashboard_app_update_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(AccentCobaltSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = "Pembaruan Aplikasi",
                                tint = AccentCobalt,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Update ${BuildConfig.APP_DISPLAY_NAME} ${latestVersionName?.let { "v$it " } ?: ""}Tersedia",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Ketuk untuk pasang versi terbaru",
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentCobalt,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(shape = CircleShape, color = ObsidianBlack) {
                            Text(
                                text = "Update",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Hero Showcase Card — Role-Based (Versi Dosen vs Versi Mahasiswa)
        if (isDosenView) {
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = SurfacePureWhite,
                    border = BorderStroke(1.dp, HairlineBorder),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenClassroomHubTab(ClassroomTab.RUANG) }
                        .testTag("dosen_hero_live_card")
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(shape = CircleShape, color = ObsidianBlack) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (isFounder) {
                                            Image(
                                                painter = painterResource(R.drawable.ic_founder_crown),
                                                contentDescription = "Mahkota Founder",
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Text(
                                            text = "${when { isFounder -> "FOUNDER"; isAdmin -> "ADMIN"; else -> userRole.label.uppercase() }} · LIVE KELAS",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.7.sp,
                                            color = Color.White
                                        )
                                    }
                                }
                                Text(
                                    text = activeLiveRoomTitle.ifBlank {
                                        latestDeck?.courseName?.ifBlank { latestDeck.title }
                                            ?: "Ruang Kuliah & Bimbingan"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = InkPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        activeLiveRoomTitle.isNotBlank() -> "$liveRoomsCount ruang sedang aktif · Siap mengajar"
                                        latestDeck != null -> "Pertemuan ${latestDeck.meetingNumber}: ${latestDeck.title}"
                                        else -> "Buat room kelas & bahan ajar Pertemuan 1–16"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { onOpenClassroomHubTab(ClassroomTab.RUANG) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ObsidianBlack,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                modifier = Modifier.height(48.dp).testTag("dosen_hero_start_class_button")
                            ) {
                                Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Mulai Kelas", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = PillSurfaceNeutral, thickness = 1.dp)
                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HeroMetricItem(
                                icon = Icons.Rounded.MeetingRoom,
                                label = "Ruang Live",
                                value = "$liveRoomsCount Aktif",
                                showDot = liveRoomsCount > 0,
                                onClick = { onOpenClassroomHubTab(ClassroomTab.RUANG) },
                                modifier = Modifier.weight(1f)
                            )
                            VerticalDivider(color = HairlineBorder, modifier = Modifier.height(32.dp))
                            HeroMetricItem(
                                icon = Icons.Rounded.Slideshow,
                                label = "Bahan Ajar",
                                value = "${myTeachingDecks.size} PPT",
                                onClick = { onOpenClassroomHubTab(ClassroomTab.MATERI) },
                                modifier = Modifier.weight(1f)
                            )
                            VerticalDivider(color = HairlineBorder, modifier = Modifier.height(32.dp))
                            HeroMetricItem(
                                icon = Icons.Rounded.AssignmentTurnedIn,
                                label = "Bimbingan",
                                value = "$pendingGuidanceCount Review",
                                showDot = pendingGuidanceCount > 0,
                                onClick = { onOpenClassroomHubTab(ClassroomTab.BIMBINGAN) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        } else {
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = SurfacePureWhite,
                    border = BorderStroke(1.dp, HairlineBorder),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (activeDoc != null) onOpenEditor(activeDoc.id)
                            else onOpenNewDoc(DocumentType.MAKALAH)
                        }
                ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(modifier = Modifier.size(66.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 7.dp.toPx()
                                val inset = stroke / 2f
                                val arcSize = Size(size.width - stroke, size.height - stroke)
                                val topLeft = Offset(inset, inset)
                                drawArc(
                                    color = PillSurfaceNeutral,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                                if (progress > 0f) {
                                    drawArc(
                                        color = ObsidianBlack,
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
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (activeDoc != null) activeDoc.parsedDocType.shortLabel.uppercase() else "SIAP MENULIS",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                                color = InkSecondary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = activeDoc?.title?.ifBlank { "Tanpa Judul" } ?: "Mulai Naskah Pertama",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (activeDoc != null) {
                                    "${formatter.format(activeDoc.wordCount)} / ${formatter.format(activeDoc.targetWords)} kata"
                                } else {
                                    "Pilih template di bawah"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = {
                                if (activeDoc != null) onOpenEditor(activeDoc.id)
                                else onOpenNewDoc(DocumentType.MAKALAH)
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ObsidianBlack,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                text = if (activeDoc != null) "Lanjut" else "Mulai",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }

                    if (sections.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        val maxSecWords = (sections.maxOfOrNull { it.wordCount } ?: 1L).coerceAtLeast(1L)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                        ) {
                            val barCount = sections.size.coerceAtMost(10)
                            val gap = 6.dp.toPx()
                            val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(6f)
                            for (i in 0 until barCount) {
                                val ratio = (sections[i].wordCount.toFloat() / maxSecWords.toFloat()).coerceIn(0.18f, 1f)
                                val h = size.height * ratio
                                drawRoundRect(
                                    color = if (sections[i].completed) ObsidianBlack else Color(0xFFD1D5DB),
                                    topLeft = Offset(i * (barW + gap), size.height - h),
                                    size = Size(barW, h),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = PillSurfaceNeutral, thickness = 1.dp)
                    Spacer(Modifier.height(12.dp))

                    // 3-Column Metrics Strip (Bagian | Kuota AI | Sholat)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroMetricItem(
                            icon = Icons.Rounded.Description,
                            label = "Bagian",
                            value = if (activeDoc != null) "${activeDoc.completedSections}/${activeDoc.sectionCount}" else "0/0",
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            color = HairlineBorder,
                            modifier = Modifier.height(32.dp)
                        )
                        HeroMetricItem(
                            icon = if (isUnlimitedWordQuota) Icons.Rounded.AllInclusive else Icons.Rounded.Schedule,
                            label = "Kuota AI",
                            value = if (isUnlimitedWordQuota) "Tanpa Batas" else "${formatter.format(usedWords)}/${formatter.format(wordUsage.limitWords)}",
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            color = HairlineBorder,
                            modifier = Modifier.height(32.dp)
                        )
                        HeroMetricItem(
                            icon = if (prayerSettings.remindersEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications,
                            label = nextPrayer?.prayer?.label ?: "Sholat",
                            value = nextPrayer?.timeText ?: if (prayerSettings.remindersEnabled) "Aktif" else "Atur",
                            showDot = prayerSettings.remindersEnabled,
                            onClick = onOpenPrayer,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_prayer_card")
                        )
                    }

                    if (adminAiProgressNote.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = adminAiProgressNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUnlimitedWordQuota) SuccessGreen else AccentCobalt
                        )
                    }

                    if (!playingAdzanTitle.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            color = Color(0xFFFEF2F2),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = playingAdzanTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CoralAlert,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = onStopAdzan,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CoralAlert,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("dashboard_stop_adzan_button")
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = "Stop Adzan", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Stop", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // 3. Clean Pill Search Bar
        item {
            MinimalistSearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = if (isDosenView) {
                    "Cari materi, bahan ajar, atau judul naskah..."
                } else {
                    "Cari judul makalah, jurnal, atau skripsi..."
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_docs_input")
            )
        }

        // 4. AKSI CEPAT — Role-Based 2x2 Bento Grid (Versi Mahasiswa vs Versi Dosen)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isDosenView) "AKSI CEPAT DOSEN" else "AKSI CEPAT",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = InkPrimary
                    )
                    Text(
                        text = if (isDosenView) "Khusus Dosen / Admin" else "Satu Ketuk",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary
                    )
                }

                if (isDosenView) {
                    // Versi Dosen: Row 1 (Buat PPT Bahan Ajar + Mulai Kelas Live)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BentoActionCard(
                            title = "Buat PPT\nBahan Ajar",
                            subtitle = "RPS & AI Otomatis",
                            featuredDark = true,
                            onClick = onOpenDosenPpt,
                            leadingBadge = {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CharcoalTile),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Slideshow,
                                        contentDescription = "Buat PPT Bahan Ajar",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_ppt_generator_card")
                        )

                        BentoActionCard(
                            title = "Mulai Kelas\nLive",
                            subtitle = "Buka Room & Sync",
                            featuredDark = false,
                            onClick = { onOpenClassroomHubTab(ClassroomTab.RUANG) },
                            leadingBadge = {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(PillSurfaceNeutral),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CoPresent,
                                        contentDescription = "Mulai Kelas Live",
                                        tint = InkPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_classroom_hub_card")
                        )
                    }

                    // Versi Dosen: Row 2 (Bank Bahan Ajar + Review Bimbingan)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BentoActionCard(
                            title = "Bank Bahan\nAjar",
                            subtitle = "Pertemuan 1–16",
                            featuredDark = false,
                            onClick = { onOpenClassroomHubTab(ClassroomTab.MATERI) },
                            leadingBadge = {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AccentCobaltSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FolderCopy,
                                        contentDescription = "Bank Bahan Ajar",
                                        tint = AccentCobalt,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_dosen_bank_materi_card")
                        )

                        BentoActionCard(
                            title = "Review\nBimbingan",
                            subtitle = if (pendingGuidanceCount > 0) "$pendingGuidanceCount menunggu ACC" else "Antrean ACC",
                            featuredDark = false,
                            onClick = { onOpenClassroomHubTab(ClassroomTab.BIMBINGAN) },
                            leadingBadge = {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(PillSurfaceNeutral),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AssignmentTurnedIn,
                                        contentDescription = "Review Bimbingan",
                                        tint = InkPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_dosen_review_guidance_card")
                        )
                    }

                    // Dosen Banner: AI Generator Bahan Ajar (RPS)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfacePureWhite,
                        border = BorderStroke(1.dp, AccentCobalt.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenDosenPpt)
                            .testTag("dashboard_dosen_rps_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AccentCobaltSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AccentCobalt, modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "AI Generator Bahan Ajar (RPS)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Unggah RPS/silabus, otomatis susun draf slide PPT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = AccentCobalt, modifier = Modifier.size(18.dp))
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfacePureWhite,
                        border = BorderStroke(1.dp, AccentCobalt.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(onClick = onOpenDosenRpsTemplate)
                            .testTag("dashboard_dosen_rps_template_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AccentCobaltSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = "Template RPS OBE Dosen", tint = AccentCobalt, modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Template Dokumen RPS & OBE (Khusus Dosen)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Kontrak Kuliah, Analisis CPMK, Matriks 16 Minggu, Rubrik & RTM PjBL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = AccentCobalt, modifier = Modifier.size(18.dp))
                        }
                    }

                    // Secondary row for Dosen: SkripsiKu AI (Tanya Jawab) + Salin Artikel ke Template
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CompactQuickTile(
                            title = "${BuildConfig.APP_DISPLAY_NAME} AI",
                            subtitle = if (userRole.isDosenOrAdmin) "Bahan Ajar & Riset" else "Tanya Jawab",
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = onOpenAiAssistant,
                            modifier = Modifier.weight(1f).testTag("dashboard_skripsiku_ai_card")
                        )
                        CompactQuickTile(
                            title = if (isAdmin) "Template & Report" else "Salin ke Template",
                            subtitle = if (isAdmin) "Perpustakaan" else "Artikel ke Format",
                            icon = if (isAdmin) Icons.Rounded.LibraryBooks else Icons.Rounded.ContentCopy,
                            onClick = if (isAdmin) onOpenTemplateLibrary else onOpenTemplateCopy,
                            modifier = Modifier.weight(1f).testTag(if (isAdmin) "dashboard_latest_features_card" else "dashboard_template_copy_card")
                        )
                    }
                    if (!isAdmin) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = SurfacePureWhite,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenTemplateLibrary)
                                .testTag("dashboard_latest_features_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(PillSurfaceNeutral),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.LibraryBooks, contentDescription = "Template & Report", tint = InkPrimary, modifier = Modifier.size(18.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Template & Report", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                                    Text("Perpustakaan format kampus & laporan", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                }
                                Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                } else {
                    // Versi Mahasiswa: Tanya Jawab SkripsiKu AI + Salin Artikel ke Template | Gabung Kelas + PPT dari Salinan
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BentoActionCard(
                            title = "${BuildConfig.APP_DISPLAY_NAME}\nAI",
                            subtitle = if (isAdmin) "Asisten & Riset" else "Tanya Jawab",
                            featuredDark = true,
                            onClick = onOpenAiAssistant,
                            leadingBadge = {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CharcoalTile),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "${BuildConfig.APP_DISPLAY_NAME} AI",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_skripsiku_ai_card")
                        )

                        BentoActionCard(
                            title = "Salin Artikel\nke Template",
                            subtitle = "Rapikan Naskah",
                            featuredDark = false,
                            onClick = onOpenTemplateCopy,
                            leadingBadge = {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(PillSurfaceNeutral),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Salin Artikel ke Template",
                                        tint = InkPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_template_copy_card")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BentoActionCard(
                            title = "Gabung\nKelas",
                            subtitle = "Akses Room Dosen",
                            featuredDark = false,
                            onClick = { onOpenClassroomHubTab(ClassroomTab.RUANG) },
                            leadingBadge = {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(PillSurfaceNeutral),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MeetingRoom,
                                        contentDescription = "Gabung Kelas Dosen",
                                        tint = InkPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_classroom_hub_card")
                        )

                        BentoActionCard(
                            title = "PPT\nOtomatis",
                            subtitle = "Dari Salinan Anda",
                            featuredDark = false,
                            onClick = onOpenStudentPpt,
                            leadingBadge = {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AccentCobaltSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Slideshow,
                                        contentDescription = "PPT Otomatis Mahasiswa",
                                        tint = AccentCobalt,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_ppt_generator_card")
                        )
                    }
                }

                // Shared Template Kampus Quick Row (Makalah Wajib IAZ + Jurnal Baitul Hikmah)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoActionCard(
                        title = "Makalah\nWajib IAZ",
                        subtitle = "Cover & BAB I-III",
                        featuredDark = false,
                        onClick = onOpenIazMakalah,
                        leadingBadge = {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SurfaceSubtle)
                                    .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val logoBmp = IazMakalahLogoProvider.rememberIazMakalahLogoBitmap()
                                if (logoBmp != null) {
                                    Image(
                                        bitmap = logoBmp,
                                        contentDescription = "Logo Makalah Wajib IAZ",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Rounded.Description, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_iaz_makalah_button")
                    )

                    BentoActionCard(
                        title = "Jurnal\nBaitul Hikmah",
                        subtitle = if (isAdmin) "Template IAZ" else "Salin ke Format",
                        featuredDark = false,
                        onClick = onOpenIazJournal,
                        leadingBadge = {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SurfaceSubtle)
                                    .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_baitul_hikmah_logo),
                                    contentDescription = "Logo Jurnal Baitul Hikmah",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_iaz_journal_button")
                    )
                }

                // FITUR UTAMA: 5 Template Wajib Institut KH. Abu Zairi + Pintasan SkripsiKu AI (Dosen/Admin)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SurfacePureWhite,
                    border = BorderStroke(1.dp, Color(0xFF16A34A).copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_wajib_iaz_section")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFECFDF5))
                                    .border(1.dp, Color(0xFFBBF7D0), RoundedCornerShape(10.dp))
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val logoBmp = IazMakalahLogoProvider.rememberIazMakalahLogoBitmap()
                                if (logoBmp != null) {
                                    Image(
                                        bitmap = logoBmp,
                                        contentDescription = "Logo Institut KH. Abu Zairi",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Rounded.LibraryBooks, contentDescription = null, tint = Color(0xFF166534), modifier = Modifier.size(18.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Template Wajib IAZ",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = InkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    StatusPill(
                                        text = "Resmi",
                                        containerColor = Color(0xFFDCFCE7),
                                        contentColor = Color(0xFF166534)
                                    )
                                }
                                Text(
                                    text = if (isDosenView) {
                                        "Institut KH. Abu Zairi · Siap pakai & ${BuildConfig.APP_DISPLAY_NAME} AI"
                                    } else {
                                        "Format resmi Institut KH. Abu Zairi Bondowoso"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Row 1: Laporan PKM & Proposal Skripsi
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactQuickTile(
                                title = "Laporan PKM",
                                subtitle = "BAB I–IV & SK",
                                icon = Icons.Rounded.Description,
                                onClick = {
                                    onOpenMandatoryIazTemplate(
                                        com.example.data.model.AcademicTemplateCatalogHelper.LAPORAN_PKM_TEMPLATE_ID
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_wajib_laporan_pkm")
                            )
                            CompactQuickTile(
                                title = "Proposal Skripsi",
                                subtitle = "Sempro & BAB I–III",
                                icon = Icons.Rounded.LibraryBooks,
                                onClick = {
                                    onOpenMandatoryIazTemplate(
                                        com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_SKRIPSI_TEMPLATE_ID
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_wajib_proposal_skripsi")
                            )
                        }

                        // Row 2: Proposal Penelitian & Proposal PKM
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactQuickTile(
                                title = "Prop. Penelitian",
                                subtitle = "LP2M (A–M)",
                                icon = Icons.Rounded.Description,
                                onClick = {
                                    onOpenMandatoryIazTemplate(
                                        com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_PENELITIAN_TEMPLATE_ID
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_wajib_proposal_penelitian")
                            )
                            CompactQuickTile(
                                title = "Proposal PKM",
                                subtitle = "LP2M (A–P)",
                                icon = Icons.Rounded.AssignmentTurnedIn,
                                onClick = {
                                    onOpenMandatoryIazTemplate(
                                        com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_PKM_TEMPLATE_ID
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_wajib_proposal_pkm")
                            )
                        }

                        // Khusus Dosen & Admin: RPS OBE + Pintasan Susun Otomatis dengan SkripsiKu AI
                        if (isDosenView) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AccentCobaltSoft.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, AccentCobalt.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable(onClick = onOpenDosenRpsTemplate)
                                    .testTag("dashboard_wajib_rps_obe")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = "Template RPS OBE Dosen",
                                        tint = AccentCobalt,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "RPS & Perangkat OBE (Khusus Dosen)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Kontrak Kuliah, CPMK, 16 Minggu (100%), Rubrik & RTM",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = AccentCobalt, modifier = Modifier.size(18.dp))
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AccentCobalt, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = "Susun Otomatis dengan ${BuildConfig.APP_DISPLAY_NAME} AI:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AccentCobalt
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        com.example.data.model.AcademicTemplateCatalogHelper.LAPORAN_PKM_TEMPLATE_ID to "Laporan PKM",
                                        com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_SKRIPSI_TEMPLATE_ID to "Proposal Skripsi",
                                        com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_PENELITIAN_TEMPLATE_ID to "Prop. Penelitian",
                                        com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_PKM_TEMPLATE_ID to "Proposal PKM",
                                        com.example.data.model.AcademicTemplateCatalogHelper.RPS_OBE_DOSEN_TEMPLATE_ID to "RPS OBE"
                                    ).forEach { (tplId, label) ->
                                        Surface(
                                            shape = CircleShape,
                                            color = if (tplId == com.example.data.model.AcademicTemplateCatalogHelper.RPS_OBE_DOSEN_TEMPLATE_ID) {
                                                AccentCobalt
                                            } else {
                                                ObsidianBlack
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .heightIn(min = 48.dp)
                                                .clickable { onAutoWriteMandatoryIazTemplate(tplId) }
                                                .testTag("dashboard_ai_wajib_${tplId.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = "Susun $label dengan ${BuildConfig.APP_DISPLAY_NAME} AI",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact Template & Report Banner Pill (di bawah Fitur Utama untuk Mahasiswa)
                if (!userRole.isDosenOrAdmin || isAdmin) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfacePureWhite,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = if (isAdmin) onOpenTemplateCopy else onOpenTemplateLibrary)
                            .testTag(if (isAdmin) "dashboard_template_copy_card" else "dashboard_latest_features_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(PillSurfaceNeutral),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isAdmin) Icons.Rounded.ContentCopy else Icons.Rounded.LibraryBooks,
                                    contentDescription = if (isAdmin) "Salin Artikel ke Template" else "Template & Report",
                                    tint = InkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isAdmin) "Salin Artikel ke Template AI" else "Template & Report",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isAdmin) {
                                        "Unggah template & artikel mentah, langsung rapi"
                                    } else {
                                        "Perpustakaan format kampus & laporan template"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.NorthEast,
                                contentDescription = null,
                                tint = InkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Compact Laporan Penelitian Banner Pill (STIS / LP2M 7-Page Format)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SurfacePureWhite,
                    border = BorderStroke(1.dp, AccentCobalt.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenLaporanPenelitian)
                        .testTag("dashboard_laporan_penelitian_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(AccentCobaltSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = "Template Laporan Penelitian",
                                tint = AccentCobalt,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Template Laporan Penelitian",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Cover Tim Peneliti · Pengesahan LP2M · Abstrak · BAB I–VI",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.NorthEast,
                            contentDescription = null,
                            tint = AccentCobalt,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Cross-Platform Access Pill (iPhone Safari PWA + Laptop/Komputer + APK)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SurfacePureWhite,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenCrossPlatformPortal)
                        .testTag("dashboard_cross_platform_portal_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PillSurfaceNeutral),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Devices,
                                contentDescription = "Akses iPhone, Laptop & APK",
                                tint = InkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Buka ${BuildConfig.APP_DISPLAY_NAME} di iPhone, Laptop & PC",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Portal Web App (PWA) tanpa Play Store & tautan unduh APK",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.NorthEast,
                            contentDescription = null,
                            tint = InkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // 5. Horizontal Category Filter Pills & Quick Create Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterPill(
                        label = "Semua",
                        selected = !showBahanAjarFilter && selectedFilterType == null,
                        onClick = {
                            showBahanAjarFilter = false
                            selectedFilterType = null
                        }
                    )
                    if (isDosenView) {
                        FilterPill(
                            label = "Bahan Ajar",
                            selected = showBahanAjarFilter,
                            onClick = {
                                showBahanAjarFilter = !showBahanAjarFilter
                                if (showBahanAjarFilter) selectedFilterType = null
                            }
                        )
                    }
                    DocumentType.entries.forEach { type ->
                        FilterPill(
                            label = type.shortLabel,
                            selected = !showBahanAjarFilter && selectedFilterType == type,
                            onClick = {
                                showBahanAjarFilter = false
                                selectedFilterType = if (selectedFilterType == type) null else type
                            }
                        )
                    }
                }

                // Quick Create New Document / PPT Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isDosenView) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ObsidianBlack,
                            modifier = Modifier
                                .weight(1.1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onOpenDosenPpt)
                                .testTag("quick_new_ppt_button")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Buat PPT", tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Buat PPT", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                            }
                        }
                    }
                    DocumentType.entries.forEach { type ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SurfacePureWhite,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenNewDoc(type) }
                                .testTag("new_${type.name.lowercase()}_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Buat ${type.shortLabel}",
                                    tint = InkPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = type.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Dosen Bahan Ajar Preview Cards (shown in Semua or Bahan Ajar filter)
        if (isDosenView && (showBahanAjarFilter || selectedFilterType == null)) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BAHAN AJAR DOSEN",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = InkPrimary
                    )
                    Text(
                        text = "${filteredDecks.size} slide deck",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary
                    )
                }
            }
            if (filteredDecks.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfacePureWhite,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenDosenPpt)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Slideshow, contentDescription = null, tint = AccentCobalt, modifier = Modifier.size(24.dp))
                            Text(
                                text = "Belum ada bahan ajar PPT. Ketuk + Buat PPT untuk membuat slide kuliah dari RPS.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = InkPrimary)
                        }
                    }
                }
            } else {
                items(deckRows, key = { row -> "deck_${row.joinToString("_") { it.id }}" }) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { deck ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = SurfacePureWhite,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { onOpenClassroomHubTab(ClassroomTab.MATERI) }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(14.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Surface(shape = CircleShape, color = AccentCobaltSoft) {
                                        Text(
                                            text = "P${deck.meetingNumber} · Bahan Ajar",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AccentCobalt,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = deck.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = InkPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${deck.slideCount} Slide · v${deck.version}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // 6. DAFTAR NASKAH — 2-Column Editorial Card Grid
        if (!showBahanAjarFilter) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isDosenView) "MATERI & NASKAH" else "DAFTAR NASKAH",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = InkPrimary
                )
                Text(
                    text = "${filtered.size} file",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary
                )
            }
        }

        if (documentsState is UiState.Loading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ObsidianBlack)
                }
            }
        } else if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SurfacePureWhite,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenNewDoc(selectedFilterType ?: DocumentType.MAKALAH) }
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PillSurfaceNeutral),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = InkPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = "Belum ada naskah di sini. Ketuk + Makalah, Jurnal, atau Skripsi untuk mulai menulis.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            lineHeight = 18.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = InkPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        } else {
            items(docRows, key = { row -> row.joinToString("_") { it.id } }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { doc ->
                        val isSelected = doc.id == activeDoc?.id
                        DocumentGridCard(
                            doc = doc,
                            isSelected = isSelected,
                            onOpen = {
                                onSelectDocument(doc.id)
                                onOpenEditor(doc.id)
                            },
                            onDelete = { onDeleteDocument(doc.id) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("doc_card_${doc.id}")
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun CompactQuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfacePureWhite,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(PillSurfaceNeutral),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = InkPrimary, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun HeroMetricItem(
    icon: ImageVector,
    label: String,
    value: String,
    showDot: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(clickMod)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = InkPrimary,
                modifier = Modifier.size(18.dp)
            )
            if (showDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(SuccessGreen)
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Column {
            Text(
                text = label,
                fontSize = 10.sp,
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BentoActionCard(
    title: String,
    subtitle: String,
    featuredDark: Boolean,
    onClick: () -> Unit,
    leadingBadge: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val container = if (featuredDark) ObsidianBlack else SurfacePureWhite
    val borderColor = if (featuredDark) Color(0xFF232730) else HairlineBorder
    val titleColor = if (featuredDark) Color.White else InkPrimary
    val subColor = if (featuredDark) Color(0xFF9CA3AF) else InkSecondary

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = container,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (featuredDark) 6.dp else 2.dp,
        modifier = modifier
            .height(142.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                leadingBadge()
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    lineHeight = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (featuredDark) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NorthEast,
                            contentDescription = null,
                            tint = ObsidianBlack,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.NorthEast,
                        contentDescription = null,
                        tint = InkPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (selected) ObsidianBlack else SurfacePureWhite,
        border = BorderStroke(1.dp, if (selected) ObsidianBlack else HairlineBorder),
        modifier = Modifier
            .height(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else InkSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DocumentGridCard(
    doc: AcademicDocument,
    isSelected: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfacePureWhite,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) ObsidianBlack else HairlineBorder
        ),
        shadowElevation = if (isSelected) 4.dp else 1.dp,
        modifier = modifier
            .height(152.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) ObsidianBlack else PillSurfaceNeutral
                ) {
                    Text(
                        text = doc.parsedDocType.shortLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else InkPrimary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus naskah",
                        tint = InkTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(end = 8.dp)) {
                Text(
                    text = doc.title.ifBlank { "Tanpa Judul" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${doc.wordCount} kata · ${doc.parsedCitationStyle.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) ObsidianBlack else PillSurfaceNeutral),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = if (isSelected) Color.White else InkPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderIconAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    showBadgeDot: Boolean = false,
    testTag: String
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(SurfacePureWhite)
                .border(1.dp, HairlineBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = InkPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        if (showBadgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 5.dp)
                    .size(8.dp)
                    .background(UnreadDotRed, CircleShape)
                    .border(1.dp, Color.White, CircleShape)
            )
        }
    }
}

@Composable
private fun MinimalistSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(50.dp),
        shape = CircleShape,
        color = SurfacePureWhite,
        border = BorderStroke(1.dp, HairlineBorder),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = InkSecondary,
                modifier = Modifier.size(20.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = InkPrimary,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(ObsidianBlack),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
