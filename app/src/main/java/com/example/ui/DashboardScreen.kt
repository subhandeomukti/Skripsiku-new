package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CoPresent
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AcademicDocument
import com.example.data.model.AcademicTemplateCatalogHelper
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.IazMakalahLogoProvider
import com.example.data.model.TeachingDeck
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.prayer.DailyPrayerSchedule
import com.example.data.prayer.PrayerRepository
import com.example.data.prayer.PrayerSettings
import com.example.data.usage.WordUsageSnapshot
import com.example.ui.theme.AccentCobalt
import com.example.ui.theme.AccentCobaltSoft
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.KalamIconBg
import com.example.ui.theme.NeuInset
import com.example.ui.theme.NeuSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PillSurfaceNeutral
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SurfacePureWhite
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.ThemeController
import com.example.ui.theme.neuInset
import com.example.ui.theme.neuRaised
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale

private data class MandatoryTemplateChoice(
    val templateId: String,
    val title: String,
    val subtitle: String,
    val isDosenOnly: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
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
    founderMessage: String = "",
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
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var showAllDocs by remember { mutableStateOf(false) }
    var selectedMandatoryChoice by remember { mutableStateOf<MandatoryTemplateChoice?>(null) }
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
    val isDosenView = userRole.isDosenOrAdmin
    val activeDoc = docs.firstOrNull { it.id == selectedDocId } ?: docs.firstOrNull()
    val latestDeck = myTeachingDecks.firstOrNull()
    val formatter = remember { NumberFormat.getNumberInstance(Locale("id", "ID")) }
    val usedWords = wordUsage.effectiveUsedWords(nowMillis)
    val selectedCampusLogo = IazMakalahLogoProvider.rememberCampusLogoVariant()
    val iazLogoBitmap = IazMakalahLogoProvider.rememberIazMakalahLogoBitmap(selectedCampusLogo)

    val filteredDocs = remember(docs, query) {
        if (query.isBlank()) docs
        else docs.filter { doc ->
            doc.title.contains(query, ignoreCase = true) ||
                doc.parsedDocType.label.contains(query, ignoreCase = true)
        }
    }
    val filteredDecks = remember(myTeachingDecks, query) {
        if (query.isBlank()) myTeachingDecks
        else myTeachingDecks.filter { d ->
            d.title.contains(query, ignoreCase = true) ||
                d.courseName.contains(query, ignoreCase = true)
        }
    }

    val greetingName = profile?.displayName?.ifBlank {
        if (isFounder) "Founder" else userRole.label
    } ?: if (isFounder) "Founder" else userRole.label

    val roleSubtitle = when {
        isFounder -> "Founder, terverifikasi"
        isAdmin -> "Admin, terverifikasi"
        isDosenView -> "${userRole.label}, terverifikasi"
        else -> "Mahasiswa, ${docs.size} naskah"
    }

    val openMandatoryTemplate: (MandatoryTemplateChoice) -> Unit = { choice ->
        if (choice.isDosenOnly && !isDosenView) {
            // Strictly keep RPS OBE hidden and inaccessible for Mahasiswa.
        } else if (isDosenView) {
            selectedMandatoryChoice = choice
        } else {
            onOpenMandatoryIazTemplate(choice.templateId)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Minimalist Top Header (Brand Mark + Greeting + Single Overflow Menu)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .neuRaised(cornerRadius = 15.dp, elevation = 4.dp, backgroundColor = NeuSurface)
                            .clip(RoundedCornerShape(15.dp))
                            .background(NeuSurface)
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_skripsiku_mark),
                            contentDescription = "Logo ${BuildConfig.APP_DISPLAY_NAME}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp))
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
                                        .size(18.dp)
                                        .testTag("dashboard_founder_crown")
                                )
                            }
                            Text(
                                text = "Halo, $greetingName",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        Text(
                            text = roleSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isFounder) AmberGold else InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val toggleContext = androidx.compose.ui.platform.LocalContext.current
                    val isDark = ThemeController.isDarkMode
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .neuRaised(cornerRadius = 24.dp, elevation = 4.dp, backgroundColor = NeuSurface)
                            .clip(CircleShape)
                            .background(NeuSurface)
                            .clickable { ThemeController.toggle(toggleContext) }
                            .testTag("dashboard_theme_toggle_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = if (isDark) "Aktifkan mode terang" else "Aktifkan mode gelap",
                            tint = if (isDark) AmberGold else InkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .neuRaised(cornerRadius = 24.dp, elevation = 4.dp, backgroundColor = NeuSurface)
                                .clip(CircleShape)
                                .background(NeuSurface)
                                .clickable { showOverflowMenu = true }
                                .testTag("dashboard_overflow_menu_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "Menu lainnya",
                                tint = InkPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false },
                        containerColor = SurfacePureWhite
                    ) {
                        DropdownMenuItem(
                            text = { Text("Isi / Edit Data Diri", fontWeight = FontWeight.SemiBold, color = InkPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = InkPrimary) },
                            onClick = {
                                showOverflowMenu = false
                                showProfileSheet = true
                            },
                            modifier = Modifier.testTag("menu_edit_profile_button")
                        )
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text("Pengingat Sholat", fontWeight = FontWeight.SemiBold, color = InkPrimary)
                                    Text(
                                        text = nextPrayer?.let { "${it.prayer.label} ${it.timeText}" }
                                            ?: if (prayerSettings.remindersEnabled) "Pengingat aktif" else "Atur jadwal sholat",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary
                                    )
                                }
                            },
                            leadingIcon = { Icon(Icons.Rounded.Mosque, contentDescription = null, tint = InkPrimary) },
                            onClick = {
                                showOverflowMenu = false
                                onOpenPrayer()
                            },
                            modifier = Modifier.testTag("open_prayer_menu_button")
                        )
                        DropdownMenuItem(
                            text = { Text("Panduan Aplikasi", color = InkPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.HelpOutline, contentDescription = null, tint = InkPrimary) },
                            onClick = {
                                showOverflowMenu = false
                                onOpenGuide()
                            },
                            modifier = Modifier.testTag("open_guide_menu_button")
                        )
                        DropdownMenuItem(
                            text = { Text("Template & Report", color = InkPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.LibraryBooks, contentDescription = null, tint = InkPrimary) },
                            onClick = {
                                showOverflowMenu = false
                                onOpenTemplateLibrary()
                            },
                            modifier = Modifier.testTag("menu_template_library")
                        )
                        DropdownMenuItem(
                            text = { Text("Salin Artikel ke Template", color = InkPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = InkPrimary) },
                            onClick = {
                                showOverflowMenu = false
                                onOpenTemplateCopy()
                            },
                            modifier = Modifier.testTag("menu_template_copy")
                        )
                        if (!isDosenView) {
                            DropdownMenuItem(
                                text = { Text("Laporan Penelitian", color = InkPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null, tint = InkPrimary) },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenLaporanPenelitian()
                                },
                                modifier = Modifier.testTag("dashboard_laporan_penelitian_card")
                            )
                            DropdownMenuItem(
                                text = { Text("Gabung Kelas Live", color = InkPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.Videocam, contentDescription = null, tint = InkPrimary) },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenClassroomHubTab(ClassroomTab.RUANG)
                                },
                                modifier = Modifier.testTag("header_join_class_button")
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Buka di iPhone, Laptop & APK", color = InkPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.Devices, contentDescription = null, tint = InkPrimary) },
                            onClick = {
                                showOverflowMenu = false
                                onOpenCrossPlatformPortal()
                            },
                            modifier = Modifier.testTag("dashboard_cross_platform_portal_card")
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (ThemeController.isDarkMode) "Mode Terang" else "Mode Gelap",
                                    color = InkPrimary
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (ThemeController.isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = null,
                                    tint = if (ThemeController.isDarkMode) AmberGold else InkPrimary
                                )
                            },
                            onClick = {
                                showOverflowMenu = false
                                ThemeController.toggle(toggleContext)
                            },
                            modifier = Modifier.testTag("menu_theme_toggle_button")
                        )
                        HorizontalDivider(color = HairlineBorder)
                        DropdownMenuItem(
                            text = { Text("Keluar", color = CoralAlert, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = { Icon(Icons.Rounded.Logout, contentDescription = null, tint = CoralAlert) },
                            onClick = {
                                showOverflowMenu = false
                                onSignOut()
                            },
                            modifier = Modifier.testTag("sign_out_button")
                        )
                    }
                    }
                }
            }
        }

        // Conditional subtle live message from Founder (small, non-intrusive, expandable on tap)
        if (founderMessage.isNotBlank()) {
            item {
                var expanded by remember(founderMessage) { mutableStateOf(false) }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AmberSoft,
                    border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.32f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { expanded = !expanded }
                        .testTag("dashboard_founder_message_strip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = if (expanded) Alignment.Top else Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_founder_crown),
                            contentDescription = "Pesan Founder",
                            modifier = Modifier
                                .padding(top = if (expanded) 2.dp else 0.dp)
                                .size(15.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = founderMessage.trim(),
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary,
                                maxLines = if (expanded) 10 else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Founder",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = AmberGold
                        )
                    }
                }
            }
        }

        // Conditional App Update Strip
        if (hasAppUpdate) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfacePureWhite,
                    border = BorderStroke(1.dp, AccentCobalt.copy(alpha = 0.35f)),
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
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = "Pembaruan aplikasi", tint = AccentCobalt, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Update ${BuildConfig.APP_DISPLAY_NAME} ${latestVersionName?.let { "v$it " } ?: ""}tersedia",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Pasang",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = AccentCobalt
                        )
                    }
                }
            }
        }

        // Conditional Adzan Playing Strip
        if (!playingAdzanTitle.isNullOrBlank()) {
            item {
                Surface(
                    color = CoralAlert.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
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

        // 2. Clean Pill Search Bar (Moved to very top right below header)
        item {
            MinimalistSearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = if (isDosenView) {
                    "Cari materi, bahan ajar, atau naskah"
                } else {
                    "Cari judul makalah, jurnal, atau skripsi"
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_docs_input")
            )
        }

        // Search Results (Only visible when user types a search query)
        if (query.isNotBlank()) {
            item {
                Text(
                    text = "Hasil pencarian",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
            }
            if (filteredDocs.isEmpty() && (!isDosenView || filteredDecks.isEmpty())) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfacePureWhite,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Tidak ada naskah atau bahan ajar yang cocok dengan \"$query\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(filteredDocs, key = { "search_doc_${it.id}" }) { doc ->
                    MockupContinueRow(
                        icon = Icons.Rounded.Description,
                        title = doc.title.ifBlank { "Tanpa Judul" },
                        subtitle = "${formatter.format(doc.wordCount)} kata, ${doc.parsedCitationStyle.label}",
                        onClick = {
                            onSelectDocument(doc.id)
                            onOpenEditor(doc.id)
                        },
                        modifier = Modifier.testTag("search_doc_card_${doc.id}")
                    )
                }
                if (isDosenView) {
                    items(filteredDecks, key = { "search_deck_${it.id}" }) { deck ->
                        MockupContinueRow(
                            icon = Icons.Rounded.Slideshow,
                            title = deck.title,
                            subtitle = "P${deck.meetingNumber} · ${deck.courseName.ifBlank { "Bahan ajar" }} · ${deck.slideCount} slide",
                            onClick = { onOpenClassroomHubTab(ClassroomTab.MATERI) }
                        )
                    }
                }
            }
        }

        // 3. Dark Identity / Biodata Card (Quick fill name, NIM/NIDN, prodi & kampus)
        item {
            val idLabel = if (isDosenView) "NIDN / NIP" else "NIM"
            val hasName = !profile?.displayName.isNullOrBlank()
            val hasNim = !profile?.nim.isNullOrBlank()
            val hasProdi = !profile?.studyProgram.isNullOrBlank()
            val hasCampus = !profile?.university.isNullOrBlank()
            val isProfileComplete = hasName && hasNim && hasProdi && hasCampus

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ObsidianBlack,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { showProfileSheet = true }
                    .testTag("dashboard_profile_hero_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (hasName) {
                                profile!!.displayName
                            } else {
                                "Lengkapi Nama & Data Diri"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val detailParts = buildList {
                            if (hasNim) add("$idLabel: ${profile!!.nim}")
                            if (hasProdi) add(profile!!.studyProgram)
                            if (hasCampus) add(profile!!.university)
                        }
                        Text(
                            text = if (detailParts.isNotEmpty()) {
                                detailParts.joinToString(" · ")
                            } else {
                                "Isi nama lengkap, $idLabel, prodi & kampus agar otomatis masuk cover"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFD1D5DB),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isDosenView && (liveRoomsCount > 0 || pendingGuidanceCount > 0)) {
                            Text(
                                text = "$liveRoomsCount ruang live · ${myTeachingDecks.size} PPT · $pendingGuidanceCount review",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF93C5FD),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (!isDosenView && adminAiProgressNote.isNotBlank()) {
                            Text(
                                text = adminAiProgressNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF93C5FD),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = { showProfileSheet = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = ObsidianBlack
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dashboard_edit_profile_button")
                    ) {
                        Icon(
                            imageVector = if (isProfileComplete) Icons.Rounded.Edit else Icons.Rounded.Person,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isProfileComplete) "Edit Data Diri & Nama" else "Isi Nama & Data Diri",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 4. Aksi cepat — Crisp 2x2 Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Aksi cepat",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )

                if (isDosenView) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MockupActionTile(
                            icon = Icons.Rounded.Slideshow,
                            title = "Buat PPT",
                            subtitle = "dari RPS",
                            onClick = onOpenDosenPpt,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_ppt_generator_card")
                        )
                        MockupActionTile(
                            icon = Icons.Rounded.CoPresent,
                            title = "Kelas Live",
                            subtitle = "buka & sinkron",
                            onClick = { onOpenClassroomHubTab(ClassroomTab.RUANG) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_classroom_hub_card")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MockupActionTile(
                            icon = Icons.Rounded.FolderCopy,
                            title = "Bank Bahan",
                            subtitle = "pertemuan 1–16",
                            onClick = { onOpenClassroomHubTab(ClassroomTab.MATERI) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_dosen_bank_materi_card")
                        )
                        MockupActionTile(
                            icon = Icons.Rounded.AssignmentTurnedIn,
                            title = "Review",
                            subtitle = if (pendingGuidanceCount > 0) "$pendingGuidanceCount menunggu" else "antrean ACC",
                            onClick = { onOpenClassroomHubTab(ClassroomTab.BIMBINGAN) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_dosen_review_guidance_card")
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MockupActionTile(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Deo AI",
                            subtitle = "tanya jawab",
                            onClick = onOpenAiAssistant,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_ai_assistant_card")
                        )
                        MockupActionTile(
                            icon = Icons.Rounded.ContentCopy,
                            title = "Salin Artikel",
                            subtitle = "ke template",
                            onClick = onOpenTemplateCopy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_template_copy_card")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MockupActionTile(
                            icon = Icons.Rounded.CoPresent,
                            title = "Gabung Kelas",
                            subtitle = "akses room dosen",
                            onClick = { onOpenClassroomHubTab(ClassroomTab.RUANG) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_student_join_class_card")
                        )
                        MockupActionTile(
                            icon = Icons.Rounded.Slideshow,
                            title = "PPT Otomatis",
                            subtitle = "dari salinan",
                            onClick = onOpenStudentPpt,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_student_ppt_card")
                        )
                    }
                }
            }
        }

        // 5. Template IAZ — Clean 2-Column Logo Grid + "Lihat semua"
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Template IAZ",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenTemplateLibrary)
                            .padding(horizontal = 6.dp)
                            .testTag("dashboard_template_see_all"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Lihat semua",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = AccentCobalt
                        )
                    }
                }

                CampusLogoSwitcher(
                    showLabel = false,
                    modifier = Modifier.testTag("dashboard_campus_logo_switcher")
                )

                // Row 1: Makalah Wajib & Jurnal Baitul Hikmah
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MockupTemplateTile(
                        title = "Makalah Wajib",
                        subtitle = "Cover & BAB I–III",
                        onClick = onOpenIazMakalah,
                        logo = {
                            if (iazLogoBitmap != null) {
                                Image(
                                    bitmap = iazLogoBitmap,
                                    contentDescription = "Logo ${selectedCampusLogo.fullName}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Rounded.Description, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(18.dp))
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_iaz_makalah_button")
                    )
                    MockupTemplateTile(
                        title = "Jurnal",
                        subtitle = "Baitul Hikmah",
                        onClick = onOpenIazJournal,
                        logo = {
                            Image(
                                painter = painterResource(id = R.drawable.img_baitul_hikmah_logo),
                                contentDescription = "Logo Jurnal Baitul Hikmah",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_iaz_journal_button")
                    )
                }

                // Row 2: Laporan PKM & Proposal Skripsi
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MockupTemplateTile(
                        title = "Laporan PKM",
                        subtitle = "BAB I–IV & SK",
                        onClick = {
                            openMandatoryTemplate(
                                MandatoryTemplateChoice(
                                    templateId = AcademicTemplateCatalogHelper.LAPORAN_PKM_TEMPLATE_ID,
                                    title = "Laporan Kegiatan PKM",
                                    subtitle = "Cover, Pengesahan, SK, Kata Pengantar, Daftar Isi & BAB I–IV"
                                )
                            )
                        },
                        logo = { IazLogoBadge(iazLogoBitmap, selectedCampusLogo.fullName) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_wajib_laporan_pkm")
                    )
                    MockupTemplateTile(
                        title = "Proposal Skripsi",
                        subtitle = "Sempro & BAB I–III",
                        onClick = {
                            openMandatoryTemplate(
                                MandatoryTemplateChoice(
                                    templateId = AcademicTemplateCatalogHelper.PROPOSAL_SKRIPSI_TEMPLATE_ID,
                                    title = "Proposal Skripsi",
                                    subtitle = "Cover, Surat Keterangan Sempro, BAB I–III & Daftar Pustaka"
                                )
                            )
                        },
                        logo = { IazLogoBadge(iazLogoBitmap, selectedCampusLogo.fullName) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_wajib_proposal_skripsi")
                    )
                }

                // Row 3: Proposal Penelitian & Proposal PKM
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MockupTemplateTile(
                        title = "Prop. Penelitian",
                        subtitle = "LP2M (A–M)",
                        onClick = {
                            openMandatoryTemplate(
                                MandatoryTemplateChoice(
                                    templateId = AcademicTemplateCatalogHelper.PROPOSAL_PENELITIAN_TEMPLATE_ID,
                                    title = "Proposal Penelitian LP2M",
                                    subtitle = "Format resmi A–M, Jadwal Bulan I–IV & Rencana Anggaran"
                                )
                            )
                        },
                        logo = { IazLogoBadge(iazLogoBitmap, selectedCampusLogo.fullName) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_wajib_proposal_penelitian")
                    )
                    MockupTemplateTile(
                        title = "Proposal PKM",
                        subtitle = "LP2M (A–P)",
                        onClick = {
                            openMandatoryTemplate(
                                MandatoryTemplateChoice(
                                    templateId = AcademicTemplateCatalogHelper.PROPOSAL_PKM_TEMPLATE_ID,
                                    title = "Proposal PKM LP2M",
                                    subtitle = "Format resmi A–P, Jadwal, Anggaran & Tim Pelaksana"
                                )
                            )
                        },
                        logo = { IazLogoBadge(iazLogoBitmap, selectedCampusLogo.fullName) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_wajib_proposal_pkm")
                    )
                }

                // Row 4: KHUSUS DOSEN & ADMIN (RPS & OBE + Laporan Penelitian)
                if (isDosenView) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MockupTemplateTile(
                            title = "RPS & OBE",
                            subtitle = "16 Mg, dosen",
                            onClick = {
                                openMandatoryTemplate(
                                    MandatoryTemplateChoice(
                                        templateId = AcademicTemplateCatalogHelper.RPS_OBE_DOSEN_TEMPLATE_ID,
                                        title = "RPS & Perangkat OBE",
                                        subtitle = "Khusus Dosen: Kontrak Kuliah, CPMK, 16 Minggu (100%), Rubrik & RTM",
                                        isDosenOnly = true
                                    )
                                )
                            },
                            logo = {
                                Icon(
                                    imageVector = Icons.Rounded.LibraryBooks,
                                    contentDescription = "RPS OBE Khusus Dosen",
                                    tint = AccentCobalt,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            logoBg = AccentCobaltSoft,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_wajib_rps_obe")
                        )
                        MockupTemplateTile(
                            title = "Lap. Penelitian",
                            subtitle = "STIS / LP2M",
                            onClick = onOpenLaporanPenelitian,
                            logo = { IazLogoBadge(iazLogoBitmap, selectedCampusLogo.fullName) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_laporan_penelitian_card")
                        )
                    }
                }
            }
        }

        // 6. Lanjutkan pekerjaan — Clean Vertical List
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Lanjutkan pekerjaan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    if (docs.size > 1) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showAllDocs = !showAllDocs }
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (showAllDocs) "Ringkas" else "Semua (${docs.size})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = AccentCobalt
                            )
                        }
                    }
                }

                when (documentsState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ObsidianBlack, modifier = Modifier.size(28.dp))
                        }
                    }
                    else -> {
                        if (activeDoc != null) {
                            MockupContinueRow(
                                icon = Icons.Rounded.Description,
                                title = activeDoc.title.ifBlank { "Tanpa Judul" },
                                subtitle = "${formatter.format(activeDoc.wordCount)} kata, ${activeDoc.parsedCitationStyle.label}",
                                onClick = {
                                    onSelectDocument(activeDoc.id)
                                    onOpenEditor(activeDoc.id)
                                },
                                modifier = Modifier.testTag("doc_card_${activeDoc.id}")
                            )
                        } else {
                            MockupContinueRow(
                                icon = Icons.Rounded.Description,
                                title = "Buat Naskah Pertama",
                                subtitle = "Ketuk untuk mulai menulis makalah atau skripsi",
                                onClick = { onOpenNewDoc(DocumentType.MAKALAH) },
                                modifier = Modifier.testTag("new_makalah_button")
                            )
                        }

                        if (isDosenView) {
                            MockupContinueRow(
                                icon = Icons.Rounded.Slideshow,
                                title = "Bahan ajar dosen",
                                subtitle = latestDeck?.let { "P${it.meetingNumber}: ${it.title}" }
                                    ?: "Belum ada. Ketuk untuk buat PPT",
                                onClick = {
                                    if (latestDeck != null) onOpenClassroomHubTab(ClassroomTab.MATERI)
                                    else onOpenDosenPpt()
                                },
                                modifier = Modifier.testTag("dashboard_continue_bahan_ajar")
                            )
                        }
                    }
                }
            }
        }

        // Expanded list of remaining documents (only shown when user clicks "Semua (N)")
        if (showAllDocs && docs.size > 1) {
            items(docs.filter { it.id != activeDoc?.id }, key = { "extra_doc_${it.id}" }) { doc ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SurfacePureWhite,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelectDocument(doc.id)
                            onOpenEditor(doc.id)
                        }
                        .testTag("doc_card_${doc.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PillSurfaceNeutral),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = InkPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = doc.title.ifBlank { "Tanpa Judul" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${doc.parsedDocType.shortLabel} · ${formatter.format(doc.wordCount)} kata",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onDeleteDocument(doc.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus naskah",
                                tint = InkTertiary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Sleek Bottom Sheet for Dosen/Admin: Choose Deo AI Auto-Write vs Empty Template
    val choice = selectedMandatoryChoice
    if (choice != null && isDosenView) {
        ModalBottomSheet(
            onDismissRequest = { selectedMandatoryChoice = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SurfacePureWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (choice.isDosenOnly) AccentCobaltSoft else Color(0xFFECFDF5))
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (choice.isDosenOnly) {
                            Icon(Icons.Rounded.LibraryBooks, contentDescription = null, tint = AccentCobalt, modifier = Modifier.size(22.dp))
                        } else {
                            IazLogoBadge(iazLogoBitmap, selectedCampusLogo.fullName)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = choice.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            StatusPill(
                                text = if (choice.isDosenOnly) "Dosen" else "Wajib IAZ",
                                containerColor = if (choice.isDosenOnly) AccentCobaltSoft else Color(0xFFDCFCE7),
                                contentColor = if (choice.isDosenOnly) AccentCobalt else Color(0xFF166534)
                            )
                        }
                        Text(
                            text = choice.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            maxLines = 2
                        )
                    }
                }

                Button(
                    onClick = {
                        val id = choice.templateId
                        selectedMandatoryChoice = null
                        onAutoWriteMandatoryIazTemplate(id)
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (choice.isDosenOnly) AccentCobalt else ObsidianBlack,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("dashboard_sheet_ai_write_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Susun dengan Deo AI",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedButton(
                    onClick = {
                        val isRps = choice.templateId == AcademicTemplateCatalogHelper.RPS_OBE_DOSEN_TEMPLATE_ID
                        val id = choice.templateId
                        selectedMandatoryChoice = null
                        if (isRps) onOpenDosenRpsTemplate() else onOpenMandatoryIazTemplate(id)
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, HairlineBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = InkPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("dashboard_sheet_empty_template_button")
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Buka Template Kosong",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    // Bottom Sheet: Quick Identity / Biodata Form (Mahasiswa & Dosen)
    if (showProfileSheet) {
        val idLabel = if (isDosenView) "NIDN / NIP" else "NIM"
        var nameInput by remember(showProfileSheet, profile?.displayName) {
            mutableStateOf(profile?.displayName.orEmpty())
        }
        var nimInput by remember(showProfileSheet, profile?.nim) {
            mutableStateOf(profile?.nim.orEmpty())
        }
        var prodiInput by remember(showProfileSheet, profile?.studyProgram) {
            mutableStateOf(profile?.studyProgram.orEmpty())
        }
        var campusInput by remember(showProfileSheet, profile?.university) {
            mutableStateOf(profile?.university?.ifBlank { AcademicTemplateCatalogHelper.INSTITUTION_STIS_IAZ } ?: AcademicTemplateCatalogHelper.INSTITUTION_STIS_IAZ)
        }
        var goalInput by remember(showProfileSheet, profile?.dailyWordGoal) {
            mutableStateOf((profile?.dailyWordGoal ?: 500L).toString())
        }

        ModalBottomSheet(
            onDismissRequest = { showProfileSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SurfacePureWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentCobaltSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "Data Diri",
                            tint = AccentCobalt,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isDosenView) "Data Diri Dosen / Admin" else "Data Diri Mahasiswa",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                        Text(
                            text = "Otomatis dipakai saat membuat cover & naskah baru",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Nama Lengkap & Gelar") },
                    placeholder = { Text(if (isDosenView) "Contoh: Dr. Ahmad, M.Sy." else "Contoh: Subhan Deo Mukti") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input")
                )

                OutlinedTextField(
                    value = nimInput,
                    onValueChange = { nimInput = it },
                    label = { Text(idLabel) },
                    placeholder = { Text(if (isDosenView) "Nomor NIDN / NIP" else "Nomor Induk Mahasiswa") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_nim_input")
                )

                OutlinedTextField(
                    value = prodiInput,
                    onValueChange = { prodiInput = it },
                    label = { Text("Program Studi / Fakultas") },
                    placeholder = { Text("Contoh: Ekonomi Syariah") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_prodi_input")
                )

                OutlinedTextField(
                    value = campusInput,
                    onValueChange = { campusInput = it },
                    label = { Text("Kampus / Institusi") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_campus_input")
                )

                OutlinedTextField(
                    value = goalInput,
                    onValueChange = { v -> goalInput = v.filter { it.isDigit() }.take(5) },
                    label = { Text("Target Kata Harian") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_goal_input")
                )

                CampusLogoSwitcher(
                    showLabel = true,
                    showSubtitle = true,
                    modifier = Modifier.testTag("profile_campus_logo_switcher")
                )

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = {
                        val goalVal = goalInput.toLongOrNull()?.coerceIn(100L, 50000L) ?: 500L
                        onUpdateProfile(
                            nameInput.trim().ifBlank { greetingName },
                            campusInput.trim(),
                            prodiInput.trim(),
                            nimInput.trim(),
                            goalVal
                        )
                        showProfileSheet = false
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianBlack,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("profile_save_button")
                ) {
                    Text(
                        text = "Simpan Data Diri",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun IazLogoBadge(
    logoBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    logoDescription: String = "Logo Kampus"
) {
    if (logoBitmap != null) {
        Image(
            bitmap = logoBitmap,
            contentDescription = "Logo $logoDescription",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        Icon(
            imageVector = Icons.Rounded.LibraryBooks,
            contentDescription = null,
            tint = Color(0xFF166534),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun MockupActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(70.dp)
            .neuRaised(cornerRadius = 20.dp, elevation = 5.dp, backgroundColor = NeuSurface)
            .clip(RoundedCornerShape(20.dp))
            .background(NeuSurface)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .neuRaised(cornerRadius = 21.dp, elevation = 3.5.dp, backgroundColor = NeuSurface)
                    .clip(CircleShape)
                    .background(NeuSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = AccentCobalt,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MockupTemplateTile(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    logo: @Composable () -> Unit,
    logoBg: Color = SurfaceSubtle,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(70.dp)
            .neuRaised(cornerRadius = 20.dp, elevation = 5.dp, backgroundColor = NeuSurface)
            .clip(RoundedCornerShape(20.dp))
            .background(NeuSurface)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .neuInset(cornerRadius = 11.dp, depth = 2.5.dp, backgroundColor = logoBg)
                    .clip(RoundedCornerShape(11.dp))
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                logo()
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MockupContinueRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .neuRaised(cornerRadius = 20.dp, elevation = 5.dp, backgroundColor = NeuSurface)
            .clip(RoundedCornerShape(20.dp))
            .background(NeuSurface)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .neuRaised(cornerRadius = 22.dp, elevation = 3.5.dp, backgroundColor = NeuSurface)
                    .clip(CircleShape)
                    .background(NeuSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = AccentCobalt,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = InkSecondary,
                modifier = Modifier.size(20.dp)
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
    Box(
        modifier = modifier
            .height(50.dp)
            .neuInset(cornerRadius = 25.dp, depth = 3.dp, backgroundColor = NeuInset)
            .clip(CircleShape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = if (query.isNotEmpty()) 4.dp else 16.dp),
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
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Hapus pencarian",
                        tint = InkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
