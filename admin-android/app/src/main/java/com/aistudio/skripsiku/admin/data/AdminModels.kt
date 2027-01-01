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
    const val DEFAULT_DEV_LAPTOP_URL = "https://subhandeomukti.github.io/Skripsiku-new/kalam-dev.html"
    const val DEFAULT_DEV_LAPTOP_BAT_URL = "https://github.com/subhandeomukti/Skripsiku-new/releases/download/dev-staging/Buka-Kalam-Dev-Laptop.bat"
    const val DEFAULT_DEV_WORKFLOW_URL = "https://github.com/subhandeomukti/Skripsiku-new/actions/workflows/build-dev-staging.yml"
    const val DEFAULT_DEV_BRANCH = "main"
    const val DEFAULT_DEV_VERSION_CODE = 2L
    const val DEFAULT_DEV_VERSION_NAME = "1.0.2-dev"
    const val DEFAULT_DEV_SHA256 = "e8c66449f0440680e0d83fdbb5417732ecd44ae1ce969e52d37387f78300cc54"
    const val DEFAULT_DEV_SIZE_BYTES = 80_271_257L
    const val DEFAULT_DEV_NOTES = "Build tes developer Kalam (Staging) sebelum disebarkan lewat Update All."
    const val DEFAULT_DEV_PUBLISHED_AT = "2026-12-24T09:04:54Z"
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
) {
    fun isRecentlyActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val ms = lastActiveAt?.toDate()?.time ?: return false
        val diffSec = ((nowMillis - ms) / 1000L).coerceAtLeast(0L)
        return diffSec < ONLINE_WINDOW_SECONDS
    }

    fun formatRelativeStatus(nowMillis: Long = System.currentTimeMillis()): String {
        val ms = lastActiveAt?.toDate()?.time ?: return "Belum tercatat"
        val diffSec = ((nowMillis - ms) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < ONLINE_WINDOW_SECONDS -> "Online"
            diffSec < 3600L -> "${diffSec / 60L} mnt lalu"
            diffSec < 86400L -> "${diffSec / 3600L} jam lalu"
            else -> "${diffSec / 86400L} hr lalu"
        }
    }

    companion object {
        const val ONLINE_WINDOW_SECONDS = 90L
    }
}

data class UserDocSummary(
    val id: String = "",
    val docType: String = "",
    val title: String = "",
    val wordCount: Long = 0L,
    val sectionCount: Long = 0L,
    val completedSections: Long = 0L
)

data class AdminLoginLog(
    val id: String = "",
    val adminUid: String = "",
    val adminEmail: String = "",
    val displayName: String = "",
    val role: String = "ADMIN",
    val deviceModel: String = "",
    val appVersion: String = "",
    val createdAt: Timestamp? = null
)

data class UserDocumentEntry(
    val userId: String = "",
    val ownerName: String = "",
    val ownerEmail: String = "",
    val docId: String = "",
    val docType: String = "",
    val title: String = "",
    val subtitle: String = "",
    val authorName: String = "",
    val campusName: String = "",
    val studyProgram: String = "",
    val year: String = "",
    val citationStyle: String = "APA7",
    val status: String = "DRAFT",
    val wordCount: Long = 0L,
    val sectionCount: Long = 0L,
    val completedSections: Long = 0L,
    val updatedAt: Timestamp? = null
)

data class DocumentSectionDetail(
    val id: String = "",
    val orderIndex: Long = 0L,
    val chapterGroup: String = "",
    val sectionTitle: String = "",
    val content: String = "",
    val wordCount: Long = 0L,
    val completed: Boolean = false
)

data class DocumentReferenceDetail(
    val id: String = "",
    val title: String = "",
    val authors: String = "",
    val year: String = "",
    val journalName: String = "",
    val volume: String = "",
    val issue: String = "",
    val pages: String = "",
    val doi: String = "",
    val doiVerified: Boolean = false,
    val sourceDb: String = ""
)

