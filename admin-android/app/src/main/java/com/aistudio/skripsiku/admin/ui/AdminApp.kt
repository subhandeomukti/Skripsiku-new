package com.aistudio.skripsiku.admin.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.aistudio.skripsiku.admin.BuildConfig
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.skripsiku.admin.R
import com.aistudio.skripsiku.admin.data.AdminAuthHelper
import com.aistudio.skripsiku.admin.data.AdminAuthState
import com.aistudio.skripsiku.admin.ui.theme.CopperLight
import com.aistudio.skripsiku.admin.ui.theme.CopperMid
import com.aistudio.skripsiku.admin.ui.theme.CreamBadge
import com.aistudio.skripsiku.admin.ui.theme.DangerCoral
import com.aistudio.skripsiku.admin.ui.theme.EspressoBgBottom
import com.aistudio.skripsiku.admin.ui.theme.EspressoBgMid
import com.aistudio.skripsiku.admin.ui.theme.EspressoBgTop
import com.aistudio.skripsiku.admin.ui.theme.HairlineOutline
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.LogoLightPlate
import com.aistudio.skripsiku.admin.ui.theme.OnCopperDark
import com.aistudio.skripsiku.admin.ui.theme.PlayfairDisplayFamily
import com.aistudio.skripsiku.admin.ui.theme.RoyalNavy

private enum class AdminNavTab(val title: String, val icon: ImageVector) {
    HOME("KALAM Admin", Icons.Rounded.Home),
    ADMIN("Peran Admin", Icons.Rounded.AssignmentTurnedIn),
    PROFIL("Profil & Tim", Icons.Rounded.Person),
    DOSEN("Hak Dosen", Icons.Rounded.School),
    PENGGUNA("Pengguna & Log", Icons.Rounded.Group),
    TEMPLATE("Laporan Template", Icons.Rounded.Flag),
    SISTEM("Sistem & Update", Icons.Rounded.Settings),
    DEV_STAGING("Server Tes (Founder)", Icons.Rounded.Science)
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

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeMessage()
    }

    val currentTab = AdminNavTab.entries[selectedTabIndex.coerceIn(0, AdminNavTab.entries.lastIndex)]

    BackHandler(enabled = authState is AdminAuthState.Authorized && currentTab != AdminNavTab.HOME) {
        selectedTabIndex = AdminNavTab.HOME.ordinal
    }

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
                    CircularProgressIndicator(color = InkPrimary)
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
                                colors = ButtonDefaults.buttonColors(containerColor = CopperMid, contentColor = OnCopperDark),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text(stringResource(R.string.sign_out), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            is AdminAuthState.Authorized -> {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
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
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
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
                                onSignOut = { viewModel.signOut(context) }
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
                                onSaveFounderMessage = viewModel::saveFounderMessage,
                                onClearFounderMessage = viewModel::clearFounderMessage,
                                onSaveUpdate = viewModel::saveUpdateConfig,
                                onUpdateAll = viewModel::broadcastUpdateAll,
                                onSetJumpscare = viewModel::setJumpscareActive
                            )
                            AdminNavTab.DEV_STAGING -> DevStagingTab(
                                ui = uiState,
                                isFounder = state.isFounder,
                                onAutoRefreshDevBuild = viewModel::refreshDevStagingSilently,
                                onFetchDevBuild = viewModel::fetchDevStagingBuild,
                                onSaveDevConfig = viewModel::saveDevStagingConfig,
                                onPromoteToProduction = viewModel::promoteStagingToProduction,
                                onStatusMessage = viewModel::showStatus
                            )
                        }
                    }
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
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("top_menu_or_back_button")) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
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
                            .background(DangerCoral)
                    )
                }
            }
        }
        HorizontalDivider(color = HairlineOutline.copy(alpha = 0.7f))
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
                border = BorderStroke(1.dp, HairlineOutline)
            ) {
                Column(
                    modifier = Modifier.padding(26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(LogoLightPlate)
                            .border(1.dp, HairlineOutline, RoundedCornerShape(24.dp))
                            .padding(10.dp),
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
                        BuildConfig.APP_DISPLAY_NAME,
                        fontFamily = PlayfairDisplayFamily,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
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
                        colors = ButtonDefaults.buttonColors(containerColor = CopperMid, contentColor = OnCopperDark),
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
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin SHA-1", tint = InkSecondary, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (copiedSha1) "SHA-1 Tersalin" else "Salin SHA-1 APK", color = InkPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
