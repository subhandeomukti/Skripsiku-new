package com.aistudio.skripsiku.admin.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.skripsiku.admin.data.AdminAuthHelper
import com.aistudio.skripsiku.admin.data.AdminAuthState
import com.aistudio.skripsiku.admin.data.AdminConfig
import com.aistudio.skripsiku.admin.data.AdminRecord
import com.aistudio.skripsiku.admin.data.AdminRepository
import com.aistudio.skripsiku.admin.data.DevStagingConfig
import com.aistudio.skripsiku.admin.data.JumpscareConfig
import com.aistudio.skripsiku.admin.data.LecturerRoleRecord
import com.aistudio.skripsiku.admin.data.LibraryTemplateRecord
import com.aistudio.skripsiku.admin.data.MaintenanceConfig
import com.aistudio.skripsiku.admin.data.RoleAuditLog
import com.aistudio.skripsiku.admin.data.TemplateReportRecord
import com.aistudio.skripsiku.admin.data.UpdateConfig
import com.aistudio.skripsiku.admin.data.UserActivityRecord
import com.aistudio.skripsiku.admin.data.UserDocSummary
import com.aistudio.skripsiku.admin.data.WatchMessage
import com.aistudio.skripsiku.admin.data.WatchParticipant
import com.aistudio.skripsiku.admin.data.WatchRoomRecord
import com.aistudio.skripsiku.admin.data.WatchRoomRepository
import com.aistudio.skripsiku.admin.data.WatchRtcSignal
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
    val reports: List<TemplateReportRecord> = emptyList(),
    val templates: List<LibraryTemplateRecord> = emptyList(),
    val maintenance: MaintenanceConfig = MaintenanceConfig(),
    val updateConfig: UpdateConfig = UpdateConfig(),
    val devStaging: DevStagingConfig = DevStagingConfig(),
    val jumpscare: JumpscareConfig = JumpscareConfig(),
    val liveWatchRooms: List<WatchRoomRecord> = emptyList(),
    val activeWatchRoom: WatchRoomRecord? = null,
    val watchParticipants: List<WatchParticipant> = emptyList(),
    val watchMessages: List<WatchMessage> = emptyList(),
    val incomingWatchSignals: List<WatchRtcSignal> = emptyList(),
    val statusMessage: String? = null,
    val authErrorDetail: String? = null,
    val isBusy: Boolean = false
)

