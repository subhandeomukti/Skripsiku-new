package com.aistudio.skripsiku.admin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.skripsiku.admin.R
import com.aistudio.skripsiku.admin.data.AdminAuthState

private enum class AdminNavTab(val label: String, val icon: ImageVector) {
    ADMIN("Admin", Icons.Rounded.AdminPanelSettings),
    DOSEN("Dosen", Icons.Rounded.School),
    PENGGUNA("Pengguna", Icons.Rounded.Group),
    TEMPLATE("Template", Icons.Rounded.Flag),
    SISTEM("Sistem", Icons.Rounded.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminApp(viewModel: AdminViewModel) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeMessage()
    }

    when (val state = authState) {
        AdminAuthState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
            }
        }
        AdminAuthState.SignedOut -> {
            Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AdminPanelSettings,
                                contentDescription = "SkripsiKu Admin",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(56.dp)
                            )
                            Text("SkripsiKu Admin", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Panel khusus Founder & Admin SkripsiKu. Masuk menggunakan akun Google terdaftar.",
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { viewModel.signIn(context) },
                                enabled = !uiState.isBusy,
                                modifier = Modifier.fillMaxWidth().testTag("google_sign_in_button")
                            ) {
                                Text(stringResource(R.string.sign_in_google))
                            }
                        }
                    }
                }
            }
        }
        is AdminAuthState.Unauthorized -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = "Akses ditolak", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(52.dp))
                        Text(stringResource(R.string.access_denied_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("${state.email}\n${stringResource(R.string.access_denied_desc)}", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(onClick = { viewModel.signOut(context) }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.sign_out))
                        }
                    }
                }
            }
        }
        is AdminAuthState.Authorized -> {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text("SkripsiKu Admin", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    if (state.isFounder) "FOUNDER • ${state.email}" else "ADMIN • ${state.email}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = { viewModel.signOut(context) }, modifier = Modifier.testTag("sign_out_button")) {
                                Icon(Icons.Rounded.Logout, contentDescription = "Keluar")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                    )
                },
                bottomBar = {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        AdminNavTab.entries.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                },
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    when (AdminNavTab.entries[selectedTab]) {
                        AdminNavTab.ADMIN -> AdminAccountsTab(
                            ui = uiState,
                            isFounder = state.isFounder,
                            onAddAdmin = viewModel::addAdmin,
                            onRemoveAdmin = viewModel::removeAdmin
                        )
                        AdminNavTab.DOSEN -> LecturersTab(
                            ui = uiState,
                            onSetLecturer = viewModel::updateLecturer
                        )
                        AdminNavTab.PENGGUNA -> UsersTab(
                            ui = uiState,
                            isFounder = state.isFounder,
                            onResetQuota = viewModel::resetUserQuota,
                            onInspectDocs = viewModel::inspectUserDocuments,
                            onCloseInspect = viewModel::closeInspectedUser,
                            onDeleteLog = viewModel::deleteUserLog
                        )
                        AdminNavTab.TEMPLATE -> TemplatesTab(
                            ui = uiState,
                            onUpdateReport = viewModel::updateReportStatus,
                            onDeleteTemplate = viewModel::deleteTemplate
                        )
                        AdminNavTab.SISTEM -> SystemTab(
                            ui = uiState,
                            isFounder = state.isFounder,
                            onSaveMaintenance = viewModel::saveMaintenance,
                            onSaveUpdate = viewModel::saveUpdateConfig,
                            onSetJumpscare = viewModel::setJumpscareActive
                        )
                    }
                    if (uiState.isBusy) {
                        Spacer(Modifier.height(0.dp))
                    }
                }
            }
        }
    }
}
