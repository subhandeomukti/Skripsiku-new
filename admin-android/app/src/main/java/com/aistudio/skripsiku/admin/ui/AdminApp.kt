package com.aistudio.skripsiku.admin.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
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
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aistudio.skripsiku.admin.BuildConfig
import com.aistudio.skripsiku.admin.R
import com.aistudio.skripsiku.admin.data.AdminAuthHelper
import com.aistudio.skripsiku.admin.data.AdminAuthState
import com.aistudio.skripsiku.admin.ui.theme.CharcoalBase
import com.aistudio.skripsiku.admin.ui.theme.CharcoalElevated
import com.aistudio.skripsiku.admin.ui.theme.DangerCoral
import com.aistudio.skripsiku.admin.ui.theme.EspressoBgBottom
import com.aistudio.skripsiku.admin.ui.theme.EspressoBgMid
import com.aistudio.skripsiku.admin.ui.theme.EspressoBgTop
import com.aistudio.skripsiku.admin.ui.theme.GoldBright
import com.aistudio.skripsiku.admin.ui.theme.GoldLine
import com.aistudio.skripsiku.admin.ui.theme.GoldMain
import com.aistudio.skripsiku.admin.ui.theme.GoldSubtle
import com.aistudio.skripsiku.admin.ui.theme.HairlineOutline
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.LogoLightPlate
import com.aistudio.skripsiku.admin.ui.theme.NeuBase
import com.aistudio.skripsiku.admin.ui.theme.NeuInset
import com.aistudio.skripsiku.admin.ui.theme.NeuSurface
import com.aistudio.skripsiku.admin.ui.theme.OnCopperDark
import com.aistudio.skripsiku.admin.ui.theme.PlusJakartaSansFamily
import com.aistudio.skripsiku.admin.ui.theme.PureCanvas
import com.aistudio.skripsiku.admin.ui.theme.neuInset
import com.aistudio.skripsiku.admin.ui.theme.neuRaised

private enum class AdminNavTab(val title: String, val icon: ImageVector) {
    HOME("KALAM Admin", Icons.Rounded.Home),
    KELOLA("Kelola Sistem", Icons.Rounded.Layers),
    ADMIN("Peran Admin", Icons.Rounded.AssignmentTurnedIn),
    PROFIL("Profil & Tim", Icons.Rounded.Person),
    DOSEN("Hak Dosen", Icons.Rounded.School),
    PENGGUNA("Pengguna & Log", Icons.Rounded.Group),
    TEMPLATE("Laporan Template", Icons.Rounded.Flag),
    SISTEM("Sistem & Update", Icons.Rounded.Settings),
    DEV_STAGING("Server Tes (Founder)", Icons.Rounded.Science),
    DEO_AI("Deo AI Artikel", Icons.Rounded.AutoAwesome)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminApp(viewModel: AdminViewModel) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selfUpdateState by viewModel.selfUpdateState.collectAsStateWithLifecycle()
    val articleViewModel: AdminArticleViewModel = viewModel()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val jumpscarePrefs = remember(context) {
        context.getSharedPreferences("kalam_admin_jumpscare_prefs", Context.MODE_PRIVATE)
    }
    var lastSeenJumpscareNonce by remember {
        mutableIntStateOf(jumpscarePrefs.getInt("last_seen_nonce", 0))
    }

