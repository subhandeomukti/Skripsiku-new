package com.aistudio.skripsiku.admin.ui

import android.content.Context
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.skripsiku.admin.BuildConfig
import com.aistudio.skripsiku.admin.data.AdminAuthHelper
import android.net.Uri
import com.aistudio.skripsiku.admin.data.AdminAuthState
import com.aistudio.skripsiku.admin.data.AdminConfig
import com.aistudio.skripsiku.admin.data.AdminJumpscareRepository
import com.aistudio.skripsiku.admin.data.AdminLoginLog
import com.aistudio.skripsiku.admin.data.AdminRecord
import com.aistudio.skripsiku.admin.data.AdminRepository
import com.aistudio.skripsiku.admin.data.AdminSelfUpdateManager
import com.aistudio.skripsiku.admin.data.AdminSelfUpdateUiState
import com.aistudio.skripsiku.admin.data.DevStagingConfig
import com.aistudio.skripsiku.admin.data.FounderMessageConfig
import com.aistudio.skripsiku.admin.data.JumpscareConfig
import com.aistudio.skripsiku.admin.data.LecturerRoleRecord
import com.aistudio.skripsiku.admin.data.LibraryTemplateRecord
import com.aistudio.skripsiku.admin.data.MaintenanceConfig
import com.aistudio.skripsiku.admin.data.RoleAuditLog
import com.aistudio.skripsiku.admin.data.TemplateReportRecord
import com.aistudio.skripsiku.admin.data.UpdateConfig
import com.aistudio.skripsiku.admin.data.UserActivityRecord
import com.aistudio.skripsiku.admin.data.UserDocSummary
import com.aistudio.skripsiku.admin.data.UserDocumentEntry
import com.aistudio.skripsiku.admin.data.UserDocumentFullContent
import com.aistudio.skripsiku.admin.export.AdminArticleExporter
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminDashboardUiState(
    val admins: List<AdminRecord> = emptyList(),
    val lecturers: List<LecturerRoleRecord> = emptyList(),
    val auditLogs: List<RoleAuditLog> = emptyList(),
    val userLogs: List<UserActivityRecord> = emptyList(),
    val inspectedUser: UserActivityRecord? = null,
    val inspectedDocs: List<UserDocSummary> = emptyList(),
    val loadingInspectedDocs: Boolean = false,
    val allUserDocuments: List<UserDocumentEntry> = emptyList(),
    val loadingAllUserDocuments: Boolean = false,
    val selectedDocEntry: UserDocumentEntry? = null,
    val selectedDocDetail: UserDocumentFullContent? = null,
    val loadingDocDetail: Boolean = false,
    val exportingDoc: Boolean = false,
    val adminLoginLogs: List<AdminLoginLog> = emptyList(),
    val reports: List<TemplateReportRecord> = emptyList(),
    val templates: List<LibraryTemplateRecord> = emptyList(),
    val maintenance: MaintenanceConfig = MaintenanceConfig(),
    val founderMessage: FounderMessageConfig = FounderMessageConfig(),
    val updateConfig: UpdateConfig = UpdateConfig(),
    val devStaging: DevStagingConfig = DevStagingConfig(),
    val jumpscare: JumpscareConfig = JumpscareConfig(),
    val isUploadingJumpscare: Boolean = false,
    val jumpscareUploadProgress: Float = 0f,
    val jumpscareUploadStatus: String = "",
    val isTriggeringJumpscare: Boolean = false,
    val activeJumpscareOverlay: JumpscareConfig? = null,
    val statusMessage: String? = null,
    val authErrorDetail: String? = null,
    val isBusy: Boolean = false
)

