package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.GeminiAcademicRepository
import com.example.data.firebase.AdminCloudRepository
import com.example.data.firebase.SkripsiRepository
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.signOut
import com.example.data.model.AcademicDocument
import com.example.data.model.DocumentType
import com.example.data.network.AcademicSearchRepository
import com.example.data.prayer.AdzanPlaybackService
import com.example.data.prayer.DailyPrayerSchedule
import com.example.data.prayer.PrayerRepository
import com.example.data.prayer.PrayerScheduler
import com.example.data.prayer.PrayerSettings
import com.example.data.update.AdminDefaults
import com.example.data.update.AdminSettings
import com.example.data.update.AdminSettingsStore
import com.example.data.update.AppUpdateManager
import com.example.data.update.isAdminUser
import com.example.ui.AdminScreen
import com.example.ui.AppUpdateDialog
import com.example.ui.AuthScreen
import com.example.ui.DashboardScreen
import com.example.ui.DocumentSetupScreen
import com.example.ui.EditorScreen
import com.example.ui.ElicitAutoWriterScreen
import com.example.ui.ExportShareScreen
import com.example.ui.GuideActionTarget
import com.example.ui.IazMakalahScreen
import com.example.ui.InteractiveGuideScreen
import com.example.ui.PrayerScreen
import com.example.ui.ResearchScreen
import com.example.ui.SkripsiViewModel
import com.example.ui.StudioScreen
import com.example.ui.UiState
import com.example.ui.UpdateCheckUiState
import com.example.ui.UpdateDownloadUiState
import com.example.ui.shareExportedFile
import kotlinx.coroutines.launch
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.DockDestination
import com.example.ui.theme.FloatingBottomDock
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkPanel
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkMutedTeal
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MistyBackground
import com.example.ui.theme.SkripsiKuTheme
import com.example.ui.theme.TextMutedOnDark
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.storage
import java.io.File

private const val TAB_HOME = "beranda"
private const val TAB_EDITOR = "editor"
private const val TAB_RESEARCH = "riset"
private const val TAB_STUDIO = "studio"
private const val TAB_EXPORT = "ekspor"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            SkripsiKuTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val firebaseReady = remember { FirebaseApp.getApps(context).isNotEmpty() }
    if (!firebaseReady) {
        MissingFirebaseConfigScreen()
        return
    }

    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val auth = Firebase.auth
    val authFlowUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var immediateUser by remember { mutableStateOf(auth.currentUser) }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { immediateUser = auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = authFlowUser ?: immediateUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { immediateUser = auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedSkripsiApp(
                currentUserId = user.uid,
                onSignOut = {
                    signOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { immediateUser = null }
                    )
                }
            )
        }
    }
}

