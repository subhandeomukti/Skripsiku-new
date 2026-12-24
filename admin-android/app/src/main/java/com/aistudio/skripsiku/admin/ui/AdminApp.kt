package com.aistudio.skripsiku.admin.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.skripsiku.admin.R
import com.aistudio.skripsiku.admin.data.AdminAuthHelper
import com.aistudio.skripsiku.admin.data.AdminAuthState
import com.aistudio.skripsiku.admin.ui.theme.DangerCoral
import com.aistudio.skripsiku.admin.ui.theme.HairlineOutline
import com.aistudio.skripsiku.admin.ui.theme.IceCard
import com.aistudio.skripsiku.admin.ui.theme.InkMuted
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.PureCanvas
import com.aistudio.skripsiku.admin.ui.theme.RoyalNavy
import com.aistudio.skripsiku.admin.ui.theme.TheaterBg

private enum class AdminNavTab(val title: String, val navLabel: String, val icon: ImageVector) {
    HOME("Home", "Home", Icons.Rounded.Home),
    ADMIN("Peran Admin", "Admin", Icons.Rounded.AssignmentTurnedIn),
    NOBAR("Nobar & Layar", "Nobar", Icons.Rounded.LiveTv),
    PROFIL("Profil & Tim", "Profil", Icons.Rounded.Person),
    DOSEN("Hak Dosen", "Dosen", Icons.Rounded.School),
    PENGGUNA("Pengguna & Log", "User", Icons.Rounded.Group),
    TEMPLATE("Template Cloud", "Template", Icons.Rounded.Flag),
    SISTEM("Sistem & Update", "Sistem", Icons.Rounded.Settings),
    DEV_STAGING("Server Tes (Founder)", "Tes Dev", Icons.Rounded.Science)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminApp(viewModel: AdminViewModel) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showQuickCreateSheet by remember { mutableStateOf(false) }
    var showAllModulesSheet by remember { mutableStateOf(false) }
    var isWatchFullscreen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeMessage()
    }

    val currentTab = AdminNavTab.entries[selectedTabIndex.coerceIn(0, AdminNavTab.entries.lastIndex)]
    val isSubTab = currentTab in setOf(
        AdminNavTab.DOSEN,
        AdminNavTab.PENGGUNA,
        AdminNavTab.TEMPLATE,
        AdminNavTab.SISTEM,
        AdminNavTab.DEV_STAGING
    )

    LaunchedEffect(uiState.activeWatchRoom?.id, currentTab) {
        if (uiState.activeWatchRoom == null || currentTab != AdminNavTab.NOBAR) {
            isWatchFullscreen = false
        }
    }

    BackHandler(enabled = authState is AdminAuthState.Authorized && currentTab != AdminNavTab.HOME && !isWatchFullscreen) {
        selectedTabIndex = if (isSubTab) AdminNavTab.PROFIL.ordinal else AdminNavTab.HOME.ordinal
    }

    val isTheaterActive = currentTab == AdminNavTab.NOBAR &&
        uiState.activeWatchRoom != null &&
        authState is AdminAuthState.Authorized
    val isFullBleedWatch = isTheaterActive && isWatchFullscreen

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isFullBleedWatch) Color.Black else if (isTheaterActive) TheaterBg else PureCanvas)
            .let { if (isFullBleedWatch) it else it.windowInsetsPadding(WindowInsets.safeDrawing) }
    ) {
        when (val state = authState) {
            AdminAuthState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RoyalNavy)
                }
            }

            AdminAuthState.SignedOut -> {
                SignedOutAdminScreen(
                    uiState = uiState,
                    onSignIn = { viewModel.signIn(context) },
                    snackbarHostState = snackbarHostState
                )
            }

            is AdminAuthState.Unauthorized -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    FrostCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = "Akses ditolak", tint = DangerCoral, modifier = Modifier.size(52.dp))
                            Text(stringResource(R.string.access_denied_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text("${state.email}\n${stringResource(R.string.access_denied_desc)}", textAlign = TextAlign.Center, color = InkSecondary)
                            Button(
                                onClick = { viewModel.signOut(context) },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text(stringResource(R.string.sign_out))
                            }
                        }
                    }
                }
            }

            is AdminAuthState.Authorized -> {
                Scaffold(
                    containerColor = if (isFullBleedWatch) Color.Black else if (isTheaterActive) TheaterBg else PureCanvas,
                    contentWindowInsets = if (isFullBleedWatch) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        if (!isTheaterActive) {
                            AdminCleanTopBar(
                                title = currentTab.title,
                                showBack = isSubTab,
                                pendingReports = uiState.reports.count { it.status == "MENUNGGU" },
                                onBackOrMenu = {
                                    if (isSubTab) selectedTabIndex = AdminNavTab.PROFIL.ordinal
                                    else showAllModulesSheet = true
                                },
                                onNotifications = { selectedTabIndex = AdminNavTab.TEMPLATE.ordinal }
                            )
                        }
                    },
                    bottomBar = {
                        if (!isTheaterActive) {
                            AdminDockedBottomBar(
                                currentTab = currentTab,
                                onSelectTab = { tab -> selectedTabIndex = tab.ordinal },
                                onCenterFabClick = { showQuickCreateSheet = true }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        when (currentTab) {
                            AdminNavTab.HOME -> DashboardOverviewTab(
                                ui = uiState,
                                auth = state,
                                searchQuery = searchQuery,
                                onSearchChange = { searchQuery = it },
                                onOpenNobar = { selectedTabIndex = AdminNavTab.NOBAR.ordinal },
                                onOpenAdmins = { selectedTabIndex = AdminNavTab.ADMIN.ordinal },
                                onOpenDosen = { selectedTabIndex = AdminNavTab.DOSEN.ordinal },
                                onOpenSystem = { selectedTabIndex = AdminNavTab.SISTEM.ordinal },
                                onOpenProfile = { selectedTabIndex = AdminNavTab.PROFIL.ordinal },
                                onOpenDevStaging = { selectedTabIndex = AdminNavTab.DEV_STAGING.ordinal }
                            )
                            AdminNavTab.ADMIN -> AdminAccountsTab(
                                ui = uiState,
                                isFounder = state.isFounder,
                                searchQuery = searchQuery,
                                onSaveAdminRole = viewModel::saveAdminRole,
                                onRemoveAdmin = viewModel::removeAdmin
                            )
                            AdminNavTab.NOBAR -> WatchPartyTab(
                                ui = uiState,
                                auth = state,
                                viewModel = viewModel,
                                isFullscreen = isWatchFullscreen,
                                onFullscreenChange = { isWatchFullscreen = it }
                            )
                            AdminNavTab.PROFIL -> AdminProfileOverviewTab(
                                ui = uiState,
                                auth = state,
                                onOpenAdmins = { selectedTabIndex = AdminNavTab.ADMIN.ordinal },
                                onOpenDosen = { selectedTabIndex = AdminNavTab.DOSEN.ordinal },
                                onOpenUsers = { selectedTabIndex = AdminNavTab.PENGGUNA.ordinal },
                                onOpenTemplates = { selectedTabIndex = AdminNavTab.TEMPLATE.ordinal },
                                onOpenSystem = { selectedTabIndex = AdminNavTab.SISTEM.ordinal },
                                onOpenDevStaging = { selectedTabIndex = AdminNavTab.DEV_STAGING.ordinal },
                                onSignOut = { viewModel.signOut(context) }
                            )
                            AdminNavTab.DOSEN -> LecturersTab(
                                ui = uiState,
                                searchQuery = searchQuery,
                                onSetLecturer = viewModel::updateLecturer
                            )
                            AdminNavTab.PENGGUNA -> UsersTab(
                                ui = uiState,
                                isFounder = state.isFounder,
                                searchQuery = searchQuery,
                                onResetQuota = viewModel::resetUserQuota,
                                onInspectDocs = viewModel::inspectUserDocuments,
                                onCloseInspect = viewModel::closeInspectedUser,
                                onDeleteLog = viewModel::deleteUserLog
                            )
                            AdminNavTab.TEMPLATE -> TemplatesTab(
                                ui = uiState,
                                searchQuery = searchQuery,
                                onUpdateReport = viewModel::updateReportStatus,
                                onDeleteTemplate = viewModel::deleteTemplate
                            )
                            AdminNavTab.SISTEM -> SystemTab(
                                ui = uiState,
                                isFounder = state.isFounder,
                                onSaveMaintenance = viewModel::saveMaintenance,
                                onSaveUpdate = viewModel::saveUpdateConfig,
                                onUpdateAll = viewModel::broadcastUpdateAll,
                                onSetJumpscare = viewModel::setJumpscareActive
                            )
                            AdminNavTab.DEV_STAGING -> DevStagingTab(
                                ui = uiState,
                                isFounder = state.isFounder,
                                onFetchDevBuild = viewModel::fetchDevStagingBuild,
                                onSaveDevConfig = viewModel::saveDevStagingConfig,
                                onPromoteToProduction = viewModel::promoteStagingToProduction,
                                onStatusMessage = viewModel::showStatus
                            )
                        }
                    }
                }

                if (showQuickCreateSheet) {
                    ModalBottomSheet(
                        onDismissRequest = { showQuickCreateSheet = false },
                        containerColor = PureCanvas
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                                .padding(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Aksi Cepat Admin", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            QuickActionSheetItem(
                                icon = Icons.Rounded.LiveTv,
                                title = "Buat / Masuk Ruang Nobar & Bagi Layar",
                                subtitle = "Nonton film bareng & share screen real-time",
                                onClick = {
                                    showQuickCreateSheet = false
                                    selectedTabIndex = AdminNavTab.NOBAR.ordinal
                                }
                            )
                            QuickActionSheetItem(
                                icon = Icons.Rounded.AdminPanelSettings,
                                title = "Atur Peran Admin (Lama & Baru 45 Jam)",
                                subtitle = "Tambah admin atau atur kuota AI tak terbatas",
                                onClick = {
                                    showQuickCreateSheet = false
                                    selectedTabIndex = AdminNavTab.ADMIN.ordinal
                                }
                            )
                            QuickActionSheetItem(
                                icon = Icons.Rounded.School,
                                title = "Kelola Hak Akses Dosen",
                                subtitle = "Aktifkan atau cabut akun dosen terverifikasi",
                                onClick = {
                                    showQuickCreateSheet = false
                                    selectedTabIndex = AdminNavTab.DOSEN.ordinal
                                }
                            )
                            QuickActionSheetItem(
                                icon = Icons.Rounded.Settings,
                                title = "Update All APK & Maintenance Global",
                                subtitle = "Sebarkan rilis terbaru ke pengguna SkripsiKu",
                                onClick = {
                                    showQuickCreateSheet = false
                                    selectedTabIndex = AdminNavTab.SISTEM.ordinal
                                }
                            )
                            if (state.isFounder) {
                                QuickActionSheetItem(
                                    icon = Icons.Rounded.Science,
                                    title = "Server Tes Developer (Khusus Founder)",
                                    subtitle = "Uji build tes di Android & Windows sebelum rilis",
                                    onClick = {
                                        showQuickCreateSheet = false
                                        selectedTabIndex = AdminNavTab.DEV_STAGING.ordinal
                                    }
                                )
                            }
                        }
                    }
                }

                if (showAllModulesSheet) {
                    ModalBottomSheet(
                        onDismissRequest = { showAllModulesSheet = false },
                        containerColor = PureCanvas
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                                .padding(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Semua Menu SkripsiKu Admin", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            AdminNavTab.entries
                                .filter { it != AdminNavTab.DEV_STAGING || state.isFounder }
                                .forEach { tab ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (tab == currentTab) IceCard else PureCanvas,
                                    border = BorderStroke(1.dp, HairlineOutline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedTabIndex = tab.ordinal
                                            showAllModulesSheet = false
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(tab.icon, contentDescription = tab.title, tint = RoyalNavy)
                                        Text(tab.title, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCleanTopBar(
    title: String,
    showBack: Boolean,
    pendingReports: Int,
    onBackOrMenu: () -> Unit,
    onNotifications: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(PureCanvas)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onBackOrMenu, modifier = Modifier.testTag("top_menu_or_back_button")) {
            Icon(
                if (showBack) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.GridView,
                contentDescription = if (showBack) "Kembali" else "Menu modul",
                tint = InkPrimary
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = InkPrimary
        )
        Box {
            IconButton(onClick = onNotifications, modifier = Modifier.testTag("header_notifications_button")) {
                Icon(Icons.Rounded.Notifications, contentDescription = "Notifikasi laporan", tint = InkPrimary)
            }
            if (pendingReports > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-10).dp, y = 10.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(RoyalNavy)
                )
            }
        }
    }
}

@Composable
private fun AdminDockedBottomBar(
    currentTab: AdminNavTab,
    onSelectTab: (AdminNavTab) -> Unit,
    onCenterFabClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Surface(
            color = PureCanvas,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(top = 14.dp)
        ) {
            Column {
                HorizontalDivider(color = HairlineOutline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    BottomNavSlot(AdminNavTab.HOME, currentTab == AdminNavTab.HOME, { onSelectTab(AdminNavTab.HOME) }, Modifier.weight(1f))
                    BottomNavSlot(AdminNavTab.ADMIN, currentTab == AdminNavTab.ADMIN, { onSelectTab(AdminNavTab.ADMIN) }, Modifier.weight(1f))
                    Spacer(Modifier.width(64.dp))
                    BottomNavSlot(AdminNavTab.NOBAR, currentTab == AdminNavTab.NOBAR, { onSelectTab(AdminNavTab.NOBAR) }, Modifier.weight(1f))
                    BottomNavSlot(AdminNavTab.PROFIL, currentTab == AdminNavTab.PROFIL, { onSelectTab(AdminNavTab.PROFIL) }, Modifier.weight(1f))
                }
            }
        }

        // Center Floating Deep Royal Navy "+" Button (matching Screen 1 mockup)
        Surface(
            shape = CircleShape,
            color = RoyalNavy,
            shadowElevation = 8.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(56.dp)
                .clickable(onClick = onCenterFabClick)
                .testTag("center_quick_add_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Add, contentDescription = "Aksi cepat admin", tint = Color.White, modifier = Modifier.size(28.dp))
            }
        }
    }
}

@Composable
private fun BottomNavSlot(
    tab: AdminNavTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) RoyalNavy else InkMuted
    Column(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("nav_${tab.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(tab.icon, contentDescription = tab.navLabel, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(2.dp))
        Text(
            text = tab.navLabel,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickActionSheetItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = IceCard,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(shape = CircleShape, color = RoyalNavy, modifier = Modifier.size(42.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, color = InkPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
        }
    }
}

@Composable
private fun SignedOutAdminScreen(
    uiState: AdminDashboardUiState,
    onSignIn: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    val appSha1 = remember { AdminAuthHelper.getAppSigningSha1(context) }
    var copiedSha1 by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = PureCanvas,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            FrostCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.admin_brand_logo),
                        contentDescription = "Logo SkripsiKu Admin",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(96.dp).clip(RoundedCornerShape(24.dp))
                    )
                    Text("SkripsiKu Admin", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "Panel khusus Founder & Admin SkripsiKu. Masuk menggunakan akun Google terdaftar.",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )

                    if (!uiState.authErrorDetail.isNullOrBlank()) {
                        Surface(
                            color = DangerCoral.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = uiState.authErrorDetail.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = DangerCoral,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = onSignIn,
                        enabled = !uiState.isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("google_sign_in_button")
                    ) {
                        if (uiState.isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(stringResource(R.string.sign_in_google), fontWeight = FontWeight.Bold)
                    }

                    if (!appSha1.isNullOrBlank()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 4.dp)) {
                            Text(
                                text = "SHA-1: $appSha1",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = InkSecondary,
                                textAlign = TextAlign.Center
                            )
                            TextButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("SHA-1 SkripsiKu Admin", appSha1))
                                    copiedSha1 = true
                                },
                                modifier = Modifier.testTag("copy_admin_sha1_button")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin SHA-1", modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (copiedSha1) "SHA-1 Tersalin" else "Salin SHA-1 APK")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