class AdminViewModel : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(AdminConfig.FIRESTORE_DB_ID)
    private val repo = AdminRepository(db)
    val jumpscareRepository = AdminJumpscareRepository(db)
    private val selfUpdateManager = AdminSelfUpdateManager()

    private val _authState = MutableStateFlow<AdminAuthState>(AdminAuthState.Loading)
    val authState: StateFlow<AdminAuthState> = _authState.asStateFlow()

    private val _uiState = MutableStateFlow(AdminDashboardUiState())
    val uiState: StateFlow<AdminDashboardUiState> = _uiState.asStateFlow()

    private val _selfUpdateState = MutableStateFlow(AdminSelfUpdateUiState())
    val selfUpdateState: StateFlow<AdminSelfUpdateUiState> = _selfUpdateState.asStateFlow()

    private var selfUpdateJob: Job? = null
    private var hasAutoCheckedUpdate = false
    private var lastRecordedLoginUid: String? = null
    private var hasLoadedAllDocsOnce = false

    private val streamJobs = mutableListOf<Job>()

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        if (user == null) {
            stopStreams()
            _authState.value = AdminAuthState.SignedOut
            return@AuthStateListener
        }
        val rawPhoto = user.photoUrl?.toString().orEmpty()
        val hiResPhoto = if (rawPhoto.contains("googleusercontent.com")) {
            rawPhoto.replace(Regex("=s\\d+-c"), "=s512-c")
        } else rawPhoto
        verifyAccess(
            uid = user.uid,
            email = user.email.orEmpty().trim().lowercase(),
            displayName = user.displayName.orEmpty(),
            photoUrl = hiResPhoto
        )
    }

    init {
        auth.addAuthStateListener(authListener)
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authListener)
        stopStreams()
        super.onCleared()
    }

    private fun verifyAccess(uid: String, email: String, displayName: String, photoUrl: String) {
        _authState.value = AdminAuthState.Loading
        viewModelScope.launch {
            val isFounder = email == AdminConfig.FOUNDER_EMAIL
            val allowed = isFounder || repo.isEmailCloudAdmin(email)
            if (allowed) {
                val safeDisplayName = displayName.ifBlank { email.substringBefore("@") }
                _authState.value = AdminAuthState.Authorized(
                    uid = uid,
                    email = email,
                    displayName = safeDisplayName,
                    isFounder = isFounder,
                    photoUrl = photoUrl
                )
                recordAdminLoginOnce(uid, email, safeDisplayName, isFounder)
                startStreams(isFounder)
            } else {
                stopStreams()
                lastRecordedLoginUid = null
                _authState.value = AdminAuthState.Unauthorized(email.ifBlank { "Akun tidak memiliki email" })
            }
        }
    }

    private fun recordAdminLoginOnce(uid: String, email: String, displayName: String, isFounder: Boolean) {
        if (uid.isBlank() || lastRecordedLoginUid == uid) return
        lastRecordedLoginUid = uid
        val deviceModel = listOf(Build.MANUFACTURER, Build.MODEL)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" ")
            .ifBlank { "Android" }
        val appVer = "v${BuildConfig.VERSION_NAME} (#${BuildConfig.VERSION_CODE})"
        viewModelScope.launch {
            repo.recordAdminLogin(
                uid = uid,
                email = email,
                displayName = displayName,
                isFounder = isFounder,
                deviceModel = deviceModel,
                appVersion = appVer
            )
        }
    }

    private fun startStreams(isFounder: Boolean) {
        stopStreams()
        streamJobs += viewModelScope.launch {
            repo.observeAdmins().collect { list -> _uiState.update { it.copy(admins = list) } }
        }
        streamJobs += viewModelScope.launch {
            repo.observeLecturers().collect { list -> _uiState.update { it.copy(lecturers = list) } }
        }
        streamJobs += viewModelScope.launch {
            repo.observeRoleAuditLogs().collect { list -> _uiState.update { it.copy(auditLogs = list) } }
        }
        streamJobs += viewModelScope.launch {
            repo.observeTemplateReports().collect { list -> _uiState.update { it.copy(reports = list) } }
        }
        streamJobs += viewModelScope.launch {
            repo.observeLibraryTemplates().collect { list -> _uiState.update { it.copy(templates = list) } }
        }
        streamJobs += viewModelScope.launch {
            repo.observeMaintenance().collect { cfg -> _uiState.update { it.copy(maintenance = cfg) } }
        }
        streamJobs += viewModelScope.launch {
            repo.observeUpdateConfig().collect { cfg -> _uiState.update { it.copy(updateConfig = cfg) } }
        }
        // Semua akun admin (Founder & Admin biasa) mendengarkan jumpscare khusus aplikasi admin.
        streamJobs += viewModelScope.launch {
            jumpscareRepository.observeJumpscareConfig().collect { cfg ->
                _uiState.update { it.copy(jumpscare = cfg) }
            }
        }
        if (isFounder) {
            streamJobs += viewModelScope.launch {
                repo.observeUserLogs().collect { list ->
                    _uiState.update { it.copy(userLogs = list) }
                    if (list.isNotEmpty() && !hasLoadedAllDocsOnce) {
                        hasLoadedAllDocsOnce = true
                        refreshAllUserDocuments(silent = true)
                    }
                }
            }
            streamJobs += viewModelScope.launch {
                repo.observeAdminLoginLogs().collect { list ->
                    _uiState.update { it.copy(adminLoginLogs = list) }
                }
            }
            streamJobs += viewModelScope.launch {
                repo.observeDevStagingConfig().collect { cfg -> _uiState.update { it.copy(devStaging = cfg) } }
            }
            streamJobs += viewModelScope.launch {
                repo.observeFounderMessage().collect { cfg -> _uiState.update { it.copy(founderMessage = cfg) } }
            }
            refreshDevStagingSilently()
        }
    }

    private fun stopStreams() {
        streamJobs.forEach { it.cancel() }
        streamJobs.clear()
        hasLoadedAllDocsOnce = false
        _uiState.value = AdminDashboardUiState()
    }

    fun signIn(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessage = null, authErrorDetail = null) }
            val res = AdminAuthHelper.signInWithGoogle(context, auth)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    authErrorDetail = res.exceptionOrNull()?.localizedMessage,
                    statusMessage = res.exceptionOrNull()?.localizedMessage?.let { msg -> "Login gagal: $msg" }
                )
            }
        }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            AdminAuthHelper.signOut(context, auth)
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun showStatus(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    fun saveAdminRole(
        email: String,
        adminTier: String,
        aiAccessMode: String,
        requiredUsageHours: Long,
        note: String
    ) = performAction("Pengaturan peran & AI Admin $email disimpan.") { actor ->
        require(actor.isFounder) { "Hanya Founder yang dapat mengatur Admin." }
        repo.addOrUpdateAdmin(email, adminTier, aiAccessMode, requiredUsageHours, note, actor.uid, actor.email)
    }

    fun removeAdmin(email: String) = performAction("Admin $email dihapus.") { actor ->
        require(actor.isFounder) { "Hanya Founder yang dapat menghapus Admin." }
        repo.removeAdmin(email)
    }

    fun updateLecturer(email: String, name: String, inst: String, active: Boolean, reason: String) =
        performAction(if (active) "Dosen $email diaktifkan." else "Hak dosen $email dicabut.") { actor ->
            repo.setLecturerStatus(email, name, inst, active, reason, actor.uid, actor.email)
        }

    fun deleteRevokedLecturer(email: String) =
        performAction("Data dosen $email dihapus.") { _ ->
            repo.deleteRevokedLecturer(email)
        }

    fun deleteRoleAuditLog(logId: String) =
        performAction("Log audit dihapus.") { _ ->
            repo.deleteRoleAuditLog(logId)
        }

    fun clearRoleAuditLogs() {
        if (_authState.value !is AdminAuthState.Authorized) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = repo.clearAllRoleAuditLogs()
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = result.fold(
                        onSuccess = { count -> if (count > 0) "$count log audit RBAC dibersihkan." else "Log audit sudah kosong." },
                        onFailure = { err -> "Gagal: ${err.localizedMessage ?: "Tidak bisa membersihkan log."}" }
                    )
                )
            }
        }
    }

    fun resetUserQuota(user: UserActivityRecord) =
        performAction("Kuota AI ${user.email} direset ke 0.") { actor ->
            require(actor.isFounder) { "Hanya Founder yang dapat mereset kuota." }
            repo.resetUserAiQuota(user, actor.email)
        }

    fun deleteUserLog(userId: String) =
        performAction("Log pengguna dihapus.") { actor ->
            require(actor.isFounder) { "Hanya Founder yang dapat menghapus log." }
            repo.deleteUserLog(userId)
        }

    fun inspectUserDocuments(user: UserActivityRecord) {
        _uiState.update { it.copy(inspectedUser = user, inspectedDocs = emptyList(), loadingInspectedDocs = true) }
        viewModelScope.launch {
            val res = repo.loadUserDocuments(user.userId)
            _uiState.update {
                it.copy(
                    inspectedDocs = res.getOrDefault(emptyList()),
                    loadingInspectedDocs = false,
                    statusMessage = res.exceptionOrNull()?.localizedMessage?.let { m -> "Gagal memuat naskah: $m" }
                )
            }
        }
    }

    fun closeInspectedUser() {
        _uiState.update { it.copy(inspectedUser = null, inspectedDocs = emptyList()) }
    }

    fun refreshAllUserDocuments(silent: Boolean = false) {
        val actor = _authState.value as? AdminAuthState.Authorized ?: return
        if (!actor.isFounder) return
        val users = _uiState.value.userLogs
        if (users.isEmpty()) {
            _uiState.update {
                it.copy(
                    loadingAllUserDocuments = false,
                    allUserDocuments = emptyList(),
                    statusMessage = if (silent) it.statusMessage else "Belum ada pengguna tercatat untuk dimuat naskahnya."
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(loadingAllUserDocuments = true) }
            val res = repo.loadAllUsersDocuments(users)
            _uiState.update {
                it.copy(
                    loadingAllUserDocuments = false,
                    allUserDocuments = res.getOrDefault(it.allUserDocuments),
                    statusMessage = if (silent) {
                        it.statusMessage
                    } else {
                        res.fold(
                            onSuccess = { docs -> "Daftar artikel & jurnal diperbarui (${docs.size} naskah)." },
                            onFailure = { err -> "Gagal memuat naskah pengguna: ${err.localizedMessage ?: "Error"}" }
                        )
                    }
                )
            }
        }
    }

    fun openUserDocument(entry: UserDocumentEntry) {
        val actor = _authState.value as? AdminAuthState.Authorized ?: return
        if (!actor.isFounder) return
        _uiState.update {
            it.copy(
                selectedDocEntry = entry,
                selectedDocDetail = null,
                loadingDocDetail = true
            )
        }
        viewModelScope.launch {
            val res = repo.loadFullDocumentContent(entry)
            _uiState.update {
                it.copy(
                    loadingDocDetail = false,
                    selectedDocDetail = res.getOrNull(),
                    statusMessage = res.exceptionOrNull()?.localizedMessage?.let { m -> "Gagal membuka isi naskah: $m" }
                )
            }
        }
    }

    fun openUserDocSummary(user: UserActivityRecord, summary: UserDocSummary) {
        openUserDocument(
            UserDocumentEntry(
                userId = user.userId,
                ownerName = user.displayName.ifBlank { user.email },
                ownerEmail = user.email,
                docId = summary.id,
                docType = summary.docType,
                title = summary.title,
                wordCount = summary.wordCount,
                sectionCount = summary.sectionCount,
                completedSections = summary.completedSections
            )
        )
    }

    fun closeUserDocument() {
        _uiState.update {
            it.copy(
                selectedDocEntry = null,
                selectedDocDetail = null,
                loadingDocDetail = false,
                exportingDoc = false
            )
        }
    }

    fun exportOpenedDocument(context: Context, asPdf: Boolean) {
        val actor = _authState.value as? AdminAuthState.Authorized ?: return
        if (!actor.isFounder) return
        val detail = _uiState.value.selectedDocDetail ?: return
        if (_uiState.value.exportingDoc) return
        val appCtx = context.applicationContext
        viewModelScope.launch {
            _uiState.update { it.copy(exportingDoc = true) }
            val result = if (asPdf) {
                AdminArticleExporter.exportPdf(
                    context = appCtx,
                    topic = detail.entry.title.ifBlank { "Artikel Pengguna" },
                    markdownBody = detail.toMarkdownBody(),
                    bibliography = detail.toBibliographyMarkdown(),
                    styleLabel = detail.entry.docType.ifBlank { "DOKUMEN" },
                    refCount = detail.references.size
                )
            } else {
                AdminArticleExporter.exportDocx(
                    context = appCtx,
                    topic = detail.entry.title.ifBlank { "Artikel Pengguna" },
                    markdownBody = detail.toMarkdownBody(),
                    bibliography = detail.toBibliographyMarkdown(),
                    styleLabel = detail.entry.docType.ifBlank { "DOKUMEN" },
                    refCount = detail.references.size
                )
            }
            _uiState.update {
                it.copy(
                    exportingDoc = false,
                    statusMessage = result.fold(
                        onSuccess = { exported ->
                            AdminArticleExporter.openExportedFile(appCtx, exported)
                            "${exported.formatLabel} tersimpan: ${exported.fileName}"
                        },
                        onFailure = { err ->
                            "Gagal ekspor dokumen: ${err.localizedMessage ?: "Error"}"
                        }
                    )
                )
            }
        }
    }

    fun deleteAdminLoginLog(logId: String) =
        performAction("Log login admin dihapus.") { actor ->
            require(actor.isFounder) { "Hanya Founder yang dapat menghapus log login admin." }
            repo.deleteAdminLoginLog(logId)
        }

    fun clearAdminLoginLogs() {
        val actor = _authState.value as? AdminAuthState.Authorized ?: return
        if (!actor.isFounder) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = repo.clearAllAdminLoginLogs()
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = res.fold(
                        onSuccess = { count -> if (count > 0) "$count log login admin dibersihkan." else "Log login admin sudah kosong." },
                        onFailure = { err -> "Gagal membersihkan log: ${err.localizedMessage ?: "Error"}" }
                    )
                )
            }
        }
    }

    fun updateReportStatus(reportId: String, status: String, note: String) =
        performAction("Status laporan diperbarui: $status") {
            repo.updateReportStatus(reportId, status, note)
        }

    fun deleteTemplate(templateId: String) =
        performAction("Template cloud dihapus.") {
            repo.deleteLibraryTemplate(templateId)
        }

    fun saveMaintenance(enabled: Boolean, message: String) =
        performAction(if (enabled) "Mode pemeliharaan diaktifkan." else "Mode pemeliharaan dimatikan.") { actor ->
            require(actor.isFounder) { "Hanya Founder yang dapat mengubah pemeliharaan." }
            repo.saveMaintenance(enabled, message, actor.uid, actor.email)
        }

    fun saveFounderMessage(active: Boolean, message: String) =
        performAction(
            if (active && message.trim().isNotBlank()) {
                "Kata-kata Founder tayang di aplikasi utama."
            } else {
                "Kata-kata Founder disembunyikan."
            }
        ) { actor ->
            require(actor.isFounder) { "Hanya Founder yang dapat mengubah kata-kata Founder." }
            repo.saveFounderMessage(active, message, actor.uid, actor.email)
        }

    fun clearFounderMessage() =
        performAction("Kata-kata Founder dihapus dari aplikasi utama.") { actor ->
            require(actor.isFounder) { "Hanya Founder yang dapat menghapus kata-kata Founder." }
            repo.clearFounderMessage()
        }

    fun saveUpdateConfig(cfg: UpdateConfig) =
        performAction("Konfigurasi Update APK disimpan.") { actor ->
            require(actor.isFounder) { "Hanya Founder yang dapat mengubah konfigurasi update." }
            repo.saveUpdateConfig(cfg, actor.uid, actor.email)
        }

    fun broadcastUpdateAll() {
        val actor = _authState.value as? AdminAuthState.Authorized ?: return
        if (!actor.isFounder) {
            _uiState.update { it.copy(statusMessage = "Hanya Founder yang dapat menjalankan Update All.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val currentUrl = _uiState.value.updateConfig.updateUrl.ifBlank { AdminConfig.DEFAULT_VERSION_URL }
            val fetched = repo.fetchLatestMainAppRelease(currentUrl)
            if (fetched.isFailure) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "Gagal mengambil rilis APK utama: ${fetched.exceptionOrNull()?.localizedMessage ?: "Error"}"
                    )
                }
                return@launch
            }
            val latest = fetched.getOrThrow()
            val saved = repo.saveUpdateConfig(latest, actor.uid, actor.email)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = if (saved.isSuccess) {
                        "Update All aktif! KALAM v${latest.latestVersionName} (Build ${latest.latestVersionCode}) dikirim ke semua HP pengguna."
                    } else {
                        "Gagal menyebarkan update: ${saved.exceptionOrNull()?.localizedMessage ?: "Error"}"
                    }
                )
            }
        }
    }

    fun refreshDevStagingSilently() {
        val actor = _authState.value as? AdminAuthState.Authorized ?: return
        if (!actor.isFounder) return
        viewModelScope.launch {
            val currentCfg = _uiState.value.devStaging
            val fetched = repo.fetchLatestDevStagingRelease(currentCfg.devVersionUrl, currentCfg)
            if (fetched.isSuccess) {
                val latest = fetched.getOrThrow()
                val changed = !currentCfg.exists ||
                    latest.latestVersionCode != currentCfg.latestVersionCode ||
                    latest.sha256 != currentCfg.sha256 ||
                    latest.publishedAt != currentCfg.publishedAt
                _uiState.update { it.copy(devStaging = latest.copy(exists = true)) }
                if (changed) {
                    repo.saveDevStagingConfig(latest, actor.uid, actor.email)
                }
            }
        }
    }

    fun fetchDevStagingBuild() {
        val actor = _authState.value as? AdminAuthState.Authorized ?: return
        if (!actor.isFounder) {
            _uiState.update { it.copy(statusMessage = "Hanya Founder yang dapat mengakses Server Tes.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val currentCfg = _uiState.value.devStaging
            val fetched = repo.fetchLatestDevStagingRelease(currentCfg.devVersionUrl, currentCfg)
            if (fetched.isFailure) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = fetched.exceptionOrNull()?.localizedMessage ?: "Gagal cek build Server Tes."
                    )
                }
                return@launch
            }
            val latest = fetched.getOrThrow()
            val saved = repo.saveDevStagingConfig(latest, actor.uid, actor.email)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    devStaging = latest,
                    statusMessage = if (saved.isSuccess) {
                        "Build Server Tes v${latest.latestVersionName} (Build ${latest.latestVersionCode}) siap diuji."
                    } else {
                        "Build ditemukan tapi gagal simpan ke Firestore: ${saved.exceptionOrNull()?.localizedMessage ?: "Error"}"
                    }
                )
            }
        }
    }

    fun saveDevStagingConfig(cfg: DevStagingConfig) =
        performAction("Konfigurasi Server Tes Developer disimpan.") { actor ->
            require(actor.isFounder) { "Hanya Founder yang dapat mengatur Server Tes." }
            repo.saveDevStagingConfig(cfg, actor.uid, actor.email)
        }

    fun promoteStagingToProduction(cfg: DevStagingConfig) =
        performAction("Build Server Tes v${cfg.latestVersionName.removeSuffix("-dev")} dipromosikan ke Update All!") { actor ->
            require(actor.isFounder) { "Hanya Founder yang dapat mempromosikan rilis tes." }
            repo.promoteStagingToProduction(cfg, actor.uid, actor.email)
        }

    fun uploadJumpscareMedia(
        context: Context,
        uri: Uri,
        isVideo: Boolean,
        caption: String,
        durationSeconds: Int,
        playSound: Boolean,
        enableShake: Boolean
    ) {
        val actor = _authState.value as? AdminAuthState.Authorized ?: return
        if (!actor.isFounder) {
            _uiState.update { it.copy(statusMessage = "Hanya Founder yang dapat mengunggah video jumpscare admin.") }
            return
        }
        val appCtx = context.applicationContext
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isUploadingJumpscare = true,
                    jumpscareUploadProgress = 0.02f,
                    jumpscareUploadStatus = "Menyiapkan media…"
                )
            }
            val res = jumpscareRepository.uploadAndSaveMedia(
                context = appCtx,
                uri = uri,
                isVideo = isVideo,
                caption = caption,
                durationSeconds = durationSeconds,
                playSound = playSound,
                enableShake = enableShake,
                founderUid = actor.uid,
                founderEmail = actor.email,
                onProgress = { progress, text ->
                    _uiState.update {
                        it.copy(
                            jumpscareUploadProgress = progress,
                            jumpscareUploadStatus = text
                        )
                    }
                }
            )
            _uiState.update {
                it.copy(
                    isUploadingJumpscare = false,
                    jumpscareUploadStatus = "",
                    jumpscareUploadProgress = 0f,
                    statusMessage = res.fold(
                        onSuccess = {
                            if (isVideo) "Video jumpscare admin berhasil diupload!" else "Foto jumpscare admin berhasil diupload!"
                        },
                        onFailure = { err -> err.localizedMessage ?: "Gagal mengunggah media jumpscare admin." }
                    )
                )
            }
        }
    }

    fun triggerJumpscareNow(
        caption: String,
        durationSeconds: Int,
        playSound: Boolean,
        enableShake: Boolean
    ) {
        val actor = _authState.value as? AdminAuthState.Authorized ?: return
        if (!actor.isFounder) {
            _uiState.update { it.copy(statusMessage = "Hanya Founder yang dapat memicu jumpscare admin.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isTriggeringJumpscare = true) }
            val res = jumpscareRepository.triggerJumpscare(
                caption = caption,
                durationSeconds = durationSeconds,
                playSound = playSound,
                enableShake = enableShake,
                founderUid = actor.uid,
                founderEmail = actor.email
            )
            _uiState.update {
                it.copy(
                    isTriggeringJumpscare = false,
                    statusMessage = res.fold(
                        onSuccess = { nonce -> "Jumpscare Admin #$nonce dikirim ke akun admin lain!" },
                        onFailure = { err -> err.localizedMessage ?: "Gagal memicu jumpscare admin." }
                    )
                )
            }
        }
    }

    fun stopJumpscare() = performAction("Jumpscare admin dihentikan.") { actor ->
        require(actor.isFounder) { "Hanya Founder yang dapat menghentikan jumpscare admin." }
        jumpscareRepository.deactivateJumpscare(actor.uid, actor.email)
    }

    fun deleteJumpscareMedia() = performAction("Media jumpscare admin dihapus.") { actor ->
        require(actor.isFounder) { "Hanya Founder yang dapat menghapus media jumpscare admin." }
        jumpscareRepository.deleteJumpscareMedia(actor.uid, actor.email)
    }

    fun showJumpscareOverlay(cfg: JumpscareConfig) {
        _uiState.update { it.copy(activeJumpscareOverlay = cfg) }
    }

    fun dismissJumpscareOverlay() {
        _uiState.update { it.copy(activeJumpscareOverlay = null) }
    }

    private fun performAction(
        successMsg: String,
        block: suspend (AdminAuthState.Authorized) -> Result<Unit>
    ) {
        val actor = _authState.value as? AdminAuthState.Authorized ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = runCatching { block(actor).getOrThrow() }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = if (result.isSuccess) successMsg
                    else "Gagal: ${result.exceptionOrNull()?.localizedMessage ?: "Terjadi kesalahan"}"
                )
            }
        }
    }

    fun autoCheckSelfUpdateOnce(context: Context) {
        if (hasAutoCheckedUpdate) return
        hasAutoCheckedUpdate = true
        checkSelfUpdate(context.applicationContext, manual = false)
    }

    fun checkSelfUpdate(context: Context, manual: Boolean) {
        if (_selfUpdateState.value.isChecking || _selfUpdateState.value.isDownloading) return
        val appCtx = context.applicationContext
        viewModelScope.launch {
            _selfUpdateState.update {
                it.copy(
                    isChecking = true,
                    errorMessage = if (manual) null else it.errorMessage
                )
            }
            val result = selfUpdateManager.fetchLatestAdminVersion()
            result.fold(
                onSuccess = { remote ->
                    val hasNew = remote.isUpdateAvailable
                    val dismissedVc = selfUpdateManager.getDismissedVersionCode(appCtx)
                    val shouldShow = hasNew && (manual || remote.versionCode != dismissedVc)
                    _selfUpdateState.update {
                        it.copy(
                            isChecking = false,
                            availableUpdate = if (hasNew) remote else null,
                            showDialog = shouldShow,
                            errorMessage = null,
                            lastCheckedLabel = if (hasNew) {
                                "Tersedia v${remote.versionName} (Build #${remote.versionCode})"
                            } else {
                                "Sudah versi terbaru"
                            }
                        )
                    }
                    if (manual && !hasNew) {
                        _uiState.update { it.copy(statusMessage = "KALAM Admin sudah menggunakan versi terbaru.") }
                    }
                },
                onFailure = { err ->
                    _selfUpdateState.update {
                        it.copy(
                            isChecking = false,
                            lastCheckedLabel = if (manual) "Gagal memeriksa pembaruan" else it.lastCheckedLabel
                        )
                    }
                    if (manual) {
                        _uiState.update {
                            it.copy(statusMessage = err.localizedMessage ?: "Gagal memeriksa pembaruan KALAM Admin.")
                        }
                    }
                }
            )
        }
    }

    fun downloadAndInstallSelfUpdate(context: Context) {
        val remote = _selfUpdateState.value.availableUpdate ?: return
        if (_selfUpdateState.value.isDownloading) return
        val appCtx = context.applicationContext

        val ready = _selfUpdateState.value.readyApkFile
        if (ready != null && ready.exists() && ready.length() > 100_000L) {
            installReadySelfUpdate(appCtx)
            return
        }

        selfUpdateJob?.cancel()
        selfUpdateJob = viewModelScope.launch {
            _selfUpdateState.update {
                it.copy(
                    isDownloading = true,
                    downloadProgress = 0f,
                    downloadedBytes = 0L,
                    totalBytes = remote.sizeBytes,
                    errorMessage = null,
                    needsInstallPermission = false
                )
            }
            val result = selfUpdateManager.downloadAdminApk(
                context = appCtx,
                version = remote,
                onProgress = { ratio, downloaded, total ->
                    _selfUpdateState.update {
                        it.copy(
                            downloadProgress = ratio,
                            downloadedBytes = downloaded,
                            totalBytes = total
                        )
                    }
                }
            )
            result.fold(
                onSuccess = { apkFile ->
                    _selfUpdateState.update {
                        it.copy(
                            isDownloading = false,
                            downloadProgress = 1f,
                            readyApkFile = apkFile,
                            errorMessage = null
                        )
                    }
                    installReadySelfUpdate(appCtx)
                },
                onFailure = { err ->
                    _selfUpdateState.update {
                        it.copy(
                            isDownloading = false,
                            errorMessage = err.localizedMessage ?: "Gagal mengunduh pembaruan."
                        )
                    }
                }
            )
        }
    }

    fun installReadySelfUpdate(context: Context) {
        val apkFile = _selfUpdateState.value.readyApkFile ?: return
        if (!selfUpdateManager.canInstallPackages(context)) {
            _selfUpdateState.update {
                it.copy(
                    needsInstallPermission = true,
                    errorMessage = "Izinkan KALAM Admin memasang aplikasi dari sumber ini lalu ketuk Pasang Sekarang."
                )
            }
            return
        }
        val launchRes = selfUpdateManager.launchApkInstaller(context, apkFile)
        launchRes.fold(
            onSuccess = {
                _selfUpdateState.update { it.copy(needsInstallPermission = false, errorMessage = null) }
            },
            onFailure = { err ->
                _selfUpdateState.update {
                    it.copy(errorMessage = err.localizedMessage ?: "Gagal membuka pemasang APK.")
                }
            }
        )
    }

    fun openInstallPermissionSettings(context: Context) {
        selfUpdateManager.openInstallPermissionSettings(context)
    }

    fun dismissSelfUpdate(context: Context) {
        val current = _selfUpdateState.value.availableUpdate
        if (current != null && !_selfUpdateState.value.isDownloading) {
            selfUpdateManager.saveDismissedVersionCode(context.applicationContext, current.versionCode)
        }
        _selfUpdateState.update { it.copy(showDialog = false) }
    }

    fun reopenSelfUpdateDialog() {
        if (_selfUpdateState.value.availableUpdate != null) {
            _selfUpdateState.update { it.copy(showDialog = true) }
        }
    }

    fun openSelfUpdateBrowser(context: Context) {
        val url = _selfUpdateState.value.availableUpdate?.apkUrl ?: AdminSelfUpdateManager.ADMIN_FALLBACK_APK_URL
        selfUpdateManager.openBrowserFallback(context, url)
    }
}
