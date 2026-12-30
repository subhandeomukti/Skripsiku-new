package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import java.util.Locale
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Home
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.data.ai.SkripsiAiAssistantRepository
import com.example.data.ai.SlideGeneratorRepository
import com.example.data.firebase.AdminCloudRepository
import com.example.data.firebase.ClassroomRepository
import com.example.data.firebase.PlatformRepository
import com.example.data.firebase.SkripsiRepository
import com.example.data.firebase.StorageManager
import com.example.data.firebase.UserActivityLog
import com.example.data.firebase.UserActivityRepository
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.signOut
import com.example.data.model.AcademicDocument
import com.example.data.model.BaitulHikmahJournalHelper
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.GuidanceStatus
import com.example.data.model.IazMakalahHelper
import com.example.data.model.LaporanPenelitianHelper
import com.example.data.model.LibraryTemplateItem
import com.example.data.model.PresentationSlide
import com.example.data.model.ReportStatus
import com.example.data.model.RoomType
import com.example.data.model.StudentSlideDeck
import com.example.data.model.TeachingDeck
import com.example.data.model.TemplateReportItem
import com.example.data.model.UserRole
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
import com.example.export.SlideDeckExporter
import com.example.ui.AdminScreen
import com.example.ui.AdminUserDocumentsScreen
import com.example.ui.AppUpdateDialog
import com.example.ui.AuthScreen
import com.example.ui.ClassroomHubScreen
import com.example.ui.ClassroomTab
import com.example.ui.DashboardScreen
import com.example.ui.DocumentSetupScreen
import com.example.ui.DosenSlideGeneratorScreen
import com.example.ui.EditorScreen
import com.example.ui.ElicitAutoWriterScreen
import com.example.ui.ExportShareScreen
import com.example.ui.GuideActionTarget
import com.example.ui.IazMakalahScreen
import com.example.ui.InteractiveGuideScreen
import com.example.ui.LiveRoomPresenterScreen
import com.example.ui.MaintenanceNoticeScreen
import com.example.ui.OpeningVideoOverlay
import com.example.ui.PrayerScreen
import com.example.ui.SkripsiAiMode
import com.example.ui.SkripsiAiScreen
import com.example.ui.SkripsiAiViewModel
import com.example.ui.SkripsiViewModel
import com.example.ui.StudentSlideGeneratorScreen
import com.example.ui.StudioScreen
import com.example.ui.StudioSubTab
import com.example.ui.TemplateReportScreen
import com.example.ui.UiState
import com.example.ui.UpdateCheckUiState
import com.example.ui.UpdateDownloadUiState
import com.example.ui.shareExportedFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
import kotlinx.coroutines.tasks.await
import java.io.File