class AdminViewModel : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(AdminConfig.FIRESTORE_DB_ID)
    private val repo = AdminRepository(db)
    private val watchRepo = WatchRoomRepository(db)

    private val _authState = MutableStateFlow<AdminAuthState>(AdminAuthState.Loading)
    val authState: StateFlow<AdminAuthState> = _authState.asStateFlow()

    private val _uiState = MutableStateFlow(AdminDashboardUiState())
    val uiState: StateFlow<AdminDashboardUiState> = _uiState.asStateFlow()

    private val streamJobs = mutableListOf<Job>()
    private val activeRoomJobs = mutableListOf<Job>()

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        if (user == null) {
            stopStreams()
            _authState.value = AdminAuthState.SignedOut
            return@AuthStateListener
        }
        verifyAccess(user.uid, user.email.orEmpty().trim().lowercase(), user.displayName.orEmpty())
    }

    init {
        auth.addAuthStateListener(authListener)
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authListener)
        stopStreams()
        super.onCleared()
    }

    private fun verifyAccess(uid: String, email: String, displayName: String) {
        _authState.value = AdminAuthState.Loading
        viewModelScope.launch {
            val isFounder = email == AdminConfig.FOUNDER_EMAIL
            val allowed = isFounder || repo.isEmailCloudAdmin(email)
            if (allowed) {
                _authState.value = AdminAuthState.Authorized(
                    uid = uid,
                    email = email,
                    displayName = displayName.ifBlank { email.substringBefore("@") },
                    isFounder = isFounder
                )
                startStreams(isFounder)
            } else {
                stopStreams()
                _authState.value = AdminAuthState.Unauthorized(email.ifBlank { "Akun tidak memiliki email" })
            }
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
        streamJobs += viewModelScope.launch {
            watchRepo.observeLiveWatchRooms().collect { rooms ->
                _uiState.update { it.copy(liveWatchRooms = rooms) }
            }
        }
        if (isFounder) {
            streamJobs += viewModelScope.launch {
                repo.observeUserLogs().collect { list -> _uiState.update { it.copy(userLogs = list) } }
            }
            streamJobs += viewModelScope.launch {
                repo.observeJumpscare().collect { cfg -> _uiState.update { it.copy(jumpscare = cfg) } }
            }
            streamJobs += viewModelScope.launch {
                repo.observeDevStagingConfig().collect { cfg -> _uiState.update { it.copy(devStaging = cfg) } }
            }
        }
    }

    private fun stopActiveRoomStreams() {
        activeRoomJobs.forEach { it.cancel() }
        activeRoomJobs.clear()
        _uiState.update {
            it.copy(
                activeWatchRoom = null,
                watchParticipants = emptyList(),
                watchMessages = emptyList(),
                incomingWatchSignals = emptyList()
            )
        }
    }

    private fun observeRoomStreams(roomId: String, myUid: String) {
        stopActiveRoomStreams()
        activeRoomJobs += viewModelScope.launch {
            watchRepo.observeWatchRoom(roomId).collect { room ->
                if (room == null || !room.live) {
                    stopActiveRoomStreams()
                    _uiState.update { it.copy(statusMessage = "Ruang Nonton Bareng telah berakhir.") }
                } else {
                    _uiState.update { it.copy(activeWatchRoom = room) }
                }
            }
        }
        activeRoomJobs += viewModelScope.launch {
            watchRepo.observeParticipants(roomId).collect { list ->
                _uiState.update { it.copy(watchParticipants = list) }
            }
        }
        activeRoomJobs += viewModelScope.launch {
            watchRepo.observeMessages(roomId).collect { list ->
                _uiState.update { it.copy(watchMessages = list) }
            }
        }
        activeRoomJobs += viewModelScope.launch {
            watchRepo.observeIncomingSignals(roomId, myUid).collect { list ->
                _uiState.update { it.copy(incomingWatchSignals = list) }
            }
        }
    }

    private fun stopStreams() {
        stopActiveRoomStreams()
        streamJobs.forEach { it.cancel() }
        streamJobs.clear()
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
                        "Update All aktif! SkripsiKu v${latest.latestVersionName} (Build ${latest.latestVersionCode}) dikirim ke semua HP pengguna."
                    } else {
                        "Gagal menyebarkan update: ${saved.exceptionOrNull()?.localizedMessage ?: "Error"}"
                    }
                )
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

    fun setJumpscareActive(active: Boolean) =
        performAction(if (active) "Jumpscare dipicu." else "Jumpscare dihentikan.") { actor ->
            require(actor.isFounder) { "Hanya Founder yang dapat mengontrol jumpscare." }
            repo.setJumpscareActive(active, actor.uid, actor.email)
        }

    // --- Watch Party & Screen Share ---

    fun createWatchRoom(title: String, subtitle: String) {
        val actor = _authState.value as? AdminAuthState.Authorized ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = watchRepo.createWatchRoom(title, subtitle, actor)
            if (res.isSuccess) {
                val room = res.getOrThrow()
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        activeWatchRoom = room,
                        statusMessage = "Ruang ${room.roomCode} siap! Bagikan kode ke admin lain."
                    )
                }
                observeRoomStreams(room.id, actor.uid)
            } else {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "Gagal membuat ruang: ${res.exceptionOrNull()?.localizedMessage ?: "Error"}"
                    )
                }
            }
        }
    }

    fun joinWatchRoom(room: WatchRoomRecord) {
        val actor = _authState.value as? AdminAuthState.Authorized ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = watchRepo.joinWatchRoom(room, actor)
            if (res.isSuccess) {
                _uiState.update { it.copy(isBusy = false, activeWatchRoom = room) }
                observeRoomStreams(room.id, actor.uid)
            } else {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "Gagal masuk ruang: ${res.exceptionOrNull()?.localizedMessage ?: "Error"}"
                    )
                }
            }
        }
    }

    fun joinWatchRoomByCode(roomCode: String) {
        val actor = _authState.value as? AdminAuthState.Authorized ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = watchRepo.joinWatchRoomByCode(roomCode, actor)
            if (res.isSuccess) {
                val room = res.getOrThrow()
                _uiState.update { it.copy(isBusy = false, activeWatchRoom = room) }
                observeRoomStreams(room.id, actor.uid)
            } else {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = res.exceptionOrNull()?.localizedMessage ?: "Kode ruang tidak valid."
                    )
                }
            }
        }
    }

    fun updateWatchPlayback(
        mediaMode: String,
        videoTitle: String,
        videoUrl: String,
        playing: Boolean,
        positionMs: Long,
        hdEnabled: Boolean
    ) {
        val room = _uiState.value.activeWatchRoom ?: return
        val actor = _authState.value as? AdminAuthState.Authorized ?: return
        val presenterUid = if (mediaMode == "SCREEN_SHARE") actor.uid else room.presenterUid
        val presenterName = if (mediaMode == "SCREEN_SHARE") actor.displayName else room.presenterName
        viewModelScope.launch {
            watchRepo.updateWatchPlayback(
                roomId = room.id,
                mediaMode = mediaMode,
                videoTitle = videoTitle,
                videoUrl = videoUrl,
                playing = playing,
                positionMs = positionMs,
                hdEnabled = hdEnabled,
                presenterUid = if (mediaMode == "IDLE") "" else presenterUid,
                presenterName = if (mediaMode == "IDLE") "" else presenterName
            )
        }
    }

    fun setWatchScreenSharing(active: Boolean) {
        val room = _uiState.value.activeWatchRoom ?: return
        val actor = _authState.value as? AdminAuthState.Authorized ?: return
        viewModelScope.launch {
            watchRepo.updateMyParticipantState(
                roomId = room.id,
                uid = actor.uid,
                micOn = _uiState.value.watchParticipants.firstOrNull { it.userId == actor.uid }?.micOn ?: false,
                screenSharing = active
            )
            watchRepo.updateWatchPlayback(
                roomId = room.id,
                mediaMode = if (active) "SCREEN_SHARE" else if (room.videoUrl.isNotBlank()) "VIDEO" else "IDLE",
                videoTitle = room.videoTitle,
                videoUrl = room.videoUrl,
                playing = if (active) false else room.playing,
                positionMs = room.positionMs,
                hdEnabled = room.hdEnabled,
                presenterUid = if (active) actor.uid else "",
                presenterName = if (active) actor.displayName else ""
            )
        }
    }

    fun setWatchMicState(micOn: Boolean) {
        val room = _uiState.value.activeWatchRoom ?: return
        val actor = _authState.value as? AdminAuthState.Authorized ?: return
        val currentlySharing = _uiState.value.watchParticipants.firstOrNull { it.userId == actor.uid }?.screenSharing ?: false
        viewModelScope.launch {
            watchRepo.updateMyParticipantState(room.id, actor.uid, micOn = micOn, screenSharing = currentlySharing)
        }
    }

    fun updateRoomSettings(title: String, subtitle: String, locked: Boolean) {
        val room = _uiState.value.activeWatchRoom ?: return
        performAction("Pengaturan ruang disimpan.") {
            watchRepo.updateRoomSettings(room.id, title, subtitle, locked)
        }
    }

    fun sendWatchMessage(text: String) {
        val room = _uiState.value.activeWatchRoom ?: return
        val actor = _authState.value as? AdminAuthState.Authorized ?: return
        viewModelScope.launch {
            watchRepo.sendMessage(room.id, actor, text)
        }
    }

    fun sendWatchRtcSignal(
        toUid: String,
        type: String,
        sdp: String,
        candidate: String,
        sdpMid: String,
        sdpMLineIndex: Int
    ) {
        val room = _uiState.value.activeWatchRoom ?: return
        val actor = _authState.value as? AdminAuthState.Authorized ?: return
        viewModelScope.launch {
            watchRepo.sendRtcSignal(room.id, actor.uid, toUid, type, sdp, candidate, sdpMid, sdpMLineIndex)
        }
    }

    fun consumeWatchRtcSignal(signalId: String) {
        val room = _uiState.value.activeWatchRoom ?: return
        viewModelScope.launch {
            watchRepo.consumeRtcSignal(room.id, signalId)
        }
    }

    fun leaveWatchRoom(closeRoomIfHost: Boolean) {
        val room = _uiState.value.activeWatchRoom ?: return
        val actor = _authState.value as? AdminAuthState.Authorized ?: return
        val isHost = room.hostUid == actor.uid || actor.isFounder
        stopActiveRoomStreams()
        viewModelScope.launch {
            watchRepo.leaveWatchRoom(room.id, actor.uid, closeRoom = closeRoomIfHost && isHost)
        }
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
}