data class UserDocumentFullContent(
    val entry: UserDocumentEntry,
    val sections: List<DocumentSectionDetail> = emptyList(),
    val references: List<DocumentReferenceDetail> = emptyList()
) {
    fun toMarkdownBody(): String = buildString {
        appendLine("# ${entry.title.ifBlank { "Dokumen Tanpa Judul" }}")
        if (entry.subtitle.isNotBlank()) {
            appendLine()
            appendLine("*${entry.subtitle}*")
        }
        sections.forEach { sec ->
            appendLine()
            val heading = sec.sectionTitle.ifBlank { sec.chapterGroup.ifBlank { "Bagian ${sec.orderIndex + 1}" } }
            appendLine("## $heading")
            appendLine()
            appendLine(sec.content.trim().ifBlank { "(Belum ada isi teks pada bagian ini.)" })
        }
    }.trim()

    fun toBibliographyMarkdown(): String {
        if (references.isEmpty()) return ""
        val lines = references.mapIndexed { idx, ref ->
            val parts = mutableListOf<String>()
            if (ref.authors.isNotBlank()) parts += ref.authors.trim()
            if (ref.year.isNotBlank()) parts += "(${ref.year.trim()})"
            if (ref.title.isNotBlank()) parts += "${ref.title.trim()}."
            if (ref.journalName.isNotBlank()) {
                val volIssue = buildString {
                    append(ref.journalName.trim())
                    if (ref.volume.isNotBlank()) append(", ${ref.volume.trim()}")
                    if (ref.issue.isNotBlank()) append("(${ref.issue.trim()})")
                    if (ref.pages.isNotBlank()) append(", ${ref.pages.trim()}")
                }
                parts += "*$volIssue*."
            }
            if (ref.doi.isNotBlank()) {
                val cleanDoi = ref.doi.trim().removePrefix("https://doi.org/").removePrefix("http://doi.org/")
                parts += "https://doi.org/$cleanDoi"
            }
            "${idx + 1}. ${parts.joinToString(" ")}"
        }
        return "## Daftar Pustaka\n\n" + lines.joinToString("\n\n")
    }
}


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

data class FounderMessageConfig(
    val active: Boolean = false,
    val message: String = "",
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
    val stagingBranch: String = AdminConfig.DEFAULT_DEV_BRANCH,
    val latestVersionCode: Long = AdminConfig.DEFAULT_DEV_VERSION_CODE,
    val latestVersionName: String = AdminConfig.DEFAULT_DEV_VERSION_NAME,
    val laptopDevUrl: String = AdminConfig.DEFAULT_DEV_LAPTOP_URL,
    val laptopBatUrl: String = AdminConfig.DEFAULT_DEV_LAPTOP_BAT_URL,
    val mainApkUrl: String = AdminConfig.DEFAULT_DEV_MAIN_APK_URL,
    val adminApkUrl: String = AdminConfig.DEFAULT_DEV_ADMIN_APK_URL,
    val releaseUrl: String = AdminConfig.DEFAULT_DEV_RELEASE_TAG_URL,
    val sha256: String = AdminConfig.DEFAULT_DEV_SHA256,
    val sizeBytes: Long = AdminConfig.DEFAULT_DEV_SIZE_BYTES,
    val releaseNotes: String = AdminConfig.DEFAULT_DEV_NOTES,
    val publishedAt: String = AdminConfig.DEFAULT_DEV_PUBLISHED_AT,
    val testMaintenance: Boolean = false,
    val testMaintenanceMessage: String = "Pratinjau pemeliharaan khusus Founder sebelum rilis publik.",
    val updatedByEmail: String = "",
    val exists: Boolean = false
)

enum class AdminJumpscareMediaType(val raw: String, val label: String) {
    NONE("NONE", "Belum ada media"),
    IMAGE("IMAGE", "Foto"),
    VIDEO("VIDEO", "Video");

    companion object {
        fun fromRaw(raw: String?): AdminJumpscareMediaType =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class AdminJumpscareStorageMode(val raw: String, val label: String) {
    NONE("NONE", "-"),
    URL("URL", "Firebase Storage"),
    INLINE("INLINE", "Cloud Firestore"),
    CHUNKS("CHUNKS", "Cloud Firestore");

    companion object {
        fun fromRaw(raw: String?): AdminJumpscareStorageMode =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: NONE
    }
}

data class JumpscareConfig(
    val active: Boolean = false,
    val triggerNonce: Int = 0,
    val mediaType: AdminJumpscareMediaType = AdminJumpscareMediaType.NONE,
    val storageMode: AdminJumpscareStorageMode = AdminJumpscareStorageMode.NONE,
    val mediaUrl: String = "",
    val storagePath: String = "",
    val mediaBase64: String = "",
    val mimeType: String = "",
    val fileName: String = "",
    val fileSizeBytes: Long = 0L,
    val chunkCount: Int = 0,
    val mediaVersion: Int = 0,
    val caption: String = "",
    val durationSeconds: Int = 5,
    val playSound: Boolean = true,
    val enableShake: Boolean = true,
    val triggeredAtMillis: Long = 0L,
    val updatedByEmail: String = "",
    val exists: Boolean = false
) {
    val hasMedia: Boolean
        get() = mediaType != AdminJumpscareMediaType.NONE && (
            (storageMode == AdminJumpscareStorageMode.URL && mediaUrl.isNotBlank()) ||
                (storageMode == AdminJumpscareStorageMode.INLINE && mediaBase64.isNotBlank()) ||
                (storageMode == AdminJumpscareStorageMode.CHUNKS && chunkCount > 0)
            )
}

sealed interface AdminAuthState {
    data object Loading : AdminAuthState
    data object SignedOut : AdminAuthState
    data class Unauthorized(val email: String) : AdminAuthState
    data class Authorized(
        val uid: String,
        val email: String,
        val displayName: String,
        val isFounder: Boolean,
        val photoUrl: String = ""
    ) : AdminAuthState
}