@Composable
private fun MissingFirebaseConfigScreen() {
    MistyBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            FrostedLightCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Konfigurasi Firebase Belum Terpasang",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkDarkTeal
                    )
                    Text(
                        text = "APK ini dibangun tanpa file google-services.json sehingga layanan masuk Google, Firestore, Firebase Storage, dan Gemini AI belum aktif.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMutedTeal
                    )
                    Text(
                        text = "Cara mengaktifkan:\n1. Tambahkan secret GOOGLE_SERVICES_JSON dan DEBUG_KEYSTORE_BASE64 di GitHub Settings -> Secrets -> Actions lalu jalankan ulang workflow.\n2. Atau unduh APK langsung dari menu Export/Download APK di Google AI Studio.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkDarkTeal
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedSkripsiApp(
    currentUserId: String,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: SkripsiViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SkripsiViewModel(
                    repository = SkripsiRepository(db),
                    aiRepository = GeminiAcademicRepository(),
                    searchRepository = AcademicSearchRepository(),
                    currentUserId = currentUserId,
                    wordUsageManager = com.example.data.usage.WordUsageManager(app)
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val documentsState by viewModel.documentsState.collectAsStateWithLifecycle()
    val selectedDocId by viewModel.selectedDocId.collectAsStateWithLifecycle()
    val selectedSectionId by viewModel.selectedSectionId.collectAsStateWithLifecycle()
    val sections by viewModel.sectionsState.collectAsStateWithLifecycle()
    val references by viewModel.referencesState.collectAsStateWithLifecycle()
    val diagrams by viewModel.diagramsState.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
    val searchError by viewModel.searchError.collectAsStateWithLifecycle()
    val draftAiState by viewModel.draftAiState.collectAsStateWithLifecycle()
    val paraphraseState by viewModel.paraphraseState.collectAsStateWithLifecycle()
    val auditState by viewModel.auditState.collectAsStateWithLifecycle()
    val diagramSpec by viewModel.diagramSpec.collectAsStateWithLifecycle()
    val isGeneratingDiagram by viewModel.isGeneratingDiagram.collectAsStateWithLifecycle()
    val isExtractingCover by viewModel.isExtractingCover.collectAsStateWithLifecycle()
    val uploadState by viewModel.uploadState.collectAsStateWithLifecycle()
    val cloudFiles by viewModel.cloudFiles.collectAsStateWithLifecycle()
    val isLoadingCloudFiles by viewModel.isLoadingCloudFiles.collectAsStateWithLifecycle()
    val pdfPages by viewModel.pdfPreviewPages.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()
    val elicitState by viewModel.elicitState.collectAsStateWithLifecycle()
    val wordUsage by viewModel.wordUsageState.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val docs = (documentsState as? UiState.Success)?.data.orEmpty()
    val activeDoc: AcademicDocument? = docs.firstOrNull { it.id == selectedDocId } ?: docs.firstOrNull()
    val totalWords = docs.sumOf { it.wordCount }

    val authUser = Firebase.auth.currentUser
    val userEmail = authUser?.email.orEmpty()
    val authProviderLabel = remember(authUser) {
        val providers = authUser?.providerData?.map { it.providerId }.orEmpty()
        when {
            "google.com" in providers -> "Google"
            "password" in providers -> "Email / Kata Sandi"
            else -> providers.firstOrNull { it != "firebase" } ?: "Firebase Auth"
        }
    }
    val firestoreDbId = remember { context.getString(R.string.firestore_database_id) }
    val storageBucketLabel = remember {
        runCatching { Firebase.storage.reference.bucket }.getOrDefault("-")
    }

    val coroutineScope = rememberCoroutineScope()
    val adminStore = remember { AdminSettingsStore(context.applicationContext) }
    val adminCloudRepo = remember(firestoreDbId) {
        AdminCloudRepository(FirebaseFirestore.getInstance(firestoreDbId))
    }
    val updateManager = remember { AppUpdateManager() }
    val adminSettings by adminStore.settingsFlow.collectAsStateWithLifecycle(initialValue = AdminSettings())
    val isCloudAdmin by adminCloudRepo.observeIsEmailCloudAdmin(userEmail).collectAsStateWithLifecycle(initialValue = false)

    val prayerRepo = remember { PrayerRepository(context.applicationContext) }
    val prayerSettings by prayerRepo.settingsFlow.collectAsStateWithLifecycle(initialValue = PrayerSettings())
    val playingAdzanTitle by AdzanPlaybackService.playingState.collectAsStateWithLifecycle()
    val cachedPrayerSchedule by prayerRepo.cachedScheduleFlow.collectAsStateWithLifecycle(initialValue = null)
    var livePrayerSchedule by remember { mutableStateOf<DailyPrayerSchedule?>(null) }
    var isPrayerLoading by remember { mutableStateOf(false) }
    var prayerError by remember { mutableStateOf<String?>(null) }
    val rawPrayerSchedule = livePrayerSchedule ?: cachedPrayerSchedule
    val effectivePrayerSchedule = remember(rawPrayerSchedule, prayerSettings.minuteOffset) {
        rawPrayerSchedule?.let { PrayerRepository.adjustSchedule(it, prayerSettings.minuteOffset) }
    }

    fun refreshPrayerSchedule(targetSettings: PrayerSettings, showBannerOnError: Boolean = false) {
        coroutineScope.launch {
            isPrayerLoading = true
            prayerError = null
            prayerRepo.fetchAndCacheSchedule(targetSettings)
                .onSuccess { fetched ->
                    livePrayerSchedule = fetched
                    if (targetSettings.remindersEnabled) {
                        val adjusted = PrayerRepository.adjustSchedule(fetched, targetSettings.minuteOffset)
                        PrayerScheduler.scheduleAll(context.applicationContext, adjusted, targetSettings)
                    }
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Gagal memuat jadwal sholat."
                    prayerError = msg
                    if (showBannerOnError) snackbarHostState.showSnackbar(msg)
                }
            isPrayerLoading = false
        }
    }

    var didPromptNotifPermission by remember { mutableStateOf(false) }
    val autoNotifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val activeSchedule = effectivePrayerSchedule
            if (activeSchedule != null && prayerSettings.remindersEnabled) {
                PrayerScheduler.scheduleAll(context.applicationContext, activeSchedule, prayerSettings)
            }
        }
    }

    LaunchedEffect(currentUserId) {
        val initialSettings = prayerRepo.getSettingsOnce()
        PrayerScheduler.ensureNotificationChannel(context.applicationContext)
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            initialSettings.remindersEnabled &&
            !PrayerScheduler.hasNotificationPermission(context.applicationContext) &&
            !didPromptNotifPermission
        ) {
            didPromptNotifPermission = true
            autoNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val cached = prayerRepo.getCachedScheduleOnce()
        if (cached != null) {
            livePrayerSchedule = cached
            if (initialSettings.remindersEnabled) {
                val adjusted = PrayerRepository.adjustSchedule(cached, initialSettings.minuteOffset)
                PrayerScheduler.scheduleAll(context.applicationContext, adjusted, initialSettings)
            }
        }
        val cityMatches = cached != null && (
            cached.locationLabel.equals(initialSettings.city, ignoreCase = true) ||
                cached.locationLabel.contains(initialSettings.city.trim(), ignoreCase = true) ||
                initialSettings.city.trim().contains(cached.locationLabel.removePrefix("Kota ").removePrefix("Kab. "), ignoreCase = true)
            )
        val needsRefresh = cached == null ||
            cached.dateIso != PrayerRepository.todayIso(cached.timezone) ||
            !PrayerRepository.isSyncedOfficialSource(cached.sourceTag) ||
            !cityMatches
        if (needsRefresh) {
            refreshPrayerSchedule(initialSettings, showBannerOnError = false)
        }
    }

    var updateCheckState by remember { mutableStateOf<UpdateCheckUiState>(UpdateCheckUiState.Idle) }
    var updateDownloadState by remember { mutableStateOf<UpdateDownloadUiState>(UpdateDownloadUiState.Idle) }
    var showUpdatePromptDialog by remember { mutableStateOf(false) }
    var isUpdatingCloudAdmin by remember { mutableStateOf(false) }

    val latestVersion = (updateCheckState as? UpdateCheckUiState.Checked)?.version
    val hasAppUpdate = latestVersion?.isUpdateAvailable == true
    val isAdmin = isAdminUser(
        email = userEmail,
        remoteAdmins = latestVersion?.adminEmails.orEmpty(),
        localExtraAdmins = adminSettings.extraAdminEmails,
        isCloudAdmin = isCloudAdmin
    )
    val cloudAdminRecords by adminCloudRepo.observeCloudAdmins(enabled = isAdmin)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val cloudAdminEmails = remember(cloudAdminRecords) {
        cloudAdminRecords.map { it.email }.toSet()
    }

    // Sinkronisasi sekali untuk email admin lama yang tersimpan lokal sebelum update ini
    var didSyncLegacyAdmins by remember(currentUserId) { mutableStateOf(false) }
    LaunchedEffect(isAdmin, adminSettings.extraAdminEmails, cloudAdminEmails) {
        if (isAdmin && !didSyncLegacyAdmins && adminSettings.extraAdminEmails.isNotEmpty() && userEmail.isNotBlank()) {
            didSyncLegacyAdmins = true
            adminSettings.extraAdminEmails
                .filter { it !in AdminDefaults.BUILTIN_ADMINS && it !in cloudAdminEmails }
                .forEach { legacyEmail ->
                    adminCloudRepo.addCloudAdmin(legacyEmail, currentUserId, userEmail)
                }
        }
    }

    fun triggerUpdateCheck(showError: Boolean) {
        coroutineScope.launch {
            updateCheckState = UpdateCheckUiState.Checking
            updateManager.fetchLatestVersion(adminSettings.updateUrl)
                .onSuccess { remote ->
                    updateCheckState = UpdateCheckUiState.Checked(remote)
                    if (remote.isUpdateAvailable) {
                        showUpdatePromptDialog = true
                    }
                }
                .onFailure { err ->
                    if (showError) {
                        updateCheckState = UpdateCheckUiState.Error(err.localizedMessage ?: "Gagal memeriksa pembaruan.")
                    } else {
                        updateCheckState = UpdateCheckUiState.Idle
                    }
                }
        }
    }

    LaunchedEffect(currentUserId) {
        triggerUpdateCheck(showError = false)
    }

    var currentTab by remember { mutableStateOf(TAB_HOME) }
    var showAdminScreen by remember { mutableStateOf(false) }
    var showPrayerScreen by remember { mutableStateOf(false) }
    var showGuideScreen by remember { mutableStateOf(false) }
    var showElicitScreen by remember { mutableStateOf(false) }
    var openElicitInIazMode by remember { mutableStateOf(false) }
    var showIazMakalahScreen by remember { mutableStateOf(false) }
    var openElicitInIazMakalahMode by remember { mutableStateOf(false) }
    LaunchedEffect(isAdmin) {
        viewModel.setUnlimitedWordQuota(isAdmin)
        if (!isAdmin) showAdminScreen = false
    }

    fun installDownloadedApk(path: String, launchSettingsIfNeeded: Boolean) {
        val file = File(path)
        if (!file.exists()) {
            updateDownloadState = UpdateDownloadUiState.Error("File APK tidak ditemukan. Silakan unduh ulang.")
        } else if (!updateManager.canInstallPackages(context)) {
            updateDownloadState = UpdateDownloadUiState.PermissionNeeded(path)
            if (launchSettingsIfNeeded) {
                updateManager.openInstallPermissionSettings(context)
            }
        } else {
            updateManager.launchApkInstaller(context, file).onSuccess {
                updateDownloadState = UpdateDownloadUiState.ReadyToInstall(path)
            }.onFailure { err ->
                updateDownloadState = UpdateDownloadUiState.Error(err.localizedMessage ?: "Gagal membuka installer.")
            }
        }
    }

    fun startApkDownloadAndInstall(remote: com.example.data.update.RemoteAppVersion) {
        coroutineScope.launch {
            updateDownloadState = UpdateDownloadUiState.Downloading(0f, 0L, remote.sizeBytes)
            updateManager.downloadApk(context, remote) { progress, done, total ->
                updateDownloadState = UpdateDownloadUiState.Downloading(progress, done, total)
            }.onSuccess { apkFile ->
                val (sigOk, sigErr) = updateManager.checkApkSignatureMatch(context, apkFile)
                if (!sigOk && !sigErr.isNullOrBlank()) {
                    updateDownloadState = UpdateDownloadUiState.Error(sigErr)
                } else if (updateManager.canInstallPackages(context)) {
                    updateDownloadState = UpdateDownloadUiState.ReadyToInstall(apkFile.absolutePath)
                    updateManager.launchApkInstaller(context, apkFile).onFailure { err ->
                        updateDownloadState = UpdateDownloadUiState.Error(err.localizedMessage ?: "Gagal membuka installer.")
                    }
                } else {
                    updateDownloadState = UpdateDownloadUiState.PermissionNeeded(apkFile.absolutePath)
                }
            }.onFailure { err ->
                updateDownloadState = UpdateDownloadUiState.Error(err.localizedMessage ?: "Gagal mengunduh APK.")
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, updateDownloadState) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && updateDownloadState is UpdateDownloadUiState.PermissionNeeded) {
                val path = (updateDownloadState as UpdateDownloadUiState.PermissionNeeded).filePath
                if (updateManager.canInstallPackages(context)) {
                    installDownloadedApk(path, launchSettingsIfNeeded = false)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var setupModeDocType by remember { mutableStateOf<DocumentType?>(null) }
    var editingSetupDoc by remember { mutableStateOf<AcademicDocument?>(null) }
    var localSnackTrigger by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(localSnackTrigger) {
        val msg = localSnackTrigger
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            localSnackTrigger = null
        }
    }

    if (showUpdatePromptDialog && latestVersion != null) {
        AppUpdateDialog(
            latestVersion = latestVersion,
            downloadState = updateDownloadState,
            onStartDownload = { remote -> startApkDownloadAndInstall(remote) },
            onOpenInstallPermission = { updateManager.openInstallPermissionSettings(context) },
            onInstallDownloaded = { path -> installDownloadedApk(path, launchSettingsIfNeeded = true) },
            onResumeCheckPermission = { path ->
                if (updateManager.canInstallPackages(context)) {
                    installDownloadedApk(path, launchSettingsIfNeeded = false)
                }
            },
            onOpenBrowserFallback = { url -> updateManager.openFallbackBrowserDownload(context, url) },
            onDismiss = { showUpdatePromptDialog = false }
        )
    }

    val destinations = remember {
        listOf(
            DockDestination(TAB_HOME, "Beranda", Icons.Rounded.Home),
            DockDestination(TAB_EDITOR, "Editor", Icons.Rounded.EditNote),
            DockDestination(TAB_RESEARCH, "Riset", Icons.Rounded.MenuBook),
            DockDestination(TAB_STUDIO, "Studio", Icons.Rounded.AccountTree),
            DockDestination(TAB_EXPORT, "Ekspor", Icons.Rounded.PictureAsPdf)
        )
    }

    if (setupModeDocType != null || editingSetupDoc != null) {
        BackHandler {
            setupModeDocType = null
            editingSetupDoc = null
        }
    } else if (showAdminScreen) {
        BackHandler { showAdminScreen = false }
    } else if (showPrayerScreen) {
        BackHandler { showPrayerScreen = false }
    } else if (showGuideScreen) {
        BackHandler { showGuideScreen = false }
    } else if (showIazMakalahScreen) {
        BackHandler { showIazMakalahScreen = false }
    } else if (showElicitScreen) {
        BackHandler {
            showElicitScreen = false
            openElicitInIazMode = false
            openElicitInIazMakalahMode = false
        }
    } else if (currentTab != TAB_HOME) {
        BackHandler { currentTab = TAB_HOME }
    }

    MistyBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState, modifier = Modifier.padding(bottom = 86.dp))
            }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize().padding(innerPadding).safeDrawingPadding()
            ) {
                val isExpandedWidth = maxWidth >= 760.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (isExpandedWidth && setupModeDocType == null && editingSetupDoc == null && !showAdminScreen && !showPrayerScreen && !showGuideScreen && !showIazMakalahScreen && !showElicitScreen) {
                        NavigationRail(
                            containerColor = GlassDarkPanel.copy(alpha = 0.85f),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            destinations.forEach { dest ->
                                NavigationRailItem(
                                    selected = currentTab == dest.route,
                                    onClick = { currentTab = dest.route },
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = { Text(dest.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MintGlow,
                                        selectedTextColor = MintGlow,
                                        indicatorColor = DockActivePill,
                                        unselectedIconColor = TextMutedOnDark,
                                        unselectedTextColor = TextMutedOnDark
                                    )
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        if (setupModeDocType != null || editingSetupDoc != null) {
                            DocumentSetupScreen(
                                initialDocType = setupModeDocType ?: editingSetupDoc?.parsedDocType ?: DocumentType.MAKALAH,
                                existingDoc = editingSetupDoc,
                                isExtractingCover = isExtractingCover,
                                uploadState = uploadState,
                                cloudFiles = cloudFiles,
                                isLoadingCloudFiles = isLoadingCloudFiles,
                                onLoadCloudFiles = { key -> viewModel.loadCloudFiles(key) },
                                onDeleteCloudFile = { key, file -> viewModel.deleteCloudFile(key, file) },
                                onClearUploadState = { viewModel.clearUploadState() },
                                onExtractCover = { uri, key, cb -> viewModel.extractCoverFromUri(context, uri, key, cb) },
                                onImportTemplate = { uri, key, cb -> viewModel.importTemplateFromUri(context, uri, key, cb) },
                                onSaveLogo = { uri, key, cb -> viewModel.saveLogoFromUri(context, uri, key, cb) },
                                onSubmit = { doc ->
                                    if (editingSetupDoc == null) {
                                        viewModel.createNewDocument(doc) {
                                            setupModeDocType = null
                                            currentTab = TAB_EDITOR
                                        }
                                    } else {
                                        viewModel.updateDocumentMetadata(doc)
                                        editingSetupDoc = null
                                    }
                                },
                                onCancel = {
                                    setupModeDocType = null
                                    editingSetupDoc = null
                                }
                            )
                        } else if (showAdminScreen && isAdmin) {
                            AdminScreen(
                                currentUserEmail = userEmail,
                                currentUserId = currentUserId,
                                authProviderLabel = authProviderLabel,
                                firestoreDatabaseId = firestoreDbId,
                                storageBucketLabel = storageBucketLabel,
                                totalDocs = docs.size,
                                totalWords = totalWords,
                                adminSettings = adminSettings,
                                cloudAdminEmails = cloudAdminEmails,
                                isUpdatingCloudAdmin = isUpdatingCloudAdmin,
                                updateCheckState = updateCheckState,
                                updateDownloadState = updateDownloadState,
                                onCheckUpdate = { triggerUpdateCheck(showError = true) },
                                onDownloadAndInstall = { remote -> startApkDownloadAndInstall(remote) },
                                onOpenInstallPermission = { updateManager.openInstallPermissionSettings(context) },
                                onInstallDownloaded = { path -> installDownloadedApk(path, launchSettingsIfNeeded = true) },
                                onSaveUpdateUrl = { newUrl ->
                                    coroutineScope.launch {
                                        adminStore.saveUpdateUrl(newUrl)
                                        localSnackTrigger = "URL version.json disimpan."
                                    }
                                },
                                onResetUpdateUrl = {
                                    coroutineScope.launch {
                                        adminStore.resetUpdateUrl()
                                        localSnackTrigger = "URL version.json dikembalikan ke default."
                                    }
                                },
                                onAddAdminEmail = { newEmail ->
                                    coroutineScope.launch {
                                        isUpdatingCloudAdmin = true
                                        adminCloudRepo.addCloudAdmin(newEmail, currentUserId, userEmail)
                                            .onSuccess {
                                                adminStore.addAdminEmail(newEmail)
                                                localSnackTrigger = "$newEmail tersinkron di Cloud Firestore sebagai admin di semua HP."
                                            }
                                            .onFailure { err ->
                                                localSnackTrigger = err.localizedMessage ?: "Gagal menambahkan admin ke Cloud Firestore."
                                            }
                                        isUpdatingCloudAdmin = false
                                    }
                                },
                                onRemoveAdminEmail = { removed ->
                                    coroutineScope.launch {
                                        isUpdatingCloudAdmin = true
                                        adminStore.removeAdminEmail(removed)
                                        adminCloudRepo.removeCloudAdmin(removed)
                                            .onSuccess {
                                                localSnackTrigger = "$removed dihapus dari daftar admin."
                                            }
                                            .onFailure { err ->
                                                localSnackTrigger = err.localizedMessage ?: "Gagal menghapus admin dari Cloud Firestore."
                                            }
                                        isUpdatingCloudAdmin = false
                                    }
                                },
                                onBack = { showAdminScreen = false }
                            )
                        } else if (showPrayerScreen) {
                            PrayerScreen(
                                settings = prayerSettings,
                                schedule = effectivePrayerSchedule,
                                isLoading = isPrayerLoading,
                                errorMessage = prayerError,
                                onRefresh = { s -> refreshPrayerSchedule(s, showBannerOnError = true) },
                                onUpdateSettings = { updated ->
                                    coroutineScope.launch {
                                        prayerRepo.saveSettings(updated)
                                        val baseSchedule = livePrayerSchedule ?: cachedPrayerSchedule
                                        if (updated.remindersEnabled && baseSchedule != null) {
                                            val adjusted = PrayerRepository.adjustSchedule(baseSchedule, updated.minuteOffset)
                                            PrayerScheduler.scheduleAll(context.applicationContext, adjusted, updated)
                                        } else if (!updated.remindersEnabled) {
                                            PrayerScheduler.cancelAll(context.applicationContext)
                                        }
                                    }
                                },
                                onNotify = { localSnackTrigger = it },
                                onBack = { showPrayerScreen = false }
                            )
                        } else if (showGuideScreen) {
                            InteractiveGuideScreen(
                                onBack = { showGuideScreen = false },
                                onNavigateTarget = { target ->
                                    showGuideScreen = false
                                    when (target) {
                                        GuideActionTarget.JOURNAL_IAZ -> {
                                            openElicitInIazMode = true
                                            viewModel.resetElicitState()
                                            showElicitScreen = true
                                        }
                                        GuideActionTarget.NEW_MAKALAH -> {
                                            setupModeDocType = DocumentType.MAKALAH
                                        }
                                        GuideActionTarget.RESEARCH -> {
                                            currentTab = TAB_RESEARCH
                                        }
                                        GuideActionTarget.EXPORT -> {
                                            currentTab = TAB_EXPORT
                                        }
                                        GuideActionTarget.NONE -> Unit
                                    }
                                }
                            )
                        } else if (showIazMakalahScreen) {
                            val profile = (profileState as? UiState.Success)?.data
                            IazMakalahScreen(
                                profile = profile,
                                onGenerateWithAi = { metaDoc, prompt, filter, count, reviewFirst ->
                                    showIazMakalahScreen = false
                                    openElicitInIazMode = false
                                    openElicitInIazMakalahMode = true
                                    viewModel.resetElicitState()
                                    showElicitScreen = true
                                    viewModel.handleElicitPrompt(
                                        rawPrompt = prompt,
                                        fallbackDocType = DocumentType.MAKALAH,
                                        citationStyle = com.example.data.model.CitationStyle.APA7,
                                        sourceFilter = filter,
                                        targetCount = count,
                                        campusName = com.example.data.model.IazMakalahHelper.AFFILIATION_DEFAULT,
                                        reviewFirst = reviewFirst,
                                        journalTemplateId = com.example.data.model.IazMakalahHelper.TEMPLATE_ID,
                                        metadataDoc = metaDoc
                                    )
                                },
                                onCreateManualDraft = { doc ->
                                    viewModel.createNewDocument(doc) {
                                        showIazMakalahScreen = false
                                        currentTab = TAB_EDITOR
                                    }
                                },
                                onBack = { showIazMakalahScreen = false }
                            )
                        } else if (showElicitScreen) {
                            val profile = (profileState as? UiState.Success)?.data
                            ElicitAutoWriterScreen(
                                state = elicitState,
                                wordUsage = wordUsage,
                                isUnlimitedWordQuota = isAdmin,
                                defaultIazJournalMode = openElicitInIazMode,
                                defaultIazMakalahMode = openElicitInIazMakalahMode,
                                defaultCampus = when {
                                    openElicitInIazMode -> com.example.data.model.BaitulHikmahJournalHelper.AFFILIATION_DEFAULT
                                    openElicitInIazMakalahMode -> com.example.data.model.IazMakalahHelper.AFFILIATION_DEFAULT
                                    else -> profile?.university.orEmpty()
                                },
                                onSendPrompt = { prompt, type, style, src, count, campus, reviewFirst, journalTemplateId, includeKataPengantar ->
                                    viewModel.handleElicitPrompt(
                                        rawPrompt = prompt,
                                        fallbackDocType = type,
                                        citationStyle = style,
                                        sourceFilter = src,
                                        targetCount = count,
                                        campusName = campus,
                                        reviewFirst = reviewFirst,
                                        journalTemplateId = journalTemplateId,
                                        includeKataPengantar = includeKataPengantar
                                    )
                                },
                                onToggleSelectRef = { key -> viewModel.toggleElicitResultSelection(key) },
                                onProceedSelectedRefs = { campus -> viewModel.proceedSelectedElicitRefs(campus) },
                                onOpenReportViewer = { viewModel.openElicitReportViewer() },
                                onCloseReportViewer = { viewModel.closeElicitReportViewer() },
                                onExportPdf = { docId ->
                                    val target = docs.firstOrNull { it.id == docId } ?: activeDoc
                                    if (target != null) {
                                        viewModel.exportPdfFile(context, target) { file ->
                                            shareExportedFile(context, file, "application/pdf")
                                        }
                                    } else {
                                        localSnackTrigger = "Dokumen belum siap diekspor."
                                    }
                                },
                                onExportDocx = { docId ->
                                    val target = docs.firstOrNull { it.id == docId } ?: activeDoc
                                    if (target != null) {
                                        viewModel.exportDocxFile(context, target) { file ->
                                            shareExportedFile(
                                                context,
                                                file,
                                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                                            )
                                        }
                                    } else {
                                        localSnackTrigger = "Dokumen belum siap diekspor."
                                    }
                                },
                                onCancel = { viewModel.cancelElicitPipeline() },
                                onReset = { viewModel.resetElicitState() },
                                onOpenCreatedDoc = { docId ->
                                    viewModel.closeElicitReportViewer()
                                    viewModel.selectDocument(docId)
                                    showElicitScreen = false
                                    currentTab = TAB_EDITOR
                                },
                                onNotify = { localSnackTrigger = it },
                                onBack = {
                                    showElicitScreen = false
                                    openElicitInIazMode = false
                                    openElicitInIazMakalahMode = false
                                }
                            )
                        } else {
                            when (currentTab) {
                                TAB_HOME -> DashboardScreen(
                                    profileState = profileState,
                                    documentsState = documentsState,
                                    selectedDocId = activeDoc?.id,
                                    sections = sections,
                                    onSelectDocument = { viewModel.selectDocument(it) },
                                    onOpenEditor = {
                                        viewModel.selectDocument(it)
                                        currentTab = TAB_EDITOR
                                    },
                                    onOpenNewDoc = { setupModeDocType = it },
                                    onDeleteDocument = { viewModel.deleteDocument(it) },
                                    onUpdateProfile = { n, u, p, nim, g -> viewModel.updateProfile(n, u, p, nim, g) },
                                    onSignOut = onSignOut,
                                    isAdmin = isAdmin,
                                    hasAppUpdate = hasAppUpdate,
                                    latestVersionName = latestVersion?.versionName,
                                    onOpenAppUpdate = { showUpdatePromptDialog = true },
                                    onOpenAdmin = {
                                        showAdminScreen = true
                                        if (updateCheckState is UpdateCheckUiState.Idle) {
                                            triggerUpdateCheck(showError = true)
                                        }
                                    },
                                    prayerSettings = prayerSettings,
                                    prayerSchedule = effectivePrayerSchedule,
                                    playingAdzanTitle = playingAdzanTitle,
                                    onStopAdzan = {
                                        AdzanPlaybackService.stopAdzan(context.applicationContext)
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar("Suara adzan dihentikan.")
                                        }
                                    },
                                    onOpenPrayer = { showPrayerScreen = true },
                                    onOpenGuide = { showGuideScreen = true },
                                    onOpenElicit = {
                                        openElicitInIazMode = false
                                        openElicitInIazMakalahMode = false
                                        showElicitScreen = true
                                    },
                                    onOpenIazJournal = {
                                        openElicitInIazMode = true
                                        openElicitInIazMakalahMode = false
                                        viewModel.resetElicitState()
                                        showElicitScreen = true
                                    },
                                    onOpenIazMakalah = {
                                        showIazMakalahScreen = true
                                    },
                                    wordUsage = wordUsage,
                                    onCheckWordUsageReset = { viewModel.checkAndResetExpiredWordUsage() }
                                )
                                TAB_EDITOR -> EditorScreen(
                                    activeDoc = activeDoc,
                                    sections = sections,
                                    references = references,
                                    selectedSectionId = selectedSectionId,
                                    draftAiState = draftAiState,
                                    onSelectSection = { viewModel.selectSection(it) },
                                    onSaveSection = { dId, sId, txt, done -> viewModel.saveSection(dId, sId, txt, done) },
                                    onAssistSection = { d, s, instr -> viewModel.assistActiveSection(d, s, instr) },
                                    onAutoDraftAll = { d, secs -> viewModel.autoDraftWholeDocument(d, secs) },
                                    onOpenSettings = { editingSetupDoc = activeDoc },
                                    onOpenExportPreview = { currentTab = TAB_EXPORT },
                                    onGoDashboard = { currentTab = TAB_HOME },
                                    wordUsage = wordUsage,
                                    isUnlimitedWordQuota = isAdmin
                                )
                                TAB_RESEARCH -> ResearchScreen(
                                    activeDoc = activeDoc,
                                    searchResults = searchResults,
                                    isSearching = isSearching,
                                    searchError = searchError,
                                    references = references,
                                    auditState = auditState,
                                    onSearch = { q, f -> viewModel.searchAcademicPapers(q, f) },
                                    onSaveSearchResult = { dId, item -> viewModel.saveSearchResultToDoc(dId, item) },
                                    onAddManualRef = { dId, t, a, y, j, doi, p, c ->
                                        viewModel.addManualReference(dId, t, a, y, j, doi, p, c)
                                    },
                                    onDeleteRef = { dId, rId -> viewModel.deleteReference(dId, rId) },
                                    onUpdateCitationPrefs = { viewModel.updateDocumentMetadata(it) },
                                    onAuditBibliography = { viewModel.auditBibliography(it) },
                                    onNotify = { localSnackTrigger = it }
                                )
                                TAB_STUDIO -> StudioScreen(
                                    activeDoc = activeDoc,
                                    paraphraseState = paraphraseState,
                                    diagramSpec = diagramSpec,
                                    savedDiagrams = diagrams,
                                    isGeneratingDiagram = isGeneratingDiagram,
                                    onParaphrase = { txt, mode -> viewModel.paraphraseText(txt, mode) },
                                    onGenerateDiagram = { dId, topic, type -> viewModel.generateDiagram(dId, topic, type) },
                                    onShareSvg = { title, svg ->
                                        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                                        val safe = title.replace(Regex("[^a-zA-Z0-9_\\-]+"), "_").take(30).ifBlank { "diagram" }
                                        val svgFile = File(dir, "$safe.svg")
                                        svgFile.writeText(svg, Charsets.UTF_8)
                                        shareExportedFile(context, svgFile, "image/svg+xml")
                                    },
                                    onNotify = { localSnackTrigger = it }
                                )
                                TAB_EXPORT -> ExportShareScreen(
                                    activeDoc = activeDoc,
                                    pdfPages = pdfPages,
                                    isExporting = isExporting,
                                    onGeneratePreview = { viewModel.generatePdfPreview(context, it) },
                                    onExportDocx = { d, cb -> viewModel.exportDocxFile(context, d, cb) },
                                    onExportPdf = { d, cb -> viewModel.exportPdfFile(context, d, cb) },
                                    onExportHtml = { d, cb -> viewModel.exportStandaloneHtmlFile(context, d, cb) },
                                    onNotify = { localSnackTrigger = it }
                                )
                            }

                            if (!isExpandedWidth) {
                                FloatingBottomDock(
                                    destinations = destinations,
                                    currentRoute = currentTab,
                                    onSelect = { currentTab = it },
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
