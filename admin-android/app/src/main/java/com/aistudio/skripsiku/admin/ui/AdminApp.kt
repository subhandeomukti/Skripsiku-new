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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuOpen
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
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
import com.aistudio.skripsiku.admin.ui.theme.FrostCardLight
import com.aistudio.skripsiku.admin.ui.theme.InkMuted
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.NavySidebar
import com.aistudio.skripsiku.admin.ui.theme.NavySidebarDark
import com.aistudio.skripsiku.admin.ui.theme.NavySidebarPill
import com.aistudio.skripsiku.admin.ui.theme.SlateCanvasBottom
import com.aistudio.skripsiku.admin.ui.theme.SlateCanvasTop
import com.aistudio.skripsiku.admin.ui.theme.TealAction
import com.aistudio.skripsiku.admin.ui.theme.TheaterBg
import com.aistudio.skripsiku.admin.ui.theme.TileMint

private enum class AdminNavTab(val label: String, val shortLabel: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", "Home", Icons.Rounded.Dashboard),
    NOBAR("Nobar", "Nobar", Icons.Rounded.LiveTv),
    ADMIN("Admin", "Admin", Icons.Rounded.AdminPanelSettings),
    DOSEN("Dosen", "Dosen", Icons.Rounded.School),
    PENGGUNA("Pengguna", "User", Icons.Rounded.Group),
    TEMPLATE("Template", "Tpl", Icons.Rounded.Flag),
    SISTEM("Sistem", "Sistem", Icons.Rounded.Settings)
}

