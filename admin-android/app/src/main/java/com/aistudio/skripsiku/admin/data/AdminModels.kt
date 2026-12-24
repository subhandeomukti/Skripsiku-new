package com.aistudio.skripsiku.admin.data

import com.google.firebase.Timestamp

object AdminConfig {
    const val FOUNDER_EMAIL = "subhandeomukti@gmail.com"
    const val FIRESTORE_DB_ID = "ai-studio-android-skripsik-bece95be-c0e1-4bb0-8451-082563aff5e2"
    const val STORAGE_BUCKET = "gen-lang-client-0014780412.firebasestorage.app"
    const val DEFAULT_VERSION_URL = "https://subhandeomukti.github.io/Skripsiku-new/version.json"
    const val DEFAULT_DEV_VERSION_URL = "https://github.com/subhandeomukti/Skripsiku-new/releases/download/dev-staging/dev-version.json"
    const val DEFAULT_DEV_RELEASE_TAG_URL = "https://github.com/subhandeomukti/Skripsiku-new/releases/tag/dev-staging"
    const val DEFAULT_DEV_MAIN_APK_URL = "https://github.com/subhandeomukti/Skripsiku-new/releases/download/dev-staging/SkripsiKu-Dev-v1.0.apk"
    const val DEFAULT_DEV_ADMIN_APK_URL = "https://github.com/subhandeomukti/Skripsiku-new/releases/download/dev-staging/SkripsiKu-Admin-Dev-v1.0.apk"
    const val DEFAULT_REQUIRED_USAGE_HOURS = 45L
}

data class AdminRecord(
    val email: String = "",
    val addedByEmail: String = "",
    val adminTier: String = "LEGACY",       // "LEGACY" (Admin Lama) | "NEW" (Admin Baru)
    val aiAccessMode: String = "AUTO",      // "AUTO" | "FORCE_UNLIMITED" | "FORCE_LIMITED"
    val requiredUsageHours: Long = AdminConfig.DEFAULT_REQUIRED_USAGE_HOURS,
    val note: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val isLegacy: Boolean get() = adminTier.equals("LEGACY", ignoreCase = true)

    fun isUnlimitedAiActive(totalUsageSeconds: Long): Boolean {
        return when (aiAccessMode.uppercase()) {
            "FORCE_UNLIMITED" -> true
            "FORCE_LIMITED" -> false
            else -> if (isLegacy) true else totalUsageSeconds >= requiredUsageHours * 3600L
        }
    }

    fun progressFraction(totalUsageSeconds: Long): Float {
        if (isLegacy || requiredUsageHours <= 0L) return 1f
        val targetSeconds = requiredUsageHours * 3600.0
        return (totalUsageSeconds.toDouble() / targetSeconds).toFloat().coerceIn(0f, 1f)
    }
}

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

data class DevStagingConfig(
    val devVersionUrl: String = AdminConfig.DEFAULT_DEV_VERSION_URL,
    val stagingBranch: String = "dev",
    val latestVersionCode: Long = 0L,
    val latestVersionName: String = "",
    val mainApkUrl: String = AdminConfig.DEFAULT_DEV_MAIN_APK_URL,
    val adminApkUrl: String = AdminConfig.DEFAULT_DEV_ADMIN_APK_URL,
    val releaseUrl: String = AdminConfig.DEFAULT_DEV_RELEASE_TAG_URL,
    val sha256: String = "",
    val sizeBytes: Long = 0L,
    val releaseNotes: String = "",
    val publishedAt: String = "",
    val testMaintenance: Boolean = false,
    val testMaintenanceMessage: String = "Pratinjau pemeliharaan khusus Founder sebelum rilis publik.",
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

data class WatchRoomRecord(
    val id: String = "",
    val roomCode: String = "",
    val title: String = "",
    val subtitle: String = "",
    val hostUid: String = "",
    val hostEmail: String = "",
    val hostName: String = "",
    val mediaMode: String = "IDLE", // "IDLE" | "VIDEO" | "SCREEN_SHARE"
    val videoTitle: String = "",
    val videoUrl: String = "",
    val playing: Boolean = false,
    val positionMs: Long = 0L,
    val presenterUid: String = "",
    val presenterName: String = "",
    val hdEnabled: Boolean = true,
    val locked: Boolean = false,
    val live: Boolean = true,
    val inviteUrl: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class WatchParticipant(
    val userId: String = "",
    val roomId: String = "",
    val displayName: String = "",
    val email: String = "",
    val hostFlag: Boolean = false,
    val micOn: Boolean = false,
    val screenSharing: Boolean = false,
    val removedFlag: Boolean = false,
    val joinedAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class WatchMessage(
    val id: String = "",
    val roomId: String = "",
    val userId: String = "",
    val senderName: String = "",
    val text: String = "",
    val createdAt: Timestamp? = null
)

data class WatchRtcSignal(
    val id: String = "",
    val roomId: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val type: String = "",
    val sdp: String = "",
    val candidate: String = "",
    val sdpMid: String = "",
    val sdpMLineIndex: Long = 0L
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
