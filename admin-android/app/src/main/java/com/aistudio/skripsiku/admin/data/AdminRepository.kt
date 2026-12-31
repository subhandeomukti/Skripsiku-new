package com.aistudio.skripsiku.admin.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdminRepository(private val db: FirebaseFirestore) {

    suspend fun isEmailCloudAdmin(email: String): Boolean {
        val normalized = email.trim().lowercase()
        if (normalized.isBlank()) return false
        if (normalized == AdminConfig.FOUNDER_EMAIL) return true
        return runCatching {
            db.collection("app_admins").document(normalized).get().await().exists()
        }.getOrDefault(false)
    }

    fun observeAdmins(): Flow<List<AdminRecord>> = callbackFlow {
        val reg = db.collection("app_admins").addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.map { doc ->
                val tier = doc.getString("adminTier")?.takeIf { it in listOf("LEGACY", "NEW") } ?: "LEGACY"
                val mode = doc.getString("aiAccessMode")?.takeIf {
                    it in listOf("AUTO", "FORCE_UNLIMITED", "FORCE_LIMITED")
                } ?: "AUTO"
                val hours = (doc.getLong("requiredUsageHours") ?: AdminConfig.DEFAULT_REQUIRED_USAGE_HOURS)
                    .coerceIn(0L, 5000L)
                AdminRecord(
                    email = doc.getString("email") ?: doc.id,
                    addedByEmail = doc.getString("addedByEmail").orEmpty(),
                    adminTier = tier,
                    aiAccessMode = mode,
                    requiredUsageHours = hours,
                    note = doc.getString("note").orEmpty(),
                    createdAt = doc.getTimestamp("createdAt"),
                    updatedAt = doc.getTimestamp("updatedAt")
                )
            }.orEmpty().sortedWith(
                compareBy<AdminRecord> { it.email != AdminConfig.FOUNDER_EMAIL }.thenBy { it.email }
            )
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    suspend fun addOrUpdateAdmin(
        targetEmail: String,
        adminTier: String,
        aiAccessMode: String,
        requiredUsageHours: Long,
        note: String,
        actorUid: String,
        actorEmail: String
    ): Result<Unit> = runCatching {
        val email = targetEmail.trim().lowercase()
        require(email.contains("@") && email.contains(".")) { "Email tidak valid." }
        val safeTier = if (adminTier.uppercase() == "NEW") "NEW" else "LEGACY"
        val safeMode = when (aiAccessMode.uppercase()) {
            "FORCE_UNLIMITED", "FORCE_LIMITED" -> aiAccessMode.uppercase()
            else -> "AUTO"
        }
        val safeHours = requiredUsageHours.coerceIn(0L, 5000L)
        val safeNote = note.trim().take(200)

        val ref = db.collection("app_admins").document(email)
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "adminTier" to safeTier,
                    "aiAccessMode" to safeMode,
                    "requiredUsageHours" to safeHours,
                    "note" to safeNote,
                    "addedByUid" to actorUid,
                    "addedByEmail" to actorEmail.lowercase(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "email" to email,
                    "addedByUid" to actorUid,
                    "addedByEmail" to actorEmail.lowercase(),
                    "adminTier" to safeTier,
                    "aiAccessMode" to safeMode,
                    "requiredUsageHours" to safeHours,
                    "note" to safeNote,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun removeAdmin(targetEmail: String): Result<Unit> = runCatching {
        val email = targetEmail.trim().lowercase()
        require(email != AdminConfig.FOUNDER_EMAIL) { "Akun Founder tidak dapat dihapus." }
        db.collection("app_admins").document(email).delete().await()
    }

    fun observeLecturers(): Flow<List<LecturerRoleRecord>> = callbackFlow {
        val reg = db.collection("lecturer_roles").addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.map { doc ->
                LecturerRoleRecord(
                    email = doc.getString("email") ?: doc.id,
                    displayName = doc.getString("displayName").orEmpty(),
                    institution = doc.getString("institution").orEmpty(),
                    status = doc.getString("status") ?: "REVOKED",
                    assignedByEmail = doc.getString("assignedByEmail").orEmpty(),
                    updatedAt = doc.getTimestamp("updatedAt")
                )
            }.orEmpty().sortedByDescending { it.status == "ACTIVE" }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    fun observeRoleAuditLogs(): Flow<List<RoleAuditLog>> = callbackFlow {
        val reg = db.collection("role_audit_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(60)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { doc ->
                    RoleAuditLog(
                        id = doc.id,
                        targetEmail = doc.getString("targetEmail").orEmpty(),
                        action = doc.getString("action").orEmpty(),
                        actorEmail = doc.getString("actorEmail").orEmpty(),
                        reason = doc.getString("reason").orEmpty(),
                        createdAt = doc.getTimestamp("createdAt")
                    )
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun setLecturerStatus(
        targetEmail: String,
        displayName: String,
        institution: String,
        active: Boolean,
        reason: String,
        actorUid: String,
        actorEmail: String
    ): Result<Unit> = runCatching {
        val email = targetEmail.trim().lowercase()
        require(email.contains("@") && email.contains(".")) { "Email dosen tidak valid." }
        val ref = db.collection("lecturer_roles").document(email)
        val snap = ref.get().await()
        val safeName = displayName.trim().ifBlank { snap.getString("displayName").orEmpty().ifBlank { email.substringBefore("@") } }.take(120)
        val safeInst = institution.trim().ifBlank { snap.getString("institution").orEmpty() }.take(150)
        val status = if (active) "ACTIVE" else "REVOKED"
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "displayName" to safeName,
                    "institution" to safeInst,
                    "status" to status,
                    "assignedByUid" to actorUid,
                    "assignedByEmail" to actorEmail.lowercase(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "email" to email,
                    "displayName" to safeName,
                    "institution" to safeInst,
                    "status" to status,
                    "assignedByUid" to actorUid,
                    "assignedByEmail" to actorEmail.lowercase(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        val auditId = "audit_${System.currentTimeMillis()}"
        db.collection("role_audit_logs").document(auditId).set(
            mapOf(
                "targetEmail" to email,
                "action" to if (active) "GRANT_DOSEN" else "REVOKE_DOSEN",
                "actorUid" to actorUid,
                "actorEmail" to actorEmail.lowercase(),
                "reason" to reason.trim().ifBlank { if (active) "Aktifkan dosen via KALAM Admin" else "Cabut akses dosen via KALAM Admin" }.take(300),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun deleteRevokedLecturer(targetEmail: String): Result<Unit> = runCatching {
        val email = targetEmail.trim().lowercase()
        require(email.contains("@") && email.contains(".")) { "Email dosen tidak valid." }
        val ref = db.collection("lecturer_roles").document(email)
        val snap = ref.get().await()
        require(snap.exists()) { "Data dosen tidak ditemukan." }
        val status = snap.getString("status").orEmpty()
        require(status == "REVOKED") { "Cabut hak dosen terlebih dahulu sebelum menghapus." }
        ref.delete().await()
    }

    suspend fun deleteRoleAuditLog(logId: String): Result<Unit> = runCatching {
        val id = logId.trim()
        require(id.isNotBlank()) { "ID log tidak valid." }
        db.collection("role_audit_logs").document(id).delete().await()
    }

    suspend fun clearAllRoleAuditLogs(): Result<Int> = runCatching {
        var totalDeleted = 0
        while (true) {
            val snap = db.collection("role_audit_logs").limit(400).get().await()
            if (snap.isEmpty) break
            val batch = db.batch()
            snap.documents.forEach { doc -> batch.delete(doc.reference) }
            batch.commit().await()
            totalDeleted += snap.size()
            if (snap.size() < 400) break
        }
        totalDeleted
    }

    fun observeUserLogs(): Flow<List<UserActivityRecord>> = callbackFlow {
        val reg = db.collection("user_activity_logs")
            .orderBy("lastActiveAt", Query.Direction.DESCENDING)
            .limit(200)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { doc ->
                    UserActivityRecord(
                        userId = doc.getString("userId") ?: doc.id,
                        email = doc.getString("email").orEmpty(),
                        displayName = doc.getString("displayName").orEmpty(),
                        deviceModel = doc.getString("deviceModel").orEmpty(),
                        appVersion = doc.getString("appVersion").orEmpty(),
                        loginCount = doc.getLong("loginCount") ?: 0L,
                        totalUsageSeconds = doc.getLong("totalUsageSeconds") ?: 0L,
                        aiQuotaUsedWords = doc.getLong("aiQuotaUsedWords") ?: 0L,
                        aiQuotaResetCount = doc.getLong("aiQuotaResetCount") ?: 0L,
                        aiQuotaResetByEmail = doc.getString("aiQuotaResetByEmail").orEmpty(),
                        lastActiveAt = doc.getTimestamp("lastActiveAt")
                    )
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun resetUserAiQuota(user: UserActivityRecord, actorEmail: String): Result<Unit> = runCatching {
        db.collection("user_activity_logs").document(user.userId).update(
            mapOf(
                "aiQuotaUsedWords" to 0L,
                "aiQuotaResetCount" to (user.aiQuotaResetCount + 1L),
                "aiQuotaResetByEmail" to actorEmail.lowercase(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun deleteUserLog(userId: String): Result<Unit> = runCatching {
        db.collection("user_activity_logs").document(userId).delete().await()
    }

    suspend fun loadUserDocuments(userId: String): Result<List<UserDocSummary>> = runCatching {
        val snap = db.collection("users").document(userId).collection("documents")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(50)
            .get()
            .await()
        snap.documents.map { d ->
            UserDocSummary(
                id = d.id,
                docType = d.getString("docType").orEmpty(),
                title = d.getString("title").orEmpty(),
                wordCount = d.getLong("wordCount") ?: 0L,
                sectionCount = d.getLong("sectionCount") ?: 0L,
                completedSections = d.getLong("completedSections") ?: 0L
            )
        }
    }

    suspend fun loadAllUsersDocuments(users: List<UserActivityRecord>): Result<List<UserDocumentEntry>> = runCatching {
        if (users.isEmpty()) return@runCatching emptyList()
        coroutineScope {
            users.take(100).map { user ->
                async {
                    runCatching {
                        val snap = db.collection("users")
                            .document(user.userId)
                            .collection("documents")
                            .orderBy("updatedAt", Query.Direction.DESCENDING)
                            .limit(40)
                            .get()
                            .await()
                        snap.documents.map { d ->
                            UserDocumentEntry(
                                userId = user.userId,
                                ownerName = user.displayName.ifBlank {
                                    d.getString("authorName").orEmpty().ifBlank { user.email }
                                },
                                ownerEmail = user.email,
                                docId = d.id,
                                docType = d.getString("docType").orEmpty().ifBlank { "DOKUMEN" },
                                title = d.getString("title").orEmpty().ifBlank { "Naskah Tanpa Judul" },
                                subtitle = d.getString("subtitle").orEmpty(),
                                authorName = d.getString("authorName").orEmpty(),
                                campusName = d.getString("campusName").orEmpty(),
                                studyProgram = d.getString("studyProgram").orEmpty(),
                                year = d.getString("year").orEmpty(),
                                citationStyle = d.getString("citationStyle").orEmpty().ifBlank { "APA7" },
                                status = d.getString("status").orEmpty().ifBlank { "DRAFT" },
                                wordCount = d.getLong("wordCount") ?: 0L,
                                sectionCount = d.getLong("sectionCount") ?: 0L,
                                completedSections = d.getLong("completedSections") ?: 0L,
                                updatedAt = d.getTimestamp("updatedAt")
                            )
                        }
                    }.getOrDefault(emptyList())
                }
            }.awaitAll()
                .flatten()
                .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
        }
    }

    suspend fun loadFullDocumentContent(entry: UserDocumentEntry): Result<UserDocumentFullContent> = runCatching {
        val docRef = db.collection("users")
            .document(entry.userId)
            .collection("documents")
            .document(entry.docId)
        coroutineScope {
            val sectionsDeferred = async {
                docRef.collection("sections")
                    .orderBy("orderIndex", Query.Direction.ASCENDING)
                    .get()
                    .await()
                    .documents
                    .map { s ->
                        DocumentSectionDetail(
                            id = s.id,
                            orderIndex = s.getLong("orderIndex") ?: 0L,
                            chapterGroup = s.getString("chapterGroup").orEmpty(),
                            sectionTitle = s.getString("sectionTitle").orEmpty(),
                            content = s.getString("content").orEmpty(),
                            wordCount = s.getLong("wordCount") ?: 0L,
                            completed = s.getBoolean("completed") ?: false
                        )
                    }
            }
            val refsDeferred = async {
                runCatching {
                    docRef.collection("references")
                        .orderBy("createdAt", Query.Direction.DESCENDING)
                        .get()
                        .await()
                        .documents
                        .map { r ->
                            DocumentReferenceDetail(
                                id = r.id,
                                title = r.getString("title").orEmpty(),
                                authors = r.getString("authors").orEmpty(),
                                year = r.getString("year").orEmpty(),
                                journalName = r.getString("journalName").orEmpty(),
                                volume = r.getString("volume").orEmpty(),
                                issue = r.getString("issue").orEmpty(),
                                pages = r.getString("pages").orEmpty(),
                                doi = r.getString("doi").orEmpty(),
                                doiVerified = r.getBoolean("doiVerified") ?: false,
                                sourceDb = r.getString("sourceDb").orEmpty()
                            )
                        }
                }.getOrDefault(emptyList())
            }
            UserDocumentFullContent(
                entry = entry,
                sections = sectionsDeferred.await(),
                references = refsDeferred.await()
            )
        }
    }

    suspend fun recordAdminLogin(
        uid: String,
        email: String,
        displayName: String,
        isFounder: Boolean,
        deviceModel: String,
        appVersion: String
    ): Result<Unit> = runCatching {
        val cleanEmail = email.trim().lowercase()
        val safeUidSuffix = uid.replace(Regex("[^a-zA-Z0-9_-]"), "").take(8).ifBlank { "adm" }
        val logId = "admlog_${System.currentTimeMillis()}_$safeUidSuffix"
        db.collection("admin_login_logs").document(logId).set(
            mapOf(
                "adminUid" to uid.take(128),
                "adminEmail" to cleanEmail.take(150),
                "displayName" to displayName.trim().ifBlank { cleanEmail.substringBefore("@") }.take(120),
                "role" to if (isFounder) "FOUNDER" else "ADMIN",
                "deviceModel" to deviceModel.trim().take(120),
                "appVersion" to appVersion.trim().take(60),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    fun observeAdminLoginLogs(): Flow<List<AdminLoginLog>> = callbackFlow {
        val reg = db.collection("admin_login_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { doc ->
                    AdminLoginLog(
                        id = doc.id,
                        adminUid = doc.getString("adminUid").orEmpty(),
                        adminEmail = doc.getString("adminEmail").orEmpty(),
                        displayName = doc.getString("displayName").orEmpty(),
                        role = doc.getString("role").orEmpty().ifBlank { "ADMIN" },
                        deviceModel = doc.getString("deviceModel").orEmpty(),
                        appVersion = doc.getString("appVersion").orEmpty(),
                        createdAt = doc.getTimestamp("createdAt")
                    )
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun deleteAdminLoginLog(logId: String): Result<Unit> = runCatching {
        val id = logId.trim()
        require(id.isNotBlank()) { "ID log login admin tidak valid." }
        db.collection("admin_login_logs").document(id).delete().await()
    }

    suspend fun clearAllAdminLoginLogs(): Result<Int> = runCatching {
        var totalDeleted = 0
        while (true) {
            val snap = db.collection("admin_login_logs").limit(400).get().await()
            if (snap.isEmpty) break
            val batch = db.batch()
            snap.documents.forEach { doc -> batch.delete(doc.reference) }
            batch.commit().await()
            totalDeleted += snap.size()
            if (snap.size() < 400) break
        }
        totalDeleted
    }

    fun observeTemplateReports(): Flow<List<TemplateReportRecord>> = callbackFlow {
        val reg = db.collection("template_reports").addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.map { doc ->
                TemplateReportRecord(
                    id = doc.id,
                    submissionType = doc.getString("submissionType").orEmpty(),
                    templateName = doc.getString("templateName").orEmpty(),
                    institution = doc.getString("institution").orEmpty(),
                    category = doc.getString("category").orEmpty(),
                    reasonOrDetail = doc.getString("reasonOrDetail").orEmpty(),
                    status = doc.getString("status") ?: "MENUNGGU",
                    adminNote = doc.getString("adminNote").orEmpty(),
                    submittedByEmail = doc.getString("submittedByEmail").orEmpty(),
                    updatedAt = doc.getTimestamp("updatedAt")
                )
            }.orEmpty().sortedByDescending { it.updatedAt?.seconds ?: 0L }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    suspend fun updateReportStatus(reportId: String, status: String, note: String): Result<Unit> = runCatching {
        db.collection("template_reports").document(reportId).update(
            mapOf(
                "status" to status,
                "adminNote" to note.trim().take(1500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    fun observeLibraryTemplates(): Flow<List<LibraryTemplateRecord>> = callbackFlow {
        val reg = db.collection("library_templates").addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.map { doc ->
                LibraryTemplateRecord(
                    id = doc.id,
                    name = doc.getString("name").orEmpty(),
                    category = doc.getString("category").orEmpty(),
                    institution = doc.getString("institution").orEmpty(),
                    docType = doc.getString("docType") ?: "MAKALAH",
                    isPublished = doc.getBoolean("isPublished") ?: true
                )
            }.orEmpty().sortedBy { it.name }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    suspend fun deleteLibraryTemplate(templateId: String): Result<Unit> = runCatching {
        db.collection("library_templates").document(templateId).delete().await()
    }

    fun observeMaintenance(): Flow<MaintenanceConfig> = callbackFlow {
        val reg = db.collection("app_config").document("maintenance").addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(MaintenanceConfig())
                return@addSnapshotListener
            }
            if (snap != null && snap.exists()) {
                trySend(
                    MaintenanceConfig(
                        isMaintenance = snap.getBoolean("isMaintenance") ?: false,
                        maintenanceMessage = snap.getString("maintenanceMessage").orEmpty(),
                        updatedByEmail = snap.getString("updatedByEmail").orEmpty(),
                        exists = true
                    )
                )
            } else {
                trySend(MaintenanceConfig(exists = false))
            }
        }
        awaitClose { reg.remove() }
    }

    suspend fun saveMaintenance(
        enabled: Boolean,
        message: String,
        actorUid: String,
        actorEmail: String
    ): Result<Unit> = runCatching {
        val ref = db.collection("app_config").document("maintenance")
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "isMaintenance" to enabled,
                    "maintenanceMessage" to message.trim().take(500),
                    "updatedByUid" to actorUid,
                    "updatedByEmail" to actorEmail.lowercase(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "isMaintenance" to enabled,
                    "maintenanceMessage" to message.trim().take(500),
                    "updatedByUid" to actorUid,
                    "updatedByEmail" to actorEmail.lowercase(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    fun observeFounderMessage(): Flow<FounderMessageConfig> = callbackFlow {
        val reg = db.collection("app_config").document("founder_message").addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(FounderMessageConfig())
                return@addSnapshotListener
            }
            if (snap != null && snap.exists()) {
                trySend(
                    FounderMessageConfig(
                        active = snap.getBoolean("active") ?: false,
                        message = snap.getString("message").orEmpty(),
                        updatedByEmail = snap.getString("updatedByEmail").orEmpty(),
                        exists = true
                    )
                )
            } else {
                trySend(FounderMessageConfig(exists = false))
            }
        }
        awaitClose { reg.remove() }
    }

    suspend fun saveFounderMessage(
        active: Boolean,
        message: String,
        actorUid: String,
        actorEmail: String
    ): Result<Unit> = runCatching {
        val cleanMsg = message.trim().take(240)
        val effectiveActive = active && cleanMsg.isNotBlank()
        val ref = db.collection("app_config").document("founder_message")
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "active" to effectiveActive,
                    "message" to cleanMsg,
                    "updatedByUid" to actorUid,
                    "updatedByEmail" to actorEmail.lowercase(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "active" to effectiveActive,
                    "message" to cleanMsg,
                    "updatedByUid" to actorUid,
                    "updatedByEmail" to actorEmail.lowercase(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun clearFounderMessage(): Result<Unit> = runCatching {
        db.collection("app_config").document("founder_message").delete().await()
    }

    fun observeUpdateConfig(): Flow<UpdateConfig> = callbackFlow {
        val reg = db.collection("app_config").document("update").addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(UpdateConfig())
                return@addSnapshotListener
            }
            if (snap != null && snap.exists()) {
                trySend(
                    UpdateConfig(
                        updateUrl = snap.getString("updateUrl") ?: AdminConfig.DEFAULT_VERSION_URL,
                        latestVersionCode = snap.getLong("latestVersionCode") ?: 0L,
                        latestVersionName = snap.getString("latestVersionName").orEmpty(),
                        apkUrl = snap.getString("apkUrl").orEmpty(),
                        releaseUrl = snap.getString("releaseUrl").orEmpty(),
                        sha256 = snap.getString("sha256").orEmpty(),
                        sizeBytes = snap.getLong("sizeBytes") ?: 0L,
                        releaseNotes = snap.getString("releaseNotes").orEmpty(),
                        publishedAt = snap.getString("publishedAt").orEmpty(),
                        updatedByEmail = snap.getString("updatedByEmail").orEmpty(),
                        exists = true
                    )
                )
            } else {
                trySend(UpdateConfig(exists = false))
            }
        }
        awaitClose { reg.remove() }
    }

    suspend fun fetchLatestMainAppRelease(versionUrl: String): Result<UpdateConfig> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanVersionUrl = versionUrl.trim().ifBlank { AdminConfig.DEFAULT_VERSION_URL }
            val candidates = mutableListOf<UpdateConfig>()

            fun httpGetJson(urlStr: String, accept: String): JSONObject? {
                val sep = if ("?" in urlStr) "&" else "?"
                val conn = (URL("$urlStr${sep}_cb=${System.currentTimeMillis()}").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    setRequestProperty("Accept", accept)
                    setRequestProperty("Cache-Control", "no-cache")
                    setRequestProperty("User-Agent", "KALAM-Admin/1.1")
                }
                return try {
                    if (conn.responseCode !in 200..299) null
                    else {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        if (body.isBlank()) null else JSONObject(body)
                    }
                } finally {
                    conn.disconnect()
                }
            }

            httpGetJson(cleanVersionUrl, "application/json")?.let { j ->
                val code = j.optLong("versionCode", 0L)
                val apk = j.optString("apkUrl", "").trim()
                val rel = j.optString("releaseUrl", "").trim()
                if (code > 0L && (apk.isNotBlank() || rel.isNotBlank())) {
                    candidates += UpdateConfig(
                        updateUrl = cleanVersionUrl,
                        latestVersionCode = code,
                        latestVersionName = j.optString("versionName", "1.0.$code").trim(),
                        apkUrl = apk.ifBlank { rel },
                        releaseUrl = rel.ifBlank { apk },
                        sha256 = j.optString("sha256", "").trim().lowercase(),
                        sizeBytes = j.optLong("sizeBytes", 0L),
                        releaseNotes = j.optString("releaseNotes", "").trim(),
                        publishedAt = j.optString("publishedAt", "").trim()
                    )
                }
            }

            httpGetJson(
                "https://api.github.com/repos/subhandeomukti/Skripsiku-new/releases/latest",
                "application/vnd.github+json"
            )?.let { g ->
                val tag = g.optString("tag_name", "").trim()
                val cleanName = tag.removePrefix("v").removePrefix("V")
                val code = Regex("""(\d+)$""").find(cleanName)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                val assets = g.optJSONArray("assets")
                var apk = ""
                var size = 0L
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.optJSONObject(i) ?: continue
                        val name = a.optString("name", "")
                        val url = a.optString("browser_download_url", "").trim()
                        if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                            apk = url
                            size = a.optLong("size", 0L)
                            break
                        }
                    }
                }
                if (code > 0L && apk.isNotBlank()) {
                    candidates += UpdateConfig(
                        updateUrl = cleanVersionUrl,
                        latestVersionCode = code,
                        latestVersionName = cleanName.ifBlank { "1.0.$code" },
                        apkUrl = apk,
                        releaseUrl = apk,
                        sha256 = "",
                        sizeBytes = size,
                        releaseNotes = g.optString("body", "").trim().ifBlank { "Pembaruan KALAM v$cleanName." },
                        publishedAt = g.optString("published_at", "").trim()
                    )
                }
            }

            candidates.maxWithOrNull(
                Comparator { a, b ->
                    val cmp = a.latestVersionCode.compareTo(b.latestVersionCode)
                    if (cmp != 0) cmp else a.sha256.isNotBlank().compareTo(b.sha256.isNotBlank())
                }
            ) ?: error("Rilis APK utama belum ditemukan di version.json atau GitHub Releases.")
        }
    }

    suspend fun saveUpdateConfig(
        cfg: UpdateConfig,
        actorUid: String,
        actorEmail: String
    ): Result<Unit> = runCatching {
        val ref = db.collection("app_config").document("update")
        val snap = ref.get().await()
        val nowDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val fields = mutableMapOf<String, Any>(
            "updateUrl" to cfg.updateUrl.trim().ifBlank { AdminConfig.DEFAULT_VERSION_URL }.take(500),
            "latestVersionCode" to cfg.latestVersionCode.coerceIn(0L, 1_000_000L),
            "latestVersionName" to cfg.latestVersionName.trim().take(40),
            "apkUrl" to cfg.apkUrl.trim().take(1000),
            "releaseUrl" to cfg.releaseUrl.trim().take(1000),
            "sha256" to cfg.sha256.trim().take(128),
            "sizeBytes" to cfg.sizeBytes.coerceIn(0L, 500_000_000L),
            "releaseNotes" to cfg.releaseNotes.trim().take(1500),
            "publishedAt" to cfg.publishedAt.trim().ifBlank { nowDate }.take(64),
            "updatedByUid" to actorUid.take(128),
            "updatedByEmail" to actorEmail.lowercase().take(150),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (snap.exists()) {
            ref.update(fields).await()
        } else {
            fields["createdAt"] = FieldValue.serverTimestamp()
            ref.set(fields).await()
        }
    }

    fun observeJumpscare(): Flow<JumpscareConfig> = callbackFlow {
        val reg = db.collection("app_config").document("jumpscare").addSnapshotListener { snap, err ->
            if (err != null || snap == null || !snap.exists()) {
                trySend(JumpscareConfig())
                return@addSnapshotListener
            }
            trySend(
                JumpscareConfig(
                    active = snap.getBoolean("active") ?: false,
                    triggerNonce = snap.getLong("triggerNonce") ?: 0L,
                    mediaType = snap.getString("mediaType") ?: "IMAGE",
                    storageMode = snap.getString("storageMode") ?: "STORAGE",
                    mediaUrl = snap.getString("mediaUrl").orEmpty(),
                    caption = snap.getString("caption").orEmpty(),
                    durationSeconds = snap.getLong("durationSeconds") ?: 5L,
                    playSound = snap.getBoolean("playSound") ?: true,
                    enableShake = snap.getBoolean("enableShake") ?: true,
                    exists = true
                )
            )
        }
        awaitClose { reg.remove() }
    }

    fun observeDevStagingConfig(): Flow<DevStagingConfig> = callbackFlow {
        val reg = db.collection("app_config").document("dev_staging").addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(DevStagingConfig())
                return@addSnapshotListener
            }
            if (snap != null && snap.exists()) {
                val docCode = snap.getLong("latestVersionCode") ?: 0L
                val useDocVersion = docCode > 0L
                trySend(
                    DevStagingConfig(
                        devVersionUrl = snap.getString("devVersionUrl")?.ifBlank { AdminConfig.DEFAULT_DEV_VERSION_URL }
                            ?: AdminConfig.DEFAULT_DEV_VERSION_URL,
                        stagingBranch = snap.getString("stagingBranch")?.ifBlank { AdminConfig.DEFAULT_DEV_BRANCH }
                            ?: AdminConfig.DEFAULT_DEV_BRANCH,
                        latestVersionCode = if (useDocVersion) docCode else AdminConfig.DEFAULT_DEV_VERSION_CODE,
                        latestVersionName = snap.getString("latestVersionName")?.ifBlank { AdminConfig.DEFAULT_DEV_VERSION_NAME }
                            ?: AdminConfig.DEFAULT_DEV_VERSION_NAME,
                        laptopDevUrl = snap.getString("laptopDevUrl")?.ifBlank { AdminConfig.DEFAULT_DEV_LAPTOP_URL }
                            ?: AdminConfig.DEFAULT_DEV_LAPTOP_URL,
                        laptopBatUrl = snap.getString("laptopBatUrl")?.ifBlank { AdminConfig.DEFAULT_DEV_LAPTOP_BAT_URL }
                            ?: AdminConfig.DEFAULT_DEV_LAPTOP_BAT_URL,
                        mainApkUrl = snap.getString("mainApkUrl")?.ifBlank { AdminConfig.DEFAULT_DEV_MAIN_APK_URL }
                            ?: AdminConfig.DEFAULT_DEV_MAIN_APK_URL,
                        adminApkUrl = snap.getString("adminApkUrl")?.ifBlank { AdminConfig.DEFAULT_DEV_ADMIN_APK_URL }
                            ?: AdminConfig.DEFAULT_DEV_ADMIN_APK_URL,
                        releaseUrl = snap.getString("releaseUrl")?.ifBlank { AdminConfig.DEFAULT_DEV_RELEASE_TAG_URL }
                            ?: AdminConfig.DEFAULT_DEV_RELEASE_TAG_URL,
                        sha256 = snap.getString("sha256")?.ifBlank { AdminConfig.DEFAULT_DEV_SHA256 }
                            ?: AdminConfig.DEFAULT_DEV_SHA256,
                        sizeBytes = snap.getLong("sizeBytes")?.takeIf { it > 0L } ?: AdminConfig.DEFAULT_DEV_SIZE_BYTES,
                        releaseNotes = snap.getString("releaseNotes")?.ifBlank { AdminConfig.DEFAULT_DEV_NOTES }
                            ?: AdminConfig.DEFAULT_DEV_NOTES,
                        publishedAt = snap.getString("publishedAt")?.ifBlank { AdminConfig.DEFAULT_DEV_PUBLISHED_AT }
                            ?: AdminConfig.DEFAULT_DEV_PUBLISHED_AT,
                        testMaintenance = snap.getBoolean("testMaintenance") ?: false,
                        testMaintenanceMessage = snap.getString("testMaintenanceMessage").orEmpty(),
                        updatedByEmail = snap.getString("updatedByEmail").orEmpty(),
                        exists = true
                    )
                )
            } else {
                trySend(DevStagingConfig(exists = false))
            }
        }
        awaitClose { reg.remove() }
    }

    suspend fun fetchLatestDevStagingRelease(
        devVersionUrl: String,
        currentConfig: DevStagingConfig
    ): Result<DevStagingConfig> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = devVersionUrl.trim().ifBlank { AdminConfig.DEFAULT_DEV_VERSION_URL }
            val candidates = mutableListOf<DevStagingConfig>()

            fun httpGetJson(urlStr: String, accept: String): JSONObject? {
                val sep = if ("?" in urlStr) "&" else "?"
                val conn = (URL("$urlStr${sep}_cb=${System.currentTimeMillis()}").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    instanceFollowRedirects = true
                    setRequestProperty("Accept", accept)
                    setRequestProperty("Cache-Control", "no-cache")
                    setRequestProperty("User-Agent", "SkripsiKu-Admin-Dev/1.0")
                }
                return try {
                    if (conn.responseCode !in 200..299) null
                    else {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        if (body.isBlank()) null else JSONObject(body)
                    }
                } finally {
                    conn.disconnect()
                }
            }

            httpGetJson(cleanUrl, "application/json")?.let { j ->
                val code = j.optLong("versionCode", 0L)
                val laptopUrl = j.optString("laptopDevUrl", "").trim()
                val batUrl = j.optString("laptopBatUrl", "").trim()
                val mainUrl = j.optString("mainApkUrl", "").ifBlank { j.optString("apkUrl", "") }.trim()
                val adminUrl = j.optString("adminApkUrl", "").trim()
                if (code > 0L || laptopUrl.isNotBlank() || mainUrl.isNotBlank() || adminUrl.isNotBlank()) {
                    candidates += currentConfig.copy(
                        devVersionUrl = cleanUrl,
                        stagingBranch = j.optString("stagingBranch", currentConfig.stagingBranch).ifBlank { "main" },
                        latestVersionCode = code,
                        latestVersionName = j.optString("versionName", "1.0.$code-dev").trim(),
                        laptopDevUrl = laptopUrl.ifBlank { AdminConfig.DEFAULT_DEV_LAPTOP_URL },
                        laptopBatUrl = batUrl.ifBlank { AdminConfig.DEFAULT_DEV_LAPTOP_BAT_URL },
                        mainApkUrl = mainUrl.ifBlank { AdminConfig.DEFAULT_DEV_MAIN_APK_URL },
                        adminApkUrl = adminUrl.ifBlank { AdminConfig.DEFAULT_DEV_ADMIN_APK_URL },
                        releaseUrl = j.optString("releaseUrl", AdminConfig.DEFAULT_DEV_RELEASE_TAG_URL).trim(),
                        sha256 = j.optString("sha256", "").trim().lowercase(),
                        sizeBytes = j.optLong("sizeBytes", 0L),
                        releaseNotes = j.optString("releaseNotes", "").trim(),
                        publishedAt = j.optString("publishedAt", "").trim()
                    )
                }
            }

            httpGetJson(
                "https://api.github.com/repos/subhandeomukti/Skripsiku-new/releases/tags/dev-staging",
                "application/vnd.github+json"
            )?.let { g ->
                val assets = g.optJSONArray("assets")
                var mainApk = ""
                var adminApk = ""
                var batFile = ""
                var manifestUrl = ""
                var size = 0L
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.optJSONObject(i) ?: continue
                        val name = a.optString("name", "")
                        val url = a.optString("browser_download_url", "").trim()
                        when {
                            name.equals("dev-version.json", ignoreCase = true) -> manifestUrl = url
                            name.endsWith(".bat", ignoreCase = true) -> batFile = url
                            name.contains("Admin", ignoreCase = true) && name.endsWith(".apk", ignoreCase = true) -> adminApk = url
                            name.endsWith(".apk", ignoreCase = true) -> {
                                mainApk = url
                                size = a.optLong("size", 0L)
                            }
                        }
                    }
                }
                val relName = g.optString("name", "")
                val parsedCode = Regex("""#(\d+)""").find(relName)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                if (manifestUrl.isNotBlank() && manifestUrl != cleanUrl) {
                    httpGetJson(manifestUrl, "application/json")?.let { mj ->
                        val code = mj.optLong("versionCode", parsedCode)
                        candidates += currentConfig.copy(
                            devVersionUrl = manifestUrl,
                            stagingBranch = mj.optString("stagingBranch", "main"),
                            latestVersionCode = code,
                            latestVersionName = mj.optString("versionName", "1.0.$code-dev"),
                            laptopDevUrl = mj.optString("laptopDevUrl", "").ifBlank { AdminConfig.DEFAULT_DEV_LAPTOP_URL },
                            laptopBatUrl = mj.optString("laptopBatUrl", batFile).ifBlank { AdminConfig.DEFAULT_DEV_LAPTOP_BAT_URL },
                            mainApkUrl = mj.optString("mainApkUrl", mainApk).ifBlank { AdminConfig.DEFAULT_DEV_MAIN_APK_URL },
                            adminApkUrl = mj.optString("adminApkUrl", adminApk).ifBlank { AdminConfig.DEFAULT_DEV_ADMIN_APK_URL },
                            releaseUrl = mj.optString("releaseUrl", g.optString("html_url", AdminConfig.DEFAULT_DEV_RELEASE_TAG_URL)),
                            sha256 = mj.optString("sha256", "").lowercase(),
                            sizeBytes = mj.optLong("sizeBytes", size),
                            releaseNotes = mj.optString("releaseNotes", g.optString("body", "")).trim(),
                            publishedAt = mj.optString("publishedAt", g.optString("published_at", "")).trim()
                        )
                    }
                } else if (batFile.isNotBlank() || mainApk.isNotBlank() || adminApk.isNotBlank()) {
                    candidates += currentConfig.copy(
                        devVersionUrl = cleanUrl,
                        latestVersionCode = parsedCode,
                        latestVersionName = if (parsedCode > 0L) "1.0.$parsedCode-dev" else currentConfig.latestVersionName,
                        laptopDevUrl = currentConfig.laptopDevUrl.ifBlank { AdminConfig.DEFAULT_DEV_LAPTOP_URL },
                        laptopBatUrl = batFile.ifBlank { currentConfig.laptopBatUrl.ifBlank { AdminConfig.DEFAULT_DEV_LAPTOP_BAT_URL } },
                        mainApkUrl = mainApk.ifBlank { currentConfig.mainApkUrl },
                        adminApkUrl = adminApk.ifBlank { currentConfig.adminApkUrl },
                        releaseUrl = g.optString("html_url", AdminConfig.DEFAULT_DEV_RELEASE_TAG_URL),
                        sizeBytes = size,
                        releaseNotes = g.optString("body", "").trim(),
                        publishedAt = g.optString("published_at", "").trim()
                    )
                }
            }

            candidates.maxByOrNull { it.latestVersionCode }
                ?: error("Belum ada build tes di Server Tes (dev-staging). Jalankan workflow Build Developer Staging APK di GitHub atau masukkan link tes manual.")
        }
    }

    suspend fun saveDevStagingConfig(
        cfg: DevStagingConfig,
        actorUid: String,
        actorEmail: String
    ): Result<Unit> = runCatching {
        val ref = db.collection("app_config").document("dev_staging")
        val snap = ref.get().await()
        val nowDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val fields = mutableMapOf<String, Any>(
            "devVersionUrl" to cfg.devVersionUrl.trim().ifBlank { AdminConfig.DEFAULT_DEV_VERSION_URL }.take(500),
            "stagingBranch" to cfg.stagingBranch.trim().ifBlank { "dev" }.take(60),
            "latestVersionCode" to cfg.latestVersionCode.coerceIn(0L, 1_000_000L),
            "latestVersionName" to cfg.latestVersionName.trim().take(40),
            "laptopDevUrl" to cfg.laptopDevUrl.trim().ifBlank { AdminConfig.DEFAULT_DEV_LAPTOP_URL }.take(500),
            "laptopBatUrl" to cfg.laptopBatUrl.trim().ifBlank { AdminConfig.DEFAULT_DEV_LAPTOP_BAT_URL }.take(500),
            "mainApkUrl" to cfg.mainApkUrl.trim().take(1000),
            "adminApkUrl" to cfg.adminApkUrl.trim().take(1000),
            "releaseUrl" to cfg.releaseUrl.trim().take(1000),
            "sha256" to cfg.sha256.trim().take(128),
            "sizeBytes" to cfg.sizeBytes.coerceIn(0L, 500_000_000L),
            "releaseNotes" to cfg.releaseNotes.trim().take(1500),
            "publishedAt" to cfg.publishedAt.trim().ifBlank { nowDate }.take(64),
            "testMaintenance" to cfg.testMaintenance,
            "testMaintenanceMessage" to cfg.testMaintenanceMessage.trim().take(300),
            "updatedByUid" to actorUid.take(128),
            "updatedByEmail" to actorEmail.lowercase().take(150),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (snap.exists()) {
            ref.update(fields).await()
        } else {
            fields["createdAt"] = FieldValue.serverTimestamp()
            ref.set(fields).await()
        }
    }

    suspend fun promoteStagingToProduction(
        staging: DevStagingConfig,
        actorUid: String,
        actorEmail: String
    ): Result<Unit> = runCatching {
        require(staging.latestVersionCode > 0L && staging.mainApkUrl.isNotBlank()) {
            "Data build tes belum lengkap. Cek Build Tes Terbaru terlebih dahulu."
        }
        val cleanVerName = staging.latestVersionName
            .removeSuffix("-dev")
            .ifBlank { "1.0.${staging.latestVersionCode}" }
        val updateCfg = UpdateConfig(
            updateUrl = AdminConfig.DEFAULT_VERSION_URL,
            latestVersionCode = staging.latestVersionCode,
            latestVersionName = cleanVerName,
            apkUrl = staging.mainApkUrl,
            releaseUrl = staging.releaseUrl.ifBlank { staging.mainApkUrl },
            sha256 = staging.sha256,
            sizeBytes = staging.sizeBytes,
            releaseNotes = staging.releaseNotes.ifBlank { "Rilis KALAM v$cleanVerName." },
            publishedAt = staging.publishedAt
        )
        saveUpdateConfig(updateCfg, actorUid, actorEmail).getOrThrow()
    }

    suspend fun setJumpscareActive(active: Boolean, actorUid: String, actorEmail: String): Result<Unit> = runCatching {
        val ref = db.collection("app_config").document("jumpscare")
        val snap = ref.get().await()
        require(snap.exists()) { "Konfigurasi jumpscare belum diinisialisasi di APK utama." }
        val nextNonce = (snap.getLong("triggerNonce") ?: 0L) + if (active) 1L else 0L
        val patch = mutableMapOf<String, Any>(
            "active" to active,
            "triggerNonce" to nextNonce,
            "updatedByUid" to actorUid,
            "updatedByEmail" to actorEmail.lowercase(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (active) patch["triggeredAt"] = FieldValue.serverTimestamp()
        ref.update(patch).await()
    }
}