@Composable
fun AdminApp(viewModel: AdminViewModel) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var phoneSidebarExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeMessage()
    }

    val currentTab = AdminNavTab.entries[selectedTab.coerceIn(0, AdminNavTab.entries.lastIndex)]
    BackHandler(enabled = authState is AdminAuthState.Authorized && currentTab != AdminNavTab.DASHBOARD) {
        if (currentTab == AdminNavTab.NOBAR && uiState.activeWatchRoom != null) {
            // Let user press Keluar dari Ruang or navigate back to Dashboard cleanly
            selectedTab = AdminNavTab.DASHBOARD.ordinal
        } else {
            selectedTab = AdminNavTab.DASHBOARD.ordinal
        }
    }

    val rootBackground = if (currentTab == AdminNavTab.NOBAR && uiState.activeWatchRoom != null && authState is AdminAuthState.Authorized) {
        Brush.verticalGradient(listOf(TheaterBg, TheaterBg))
    } else {
        Brush.verticalGradient(listOf(SlateCanvasTop, SlateCanvasBottom))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(rootBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        when (val state = authState) {
            AdminAuthState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TealAction)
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
                            OutlinedButton(onClick = { viewModel.signOut(context) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Text(stringResource(R.string.sign_out))
                            }
                        }
                    }
                }
            }

            is AdminAuthState.Authorized -> {
                val isTheaterActive = currentTab == AdminNavTab.NOBAR && uiState.activeWatchRoom != null
                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    if (isTheaterActive) {
                        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            WatchPartyTab(ui = uiState, auth = state, viewModel = viewModel)
                        }
                    } else {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .padding(8.dp)
                        ) {
                            val isTabletOrWide = maxWidth >= 600.dp
                            val expanded = isTabletOrWide || phoneSidebarExpanded

                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AdminSlateSidebar(
                                    auth = state,
                                    selectedTab = currentTab,
                                    expanded = expanded,
                                    showExpandToggle = !isTabletOrWide,
                                    onToggleExpand = { phoneSidebarExpanded = !phoneSidebarExpanded },
                                    onSelectTab = { tab ->
                                        selectedTab = tab.ordinal
                                        if (!isTabletOrWide) phoneSidebarExpanded = false
                                    },
                                    onOpenNobarQuick = {
                                        selectedTab = AdminNavTab.NOBAR.ordinal
                                        if (!isTabletOrWide) phoneSidebarExpanded = false
                                    }
                                )

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AdminFrostedHeader(
                                        title = currentTab.label,
                                        searchQuery = searchQuery,
                                        onSearchChange = { searchQuery = it },
                                        pendingReports = uiState.reports.count { it.status == "MENUNGGU" },
                                        onOpenNotifications = { selectedTab = AdminNavTab.TEMPLATE.ordinal },
                                        onSignOut = { viewModel.signOut(context) }
                                    )

                                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                        when (currentTab) {
                                            AdminNavTab.DASHBOARD -> DashboardOverviewTab(
                                                ui = uiState,
                                                auth = state,
                                                searchQuery = searchQuery,
                                                onOpenNobar = { selectedTab = AdminNavTab.NOBAR.ordinal },
                                                onOpenAdmins = { selectedTab = AdminNavTab.ADMIN.ordinal },
                                                onOpenSystem = { selectedTab = AdminNavTab.SISTEM.ordinal },
                                                onOpenTemplates = { selectedTab = AdminNavTab.TEMPLATE.ordinal }
                                            )
                                            AdminNavTab.NOBAR -> WatchPartyTab(
                                                ui = uiState,
                                                auth = state,
                                                viewModel = viewModel
                                            )
                                            AdminNavTab.ADMIN -> AdminAccountsTab(
                                                ui = uiState,
                                                isFounder = state.isFounder,
                                                searchQuery = searchQuery,
                                                onSaveAdminRole = viewModel::saveAdminRole,
                                                onRemoveAdmin = viewModel::removeAdmin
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
                            color = DangerCoral.copy(alpha = 0.14f),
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
                        colors = ButtonDefaults.buttonColors(containerColor = TealAction),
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

@Composable
private fun AdminSlateSidebar(
    auth: AdminAuthState.Authorized,
    selectedTab: AdminNavTab,
    expanded: Boolean,
    showExpandToggle: Boolean,
    onToggleExpand: () -> Unit,
    onSelectTab: (AdminNavTab) -> Unit,
    onOpenNobarQuick: () -> Unit
) {
    val width = if (expanded) 186.dp else 70.dp
    Surface(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .shadow(10.dp, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = NavySidebar
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 14.dp, horizontal = 8.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showExpandToggle) {
                IconButton(
                    onClick = onToggleExpand,
                    modifier = Modifier.testTag("toggle_sidebar_button")
                ) {
                    Icon(
                        if (expanded) Icons.AutoMirrored.Rounded.MenuOpen else Icons.Rounded.Menu,
                        contentDescription = "Ubah lebar menu",
                        tint = Color.White
                    )
                }
            }

            Image(
                painter = painterResource(id = R.drawable.admin_brand_logo),
                contentDescription = "Avatar Admin",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(if (expanded) 64.dp else 44.dp)
                    .clip(CircleShape)
            )

            if (expanded) {
                Text(
                    text = "Halo, ${auth.displayName}!",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (auth.isFounder) "FOUNDER" else "ADMIN",
                    color = TileMint,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(6.dp))

            AdminNavTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) NavySidebarPill else Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clickable { onSelectTab(tab) }
                        .testTag("nav_${tab.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = if (expanded) 12.dp else 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center
                    ) {
                        Icon(
                            tab.icon,
                            contentDescription = tab.label,
                            tint = if (isSelected) InkPrimary else Color(0xFFD5E1E8),
                            modifier = Modifier.size(20.dp)
                        )
                        if (expanded) {
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = tab.label,
                                color = if (isSelected) InkPrimary else Color(0xFFD5E1E8),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f, fill = true))

            if (expanded) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = NavySidebarDark,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = TileMint, modifier = Modifier.size(24.dp))
                        Text("Mode Nobar", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Bagi layar & nonton bareng admin", color = Color(0xFFA7BAC6), fontSize = 10.sp, textAlign = TextAlign.Center)
                        Button(
                            onClick = onOpenNobarQuick,
                            colors = ButtonDefaults.buttonColors(containerColor = TealAction),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Buka Nobar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminFrostedHeader(
    title: String,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    pendingReports: Int,
    onOpenNotifications: () -> Unit,
    onSignOut: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = InkPrimary,
            maxLines = 1
        )

        Surface(
            shape = RoundedCornerShape(50),
            color = FrostCardLight,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
            modifier = Modifier
                .weight(1f)
                .height(42.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = "Cari", tint = InkMuted, modifier = Modifier.size(18.dp))
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    textStyle = TextStyle(color = InkPrimary, fontSize = 13.sp),
                    decorationBox = { innerTextField ->
                        if (searchQuery.isEmpty()) {
                            Text("Cari email, dosen...", color = InkMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        innerTextField()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Box {
            Surface(
                shape = CircleShape,
                color = FrostCardLight,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f))
            ) {
                IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("header_notifications_button")) {
                    Icon(Icons.Rounded.Notifications, contentDescription = "Laporan menunggu", tint = InkPrimary)
                }
            }
            if (pendingReports > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-2).dp, y = 2.dp)
                        .size(17.dp)
                        .clip(CircleShape)
                        .background(TealAction),
                    contentAlignment = Alignment.Center
                ) {
                    Text(pendingReports.coerceAtMost(99).toString(), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Surface(
            shape = CircleShape,
            color = TealAction
        ) {
            IconButton(onClick = onSignOut, modifier = Modifier.testTag("sign_out_button")) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Keluar akun", tint = Color.White)
            }
        }
    }
}