    LaunchedEffect(
        authState,
        uiState.jumpscare.active,
        uiState.jumpscare.triggerNonce,
        uiState.jumpscare.mediaVersion
    ) {
        val authorized = authState as? AdminAuthState.Authorized ?: return@LaunchedEffect
        val cfg = uiState.jumpscare
        if (!cfg.active || !cfg.hasMedia) return@LaunchedEffect
        if (cfg.triggerNonce <= lastSeenJumpscareNonce) return@LaunchedEffect
        lastSeenJumpscareNonce = cfg.triggerNonce
        jumpscarePrefs.edit().putInt("last_seen_nonce", cfg.triggerNonce).apply()
        if (!authorized.isFounder) {
            viewModel.showJumpscareOverlay(cfg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.autoCheckSelfUpdateOnce(context)
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeMessage()
    }

    val currentTab = AdminNavTab.entries[selectedTabIndex.coerceIn(0, AdminNavTab.entries.lastIndex)]

    BackHandler(enabled = authState is AdminAuthState.Authorized && currentTab != AdminNavTab.HOME) {
        selectedTabIndex = AdminNavTab.HOME.ordinal
    }

    val showFloatingNav = currentTab == AdminNavTab.HOME ||
        currentTab == AdminNavTab.KELOLA ||
        currentTab == AdminNavTab.DEO_AI ||
        currentTab == AdminNavTab.TEMPLATE ||
        currentTab == AdminNavTab.SISTEM

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(EspressoBgTop, EspressoBgMid, EspressoBgBottom)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        when (val state = authState) {
            AdminAuthState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GoldMain)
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
                            Text(stringResource(R.string.access_denied_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = InkPrimary)
                            Text("${state.email}\n${stringResource(R.string.access_denied_desc)}", textAlign = TextAlign.Center, color = InkSecondary)
                            Button(
                                onClick = { viewModel.signOut(context) },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldMain, contentColor = OnCopperDark),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text(stringResource(R.string.sign_out), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            is AdminAuthState.Authorized -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
                        snackbarHost = {
                            Box(modifier = Modifier.padding(bottom = if (showFloatingNav) 76.dp else 0.dp)) {
                                SnackbarHost(snackbarHostState)
                            }
                        },
                        topBar = {
                            if (currentTab != AdminNavTab.HOME) {
                                AdminSubScreenTopBar(
                                    title = currentTab.title,
                                    pendingReports = uiState.reports.count { it.status == "MENUNGGU" },
                                    onBack = { selectedTabIndex = AdminNavTab.HOME.ordinal },
                                    onNotifications = { selectedTabIndex = AdminNavTab.TEMPLATE.ordinal }
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            when (currentTab) {
                                AdminNavTab.HOME -> DashboardOverviewTab(
                                    ui = uiState,
                                    auth = state,
                                    onOpenAdmins = { selectedTabIndex = AdminNavTab.ADMIN.ordinal },
                                    onOpenDosen = { selectedTabIndex = AdminNavTab.DOSEN.ordinal },
                                    onOpenUsers = { selectedTabIndex = AdminNavTab.PENGGUNA.ordinal },
                                    onOpenTemplates = { selectedTabIndex = AdminNavTab.TEMPLATE.ordinal },
                                    onOpenSystem = { selectedTabIndex = AdminNavTab.SISTEM.ordinal },
                                    onOpenProfile = { selectedTabIndex = AdminNavTab.PROFIL.ordinal },
                                    onOpenDevStaging = { selectedTabIndex = AdminNavTab.DEV_STAGING.ordinal },
                                    onOpenDeoAi = { selectedTabIndex = AdminNavTab.DEO_AI.ordinal },
                                    onOpenManageAll = { selectedTabIndex = AdminNavTab.KELOLA.ordinal },
                                    onSignOut = { viewModel.signOut(context) }
                                )
                                AdminNavTab.KELOLA -> ManageHubTab(
                                    ui = uiState,
                                    isFounder = state.isFounder,
                                    onOpenAdmins = { selectedTabIndex = AdminNavTab.ADMIN.ordinal },
                                    onOpenDosen = { selectedTabIndex = AdminNavTab.DOSEN.ordinal },
                                    onOpenUsers = { selectedTabIndex = AdminNavTab.PENGGUNA.ordinal },
                                    onOpenTemplates = { selectedTabIndex = AdminNavTab.TEMPLATE.ordinal },
                                    onOpenSystem = { selectedTabIndex = AdminNavTab.SISTEM.ordinal },
                                    onOpenProfile = { selectedTabIndex = AdminNavTab.PROFIL.ordinal },
                                    onOpenDevStaging = { selectedTabIndex = AdminNavTab.DEV_STAGING.ordinal },
                                    onOpenDeoAi = { selectedTabIndex = AdminNavTab.DEO_AI.ordinal }
                                )
                                AdminNavTab.ADMIN -> AdminAccountsTab(
                                    ui = uiState,
                                    isFounder = state.isFounder,
                                    searchQuery = searchQuery,
                                    onSaveAdminRole = viewModel::saveAdminRole,
                                    onRemoveAdmin = viewModel::removeAdmin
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
                                    onSetLecturer = viewModel::updateLecturer,
                                    onDeleteRevokedLecturer = viewModel::deleteRevokedLecturer,
                                    onDeleteAuditLog = viewModel::deleteRoleAuditLog,
                                    onClearAuditLogs = viewModel::clearRoleAuditLogs
                                )
                                AdminNavTab.PENGGUNA -> UsersTab(
                                    ui = uiState,
                                    isFounder = state.isFounder,
                                    searchQuery = searchQuery,
                                    onResetQuota = viewModel::resetUserQuota,
                                    onInspectDocs = viewModel::inspectUserDocuments,
                                    onOpenInspectedDoc = viewModel::openUserDocSummary,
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
                                    selfUpdate = selfUpdateState,
                                    onCheckSelfUpdate = { viewModel.checkSelfUpdate(context, manual = true) },
                                    onOpenSelfUpdateDialog = viewModel::reopenSelfUpdateDialog,
                                    onSaveMaintenance = viewModel::saveMaintenance,
                                    onSaveFounderMessage = viewModel::saveFounderMessage,
                                    onClearFounderMessage = viewModel::clearFounderMessage,
                                    onSaveUpdate = viewModel::saveUpdateConfig,
                                    onUpdateAll = viewModel::broadcastUpdateAll,
                                    onUploadJumpscareMedia = { uri, isVideo, caption, durationSec, playSound, enableShake ->
                                        viewModel.uploadJumpscareMedia(
                                            context = context,
                                            uri = uri,
                                            isVideo = isVideo,
                                            caption = caption,
                                            durationSeconds = durationSec,
                                            playSound = playSound,
                                            enableShake = enableShake
                                        )
                                    },
                                    onTriggerJumpscareNow = viewModel::triggerJumpscareNow,
                                    onStopJumpscare = viewModel::stopJumpscare,
                                    onDeleteJumpscareMedia = viewModel::deleteJumpscareMedia,
                                    onPreviewJumpscareLocal = viewModel::showJumpscareOverlay
                                )
                                AdminNavTab.DEV_STAGING -> DevStagingTab(
                                    ui = uiState,
                                    isFounder = state.isFounder,
                                    onAutoRefreshDevBuild = viewModel::refreshDevStagingSilently,
                                    onFetchDevBuild = viewModel::fetchDevStagingBuild,
                                    onSaveDevConfig = viewModel::saveDevStagingConfig,
                                    onPromoteToProduction = viewModel::promoteStagingToProduction,
                                    onRefreshUserDocs = { viewModel.refreshAllUserDocuments(silent = false) },
                                    onOpenUserDoc = viewModel::openUserDocument,
                                    onDeleteAdminLoginLog = viewModel::deleteAdminLoginLog,
                                    onClearAdminLoginLogs = viewModel::clearAdminLoginLogs,
                                    onStatusMessage = viewModel::showStatus
                                )
                                AdminNavTab.DEO_AI -> AdminDeoArticleTab(
                                    viewModel = articleViewModel,
                                    snackbarHostState = snackbarHostState
                                )
                            }
                        }
                    }

                    if (showFloatingNav) {
                        FloatingGoldBottomBar(
                            currentTab = currentTab,
                            onSelectTab = { selectedTabIndex = it.ordinal },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }
            }
        }

        if (selfUpdateState.showDialog) {
            AdminSelfUpdateDialog(
                state = selfUpdateState,
                onDownloadOrInstall = { viewModel.downloadAndInstallSelfUpdate(context) },
                onOpenInstallPermission = { viewModel.openInstallPermissionSettings(context) },
                onOpenBrowser = { viewModel.openSelfUpdateBrowser(context) },
                onDismiss = { viewModel.dismissSelfUpdate(context) }
            )
        }

        val currentAuth = authState
        if (currentAuth is AdminAuthState.Authorized && currentAuth.isFounder) {
            uiState.selectedDocEntry?.let { entry ->
                UserDocumentFullReaderDialog(
                    entry = entry,
                    detail = uiState.selectedDocDetail,
                    isLoading = uiState.loadingDocDetail,
                    isExporting = uiState.exportingDoc,
                    onExportPdf = { viewModel.exportOpenedDocument(context, asPdf = true) },
                    onExportDocx = { viewModel.exportOpenedDocument(context, asPdf = false) },
                    onStatusMessage = viewModel::showStatus,
                    onDismiss = viewModel::closeUserDocument
                )
            }
        }
        val activeJumpscare = uiState.activeJumpscareOverlay
        if (activeJumpscare != null) {
            AdminJumpscareOverlay(
                config = activeJumpscare,
                jumpscareRepo = viewModel.jumpscareRepository,
                onDismiss = viewModel::dismissJumpscareOverlay
            )
        }
    }
}

@Composable
private fun FloatingGoldBottomBar(
    currentTab: AdminNavTab,
    onSelectTab: (AdminNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val navItems = listOf(
        Triple(AdminNavTab.HOME, "Beranda", Icons.Rounded.Home),
        Triple(AdminNavTab.DEO_AI, "Deo AI", Icons.Rounded.AutoAwesome),
        Triple(AdminNavTab.KELOLA, "Kelola", Icons.Rounded.Layers),
        Triple(AdminNavTab.SISTEM, "Atur", Icons.Rounded.Settings)
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .neuRaised(cornerRadius = 32.dp, elevation = 8.dp, backgroundColor = NeuSurface)
            .clip(CircleShape)
            .background(NeuSurface)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            navItems.forEach { (tab, label, icon) ->
                val selected = currentTab == tab
                val itemModifier = if (selected) {
                    Modifier
                        .height(48.dp)
                        .neuInset(cornerRadius = 24.dp, depth = 3.dp, backgroundColor = NeuInset)
                        .clip(CircleShape)
                        .clickable { onSelectTab(tab) }
                        .testTag("bottom_nav_${tab.name.lowercase()}")
                } else {
                    Modifier
                        .height(48.dp)
                        .clip(CircleShape)
                        .clickable { onSelectTab(tab) }
                        .testTag("bottom_nav_${tab.name.lowercase()}")
                }
                Box(
                    modifier = itemModifier,
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = if (selected) 16.dp else 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (selected) GoldMain else InkSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                        if (selected) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldBright,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ManageHubTab(
    ui: AdminDashboardUiState,
    isFounder: Boolean,
    onOpenAdmins: () -> Unit,
    onOpenDosen: () -> Unit,
    onOpenUsers: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenSystem: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenDevStaging: () -> Unit,
    onOpenDeoAi: () -> Unit
) {
    val activeLecturers = ui.lecturers.count { it.status == "ACTIVE" }
    val pendingReports = ui.reports.count { it.status == "MENUNGGU" }
    val modules = buildList {
        add(Triple(Icons.Rounded.AutoAwesome, "Deo AI Artikel" to "Buat artikel • Referensi SINTA & jurnal", onOpenDeoAi))
        add(Triple(Icons.Rounded.AdminPanelSettings, "Peran Admin" to "${ui.admins.size} akun aktif", onOpenAdmins))
        add(Triple(Icons.Rounded.School, "Hak Dosen" to "$activeLecturers aktif", onOpenDosen))
        add(Triple(Icons.Rounded.Group, "Pengguna & Log" to "${ui.userLogs.size} tercatat", onOpenUsers))
        add(Triple(Icons.Rounded.Flag, "Laporan Template" to (if (pendingReports > 0) "$pendingReports menunggu" else "${ui.templates.size} terbit"), onOpenTemplates))
        add(Triple(Icons.Rounded.Settings, "Sistem & Kata Founder" to "v${ui.updateConfig.latestVersionName.ifBlank { BuildConfig.VERSION_NAME }} • Build ${ui.updateConfig.latestVersionCode}", onOpenSystem))
        add(Triple(Icons.Rounded.Person, "Profil & Tim" to "Ringkasan akun admin", onOpenProfile))
        if (isFounder) {
            add(Triple(Icons.Rounded.Science, "Server Tes (Founder)" to if (ui.devStaging.latestVersionCode > 0L) "Build #${ui.devStaging.latestVersionCode}" else "Pratinjau dev staging", onOpenDevStaging))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureCanvas),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "PUSAT KONTROL",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.8.sp,
                    color = GoldMain
                )
                Text(
                    text = "Kelola Sistem",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 28.sp,
                    letterSpacing = (-0.5).sp,
                    color = InkPrimary
                )
            }
        }
        items(modules.size) { index ->
            val (icon, meta, onClick) = modules[index]
            val (title, subtitle) = meta
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .neuRaised(cornerRadius = 22.dp, elevation = 5.dp, backgroundColor = NeuSurface)
                    .clip(RoundedCornerShape(22.dp))
                    .background(NeuSurface)
                    .clickable(onClick = onClick)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .neuRaised(cornerRadius = 23.dp, elevation = 4.dp, backgroundColor = NeuSurface)
                            .clip(CircleShape)
                            .background(NeuSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = if (index == 0) GoldMain else InkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "0${index + 1}  •  $title",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                        Text(
                            text = subtitle,
                            fontSize = 11.5.sp,
                            color = InkSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = GoldMain,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminSubScreenTopBar(
    title: String,
    pendingReports: Int,
    onBack: () -> Unit,
    onNotifications: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().background(NeuBase)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .neuRaised(cornerRadius = 24.dp, elevation = 4.dp, backgroundColor = NeuSurface)
                    .clip(CircleShape)
                    .background(NeuSurface)
                    .clickable(onClick = onBack)
                    .testTag("top_menu_or_back_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = InkPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp,
                color = InkPrimary
            )
            Box(modifier = Modifier.size(48.dp)) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .neuRaised(cornerRadius = 24.dp, elevation = 4.dp, backgroundColor = NeuSurface)
                        .clip(CircleShape)
                        .background(NeuSurface)
                        .clickable(onClick = onNotifications)
                        .testTag("header_notifications_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Notifications,
                        contentDescription = "Notifikasi laporan",
                        tint = if (pendingReports > 0) GoldMain else InkSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (pendingReports > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-10).dp, y = 10.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(DangerCoral)
                    )
                }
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
        containerColor = Color.Transparent,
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
            FrostCard(
                modifier = Modifier.fillMaxWidth(),
                border = null
            ) {
                Column(
                    modifier = Modifier.padding(26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(98.dp)
                            .neuRaised(cornerRadius = 26.dp, elevation = 6.dp, backgroundColor = LogoLightPlate)
                            .clip(RoundedCornerShape(26.dp))
                            .background(LogoLightPlate)
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.admin_brand_logo),
                            contentDescription = "Logo ${BuildConfig.APP_DISPLAY_NAME}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Text(
                        BuildConfig.APP_DISPLAY_NAME.uppercase(),
                        fontFamily = PlusJakartaSansFamily,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp,
                        color = InkPrimary
                    )
                    Text(
                        "Panel khusus Founder & Admin KALAM. Masuk menggunakan akun Google terdaftar.",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )

                    if (!uiState.authErrorDetail.isNullOrBlank()) {
                        Surface(
                            color = DangerCoral.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.35f)),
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
                        colors = ButtonDefaults.buttonColors(containerColor = GoldMain, contentColor = OnCopperDark),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("google_sign_in_button")
                    ) {
                        if (uiState.isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = OnCopperDark)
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
                                    cm?.setPrimaryClip(ClipData.newPlainText("SHA-1 KALAM Admin", appSha1))
                                    copiedSha1 = true
                                },
                                modifier = Modifier.testTag("copy_admin_sha1_button")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin SHA-1", tint = GoldMain, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (copiedSha1) "SHA-1 Tersalin" else "Salin SHA-1 APK", color = GoldBright)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
