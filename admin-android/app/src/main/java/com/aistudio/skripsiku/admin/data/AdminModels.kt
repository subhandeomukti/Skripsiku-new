package com.aistudio.skripsiku.admin.data

import com.google.firebase.Timestamp

object AdminConfig {
    const val FOUNDER_EMAIL = "subhandeomukti@gmail.com"
    const val FIRESTORE_DB_ID = "ai-studio-android-skripsik-bece95be-c0e1-4bb0-8451-082563aff5e2"
    const val STORAGE_BUCKET = "gen-lang-client-0014780412.firebasestorage.app"
    const val DEFAULT_VERSION_URL = "https://subhandeomukti.github.io/Skripsiku-new/version.json"
}

data class AdminRecord(
    val email: String = "",
    val addedByEmail: String = "",
    val createdAt: Timestamp? = null
)

data class LecturerRoleRecord(
    val email: String = "",
    val displayName: String = "",
    val institution: String = "",
    val status: String = "ACTIVE",
    val assignedByEmail: String = "",
    val updatedAt: Timestamp? = null
)

data class RoleAuditLog(
    val id: String = "",
    val targetEmail: String = "",
    val action: String = "",
    val actorEmail: String = "",
    val reason: String = "",
    val createdAt: Timestamp? = null
)

data class UserActivityRecord(
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val deviceModel: String = "",
    val appVersion: String = "",
    val loginCount: Long = 0L,
    val totalUsageSeconds: Long = 0L,
    val aiQuotaUsedWords: Long = 0L,
    val aiQuotaResetCount: Long = 0L,
    val aiQuotaResetByEmail: String = "",
    val lastActiveAt: Timestamp? = null
)

data class UserDocSummary(
    val id: String = "",
    val docType: String = "",
    val title: String = "",
    val wordCount: Long = 0L,
    val sectionCount: Long = 0L,
    val completedSections: Long = 0L
)

data class TemplateReportRecord(
    val id: String = "",
    val submissionType: String = "",
    val templateName: String = "",
    val institution: String = "",
    val category: String = "",
    val reasonOrDetail: String = "",
    val status: String = "MENUNGGU",
    val adminNote: String = "",
    val submittedByEmail: String = "",
    val updatedAt: Timestamp? = null
)

data class LibraryTemplateRecord(
    val id: String = "",
    val name: String = "",
    val category: String = "",
    val institution: String = "",
    val docType: String = "MAKALAH",
    val isPublished: Boolean = true
)

data class MaintenanceConfig(
    val isMaintenance: Boolean = false,
    val maintenanceMessage: String = "",
    val updatedByEmail: String = "",
    val exists: Boolean = false
)

data class UpdateConfig(
    val updateUrl: String = AdminConfig.DEFAULT_VERSION_URL,
    val latestVersionCode: Long = 0L,
    val latestVersionName: String = "",
    val apkUrl: String = "",
    val releaseUrl: String = "",
    val sha256: String = "",
    val sizeBytes: Long = 0L,
    val releaseNotes: String = "",
    val publishedAt: String = "",
    val updatedByEmail: String = "",
    val exists: Boolean = false
)

data class JumpscareConfig(
    val active: Boolean = false,
    val triggerNonce: Long = 0L,
    val mediaType: String = "IMAGE",
    val storageMode: String = "STORAGE",
    val mediaUrl: String = "",
    val caption: String = "",
    val durationSeconds: Long = 5L,
    val playSound: Boolean = true,
    val enableShake: Boolean = true,
    val exists: Boolean = false
)

sealed interface AdminAuthState {
    data object Loading : AdminAuthState
    data object SignedOut : AdminAuthState
    data class Unauthorized(val email: String) : AdminAuthState
    data class Authorized(
        val uid: String,
        val email: String,
        val displayName: String,
        val isFounder: Boolean
    ) : AdminAuthState
}