private const val TAB_HOME = "beranda"
private const val TAB_EDITOR = "editor"
private const val TAB_AI = "ai"
private const val TAB_STUDIO = "studio"
private const val TAB_EXPORT = "ekspor"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.example.ui.theme.ThemeController.init(this)
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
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
    val initialSignedIn = remember { auth.currentUser != null }
    var didPlayOpeningForSession by rememberSaveable { mutableStateOf(initialSignedIn) }
    var showOpeningVideo by rememberSaveable { mutableStateOf(initialSignedIn) }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    didPlayOpeningForSession = true
                    showOpeningVideo = true
                    immediateUser = auth.currentUser
                },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = authFlowUser ?: immediateUser
    LaunchedEffect(user?.uid) {
        if (user == null) {
            didPlayOpeningForSession = false
            showOpeningVideo = false
        } else if (!didPlayOpeningForSession) {
            didPlayOpeningForSession = true
            showOpeningVideo = true
        }
    }

    if (user == null) {
        AuthScreen(onAuthSuccess = {
            didPlayOpeningForSession = true
            showOpeningVideo = true
            immediateUser = auth.currentUser
        })
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            key(user.uid) {
                AuthenticatedSkripsiApp(
                    currentUserId = user.uid,
                    onSignOut = {
                        signOut(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = {
                                didPlayOpeningForSession = false
                                showOpeningVideo = false
                                immediateUser = null
                            }
                        )
                    }
                )
            }
            AnimatedVisibility(
                visible = showOpeningVideo,
                exit = fadeOut(animationSpec = tween(durationMillis = 450))
            ) {
                OpeningVideoOverlay(
                    onFinished = { showOpeningVideo = false }
                )
            }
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
    val sharedWordUsageManager = remember(context.applicationContext) {
        com.example.data.usage.WordUsageManager(context.applicationContext)
    }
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
                    wordUsageManager = sharedWordUsageManager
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
    val userEmail = remember(authUser) {
        authUser?.email?.trim()?.takeIf { it.isNotBlank() }
            ?: authUser?.providerData?.firstOrNull { !it.email.isNullOrBlank() }?.email?.trim().orEmpty()
    }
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
    val jumpscareRepo = remember(firestoreDbId) {
        com.example.data.firebase.JumpscareRepository(FirebaseFirestore.getInstance(firestoreDbId))
    }
    val userActivityRepo = remember(firestoreDbId) {
        UserActivityRepository(FirebaseFirestore.getInstance(firestoreDbId))
    }
    val platformRepo = remember(firestoreDbId) {
        PlatformRepository(FirebaseFirestore.getInstance(firestoreDbId))
    }
    val classroomRepo = remember(firestoreDbId) {
        ClassroomRepository(FirebaseFirestore.getInstance(firestoreDbId))
    }
    val slideGenRepo = remember { SlideGeneratorRepository() }
    val skripsiRepo = remember(firestoreDbId) {
        SkripsiRepository(FirebaseFirestore.getInstance(firestoreDbId))
    }
    val storageManager = remember { StorageManager() }
    val aiAssistantRepo = remember { SkripsiAiAssistantRepository(AcademicSearchRepository()) }
    val aiViewModel: SkripsiAiViewModel = viewModel(
        key = "skripsi_ai_$currentUserId",
        factory = viewModelFactory {
            initializer {
                SkripsiAiViewModel(
                    platformRepo = platformRepo,
                    aiAssistant = aiAssistantRepo,
                    currentUserId = currentUserId
                )
            }
        }
    )
    val aiConversations by aiViewModel.conversations.collectAsStateWithLifecycle()
    val aiActiveChatId by aiViewModel.activeChatId.collectAsStateWithLifecycle()
    val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()
    val aiStreamState by aiViewModel.streamState.collectAsStateWithLifecycle()
    val aiAttachments by aiViewModel.pendingAttachments.collectAsStateWithLifecycle()
    val aiUseWebSearch by aiViewModel.useWebSearch.collectAsStateWithLifecycle()
    val aiPinnedTemplate by aiViewModel.pinnedTemplate.collectAsStateWithLifecycle()
    val aiTemplateCopyState by aiViewModel.templateCopyState.collectAsStateWithLifecycle()

    var roleRefreshNonce by remember(currentUserId) { mutableIntStateOf(0) }
    var didRetryRoleToken by remember(currentUserId, userEmail) { mutableStateOf(false) }

    val libraryTemplates by remember(platformRepo) {
        platformRepo.observePublishedTemplates()
    }.collectAsStateWithLifecycle(initialValue = com.example.data.model.BuiltinTemplateCatalog.all)
    val myReports by remember(platformRepo, currentUserId) {
        platformRepo.observeMyReports(currentUserId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val updateManager = remember { AppUpdateManager() }
    val loadedAdminSettings by remember(adminStore) {
        adminStore.settingsFlow
    }.collectAsStateWithLifecycle(initialValue = null)
    val adminSettings = loadedAdminSettings ?: AdminSettings()
    val isAdminSettingsLoaded = loadedAdminSettings != null
    val isCloudAdmin by remember(adminCloudRepo, userEmail, roleRefreshNonce) {
        adminCloudRepo.observeIsEmailCloudAdmin(userEmail)
    }.collectAsStateWithLifecycle(initialValue = false)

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
    var lastUpdateCheckElapsedMs by remember(currentUserId) { mutableLongStateOf(0L) }
    var lastUpdateCheckSucceeded by remember(currentUserId) { mutableStateOf(false) }
    var sessionDismissedUpdateCode by remember(currentUserId) { mutableIntStateOf(0) }
    val dismissedUpdateVersionCode = maxOf(adminSettings.dismissedUpdateVersionCode, sessionDismissedUpdateCode)

    val cloudUpdateConfig by remember(adminCloudRepo) {
        adminCloudRepo.observeCloudUpdateConfig()
    }.collectAsStateWithLifecycle(initialValue = null)
    val cloudMaintenanceConfig by remember(adminCloudRepo) {
        adminCloudRepo.observeCloudMaintenanceConfig()
    }.collectAsStateWithLifecycle(initialValue = null)
    val cloudFounderMessage by remember(adminCloudRepo) {
        adminCloudRepo.observeCloudFounderMessage()
    }.collectAsStateWithLifecycle(initialValue = null)

    val effectiveUpdateUrl = remember(cloudUpdateConfig?.updateUrl, adminSettings.updateUrl) {
        val cloudUrl = cloudUpdateConfig?.updateUrl?.trim().orEmpty()
        val localUrl = adminSettings.updateUrl.trim()
        when {
            cloudUrl.isNotBlank() && cloudUrl != AdminDefaults.DEFAULT_VERSION_URL -> cloudUrl
            localUrl.isNotBlank() && localUrl != AdminDefaults.DEFAULT_VERSION_URL -> localUrl
            cloudUrl.isNotBlank() -> cloudUrl
            else -> AdminDefaults.DEFAULT_VERSION_URL
        }
    }

    val latestVersion = (updateCheckState as? UpdateCheckUiState.Checked)?.version
    val hasAppUpdate = latestVersion?.isUpdateAvailable == true
    val isAdmin = isAdminUser(
        email = userEmail,
        remoteAdmins = latestVersion?.adminEmails.orEmpty(),
        localExtraAdmins = adminSettings.extraAdminEmails,
        isCloudAdmin = isCloudAdmin
    )

    val myCloudAdminRecord by remember(adminCloudRepo, userEmail) {
        adminCloudRepo.observeMyCloudAdminRecord(userEmail)
    }.collectAsStateWithLifecycle(initialValue = null)
    val isPrimaryOwnerAdmin = userEmail.trim().equals(AdminDefaults.PRIMARY_ADMIN_EMAIL, ignoreCase = true)
    val isSystemMaintenance = remember(cloudMaintenanceConfig?.isMaintenance, isPrimaryOwnerAdmin) {
        val inMaintenance = cloudMaintenanceConfig?.isMaintenance == true
        inMaintenance && !isPrimaryOwnerAdmin
    }
    val maintenanceMessage = cloudMaintenanceConfig?.maintenanceMessage.orEmpty()
    val cloudAdminRecords by remember(adminCloudRepo, isAdmin) {
        adminCloudRepo.observeCloudAdmins(enabled = isAdmin)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val cloudAdminEmails = remember(cloudAdminRecords) {
        cloudAdminRecords.map { it.email }.toSet()
    }
    val allTemplateReports by remember(platformRepo, isAdmin) {
        platformRepo.observeAllReports(enabled = isAdmin)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val allUserActivityLogs by remember(userActivityRepo, isPrimaryOwnerAdmin) {
        userActivityRepo.observeAllUserLogs(enabled = isPrimaryOwnerAdmin)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val jumpscarePrefs = remember(context) {
        context.getSharedPreferences("skripsiku_jumpscare_prefs", android.content.Context.MODE_PRIVATE)
    }
    val cloudJumpscareConfig by remember(jumpscareRepo) {
        jumpscareRepo.observeJumpscareConfig()
    }.collectAsStateWithLifecycle(initialValue = null)
    var activeJumpscareOverlay by remember { mutableStateOf<com.example.data.firebase.JumpscareConfig?>(null) }
    var isUploadingJumpscare by remember { mutableStateOf(false) }
    var jumpscareUploadProgress by remember { mutableStateOf(0f) }
    var jumpscareUploadStatus by remember { mutableStateOf("") }
    var isTriggeringJumpscare by remember { mutableStateOf(false) }
    var lastObservedJumpscareNonce by remember {
        mutableStateOf(jumpscarePrefs.getInt("last_seen_nonce", 0))
    }
    LaunchedEffect(cloudJumpscareConfig?.active, cloudJumpscareConfig?.triggerNonce, isPrimaryOwnerAdmin) {
        val cfg = cloudJumpscareConfig ?: return@LaunchedEffect
        if (!cfg.active || !cfg.hasMedia || cfg.triggerNonce <= 0) return@LaunchedEffect
        if (isPrimaryOwnerAdmin) return@LaunchedEffect
        if (cfg.triggerNonce <= lastObservedJumpscareNonce) return@LaunchedEffect
        val ageMs = if (cfg.triggeredAtMillis > 0L) System.currentTimeMillis() - cfg.triggeredAtMillis else 0L
        val isFresh = cfg.triggeredAtMillis <= 0L || ageMs <= 15 * 60 * 1000L
        lastObservedJumpscareNonce = cfg.triggerNonce
        jumpscarePrefs.edit().putInt("last_seen_nonce", cfg.triggerNonce).apply()
        if (isFresh) {
            activeJumpscareOverlay = cfg
        }
    }

    // RBAC Dosen Terverifikasi (Founder & Admin tetap bisa memanggil alur dosen/admin)
    var myLecturerRole by remember(currentUserId, userEmail) {
        mutableStateOf<com.example.data.model.LecturerRoleRecord?>(null)
    }
    LaunchedEffect(classroomRepo, currentUserId, userEmail, roleRefreshNonce) {
        if (userEmail.isBlank()) {
            myLecturerRole = null
            return@LaunchedEffect
        }
        var receivedLiveSnapshot = false
        launch {
            runCatching { Firebase.auth.currentUser?.getIdToken(true)?.await() }
            classroomRepo.fetchMyLecturerRoleServer(userEmail)
                .onSuccess { fetched ->
                    if (!receivedLiveSnapshot) {
                        myLecturerRole = fetched
                    }
                }
                .onFailure {
                    if (!didRetryRoleToken) {
                        didRetryRoleToken = true
                        roleRefreshNonce += 1
                    }
                }
        }
        classroomRepo.observeMyLecturerRole(
            email = userEmail,
            onError = {
                if (!didRetryRoleToken) {
                    didRetryRoleToken = true
                    coroutineScope.launch {
                        runCatching { Firebase.auth.currentUser?.getIdToken(true)?.await() }
                        roleRefreshNonce += 1
                    }
                }
            }
        ).collect { live ->
            receivedLiveSnapshot = true
            myLecturerRole = live
        }
    }

    val userRole = remember(isAdmin, myLecturerRole?.status) {
        when {
            isAdmin -> UserRole.ADMIN
            myLecturerRole?.isActive == true -> UserRole.DOSEN
            else -> UserRole.MAHASISWA
        }
    }
    val canAccessAiWriter = userRole.isDosenOrAdmin
    var isUpdatingLecturerRole by remember(currentUserId) { mutableStateOf(false) }
    val allLecturerRoles by remember(classroomRepo, isAdmin) {
        classroomRepo.observeAllLecturerRoles(enabled = isAdmin)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val roleAuditLogs by remember(classroomRepo, isAdmin) {
        classroomRepo.observeRoleAuditLogs(enabled = isAdmin)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val liveClassRooms by remember(classroomRepo) {
        classroomRepo.observeLiveClassRooms()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val myTeachingDecks by remember(classroomRepo, currentUserId, userRole.isDosenOrAdmin) {
        classroomRepo.observeMyTeachingDecks(currentUserId, userRole.isDosenOrAdmin)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val publishedTeachingDecks by remember(classroomRepo) {
        classroomRepo.observePublishedTeachingDecks()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val studentDecks by remember(classroomRepo, currentUserId) {
        classroomRepo.observeStudentSlides(currentUserId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val guidanceSubmissions by remember(classroomRepo, currentUserId, userRole.isDosenOrAdmin) {
        classroomRepo.observeGuidanceSubmissions(currentUserId, userRole.isDosenOrAdmin)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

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

    // Jika Cloud Config (/app_config/update) membawa versi lebih baru, langsung tampilkan di semua HP secara real-time
    LaunchedEffect(
        cloudUpdateConfig?.latestVersionCode,
        cloudUpdateConfig?.apkUrl,
        cloudUpdateConfig?.releaseUrl,
        isAdminSettingsLoaded
    ) {
        if (!isAdminSettingsLoaded) return@LaunchedEffect
        val cloudRemote = cloudUpdateConfig?.toRemoteAppVersionOrNull() ?: return@LaunchedEffect
        val currentChecked = (updateCheckState as? UpdateCheckUiState.Checked)?.version
        val isNewerThanChecked = currentChecked == null || cloudRemote.versionCode > currentChecked.versionCode
        if (isNewerThanChecked && cloudRemote.isUpdateAvailable) {
            updateCheckState = UpdateCheckUiState.Checked(cloudRemote)
            if (cloudRemote.versionCode > dismissedUpdateVersionCode) {
                showUpdatePromptDialog = true
            }
        }
    }

    fun triggerUpdateCheck(showError: Boolean) {
        coroutineScope.launch {
            updateCheckState = UpdateCheckUiState.Checking
            val cloudFallback = cloudUpdateConfig?.toRemoteAppVersionOrNull()
            updateManager.fetchLatestVersion(effectiveUpdateUrl, cloudFallback = cloudFallback)
                .onSuccess { remote ->
                    lastUpdateCheckElapsedMs = SystemClock.elapsedRealtime()
                    lastUpdateCheckSucceeded = true
                    val approvedVersion = when {
                        cloudFallback == null -> null
                        remote.versionCode <= cloudFallback.versionCode -> remote
                        else -> cloudFallback
                    }
                    if (approvedVersion != null) {
                        updateCheckState = UpdateCheckUiState.Checked(approvedVersion)
                        if (approvedVersion.isUpdateAvailable && (showError || approvedVersion.versionCode > dismissedUpdateVersionCode)) {
                            showUpdatePromptDialog = true
                        }
                    } else {
                        updateCheckState = UpdateCheckUiState.Idle
                    }
                }
                .onFailure { err ->
                    lastUpdateCheckElapsedMs = SystemClock.elapsedRealtime()
                    lastUpdateCheckSucceeded = false
                    if (showError) {
                        updateCheckState = UpdateCheckUiState.Error(err.localizedMessage ?: "Gagal memeriksa pembaruan.")
                    } else if (cloudFallback != null && cloudFallback.isUpdateAvailable) {
                        updateCheckState = UpdateCheckUiState.Checked(cloudFallback)
                        if (cloudFallback.versionCode > dismissedUpdateVersionCode) {
                            showUpdatePromptDialog = true
                        }
                    } else {
                        updateCheckState = UpdateCheckUiState.Idle
                    }
                }
        }
    }

    LaunchedEffect(currentUserId, effectiveUpdateUrl, isAdminSettingsLoaded) {
        if (isAdminSettingsLoaded) {
            triggerUpdateCheck(showError = false)
        }
    }

    // Catat login Gmail saat sesi masuk & pantau durasi pemakaian APK secara akurat saat layar aktif (ON_RESUME..ON_PAUSE)
    val activityLogScope = remember { CoroutineScope(SupervisorJob() + Dispatchers.IO) }
    var isForegroundResumed by remember(currentUserId) { mutableStateOf(false) }
    var activeWindowStartElapsedMs by remember(currentUserId) { mutableLongStateOf(0L) }
    var currentSessionSeconds by remember(currentUserId) { mutableLongStateOf(0L) }
    val latestUserEmail by rememberUpdatedState(userEmail)
    val latestUserDisplayName by rememberUpdatedState(authUser?.displayName.orEmpty())

    LaunchedEffect(currentUserId) {
        userActivityRepo.recordSessionStart(
            uid = currentUserId,
            email = userEmail,
            displayName = authUser?.displayName.orEmpty()
        )
    }

    val myActivityLog by userActivityRepo.observeMyActivityLog(currentUserId)
        .collectAsStateWithLifecycle(initialValue = null)
    val myPersistedUsageSeconds = myActivityLog?.totalUsageSeconds ?: 0L
    val isUnlimitedAiForUser = remember(
        isPrimaryOwnerAdmin,
        isAdmin,
        myCloudAdminRecord,
        myPersistedUsageSeconds
    ) {
        when {
            isPrimaryOwnerAdmin -> true
            !isAdmin -> false
            myCloudAdminRecord != null -> myCloudAdminRecord!!.isUnlimitedAiActive(myPersistedUsageSeconds)
            else -> true
        }
    }
    val adminAiProgressNote = remember(
        isPrimaryOwnerAdmin,
        isAdmin,
        myCloudAdminRecord,
        myPersistedUsageSeconds,
        isUnlimitedAiForUser
    ) {
        val rec = myCloudAdminRecord
        if (!isAdmin || isPrimaryOwnerAdmin || rec == null) ""
        else if (isUnlimitedAiForUser) ""
        else if (rec.aiAccessMode == "FORCE_LIMITED") "AI Unlimited sedang dibatasi sementara oleh Founder."
        else {
            val usedHrs = myPersistedUsageSeconds / 3600.0
            val reqHrs = rec.requiredUsageHours.coerceAtLeast(1L)
            String.format(Locale.forLanguageTag("id-ID"), "Admin Baru: %.1f / %d jam pakai ${BuildConfig.APP_DISPLAY_NAME} untuk AI Tanpa Batas", usedHrs, reqHrs)
        }
    }
    val appliedCloudResetCount by sharedWordUsageManager.appliedCloudResetCountFlow
        .collectAsStateWithLifecycle(initialValue = 0L)
    var quotaResetNotifySnack by remember(currentUserId) { mutableStateOf(false) }
    var resettingQuotaUserId by remember(currentUserId) { mutableStateOf<String?>(null) }

    LaunchedEffect(myActivityLog?.aiQuotaResetCount, appliedCloudResetCount) {
        val cloudReset = myActivityLog?.aiQuotaResetCount ?: 0L
        if (cloudReset > appliedCloudResetCount) {
            val clearedUsed = sharedWordUsageManager.applyCloudResetIfNewer(cloudReset)
            if (clearedUsed) {
                quotaResetNotifySnack = true
            }
        }
    }

    LaunchedEffect(currentUserId, wordUsage.usedWords, wordUsage.windowStartMillis, myActivityLog?.userId, myActivityLog?.aiQuotaResetCount, appliedCloudResetCount) {
        val log = myActivityLog ?: return@LaunchedEffect
        if (log.aiQuotaResetCount > appliedCloudResetCount) return@LaunchedEffect
        val effectiveUsed = wordUsage.effectiveUsedWords()
        if (log.aiQuotaUsedWords != effectiveUsed) {
            userActivityRepo.syncAiQuotaUsedWords(currentUserId, effectiveUsed)
        }
    }

    suspend fun flushUsageDeltaNow(): Unit = withContext(NonCancellable) {
        val startMs = activeWindowStartElapsedMs
        if (startMs <= 0L) return@withContext
        val nowElapsed = SystemClock.elapsedRealtime()
        val deltaSec = ((nowElapsed - startMs) / 1000L).coerceIn(0L, 3600L)
        activeWindowStartElapsedMs = nowElapsed
        if (deltaSec <= 0L) return@withContext
        currentSessionSeconds += deltaSec
        userActivityRepo.flushUsageDuration(
            uid = currentUserId,
            email = latestUserEmail,
            displayName = latestUserDisplayName,
            deltaSeconds = deltaSec,
            sessionSeconds = currentSessionSeconds
        )
    }

    LaunchedEffect(currentUserId, isForegroundResumed) {
        if (!isForegroundResumed) return@LaunchedEffect
        while (isActive) {
            delay(30_000L)
            flushUsageDeltaNow()
        }
    }

    val handleSignOut: () -> Unit = {
        isForegroundResumed = false
        coroutineScope.launch {
            flushUsageDeltaNow()
            activeWindowStartElapsedMs = 0L
            onSignOut()
        }
    }

    var currentTab by remember { mutableStateOf(TAB_HOME) }
    var aiMode by remember { mutableStateOf(SkripsiAiMode.CHAT) }
    var studioSubTab by remember { mutableStateOf(StudioSubTab.PERPUSTAKAAN) }
    var showAdminScreen by remember { mutableStateOf(false) }
    var adminInspectedUser by remember { mutableStateOf<UserActivityLog?>(null) }
    var adminInspectedDocId by remember { mutableStateOf<String?>(null) }
    var adminUserDocsError by remember { mutableStateOf<String?>(null) }
    var adminSavingDoc by remember { mutableStateOf(false) }
    var showPrayerScreen by remember { mutableStateOf(false) }
    var showGuideScreen by remember { mutableStateOf(false) }
    var openElicitInIazMode by remember { mutableStateOf(false) }
    var showIazMakalahScreen by remember { mutableStateOf(false) }
    var openElicitInIazMakalahMode by remember { mutableStateOf(false) }
    var openElicitTemplateId by remember { mutableStateOf<String?>(null) }
    var showReportScreen by remember { mutableStateOf(false) }
    var reportTargetTemplate by remember { mutableStateOf<LibraryTemplateItem?>(null) }
    var showClassroomHub by remember { mutableStateOf(false) }
    var classroomHubInitialTab by remember { mutableStateOf(ClassroomTab.RUANG) }
    var showDosenPptGenerator by remember { mutableStateOf(false) }
    var editingTeachingDeck by remember { mutableStateOf<TeachingDeck?>(null) }
    var showStudentPptGenerator by remember { mutableStateOf(false) }
    var editingStudentDeck by remember { mutableStateOf<StudentSlideDeck?>(null) }
    var activeRoomId by remember { mutableStateOf<String?>(null) }
    var inspectingVersionDeckId by remember { mutableStateOf("") }
    var showCrossPlatformPortalDialog by remember { mutableStateOf(false) }

    val activeClassRoom by remember(classroomRepo, activeRoomId) {
        classroomRepo.observeClassRoom(activeRoomId.orEmpty())
    }.collectAsStateWithLifecycle(initialValue = null)
    val activeRoomParticipants by remember(classroomRepo, activeRoomId) {
        classroomRepo.observeRoomParticipants(activeRoomId.orEmpty())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeRoomMessages by remember(classroomRepo, activeRoomId) {
        classroomRepo.observeRoomMessages(activeRoomId.orEmpty())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeRtcSignals by remember(classroomRepo, activeRoomId, currentUserId) {
        classroomRepo.observeIncomingRtcSignals(activeRoomId.orEmpty(), currentUserId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeSlideComments by remember(classroomRepo, activeRoomId) {
        classroomRepo.observeSlideComments(activeRoomId.orEmpty())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val inspectingDeckVersions by remember(classroomRepo, inspectingVersionDeckId, userRole) {
        classroomRepo.observeDeckVersions(inspectingVersionDeckId, userRole.isDosenOrAdmin)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(userRole) {
        if (!userRole.isDosenOrAdmin) {
            showDosenPptGenerator = false
            editingTeachingDeck = null
        }
    }
    LaunchedEffect(isAdmin, isPrimaryOwnerAdmin, isUnlimitedAiForUser) {
        viewModel.setUnlimitedWordQuota(isUnlimitedAiForUser)
        if (!isAdmin) {
            showAdminScreen = false
        }
        if (!isPrimaryOwnerAdmin) {
            adminInspectedUser = null
            adminInspectedDocId = null
        }
    }

    val inspectedUid = if (showAdminScreen && isPrimaryOwnerAdmin) adminInspectedUser?.userId.orEmpty() else ""
    var isLoadingAdminDocs by remember(inspectedUid) { mutableStateOf(inspectedUid.isNotBlank()) }
    val adminUserDocs by remember(skripsiRepo, inspectedUid) {
        if (inspectedUid.isBlank()) {
            flowOf(emptyList())
        } else {
            skripsiRepo.observeDocuments(inspectedUid)
                .catch { err ->
                    isLoadingAdminDocs = false
                    adminUserDocsError = err.localizedMessage ?: "Gagal memuat naskah pengguna."
                    emit(emptyList())
                }
        }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    LaunchedEffect(inspectedUid, adminUserDocs) {
        if (inspectedUid.isNotBlank()) {
            isLoadingAdminDocs = false
        }
    }
    val adminInspectedDoc = remember(adminUserDocs, adminInspectedDocId) {
        val targetId = adminInspectedDocId
        if (targetId.isNullOrBlank()) null else adminUserDocs.firstOrNull { it.id == targetId }
    }
    val activeInspectedDocId = adminInspectedDoc?.id.orEmpty()
    var isLoadingAdminSections by remember(inspectedUid, activeInspectedDocId) {
        mutableStateOf(inspectedUid.isNotBlank() && activeInspectedDocId.isNotBlank())
    }
    val adminInspectedSections by remember(skripsiRepo, inspectedUid, activeInspectedDocId) {
        if (inspectedUid.isBlank() || activeInspectedDocId.isBlank()) {
            flowOf(emptyList())
        } else {
            skripsiRepo.observeSections(inspectedUid, activeInspectedDocId)
                .catch { err ->
                    isLoadingAdminSections = false
                    adminUserDocsError = err.localizedMessage ?: "Gagal memuat isi bab naskah."
                    emit(emptyList())
                }
        }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    LaunchedEffect(activeInspectedDocId, adminInspectedSections) {
        if (activeInspectedDocId.isNotBlank()) {
            isLoadingAdminSections = false
        }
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
    val latestDownloadState by rememberUpdatedState(updateDownloadState)
    val latestUpdateUrl by rememberUpdatedState(effectiveUpdateUrl)
    DisposableEffect(lifecycleOwner, currentUserId) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            isForegroundResumed = true
            if (activeWindowStartElapsedMs == 0L) {
                activeWindowStartElapsedMs = SystemClock.elapsedRealtime()
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isForegroundResumed = true
                    activeWindowStartElapsedMs = SystemClock.elapsedRealtime()

                    val dlState = latestDownloadState
                    if (dlState is UpdateDownloadUiState.PermissionNeeded && updateManager.canInstallPackages(context)) {
                        installDownloadedApk(dlState.filePath, launchSettingsIfNeeded = false)
                    }

                    val nowElapsed = SystemClock.elapsedRealtime()
                    val cooldownMs = if (lastUpdateCheckSucceeded) 10 * 60_000L else 20_000L
                    if (lastUpdateCheckElapsedMs > 0L && (nowElapsed - lastUpdateCheckElapsedMs) >= cooldownMs) {
                        @Suppress("UNUSED_EXPRESSION")
                        latestUpdateUrl
                        triggerUpdateCheck(showError = false)
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    isForegroundResumed = false
                    val startMs = activeWindowStartElapsedMs
                    if (startMs > 0L) {
                        val nowElapsed = SystemClock.elapsedRealtime()
                        val deltaSec = ((nowElapsed - startMs) / 1000L).coerceIn(0L, 3600L)
                        activeWindowStartElapsedMs = 0L
                        if (deltaSec > 0L) {
                            currentSessionSeconds += deltaSec
                            val totalSessionSnapshot = currentSessionSeconds
                            val emailSnap = latestUserEmail
                            val nameSnap = latestUserDisplayName
                            activityLogScope.launch {
                                userActivityRepo.flushUsageDuration(
                                    uid = currentUserId,
                                    email = emailSnap,
                                    displayName = nameSnap,
                                    deltaSeconds = deltaSec,
                                    sessionSeconds = totalSessionSnapshot
                                )
                            }
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            isForegroundResumed = false
            activeWindowStartElapsedMs = 0L
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var setupModeDocType by remember { mutableStateOf<DocumentType?>(null) }
    var editingSetupDoc by remember { mutableStateOf<AcademicDocument?>(null) }
    var localSnackTrigger by remember { mutableStateOf<String?>(null) }

    var hasLoadedActiveRoom by remember(activeRoomId) { mutableStateOf(false) }
    LaunchedEffect(activeRoomId, activeClassRoom) {
        val currentId = activeRoomId ?: return@LaunchedEffect
        val room = activeClassRoom
        if (room != null && room.id == currentId) {
            hasLoadedActiveRoom = true
            if (!room.isLive) {
                activeRoomId = null
                localSnackTrigger = "Sesi ruang kuliah telah diakhiri oleh Dosen."
            }
        } else if (hasLoadedActiveRoom && room == null) {
            activeRoomId = null
            localSnackTrigger = "Ruang kuliah telah ditutup oleh Dosen."
        }
    }

    LaunchedEffect(localSnackTrigger) {
        val msg = localSnackTrigger
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            localSnackTrigger = null
        }
    }

    LaunchedEffect(quotaResetNotifySnack) {
        if (quotaResetNotifySnack) {
            snackbarHostState.showSnackbar("Kuota kata AI Anda telah direset oleh Admin.")
            quotaResetNotifySnack = false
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
            onDismiss = {
                val codeToDismiss = latestVersion.versionCode
                sessionDismissedUpdateCode = maxOf(sessionDismissedUpdateCode, codeToDismiss)
                showUpdatePromptDialog = false
                coroutineScope.launch {
                    adminStore.saveDismissedUpdateVersionCode(codeToDismiss)
                }
            }
        )
    }

    val destinations = remember {
        listOf(
            DockDestination(TAB_HOME, "Beranda", Icons.Rounded.Home),
            DockDestination(TAB_EDITOR, "Editor", Icons.Rounded.EditNote),
            DockDestination(TAB_AI, "AI", Icons.Rounded.AutoAwesome, isProminent = true),
            DockDestination(TAB_STUDIO, "Studio", Icons.Rounded.AccountTree),
            DockDestination(TAB_EXPORT, "Ekspor", Icons.Rounded.PictureAsPdf)
        )
    }

    if (setupModeDocType != null || editingSetupDoc != null) {
        BackHandler {
            setupModeDocType = null
            editingSetupDoc = null
        }
    } else if (showReportScreen) {
        BackHandler {
            showReportScreen = false
            reportTargetTemplate = null
        }
    } else if (showAdminScreen) {
        BackHandler {
            when {
                adminInspectedDocId != null -> adminInspectedDocId = null
                adminInspectedUser != null -> {
                    adminInspectedUser = null
                    adminUserDocsError = null
                }
                else -> showAdminScreen = false
            }
        }
    } else if (showPrayerScreen) {
        BackHandler { showPrayerScreen = false }
    } else if (showGuideScreen) {
        BackHandler { showGuideScreen = false }
    } else if (showIazMakalahScreen) {
        BackHandler { showIazMakalahScreen = false }
    } else if (activeRoomId != null) {
        BackHandler { activeRoomId = null }
    } else if (showDosenPptGenerator) {
        BackHandler {
            showDosenPptGenerator = false
            editingTeachingDeck = null
        }
    } else if (showStudentPptGenerator) {
        BackHandler {
            showStudentPptGenerator = false
            editingStudentDeck = null
        }
    } else if (showClassroomHub) {
        BackHandler { showClassroomHub = false }
    } else if (currentTab == TAB_AI && aiMode == SkripsiAiMode.AUTO_WRITER) {
        BackHandler {
            if (elicitState.showReportViewer) {
                viewModel.closeElicitReportViewer()
            } else {
                aiMode = SkripsiAiMode.CHAT
                openElicitInIazMode = false
                openElicitInIazMakalahMode = false
            }
        }
    } else if (currentTab == TAB_AI && aiMode == SkripsiAiMode.TEMPLATE_COPY) {
        BackHandler { aiMode = SkripsiAiMode.CHAT }
    } else if (currentTab != TAB_HOME) {
        BackHandler { currentTab = TAB_HOME }
    }

    val isFullScreenReportViewer = currentTab == TAB_AI && aiMode == SkripsiAiMode.AUTO_WRITER && elicitState.showReportViewer
    val isClassroomFocusActive = activeRoomId != null || showClassroomHub || showDosenPptGenerator || showStudentPptGenerator

    if (isSystemMaintenance) {
        MaintenanceNoticeScreen(
            maintenanceMessage = maintenanceMessage,
            currentUserEmail = userEmail,
            onCheckStatus = {
                localSnackTrigger = "Mengecek status server..."
            },
            onSignOut = handleSignOut
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
                    if (isExpandedWidth && setupModeDocType == null && editingSetupDoc == null && !showReportScreen && !showAdminScreen && !showPrayerScreen && !showGuideScreen && !showIazMakalahScreen && !isFullScreenReportViewer && !isClassroomFocusActive) {
                        NavigationRail(
                            containerColor = com.example.ui.theme.NeuSurface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            destinations.forEach { dest ->
                                NavigationRailItem(
                                    selected = currentTab == dest.route,
                                    onClick = { currentTab = dest.route },
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = { Text(dest.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = Color.White,
                                        selectedTextColor = com.example.ui.theme.AccentCobaltDark,
                                        indicatorColor = com.example.ui.theme.AccentCobalt,
                                        unselectedIconColor = com.example.ui.theme.InkSecondary,
                                        unselectedTextColor = com.example.ui.theme.InkSecondary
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
                                    if (!userRole.isDosenOrAdmin && com.example.data.model.AcademicTemplateCatalogHelper.isDosenOnlyTemplateId(doc.campusTemplate)) {
                                        localSnackTrigger = "Template RPS OBE hanya dapat digunakan oleh akun Dosen terverifikasi."
                                        return@DocumentSetupScreen
                                    }
                                    if (editingSetupDoc == null || editingSetupDoc?.id.isNullOrBlank()) {
                                        viewModel.createNewDocument(doc) {
                                            setupModeDocType = null
                                            editingSetupDoc = null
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
                                },
                                isDosenOrAdmin = userRole.isDosenOrAdmin
                            )
                        } else if (showAdminScreen && isPrimaryOwnerAdmin && adminInspectedUser != null) {
                            val targetUser = adminInspectedUser!!
                            AdminUserDocumentsScreen(
                                userLog = targetUser,
                                documents = adminUserDocs,
                                isLoading = isLoadingAdminDocs,
                                inspectedDoc = adminInspectedDoc,
                                inspectedSections = adminInspectedSections,
                                isLoadingSections = isLoadingAdminSections,
                                isSaving = adminSavingDoc,
                                errorMessage = adminUserDocsError,
                                onSelectDocForEdit = { doc ->
                                    adminUserDocsError = null
                                    adminInspectedDocId = doc.id
                                },
                                onCloseDocEditor = {
                                    adminInspectedDocId = null
                                    adminUserDocsError = null
                                },
                                onSaveDocMetadata = { uid, updatedDoc ->
                                    coroutineScope.launch {
                                        adminSavingDoc = true
                                        adminUserDocsError = null
                                        runCatching { skripsiRepo.updateDocumentMetadata(uid, updatedDoc) }
                                            .onSuccess {
                                                localSnackTrigger = "Judul & identitas naskah berhasil diperbarui."
                                            }
                                            .onFailure { err ->
                                                val msg = err.localizedMessage ?: "Gagal memperbarui judul/metadata naskah."
                                                adminUserDocsError = msg
                                                localSnackTrigger = msg
                                            }
                                        adminSavingDoc = false
                                    }
                                },
                                onSaveSection = { uid, dId, secId, secTitle, content, completed ->
                                    coroutineScope.launch {
                                        adminSavingDoc = true
                                        adminUserDocsError = null
                                        runCatching {
                                            skripsiRepo.updateSectionFull(
                                                uid = uid,
                                                docId = dId,
                                                sectionId = secId,
                                                sectionTitle = secTitle,
                                                content = content,
                                                completed = completed
                                            )
                                        }.onSuccess {
                                            localSnackTrigger = "Isi bab \"$secTitle\" disimpan."
                                        }.onFailure { err ->
                                            val msg = err.localizedMessage ?: "Gagal menyimpan perubahan bab."
                                            adminUserDocsError = msg
                                            localSnackTrigger = msg
                                        }
                                        adminSavingDoc = false
                                    }
                                },
                                onDeleteDocument = { uid, dId ->
                                    coroutineScope.launch {
                                        adminSavingDoc = true
                                        adminUserDocsError = null
                                        runCatching { skripsiRepo.deleteDocument(uid, dId) }
                                            .onSuccess {
                                                if (adminInspectedDocId == dId) adminInspectedDocId = null
                                                localSnackTrigger = "Naskah pengguna dihapus permanen."
                                            }
                                            .onFailure { err ->
                                                val msg = err.localizedMessage ?: "Gagal menghapus naskah pengguna."
                                                adminUserDocsError = msg
                                                localSnackTrigger = msg
                                            }
                                        adminSavingDoc = false
                                    }
                                },
                                onBack = {
                                    adminInspectedDocId = null
                                    adminInspectedUser = null
                                    adminUserDocsError = null
                                }
                            )
                        } else if (showAdminScreen && isAdmin) {
                            AdminScreen(
                                currentUserEmail = userEmail,
                                currentUserId = currentUserId,
                                isFounder = isPrimaryOwnerAdmin,
                                authProviderLabel = authProviderLabel,
                                firestoreDatabaseId = firestoreDbId,
                                storageBucketLabel = storageBucketLabel,
                                totalDocs = docs.size,
                                totalWords = totalWords,
                                adminSettings = adminSettings,
                                activeUpdateUrl = effectiveUpdateUrl,
                                cloudAdminEmails = cloudAdminEmails,
                                isUpdatingCloudAdmin = isUpdatingCloudAdmin,
                                userLogs = allUserActivityLogs,
                                isMaintenanceActive = cloudMaintenanceConfig?.isMaintenance == true,
                                initialMaintenanceMessage = cloudMaintenanceConfig?.maintenanceMessage.orEmpty(),
                                onSaveMaintenanceMode = { active, msg ->
                                    if (!isPrimaryOwnerAdmin) return@AdminScreen
                                    coroutineScope.launch {
                                        adminCloudRepo.setMaintenanceMode(
                                            isMaintenance = active,
                                            maintenanceMessage = msg,
                                            adminUid = currentUserId,
                                            adminEmail = userEmail
                                        ).onSuccess {
                                            localSnackTrigger = if (active) "Mode maintenance server diaktifkan untuk semua perangkat." else "Mode maintenance dinonaktifkan."
                                        }.onFailure { err ->
                                            localSnackTrigger = err.localizedMessage ?: "Gagal memperbarui mode maintenance."
                                        }
                                    }
                                },
                                resettingQuotaUserId = resettingQuotaUserId,
                                onResetUserQuota = { targetLog ->
                                    if (!isPrimaryOwnerAdmin) return@AdminScreen
                                    coroutineScope.launch {
                                        resettingQuotaUserId = targetLog.userId
                                        userActivityRepo.resetUserAiQuota(
                                            targetUserId = targetLog.userId,
                                            adminEmail = userEmail
                                        ).onSuccess {
                                            val targetLabel = targetLog.email.ifBlank { targetLog.displayName }
                                            localSnackTrigger = "Kuota AI $targetLabel berhasil direset ke 0."
                                        }.onFailure { err ->
                                            localSnackTrigger = err.localizedMessage ?: "Gagal mereset kuota AI pengguna."
                                        }
                                        resettingQuotaUserId = null
                                    }
                                },
                                onOpenUserDocuments = { targetLog ->
                                    if (!isPrimaryOwnerAdmin) return@AdminScreen
                                    adminUserDocsError = null
                                    adminInspectedDocId = null
                                    adminInspectedUser = targetLog
                                },
                                onDeleteUserLog = { targetUid ->
                                    if (!isPrimaryOwnerAdmin) return@AdminScreen
                                    coroutineScope.launch {
                                        userActivityRepo.deleteUserLog(targetUid)
                                            .onSuccess { localSnackTrigger = "Log aktivitas pengguna dihapus." }
                                            .onFailure { err -> localSnackTrigger = err.localizedMessage ?: "Gagal menghapus log pengguna." }
                                    }
                                },
                                updateCheckState = updateCheckState,
                                updateDownloadState = updateDownloadState,
                                onCheckUpdate = { triggerUpdateCheck(showError = true) },
                                onDownloadAndInstall = { remote -> startApkDownloadAndInstall(remote) },
                                onOpenInstallPermission = { updateManager.openInstallPermissionSettings(context) },
                                onInstallDownloaded = { path -> installDownloadedApk(path, launchSettingsIfNeeded = true) },
                                onSaveUpdateUrl = { newUrl ->
                                    if (!isPrimaryOwnerAdmin) return@AdminScreen
                                    coroutineScope.launch {
                                        adminStore.saveUpdateUrl(newUrl)
                                        adminCloudRepo.syncCloudUpdateConfig(
                                            updateUrl = newUrl,
                                            latestVersion = latestVersion,
                                            updatedByUid = currentUserId,
                                            updatedByEmail = userEmail
                                        ).onSuccess {
                                            localSnackTrigger = "URL version.json disimpan & disinkronkan ke semua HP."
                                        }.onFailure {
                                            localSnackTrigger = "URL version.json disimpan di perangkat ini."
                                        }
                                    }
                                },
                                onResetUpdateUrl = {
                                    if (!isPrimaryOwnerAdmin) return@AdminScreen
                                    coroutineScope.launch {
                                        adminStore.resetUpdateUrl()
                                        adminCloudRepo.syncCloudUpdateConfig(
                                            updateUrl = AdminDefaults.DEFAULT_VERSION_URL,
                                            latestVersion = latestVersion,
                                            updatedByUid = currentUserId,
                                            updatedByEmail = userEmail
                                        ).onSuccess {
                                            localSnackTrigger = "URL version.json dikembalikan ke default & disinkronkan ke semua HP."
                                        }.onFailure {
                                            localSnackTrigger = "URL version.json dikembalikan ke default."
                                        }
                                    }
                                },
                                onAddAdminEmail = { newEmail ->
                                    if (!isPrimaryOwnerAdmin) return@AdminScreen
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
                                    if (!isPrimaryOwnerAdmin) return@AdminScreen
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
                                templateReports = allTemplateReports,
                                onUpdateReportStatus = { repId, status, note ->
                                    coroutineScope.launch {
                                        platformRepo.updateReportStatus(repId, status, note)
                                            .onSuccess { localSnackTrigger = "Status laporan diperbarui: ${status.label}." }
                                            .onFailure { err -> localSnackTrigger = err.localizedMessage ?: "Gagal memperbarui status." }
                                    }
                                },
                                onPublishReportAsTemplate = { rep, note ->
                                    coroutineScope.launch {
                                        val docType = when (rep.parsedCategory) {
                                            com.example.data.model.TemplateCategory.JURNAL,
                                            com.example.data.model.TemplateCategory.ARTIKEL_ILMIAH -> DocumentType.JURNAL
                                            com.example.data.model.TemplateCategory.SKRIPSI,
                                            com.example.data.model.TemplateCategory.LAPORAN_PENELITIAN -> DocumentType.SKRIPSI
                                            else -> DocumentType.MAKALAH
                                        }
                                        val tplCampus = if (rep.parsedCategory == com.example.data.model.TemplateCategory.LAPORAN_PENELITIAN) {
                                            LaporanPenelitianHelper.TEMPLATE_ID
                                        } else "SN-Dikti"
                                        val newTpl = LibraryTemplateItem(
                                            name = rep.templateName.ifBlank { "Template Komunitas" },
                                            category = rep.category,
                                            description = rep.description.ifBlank { rep.reasonOrDetail },
                                            creatorOrSource = rep.submittedByName.ifBlank { rep.submittedByEmail.substringBefore("@").ifBlank { "Kontributor" } },
                                            institution = rep.institution.ifBlank { "Umum / Nasional" },
                                            docType = docType.name,
                                            campusTemplate = tplCampus,
                                            rulesSummary = rep.reasonOrDetail.take(800),
                                            fileUrl = rep.attachmentUrl,
                                            storagePath = rep.attachmentStoragePath,
                                            isBuiltin = false,
                                            isPublished = true,
                                            submittedByUid = rep.submittedByUid,
                                            submittedByEmail = rep.submittedByEmail
                                        )
                                        platformRepo.publishTemplate(newTpl)
                                            .onSuccess { tplId ->
                                                platformRepo.updateReportStatus(
                                                    reportId = rep.id,
                                                    status = ReportStatus.DISETUJUI,
                                                    adminNote = note,
                                                    publishedTemplateId = tplId
                                                )
                                                localSnackTrigger = "Template dipublikasikan ke Perpustakaan!"
                                            }
                                            .onFailure { err ->
                                                localSnackTrigger = err.localizedMessage ?: "Gagal mempublikasikan template."
                                            }
                                    }
                                },
                                lecturerRoles = allLecturerRoles,
                                roleAuditLogs = roleAuditLogs,
                                isUpdatingLecturerRole = isUpdatingLecturerRole,
                                onSetLecturerRole = { email, name, inst, active, reason ->
                                    coroutineScope.launch {
                                        isUpdatingLecturerRole = true
                                        classroomRepo.setLecturerRole(
                                            targetEmail = email,
                                            displayName = name,
                                            institution = inst,
                                            active = active,
                                            reason = reason,
                                            adminUid = currentUserId,
                                            adminEmail = userEmail
                                        ).onSuccess {
                                            localSnackTrigger = if (active) "$email ditetapkan sebagai Dosen terverifikasi." else "Akses Dosen $email dicabut (otomatis turun ke Mahasiswa)."
                                        }.onFailure { err ->
                                            localSnackTrigger = err.localizedMessage ?: "Gagal memperbarui role Dosen."
                                        }
                                        isUpdatingLecturerRole = false
                                    }
                                },
                                onDeleteLecturerRole = { email ->
                                    coroutineScope.launch {
                                        isUpdatingLecturerRole = true
                                        classroomRepo.deleteLecturerRole(
                                            targetEmail = email,
                                            adminUid = currentUserId,
                                            adminEmail = userEmail
                                        ).onSuccess {
                                            localSnackTrigger = "Data dosen $email dihapus dari daftar RBAC."
                                        }.onFailure { err ->
                                            localSnackTrigger = err.localizedMessage ?: "Gagal menghapus data Dosen."
                                        }
                                        isUpdatingLecturerRole = false
                                    }
                                },
                                jumpscareConfig = cloudJumpscareConfig,
                                isUploadingJumpscare = isUploadingJumpscare,
                                jumpscareUploadProgress = jumpscareUploadProgress,
                                jumpscareUploadStatus = jumpscareUploadStatus,
                                isTriggeringJumpscare = isTriggeringJumpscare,
                                onUploadJumpscareMedia = { uri, isVideo, caption, durationSec, playSound, enableShake ->
                                    if (!isPrimaryOwnerAdmin) return@AdminScreen
                                    coroutineScope.launch {
                                        isUploadingJumpscare = true
                                        jumpscareUploadProgress = 0.02f
                                        jumpscareUploadStatus = "Menyiapkan media…"
                                        jumpscareRepo.uploadAndSaveMedia(
                                            context = context,
                                            uri = uri,
                                            isVideo = isVideo,
                                            caption = caption,
                                            durationSeconds = durationSec,
                                            playSound = playSound,
                                            enableShake = enableShake,
                                            founderUid = currentUserId,
                                            founderEmail = userEmail,
                                            onProgress = { p, txt ->
                                                jumpscareUploadProgress = p
                                                jumpscareUploadStatus = txt
                                            }
                                        ).onSuccess { saved ->
                                            localSnackTrigger = "Media ${saved.mediaType.label} berhasil diupload (${saved.storageMode.label})."
                                        }.onFailure { err ->
                                            localSnackTrigger = err.localizedMessage ?: "Gagal mengupload media jumpscare."
                                        }
                                        isUploadingJumpscare = false
                                        jumpscareUploadStatus = ""
                                    }
                                },
                                onTriggerJumpscareNow = { caption, durationSec, playSound, enableShake ->
                                    if (!isPrimaryOwnerAdmin) return@AdminScreen
                                    coroutineScope.launch {
                                        isTriggeringJumpscare = true
                                        jumpscareRepo.triggerJumpscare(
                                            caption = caption,
                                            durationSeconds = durationSec,
                                            playSound = playSound,
                                            enableShake = enableShake,
                                            founderUid = currentUserId,
                                            founderEmail = userEmail
                                        ).onSuccess { nonce ->
                                            localSnackTrigger = "Jumpscare #$nonce dikirim ke seluruh pengguna lain!"
                                        }.onFailure { err ->
                                            localSnackTrigger = err.localizedMessage ?: "Gagal memicu jumpscare."
                                        }
                                        isTriggeringJumpscare = false
                                    }
                                },
                                onStopJumpscare = {
                                    if (!isPrimaryOwnerAdmin) return@AdminScreen
                                    coroutineScope.launch {
                                        jumpscareRepo.deactivateJumpscare(currentUserId, userEmail)
                                            .onSuccess { localSnackTrigger = "Jumpscare dinonaktifkan." }
                                            .onFailure { err -> localSnackTrigger = err.localizedMessage ?: "Gagal menghentikan jumpscare." }
                                    }
                                },
                                onDeleteJumpscareMedia = {
                                    if (!isPrimaryOwnerAdmin) return@AdminScreen
                                    coroutineScope.launch {
                                        jumpscareRepo.deleteJumpscareMedia(currentUserId, userEmail)
                                            .onSuccess { localSnackTrigger = "Media jumpscare dihapus." }
                                            .onFailure { err -> localSnackTrigger = err.localizedMessage ?: "Gagal menghapus media jumpscare." }
                                    }
                                },
                                onPreviewJumpscareLocal = { previewCfg ->
                                    activeJumpscareOverlay = previewCfg
                                },
                                onBack = { showAdminScreen = false }
                            )
                        } else if (showReportScreen) {
                            val profile = (profileState as? UiState.Success)?.data
                            TemplateReportScreen(
                                templates = libraryTemplates,
                                myReports = myReports,
                                initialTargetTemplate = reportTargetTemplate,
                                onCheckWithAi = { typeLabel, name, inst, catLabel, desc, detail, hasAtt ->
                                    aiAssistantRepo.reviewReportSubmission(
                                        submissionTypeLabel = typeLabel,
                                        templateName = name,
                                        institution = inst,
                                        categoryLabel = catLabel,
                                        description = desc,
                                        detail = detail,
                                        hasAttachment = hasAtt
                                    )
                                },
                                onSubmitReport = { report, attUri, imgUri, onProgress ->
                                    val repId = "rep_${System.currentTimeMillis()}"
                                    var finalAttName = ""
                                    var finalAttUrl = ""
                                    var finalAttPath = ""
                                    var finalAttMime = ""
                                    if (attUri != null) {
                                        onProgress(0.25f)
                                        val up = storageManager.uploadReportAttachment(
                                            context = context,
                                            uid = currentUserId,
                                            reportId = repId,
                                            folder = "files",
                                            uri = attUri,
                                            onProgress = { p -> onProgress(0.2f + p * 0.4f) }
                                        ).getOrElse { return@TemplateReportScreen Result.failure(it) }
                                        finalAttName = up.name
                                        finalAttUrl = up.downloadUrl
                                        finalAttPath = up.storagePath
                                        finalAttMime = up.contentType
                                    }
                                    var finalImgName = ""
                                    var finalImgUrl = ""
                                    var finalImgPath = ""
                                    if (imgUri != null) {
                                        onProgress(0.65f)
                                        val up = storageManager.uploadReportAttachment(
                                            context = context,
                                            uid = currentUserId,
                                            reportId = repId,
                                            folder = "images",
                                            uri = imgUri,
                                            onProgress = { p -> onProgress(0.6f + p * 0.3f) }
                                        ).getOrElse { return@TemplateReportScreen Result.failure(it) }
                                        finalImgName = up.name
                                        finalImgUrl = up.downloadUrl
                                        finalImgPath = up.storagePath
                                    }
                                    onProgress(0.95f)
                                    platformRepo.submitReport(
                                        report.copy(
                                            attachmentName = finalAttName,
                                            attachmentUrl = finalAttUrl,
                                            attachmentStoragePath = finalAttPath,
                                            attachmentMime = finalAttMime,
                                            screenshotName = finalImgName,
                                            screenshotUrl = finalImgUrl,
                                            screenshotStoragePath = finalImgPath,
                                            submittedByUid = currentUserId,
                                            submittedByEmail = userEmail,
                                            submittedByName = profile?.displayName.orEmpty().ifBlank { authUser?.displayName.orEmpty() }
                                        ),
                                        reportId = repId
                                    )
                                },
                                onResubmitRevision = { repId, name, inst, desc, detail ->
                                    platformRepo.resubmitReportAfterRevision(repId, name, inst, desc, detail)
                                },
                                onNotify = { localSnackTrigger = it },
                                onBack = {
                                    showReportScreen = false
                                    reportTargetTemplate = null
                                }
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
                                            if (canAccessAiWriter) {
                                                openElicitInIazMode = true
                                                openElicitInIazMakalahMode = false
                                                viewModel.resetElicitState()
                                                aiMode = SkripsiAiMode.AUTO_WRITER
                                                currentTab = TAB_AI
                                            } else {
                                                aiMode = SkripsiAiMode.TEMPLATE_COPY
                                                currentTab = TAB_AI
                                                localSnackTrigger = "Gunakan Salin Artikel ke Template untuk menyusun naskah ke format Jurnal."
                                            }
                                        }
                                        GuideActionTarget.NEW_MAKALAH -> {
                                            setupModeDocType = DocumentType.MAKALAH
                                        }
                                        GuideActionTarget.RESEARCH -> {
                                            studioSubTab = StudioSubTab.RISET
                                            currentTab = TAB_STUDIO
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
                                canUseAiWriter = canAccessAiWriter,
                                onGenerateWithAi = { metaDoc, prompt, filter, count, reviewFirst ->
                                    if (!canAccessAiWriter) {
                                        localSnackTrigger = "Fitur penulisan otomatis Deo AI khusus Dosen, Founder, & Admin."
                                        return@IazMakalahScreen
                                    }
                                    showIazMakalahScreen = false
                                    openElicitInIazMode = false
                                    openElicitInIazMakalahMode = true
                                    viewModel.resetElicitState()
                                    aiMode = SkripsiAiMode.AUTO_WRITER
                                    currentTab = TAB_AI
                                    viewModel.handleElicitPrompt(
                                        rawPrompt = prompt,
                                        fallbackDocType = DocumentType.MAKALAH,
                                        citationStyle = com.example.data.model.CitationStyle.APA7,
                                        sourceFilter = filter,
                                        targetCount = count,
                                        campusName = com.example.data.model.IazMakalahHelper.AFFILIATION_DEFAULT,
                                        reviewFirst = reviewFirst,
                                        journalTemplateId = com.example.data.model.IazMakalahHelper.TEMPLATE_ID,
                                        metadataDoc = metaDoc,
                                        isDosenOrAdmin = userRole.isDosenOrAdmin
                                    )
                                },
                                onCreateManualDraft = { doc ->
                                    viewModel.createNewDocument(doc) {
                                        showIazMakalahScreen = false
                                        currentTab = TAB_EDITOR
                                    }
                                },
                                onOpenTemplateCopy = {
                                    showIazMakalahScreen = false
                                    aiMode = SkripsiAiMode.TEMPLATE_COPY
                                    currentTab = TAB_AI
                                },
                                onBack = { showIazMakalahScreen = false }
                            )
                        } else if (activeRoomId != null && activeClassRoom != null) {
                            val room = activeClassRoom!!
                            val profile = (profileState as? UiState.Success)?.data
                            val senderDisplay = profile?.displayName?.ifBlank { authUser?.displayName.orEmpty() }.orEmpty().ifBlank { userEmail.substringBefore("@").ifBlank { "Peserta" } }
                            LiveRoomPresenterScreen(
                                room = room,
                                currentUserId = currentUserId,
                                currentUserName = senderDisplay,
                                userRole = userRole,
                                participants = activeRoomParticipants,
                                messages = activeRoomMessages,
                                slideComments = activeSlideComments,
                                availableTeachingDecks = myTeachingDecks,
                                availableStudentDecks = studentDecks,
                                onChangeSlideIndex = { nextIdx ->
                                    coroutineScope.launch {
                                        classroomRepo.updateRoomSlideState(room.id, nextIdx)
                                            .onFailure { localSnackTrigger = it.localizedMessage ?: "Gagal menyinkronkan slide." }
                                    }
                                },
                                onSwitchRoomDeck = { deckId, deckTitle, slidesList ->
                                    coroutineScope.launch {
                                        classroomRepo.updateRoomSlideState(room.id, 0L, deckId, deckTitle, slidesList)
                                            .onSuccess { localSnackTrigger = "Slide \"$deckTitle\" ditampilkan ke seluruh ruang." }
                                            .onFailure { localSnackTrigger = it.localizedMessage ?: "Gagal mengganti slide." }
                                    }
                                },
                                onUpdateMyMedia = { cam, mic, hand, audioOnly ->
                                    coroutineScope.launch {
                                        classroomRepo.updateMyMediaState(room.id, currentUserId, senderDisplay, cam, mic, hand, audioOnly)
                                            .onFailure { localSnackTrigger = it.localizedMessage ?: "Gagal memperbarui status kamera/mic." }
                                    }
                                },
                                onModerateParticipant = { targetUid, mute, remove, lowerHand ->
                                    coroutineScope.launch {
                                        classroomRepo.moderateParticipant(room.id, targetUid, mute, remove, lowerHand)
                                            .onFailure { localSnackTrigger = it.localizedMessage ?: "Gagal memoderasi peserta." }
                                    }
                                },
                                onAssignPresenter = { targetUid, targetName ->
                                    coroutineScope.launch {
                                        classroomRepo.assignPresenter(room.id, targetUid, targetName)
                                            .onSuccess { localSnackTrigger = "$targetName kini memiliki hak presentasi slide." }
                                            .onFailure { localSnackTrigger = it.localizedMessage ?: "Gagal memberikan hak presentasi." }
                                    }
                                },
                                onToggleRoomLock = { lock ->
                                    coroutineScope.launch {
                                        classroomRepo.setRoomLockOrLive(room.id, isLocked = lock)
                                            .onSuccess { localSnackTrigger = if (lock) "Ruang dikunci untuk peserta baru." else "Kunci ruang dibuka." }
                                            .onFailure { localSnackTrigger = it.localizedMessage ?: "Gagal mengubah kunci ruang." }
                                    }
                                },
                                onEndRoom = {
                                    coroutineScope.launch {
                                        classroomRepo.endAndDeleteClassRoom(room.id)
                                            .onSuccess {
                                                localSnackTrigger = "Sesi diakhiri dan ruang otomatis dihapus dari mahasiswa."
                                                activeRoomId = null
                                            }
                                            .onFailure { localSnackTrigger = it.localizedMessage ?: "Gagal mengakhiri sesi." }
                                    }
                                },
                                onSendChat = { txt ->
                                    coroutineScope.launch {
                                        classroomRepo.sendRoomMessage(room.id, currentUserId, senderDisplay, userRole.firestoreRole, txt)
                                            .onFailure { localSnackTrigger = it.localizedMessage ?: "Gagal mengirim pesan." }
                                    }
                                },
                                onAddSlideComment = { slideNum, comment ->
                                    coroutineScope.launch {
                                        classroomRepo.addSlideComment(room.id, slideNum, currentUserId, senderDisplay, userRole.firestoreRole, comment)
                                            .onFailure { localSnackTrigger = it.localizedMessage ?: "Gagal mengirim komentar slide." }
                                    }
                                },
                                onToggleSlideCommentResolved = { commentId, resolved ->
                                    coroutineScope.launch {
                                        classroomRepo.toggleSlideCommentStatus(room.id, commentId, resolved)
                                    }
                                },
                                onNotify = { localSnackTrigger = it },
                                onExitRoom = { activeRoomId = null },
                                incomingRtcSignals = activeRtcSignals,
                                onSendRtcSignal = { toUid, type, sdp, cand, mid, idx ->
                                    coroutineScope.launch {
                                        classroomRepo.sendRtcSignal(room.id, currentUserId, toUid, type, sdp, cand, mid, idx)
                                    }
                                },
                                onConsumeRtcSignal = { sigId ->
                                    coroutineScope.launch {
                                        classroomRepo.deleteRtcSignal(room.id, sigId)
                                    }
                                }
                            )
                        } else if (showDosenPptGenerator && userRole.isDosenOrAdmin) {
                            val profile = (profileState as? UiState.Success)?.data
                            val ownerName = profile?.displayName?.ifBlank { authUser?.displayName.orEmpty() }.orEmpty().ifBlank { "Dosen" }
                            DosenSlideGeneratorScreen(
                                initialDeck = editingTeachingDeck,
                                isGenerating = false,
                                onGenerateWithAi = { cName, meet, topic, style ->
                                    runCatching {
                                        slideGenRepo.generateTeachingSlides(cName, meet, topic, style)
                                    }
                                },
                                onSaveDeck = { deckDraft, slidesList, note, launchLive ->
                                    coroutineScope.launch {
                                        val readyDeck = deckDraft.copy(
                                            ownerUid = deckDraft.ownerUid.ifBlank { currentUserId },
                                            ownerEmail = deckDraft.ownerEmail.ifBlank { userEmail },
                                            ownerName = deckDraft.ownerName.ifBlank { ownerName }
                                        )
                                        classroomRepo.saveTeachingDeck(readyDeck, slidesList, currentUserId, note)
                                            .onSuccess { savedId ->
                                                if (launchLive) {
                                                    classroomRepo.createClassRoom(
                                                        title = readyDeck.title,
                                                        courseName = readyDeck.courseName,
                                                        roomType = RoomType.KULIAH,
                                                        hostUid = currentUserId,
                                                        hostEmail = userEmail,
                                                        hostName = ownerName,
                                                        deckId = savedId,
                                                        deckTitle = readyDeck.title,
                                                        slides = slidesList
                                                    ).onSuccess { createdRoom ->
                                                        classroomRepo.joinClassRoom(createdRoom, currentUserId, ownerName, userEmail, userRole.firestoreRole)
                                                        showDosenPptGenerator = false
                                                        editingTeachingDeck = null
                                                        showClassroomHub = true
                                                        activeRoomId = createdRoom.id
                                                        localSnackTrigger = "Kelas langsung dibuka! Kode: ${createdRoom.roomCode}"
                                                    }.onFailure { err ->
                                                        localSnackTrigger = err.localizedMessage ?: "Deck tersimpan, namun gagal membuat ruang."
                                                    }
                                                } else {
                                                    showDosenPptGenerator = false
                                                    editingTeachingDeck = null
                                                    localSnackTrigger = "Bahan ajar tersimpan ke Bank Materi Pertemuan ${readyDeck.meetingNumber}."
                                                }
                                            }
                                            .onFailure { err ->
                                                localSnackTrigger = err.localizedMessage ?: "Gagal menyimpan bahan ajar."
                                            }
                                    }
                                },
                                onExportPptx = { title, course, slidesList ->
                                    coroutineScope.launch {
                                        runCatching {
                                            withContext(Dispatchers.IO) { SlideDeckExporter.exportPptx(context, title, course, slidesList) }
                                        }.onSuccess { file ->
                                            shareExportedFile(context, file, "application/vnd.openxmlformats-officedocument.presentationml.presentation")
                                        }.onFailure { localSnackTrigger = it.localizedMessage ?: "Gagal ekspor .pptx." }
                                    }
                                },
                                onExportPdf = { title, course, slidesList ->
                                    coroutineScope.launch {
                                        runCatching {
                                            withContext(Dispatchers.IO) { SlideDeckExporter.exportSlidesPdf(context, title, course, slidesList) }
                                        }.onSuccess { file ->
                                            shareExportedFile(context, file, "application/pdf")
                                        }.onFailure { localSnackTrigger = it.localizedMessage ?: "Gagal ekspor PDF slide." }
                                    }
                                },
                                onNotify = { localSnackTrigger = it },
                                onBack = {
                                    showDosenPptGenerator = false
                                    editingTeachingDeck = null
                                }
                            )
                        } else if (showStudentPptGenerator) {
                            StudentSlideGeneratorScreen(
                                docs = docs,
                                existingDeck = editingStudentDeck,
                                onGenerateFromDoc = { doc, purpose ->
                                    runCatching {
                                        val docSections = skripsiRepo.getSectionsOnce(currentUserId, doc.id)
                                        slideGenRepo.generateStudentSlides(doc, docSections, purpose)
                                    }
                                },
                                onSaveStudentDeck = { deckDraft, slidesList ->
                                    coroutineScope.launch {
                                        classroomRepo.saveStudentSlideDeck(currentUserId, deckDraft, slidesList)
                                            .onSuccess {
                                                showStudentPptGenerator = false
                                                editingStudentDeck = null
                                                localSnackTrigger = "Slide presentasi mahasiswa berhasil disimpan!"
                                            }
                                            .onFailure { err ->
                                                localSnackTrigger = err.localizedMessage ?: "Gagal menyimpan slide mahasiswa."
                                            }
                                    }
                                },
                                onExportPptx = { title, author, slidesList, theme ->
                                    coroutineScope.launch {
                                        runCatching {
                                            withContext(Dispatchers.IO) { SlideDeckExporter.exportPptx(context, title, author, slidesList, theme) }
                                        }.onSuccess { file ->
                                            shareExportedFile(context, file, "application/vnd.openxmlformats-officedocument.presentationml.presentation")
                                        }.onFailure { localSnackTrigger = it.localizedMessage ?: "Gagal ekspor .pptx." }
                                    }
                                },
                                onExportPdf = { title, author, slidesList, theme ->
                                    coroutineScope.launch {
                                        runCatching {
                                            withContext(Dispatchers.IO) { SlideDeckExporter.exportSlidesPdf(context, title, author, slidesList, theme) }
                                        }.onSuccess { file ->
                                            shareExportedFile(context, file, "application/pdf")
                                        }.onFailure { localSnackTrigger = it.localizedMessage ?: "Gagal ekspor PDF slide." }
                                    }
                                },
                                onNotify = { localSnackTrigger = it },
                                onBack = {
                                    showStudentPptGenerator = false
                                    editingStudentDeck = null
                                }
                            )
                        } else if (showClassroomHub) {
                            val profile = (profileState as? UiState.Success)?.data
                            val displayUser = profile?.displayName?.ifBlank { authUser?.displayName.orEmpty() }.orEmpty().ifBlank { userEmail.substringBefore("@").ifBlank { "Pengguna" } }
                            ClassroomHubScreen(
                                userRole = userRole,
                                currentUserId = currentUserId,
                                docs = docs,
                                initialTab = classroomHubInitialTab,
                                liveRooms = liveClassRooms,
                                myTeachingDecks = myTeachingDecks,
                                publishedTeachingDecks = publishedTeachingDecks,
                                studentDecks = studentDecks,
                                guidanceSubmissions = guidanceSubmissions,
                                inspectingDeckVersions = inspectingDeckVersions,
                                onLoadDeckVersions = { deckId -> inspectingVersionDeckId = deckId },
                                onOpenDosenPptGenerator = { deck ->
                                    if (userRole.isDosenOrAdmin) {
                                        editingTeachingDeck = deck
                                        showDosenPptGenerator = true
                                    } else {
                                        localSnackTrigger = "Fitur bahan ajar hanya untuk akun Dosen Terverifikasi."
                                    }
                                },
                                onOpenDosenRpsTemplate = {
                                    if (userRole.isDosenOrAdmin) {
                                        editingSetupDoc = com.example.data.model.AcademicTemplateCatalogHelper.enforceDefaults(
                                            com.example.data.model.AcademicTemplateCatalogHelper.RPS_OBE_DOSEN_TEMPLATE_ID,
                                            AcademicDocument(
                                                docType = DocumentType.SKRIPSI.name,
                                                authorName = displayUser,
                                                authorEmail = userEmail,
                                                lecturerName = displayUser
                                            ),
                                            fallbackEmail = userEmail
                                        )
                                        showClassroomHub = false
                                        setupModeDocType = DocumentType.SKRIPSI
                                    } else {
                                        localSnackTrigger = "Template RPS OBE hanya dapat digunakan oleh akun Dosen terverifikasi."
                                    }
                                },
                                onOpenStudentPptGenerator = { deck ->
                                    editingStudentDeck = deck
                                    showStudentPptGenerator = true
                                },
                                onCreateClassRoom = { title, course, type, deck, saver, extUrl ->
                                    coroutineScope.launch {
                                        classroomRepo.createClassRoom(
                                            title = title,
                                            courseName = course,
                                            roomType = type,
                                            hostUid = currentUserId,
                                            hostEmail = userEmail,
                                            hostName = displayUser,
                                            deckId = deck?.id.orEmpty(),
                                            deckTitle = deck?.title.orEmpty(),
                                            slides = deck?.parsedSlides.orEmpty(),
                                            dataSaverDefault = saver,
                                            externalCallUrl = extUrl
                                        ).onSuccess { room ->
                                            classroomRepo.joinClassRoom(room, currentUserId, displayUser, userEmail, userRole.firestoreRole)
                                            activeRoomId = room.id
                                            localSnackTrigger = "Ruang dibuka! Kode: ${room.roomCode}"
                                        }.onFailure { err ->
                                            localSnackTrigger = err.localizedMessage ?: "Gagal membuka ruang kelas."
                                        }
                                    }
                                },
                                onJoinRoom = { room ->
                                    coroutineScope.launch {
                                        classroomRepo.joinClassRoom(room, currentUserId, displayUser, userEmail, userRole.firestoreRole)
                                            .onSuccess { activeRoomId = room.id }
                                            .onFailure { err -> localSnackTrigger = err.localizedMessage ?: "Tidak dapat bergabung (ruang terkunci atau selesai)." }
                                    }
                                },
                                onJoinRoomByCode = { code ->
                                    coroutineScope.launch {
                                        classroomRepo.findClassRoomByCode(code)
                                            .onSuccess { found ->
                                                if (found == null) {
                                                    localSnackTrigger = "Kode ruang \"$code\" tidak ditemukan atau sesi sudah berakhir."
                                                } else {
                                                    classroomRepo.joinClassRoom(found, currentUserId, displayUser, userEmail, userRole.firestoreRole)
                                                        .onSuccess { activeRoomId = found.id }
                                                        .onFailure { err -> localSnackTrigger = err.localizedMessage ?: "Ruang tidak dapat dimasuki." }
                                                }
                                            }
                                            .onFailure { err -> localSnackTrigger = err.localizedMessage ?: "Gagal mencari kode ruang." }
                                    }
                                },
                                onEndAndDeleteRoom = { room ->
                                    coroutineScope.launch {
                                        classroomRepo.endAndDeleteClassRoom(room.id)
                                            .onSuccess {
                                                if (activeRoomId == room.id) activeRoomId = null
                                                localSnackTrigger = "Ruang \"${room.title}\" dihentikan & dihapus dari mahasiswa."
                                            }
                                            .onFailure { err -> localSnackTrigger = err.localizedMessage ?: "Gagal menghentikan ruang." }
                                    }
                                },
                                onResetAllRooms = {
                                    coroutineScope.launch {
                                        classroomRepo.resetAllClassRooms(currentUserId, userRole == UserRole.ADMIN)
                                            .onSuccess { count ->
                                                activeRoomId = null
                                                localSnackTrigger = if (count > 0) {
                                                    "$count ruang kuliah berhasil direset & dihapus."
                                                } else {
                                                    "Tidak ada ruang aktif yang perlu direset."
                                                }
                                            }
                                            .onFailure { err -> localSnackTrigger = err.localizedMessage ?: "Gagal mereset ruang kuliah." }
                                    }
                                },
                                onDeleteTeachingDeck = { id ->
                                    coroutineScope.launch {
                                        classroomRepo.deleteTeachingDeck(id)
                                            .onSuccess { localSnackTrigger = "Bahan ajar dihapus." }
                                            .onFailure { localSnackTrigger = it.localizedMessage ?: "Gagal menghapus bahan ajar." }
                                    }
                                },
                                onDeleteStudentDeck = { id ->
                                    coroutineScope.launch {
                                        classroomRepo.deleteStudentSlideDeck(currentUserId, id)
                                            .onSuccess { localSnackTrigger = "Slide mahasiswa dihapus." }
                                            .onFailure { localSnackTrigger = it.localizedMessage ?: "Gagal menghapus slide." }
                                    }
                                },
                                onExportPptx = { title, subtitle, slidesList ->
                                    coroutineScope.launch {
                                        runCatching {
                                            withContext(Dispatchers.IO) { SlideDeckExporter.exportPptx(context, title, subtitle, slidesList) }
                                        }.onSuccess { file ->
                                            shareExportedFile(context, file, "application/vnd.openxmlformats-officedocument.presentationml.presentation")
                                        }.onFailure { localSnackTrigger = it.localizedMessage ?: "Gagal ekspor .pptx." }
                                    }
                                },
                                onExportSlidePdf = { title, subtitle, slidesList ->
                                    coroutineScope.launch {
                                        runCatching {
                                            withContext(Dispatchers.IO) { SlideDeckExporter.exportSlidesPdf(context, title, subtitle, slidesList) }
                                        }.onSuccess { file ->
                                            shareExportedFile(context, file, "application/pdf")
                                        }.onFailure { localSnackTrigger = it.localizedMessage ?: "Gagal ekspor PDF slide." }
                                    }
                                },
                                onSubmitGuidance = { doc, dosenEmail, chapter, note ->
                                    coroutineScope.launch {
                                        classroomRepo.submitGuidance(
                                            studentUid = currentUserId,
                                            studentName = displayUser,
                                            studentEmail = userEmail,
                                            dosenEmail = dosenEmail,
                                            docId = doc.id,
                                            docTitle = doc.title,
                                            docType = doc.docType,
                                            targetChapter = chapter,
                                            studentNote = note
                                        ).onSuccess {
                                            localSnackTrigger = "Naskah dikirim ke antrean bimbingan Dosen."
                                        }.onFailure { err ->
                                            localSnackTrigger = err.localizedMessage ?: "Gagal mengajukan bimbingan."
                                        }
                                    }
                                },
                                onReviewGuidance = { subId, status, feedback ->
                                    coroutineScope.launch {
                                        classroomRepo.reviewGuidanceSubmission(
                                            submissionId = subId,
                                            status = status,
                                            feedback = feedback,
                                            reviewerUid = currentUserId,
                                            reviewerName = displayUser
                                        ).onSuccess {
                                            localSnackTrigger = "Status bimbingan diperbarui: ${status.label}."
                                        }.onFailure { err ->
                                            localSnackTrigger = err.localizedMessage ?: "Gagal menyimpan review bimbingan."
                                        }
                                    }
                                },
                                onNotify = { localSnackTrigger = it },
                                onBack = { showClassroomHub = false }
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
                                    onSignOut = handleSignOut,
                                    isAdmin = isAdmin,
                                    isFounder = isPrimaryOwnerAdmin,
                                    userRole = userRole,
                                    founderMessage = cloudFounderMessage?.takeIf { it.active }?.message.orEmpty(),
                                    hasAppUpdate = hasAppUpdate,
                                    latestVersionName = latestVersion?.versionName,
                                    onOpenAppUpdate = { showUpdatePromptDialog = true },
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
                                    onOpenIazJournal = {
                                        if (isAdmin) {
                                            openElicitInIazMode = true
                                            openElicitInIazMakalahMode = false
                                            viewModel.resetElicitState()
                                            aiMode = SkripsiAiMode.AUTO_WRITER
                                            currentTab = TAB_AI
                                        } else {
                                            val bhTpl = libraryTemplates.firstOrNull {
                                                it.campusTemplate == BaitulHikmahJournalHelper.TEMPLATE_ID
                                            }
                                            if (bhTpl != null) {
                                                aiViewModel.selectLibraryTemplateForCopy(bhTpl)
                                            }
                                            aiMode = SkripsiAiMode.TEMPLATE_COPY
                                            currentTab = TAB_AI
                                            localSnackTrigger = "Salin artikelmu sendiri ke format Jurnal Baitul Hikmah di menu ini."
                                        }
                                    },
                                    onOpenIazMakalah = {
                                        showIazMakalahScreen = true
                                    },
                                    onOpenAiAssistant = {
                                        aiMode = SkripsiAiMode.CHAT
                                        currentTab = TAB_AI
                                    },
                                    onOpenTemplateLibrary = {
                                        studioSubTab = StudioSubTab.PERPUSTAKAAN
                                        currentTab = TAB_STUDIO
                                    },
                                    onOpenTemplateCopy = {
                                        aiMode = SkripsiAiMode.TEMPLATE_COPY
                                        currentTab = TAB_AI
                                    },
                                    onOpenLaporanPenelitian = {
                                        val profile = (profileState as? UiState.Success)?.data
                                        editingSetupDoc = LaporanPenelitianHelper.enforceDefaults(
                                            AcademicDocument(
                                                docType = DocumentType.SKRIPSI.name,
                                                authorName = profile?.displayName.orEmpty(),
                                                authorEmail = userEmail,
                                                nim = profile?.nim.orEmpty(),
                                                studyProgram = profile?.studyProgram.orEmpty().ifBlank { LaporanPenelitianHelper.DEFAULT_PRODI },
                                                campusName = profile?.university.orEmpty().ifBlank { LaporanPenelitianHelper.DEFAULT_INSTITUTION }
                                            ),
                                            fallbackEmail = userEmail
                                        )
                                        setupModeDocType = DocumentType.SKRIPSI
                                    },
                                    onOpenClassroomHub = {
                                        classroomHubInitialTab = ClassroomTab.RUANG
                                        showClassroomHub = true
                                    },
                                    onOpenClassroomHubTab = { tab ->
                                        classroomHubInitialTab = tab
                                        showClassroomHub = true
                                    },
                                    onOpenDosenPpt = {
                                        if (userRole.isDosenOrAdmin) {
                                            editingTeachingDeck = null
                                            showDosenPptGenerator = true
                                        } else {
                                            localSnackTrigger = "Generator Bahan Ajar hanya tersedia untuk akun Dosen terverifikasi."
                                        }
                                    },
                                    onOpenDosenRpsTemplate = {
                                        if (userRole.isDosenOrAdmin) {
                                            val profile = (profileState as? UiState.Success)?.data
                                            val displayUser = profile?.displayName?.ifBlank { authUser?.displayName.orEmpty() }.orEmpty()
                                            editingSetupDoc = com.example.data.model.AcademicTemplateCatalogHelper.enforceDefaults(
                                                com.example.data.model.AcademicTemplateCatalogHelper.RPS_OBE_DOSEN_TEMPLATE_ID,
                                                AcademicDocument(
                                                    docType = DocumentType.SKRIPSI.name,
                                                    authorName = displayUser,
                                                    authorEmail = userEmail,
                                                    lecturerName = displayUser
                                                ),
                                                fallbackEmail = userEmail
                                            )
                                            setupModeDocType = DocumentType.SKRIPSI
                                        } else {
                                            localSnackTrigger = "Template RPS OBE hanya tersedia untuk akun Dosen terverifikasi."
                                        }
                                    },
                                    onOpenMandatoryIazTemplate = { templateId ->
                                        val isRestrictedRps = com.example.data.model.AcademicTemplateCatalogHelper.isDosenOnlyTemplateId(templateId)
                                        if (isRestrictedRps && !userRole.isDosenOrAdmin) {
                                            localSnackTrigger = "Template RPS OBE hanya dapat digunakan oleh akun Dosen terverifikasi."
                                        } else {
                                            val profile = (profileState as? UiState.Success)?.data
                                            val displayUser = profile?.displayName?.ifBlank { authUser?.displayName.orEmpty() }.orEmpty()
                                            editingSetupDoc = com.example.data.model.AcademicTemplateCatalogHelper.enforceDefaults(
                                                templateId,
                                                AcademicDocument(
                                                    docType = DocumentType.SKRIPSI.name,
                                                    authorName = displayUser,
                                                    authorEmail = userEmail,
                                                    nim = profile?.nim.orEmpty(),
                                                    lecturerName = if (isRestrictedRps) displayUser else ""
                                                ),
                                                fallbackEmail = userEmail
                                            )
                                            setupModeDocType = DocumentType.SKRIPSI
                                        }
                                    },
                                    onAutoWriteMandatoryIazTemplate = { templateId ->
                                        val isRestrictedRps = com.example.data.model.AcademicTemplateCatalogHelper.isDosenOnlyTemplateId(templateId)
                                        when {
                                            !canAccessAiWriter -> {
                                                localSnackTrigger = "Fitur tulis otomatis Deo AI khusus Dosen, Founder, & Admin."
                                            }
                                            isRestrictedRps && !userRole.isDosenOrAdmin -> {
                                                localSnackTrigger = "Template RPS OBE hanya dapat digunakan oleh akun Dosen terverifikasi."
                                            }
                                            else -> {
                                                openElicitInIazMode = false
                                                openElicitInIazMakalahMode = false
                                                openElicitTemplateId = templateId
                                                viewModel.resetElicitState()
                                                aiMode = SkripsiAiMode.AUTO_WRITER
                                                currentTab = TAB_AI
                                            }
                                        }
                                    },
                                    onOpenStudentPpt = {
                                        editingStudentDeck = null
                                        showStudentPptGenerator = true
                                    },
                                    onOpenCrossPlatformPortal = { showCrossPlatformPortalDialog = true },
                                    liveRoomsCount = liveClassRooms.count { it.isLive },
                                    activeLiveRoomTitle = liveClassRooms.firstOrNull { it.isLive }?.title.orEmpty(),
                                    myTeachingDecks = myTeachingDecks,
                                    pendingGuidanceCount = guidanceSubmissions.count { it.parsedStatus == GuidanceStatus.MENUNGGU },
                                    wordUsage = wordUsage,
                                    isUnlimitedWordQuota = isUnlimitedAiForUser,
                                    adminAiProgressNote = adminAiProgressNote,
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
                                    onAssistSection = { d, s, instr ->
                                        if (canAccessAiWriter) {
                                            viewModel.assistActiveSection(d, s, instr)
                                        } else {
                                            localSnackTrigger = "Penulisan otomatis dengan Deo AI khusus Dosen, Founder, & Admin."
                                        }
                                    },
                                    onAutoDraftAll = { d, secs ->
                                        if (canAccessAiWriter) {
                                            viewModel.autoDraftWholeDocument(d, secs)
                                        } else {
                                            localSnackTrigger = "Penulisan otomatis dengan Deo AI khusus Dosen, Founder, & Admin."
                                        }
                                    },
                                    onOpenSettings = { editingSetupDoc = activeDoc },
                                    onOpenExportPreview = { currentTab = TAB_EXPORT },
                                    onGoDashboard = { currentTab = TAB_HOME },
                                    wordUsage = wordUsage,
                                    isUnlimitedWordQuota = isUnlimitedAiForUser,
                                    canUseAiWriter = canAccessAiWriter
                                )
                                TAB_AI -> {
                                    val profile = (profileState as? UiState.Success)?.data
                                    val effectiveAiMode = if (!canAccessAiWriter && aiMode == SkripsiAiMode.AUTO_WRITER) {
                                        SkripsiAiMode.CHAT
                                    } else aiMode
                                    SkripsiAiScreen(
                                        conversations = aiConversations,
                                        activeChatId = aiActiveChatId,
                                        messages = aiMessages,
                                        streamState = aiStreamState,
                                        attachments = aiAttachments,
                                        useWebSearch = aiUseWebSearch,
                                        pinnedTemplate = aiPinnedTemplate,
                                        activeDoc = activeDoc,
                                        aiMode = effectiveAiMode,
                                        canUseAutoWriter = canAccessAiWriter,
                                        onSelectAiMode = { mode ->
                                            if (!canAccessAiWriter && mode == SkripsiAiMode.AUTO_WRITER) {
                                                aiMode = SkripsiAiMode.CHAT
                                                localSnackTrigger = "Fitur tulis otomatis Deo AI khusus Dosen, Founder, & Admin."
                                            } else {
                                                aiMode = mode
                                                if (mode == SkripsiAiMode.CHAT) {
                                                    openElicitInIazMode = false
                                                    openElicitInIazMakalahMode = false
                                                    openElicitTemplateId = null
                                                }
                                            }
                                        },
                                        isAutoWriterReportOpen = canAccessAiWriter && elicitState.showReportViewer,
                                        autoWriterContent = {
                                            ElicitAutoWriterScreen(
                                                state = elicitState,
                                                wordUsage = wordUsage,
                                                isUnlimitedWordQuota = isUnlimitedAiForUser,
                                                defaultIazJournalMode = openElicitInIazMode,
                                                defaultIazMakalahMode = openElicitInIazMakalahMode,
                                                preselectedTemplateId = openElicitTemplateId,
                                                isDosenOrAdmin = userRole.isDosenOrAdmin,
                                                defaultCampus = when {
                                                    openElicitTemplateId == com.example.data.model.AcademicTemplateCatalogHelper.RPS_OBE_DOSEN_TEMPLATE_ID ->
                                                        com.example.data.model.AcademicTemplateCatalogHelper.INSTITUTION_IKHAS
                                                    !openElicitTemplateId.isNullOrBlank() &&
                                                        com.example.data.model.AcademicTemplateCatalogHelper.isInstitutionalCatalogId(openElicitTemplateId!!) ->
                                                        com.example.data.model.AcademicTemplateCatalogHelper.INSTITUTION_STIS_IAZ
                                                    openElicitInIazMode -> com.example.data.model.BaitulHikmahJournalHelper.AFFILIATION_DEFAULT
                                                    openElicitInIazMakalahMode -> com.example.data.model.IazMakalahHelper.AFFILIATION_DEFAULT
                                                    else -> profile?.university.orEmpty()
                                                },
                                                onSendPrompt = { prompt, type, style, src, count, campus, reviewFirst, journalTemplateId, includeKataPengantar, citationMode ->
                                                    if (!canAccessAiWriter) {
                                                        localSnackTrigger = "Fitur tulis otomatis Deo AI khusus Dosen, Founder, & Admin."
                                                        return@ElicitAutoWriterScreen
                                                    }
                                                    viewModel.handleElicitPrompt(
                                                        rawPrompt = prompt,
                                                        fallbackDocType = type,
                                                        citationStyle = style,
                                                        sourceFilter = src,
                                                        targetCount = count,
                                                        campusName = campus,
                                                        reviewFirst = reviewFirst,
                                                        journalTemplateId = journalTemplateId,
                                                        includeKataPengantar = includeKataPengantar,
                                                        citationMode = citationMode,
                                                        isDosenOrAdmin = userRole.isDosenOrAdmin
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
                                                    currentTab = TAB_EDITOR
                                                },
                                                onNotify = { localSnackTrigger = it },
                                                onBack = {
                                                    aiMode = SkripsiAiMode.CHAT
                                                    openElicitInIazMode = false
                                                    openElicitInIazMakalahMode = false
                                                },
                                                embeddedInSkripsiAi = true
                                            )
                                        },
                                        templateCopyContent = {
                                            com.example.ui.TemplateCopyPanel(
                                                state = aiTemplateCopyState,
                                                libraryTemplates = libraryTemplates,
                                                onPickTemplateFile = { uri ->
                                                    aiViewModel.pickTemplateFileForCopy(context, uri) { localSnackTrigger = it }
                                                },
                                                onSelectLibraryTemplate = { tpl ->
                                                    aiViewModel.selectLibraryTemplateForCopy(tpl)
                                                },
                                                onClearTemplate = { aiViewModel.clearTemplateForCopy() },
                                                onPickArticleFile = { uri ->
                                                    aiViewModel.pickArticleFileForCopy(context, uri) { localSnackTrigger = it }
                                                },
                                                onClearArticleFile = { aiViewModel.clearArticleForCopy() },
                                                onPastedArticleChange = { aiViewModel.updatePastedArticleForCopy(it) },
                                                onExtraInstructionsChange = { aiViewModel.updateExtraInstructionsForCopy(it) },
                                                onRunTemplateCopy = { aiViewModel.runTemplateCopy() },
                                                onClearResult = { aiViewModel.clearTemplateCopyResult() },
                                                onSaveAndOpenInEditor = { mapped, tplName ->
                                                    viewModel.createDocumentWithMappedSections(
                                                        result = mapped,
                                                        templateName = tplName,
                                                        context = context,
                                                        templateBytes = aiTemplateCopyState.templateBundle?.rawBytes
                                                    ) {
                                                        aiViewModel.clearTemplateCopyResult()
                                                        currentTab = TAB_EDITOR
                                                    }
                                                },
                                                onNotify = { localSnackTrigger = it },
                                                isDosenOrAdmin = userRole.isDosenOrAdmin
                                            )
                                        },
                                        onSelectConversation = { aiViewModel.selectConversation(it) },
                                        onNewConversation = { aiViewModel.startNewConversation() },
                                        onRenameConversation = { id, newTitle ->
                                            aiViewModel.renameConversation(id, newTitle) { localSnackTrigger = it }
                                        },
                                        onDeleteConversation = { id ->
                                            aiViewModel.deleteConversation(id) { localSnackTrigger = it }
                                        },
                                        onToggleWebSearch = { aiViewModel.setUseWebSearch(it) },
                                        onAttachDocument = { uri ->
                                            aiViewModel.addAttachmentFromUri(context, uri, isImage = false) { localSnackTrigger = it }
                                        },
                                        onAttachImage = { uri ->
                                            aiViewModel.addAttachmentFromUri(context, uri, isImage = true) { localSnackTrigger = it }
                                        },
                                        onRemoveAttachment = { aiViewModel.removeAttachment(it) },
                                        onClearPinnedTemplate = { aiViewModel.clearPinnedTemplate() },
                                        onSendMessage = { aiViewModel.sendMessage(it) },
                                        onStopGeneration = { aiViewModel.stopGeneration() },
                                        onEditUserMessage = { msg, txt -> aiViewModel.editUserMessageAndResend(msg, txt) },
                                        onRegenerateAnswer = { msg -> aiViewModel.regenerateAnswer(msg) },
                                        onAppendToEditor = { textToInsert ->
                                            val doc = activeDoc
                                            val targetSection = sections.firstOrNull { it.id == selectedSectionId } ?: sections.firstOrNull()
                                            if (doc != null && targetSection != null) {
                                                val merged = if (targetSection.content.isBlank()) textToInsert else "${targetSection.content.trimEnd()}\n\n$textToInsert"
                                                viewModel.saveSection(doc.id, targetSection.id, merged, targetSection.completed)
                                                currentTab = TAB_EDITOR
                                                localSnackTrigger = "Ditambahkan ke bagian \"${targetSection.sectionTitle}\"."
                                            } else {
                                                localSnackTrigger = "Belum ada dokumen aktif. Pilih opsi buat draf baru."
                                            }
                                        },
                                        onCreateNewDocFromAi = { textToInsert ->
                                            val newDoc = AcademicDocument(
                                                docType = DocumentType.MAKALAH.name,
                                                title = textToInsert.lines().firstOrNull { it.isNotBlank() }?.removePrefix("#")?.trim()?.take(70).orEmpty().ifBlank { "Draf dari Deo AI" },
                                                authorName = profile?.displayName.orEmpty(),
                                                campusName = profile?.university.orEmpty(),
                                                studyProgram = profile?.studyProgram.orEmpty(),
                                                nim = profile?.nim.orEmpty()
                                            )
                                            viewModel.createDocumentWithInitialText(newDoc, textToInsert) {
                                                currentTab = TAB_EDITOR
                                            }
                                        },
                                        onNotify = { localSnackTrigger = it },
                                        userDisplayName = profile?.displayName.orEmpty()
                                    )
                                }
                                TAB_STUDIO -> StudioScreen(
                                    activeDoc = activeDoc,
                                    initialSubTab = studioSubTab,
                                    libraryTemplates = libraryTemplates,
                                    myReportsCount = myReports.size,
                                    searchResults = searchResults,
                                    isSearching = isSearching,
                                    searchError = searchError,
                                    references = references,
                                    auditState = auditState,
                                    paraphraseState = paraphraseState,
                                    diagramSpec = diagramSpec,
                                    savedDiagrams = diagrams,
                                    isGeneratingDiagram = isGeneratingDiagram,
                                    onUseTemplate = { tpl ->
                                        val isRestrictedRps = tpl.isDosenOnly ||
                                            com.example.data.model.AcademicTemplateCatalogHelper.isDosenOnlyTemplateId(tpl.campusTemplate)
                                        when {
                                            isRestrictedRps && !userRole.isDosenOrAdmin -> {
                                                localSnackTrigger = "Template RPS OBE hanya dapat digunakan oleh akun Dosen terverifikasi."
                                            }
                                            IazMakalahHelper.isIazMakalahTemplateId(tpl.campusTemplate) -> {
                                                showIazMakalahScreen = true
                                            }
                                            LaporanPenelitianHelper.isLaporanTemplateId(tpl.campusTemplate) -> {
                                                val profile = (profileState as? UiState.Success)?.data
                                                editingSetupDoc = LaporanPenelitianHelper.enforceDefaults(
                                                    tpl.toPrefilledDocument().copy(
                                                        authorName = profile?.displayName.orEmpty(),
                                                        authorEmail = userEmail,
                                                        nim = profile?.nim.orEmpty(),
                                                        studyProgram = profile?.studyProgram.orEmpty().ifBlank { LaporanPenelitianHelper.DEFAULT_PRODI },
                                                        campusName = profile?.university.orEmpty().ifBlank { LaporanPenelitianHelper.DEFAULT_INSTITUTION }
                                                    ),
                                                    fallbackEmail = userEmail
                                                )
                                                setupModeDocType = DocumentType.SKRIPSI
                                            }
                                            com.example.data.model.AcademicTemplateCatalogHelper.isInstitutionalCatalogId(tpl.campusTemplate) -> {
                                                val profile = (profileState as? UiState.Success)?.data
                                                editingSetupDoc = com.example.data.model.AcademicTemplateCatalogHelper.enforceDefaults(
                                                    tpl.campusTemplate,
                                                    tpl.toPrefilledDocument().copy(
                                                        authorName = profile?.displayName.orEmpty(),
                                                        authorEmail = userEmail,
                                                        nim = profile?.nim.orEmpty(),
                                                        lecturerName = if (isRestrictedRps) profile?.displayName.orEmpty() else ""
                                                    ),
                                                    fallbackEmail = userEmail
                                                )
                                                setupModeDocType = tpl.parsedDocType
                                            }
                                            tpl.campusTemplate == BaitulHikmahJournalHelper.TEMPLATE_ID -> {
                                                if (canAccessAiWriter) {
                                                    openElicitInIazMode = true
                                                    openElicitInIazMakalahMode = false
                                                    viewModel.resetElicitState()
                                                    aiMode = SkripsiAiMode.AUTO_WRITER
                                                    currentTab = TAB_AI
                                                } else {
                                                    aiViewModel.selectLibraryTemplateForCopy(tpl)
                                                    aiMode = SkripsiAiMode.TEMPLATE_COPY
                                                    currentTab = TAB_AI
                                                    localSnackTrigger = "Salin artikelmu sendiri ke format Jurnal Baitul Hikmah di menu ini."
                                                }
                                            }
                                            else -> {
                                                editingSetupDoc = tpl.toPrefilledDocument()
                                                setupModeDocType = tpl.parsedDocType
                                            }
                                        }
                                    },
                                    onAskAiAboutTemplate = { tpl ->
                                        aiViewModel.pinTemplateAndAsk(
                                            template = tpl,
                                            starterPrompt = "Jelaskan secara singkat ketentuan format, struktur bagian, dan tips menulis menggunakan template \"${tpl.name}\"."
                                        )
                                        aiMode = SkripsiAiMode.CHAT
                                        currentTab = TAB_AI
                                    },
                                    onOpenReportHub = { target ->
                                        reportTargetTemplate = target
                                        showReportScreen = true
                                    },
                                    onSearch = { q, f -> viewModel.searchAcademicPapers(q, f) },
                                    onSaveSearchResult = { dId, item -> viewModel.saveSearchResultToDoc(dId, item) },
                                    onAddManualRef = { dId, t, a, y, j, doi, p, c ->
                                        viewModel.addManualReference(dId, t, a, y, j, doi, p, c)
                                    },
                                    onDeleteRef = { dId, rId -> viewModel.deleteReference(dId, rId) },
                                    onUpdateCitationPrefs = { viewModel.updateDocumentMetadata(it) },
                                    onAuditBibliography = { viewModel.auditBibliography(it) },
                                    onParaphrase = { txt, mode -> viewModel.paraphraseText(txt, mode) },
                                    onGenerateDiagram = { dId, topic, type -> viewModel.generateDiagram(dId, topic, type) },
                                    onShareSvg = { title, svg ->
                                        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                                        val safe = title.replace(Regex("[^a-zA-Z0-9_\\-]+"), "_").take(30).ifBlank { "diagram" }
                                        val svgFile = File(dir, "$safe.svg")
                                        svgFile.writeText(svg, Charsets.UTF_8)
                                        shareExportedFile(context, svgFile, "image/svg+xml")
                                    },
                                    onNotify = { localSnackTrigger = it },
                                    isDosenOrAdmin = userRole.isDosenOrAdmin,
                                    onAutoWriteTemplateWithAi = { tpl ->
                                        val isRestrictedRps = tpl.isDosenOnly ||
                                            com.example.data.model.AcademicTemplateCatalogHelper.isDosenOnlyTemplateId(tpl.campusTemplate)
                                        when {
                                            !canAccessAiWriter -> {
                                                localSnackTrigger = "Fitur tulis otomatis Deo AI khusus Dosen, Founder, & Admin."
                                            }
                                            isRestrictedRps && !userRole.isDosenOrAdmin -> {
                                                localSnackTrigger = "Template RPS OBE hanya dapat digunakan oleh akun Dosen terverifikasi."
                                            }
                                            com.example.data.model.AcademicTemplateCatalogHelper.isInstitutionalCatalogId(tpl.campusTemplate) -> {
                                                openElicitInIazMode = false
                                                openElicitInIazMakalahMode = false
                                                openElicitTemplateId = tpl.campusTemplate
                                                viewModel.resetElicitState()
                                                aiMode = SkripsiAiMode.AUTO_WRITER
                                                currentTab = TAB_AI
                                            }
                                            IazMakalahHelper.isIazMakalahTemplateId(tpl.campusTemplate) -> {
                                                showIazMakalahScreen = true
                                            }
                                            tpl.campusTemplate == BaitulHikmahJournalHelper.TEMPLATE_ID -> {
                                                openElicitInIazMode = true
                                                openElicitInIazMakalahMode = false
                                                openElicitTemplateId = null
                                                viewModel.resetElicitState()
                                                aiMode = SkripsiAiMode.AUTO_WRITER
                                                currentTab = TAB_AI
                                            }
                                            else -> {
                                                openElicitInIazMode = false
                                                openElicitInIazMakalahMode = false
                                                openElicitTemplateId = null
                                                viewModel.resetElicitState()
                                                aiMode = SkripsiAiMode.AUTO_WRITER
                                                currentTab = TAB_AI
                                            }
                                        }
                                    }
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

                            if (!isExpandedWidth && !isFullScreenReportViewer && !isClassroomFocusActive) {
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

        val currentJumpscare = activeJumpscareOverlay
        if (currentJumpscare != null) {
            com.example.ui.JumpscareOverlay(
                config = currentJumpscare,
                jumpscareRepo = jumpscareRepo,
                onDismiss = { activeJumpscareOverlay = null }
            )
        }
    }

    if (showCrossPlatformPortalDialog) {
        val portalUrl = "https://subhandeomukti.github.io/Skripsiku-new/"
        val liveWebAppUrl = "https://subhandeomukti.github.io/Skripsiku-new/ruang-kuliah.html"
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showCrossPlatformPortalDialog = false },
            title = { Text("Akses di iPhone, Laptop & PC") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "File .apk hanya dapat dipasang langsung di Android. Untuk pengguna iPhone (Safari), iPad, Laptop Windows/Mac, dan Komputer Desktop, gunakan Portal Web App (PWA) resmi ${BuildConfig.APP_DISPLAY_NAME} — dapat diinstal ke layar utama tanpa Play Store dan sinkron langsung dengan Ruang Kuliah.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Portal Unduh & Panduan:\n$portalUrl\n\nWeb App Ruang Kuliah:\n$liveWebAppUrl",
                        style = MaterialTheme.typography.labelSmall,
                        color = com.example.ui.theme.AccentCobalt
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        showCrossPlatformPortalDialog = false
                        runCatching {
                            context.startActivity(
                                android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse(portalUrl)
                                )
                            )
                        }
                    }
                ) { Text("Buka Portal Web") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        val cb = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                        cb?.setPrimaryClip(android.content.ClipData.newPlainText("Portal ${BuildConfig.APP_DISPLAY_NAME}", portalUrl))
                        showCrossPlatformPortalDialog = false
                        localSnackTrigger = "Tautan Portal Web (iPhone/Laptop/Android) disalin."
                    }
                ) { Text("Salin Link") }
            }
        )
    }
}
