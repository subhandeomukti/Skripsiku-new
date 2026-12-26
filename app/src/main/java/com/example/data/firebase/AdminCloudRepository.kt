package com.example.data.firebase

import android.util.Log
import androidx.annotation.Keep
import com.example.data.update.AdminDefaults
import com.example.data.update.RemoteAppVersion
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

data class CloudAdminRecord(
    val email: String = "",
    val addedByEmail: String = "",
    val adminTier: String = "LEGACY",
    val aiAccessMode: String = "AUTO",
    val requiredUsageHours: Long = 45L,
    val note: String = ""
) {
    fun isUnlimitedAiActive(totalUsageSeconds: Long): Boolean {
        val tier = adminTier.trim().uppercase().ifBlank { "LEGACY" }
        val mode = aiAccessMode.trim().uppercase().ifBlank { "AUTO" }
        val requiredSec = requiredUsageHours.coerceAtLeast(0L) * 3600L
        return when (mode) {
            "FORCE_UNLIMITED" -> true
            "FORCE_LIMITED" -> false
            else -> if (tier == "LEGACY") true else totalUsageSeconds >= requiredSec
        }
    }
}

@Keep
@IgnoreExtraProperties
data class CloudAppUpdateConfig(
    val updateUrl: String = AdminDefaults.DEFAULT_VERSION_URL,
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val apkUrl: String = "",
    val releaseUrl: String = "",
    val sha256: String = "",
    val sizeBytes: Long = 0L,
    val releaseNotes: String = "",
    val publishedAt: String = "",
    val updatedByEmail: String = ""
) {
    fun toRemoteAppVersionOrNull(): RemoteAppVersion? {
        if (latestVersionCode <= 0 || (apkUrl.isBlank() && releaseUrl.isBlank())) return null
        return RemoteAppVersion(
            versionCode = latestVersionCode,
            versionName = latestVersionName.ifBlank { "-" },
            apkUrl = apkUrl,
            releaseUrl = releaseUrl,
            sha256 = sha256,
            sizeBytes = sizeBytes,
            releaseNotes = releaseNotes,
            publishedAt = publishedAt,
            adminEmails = emptySet()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class CloudMaintenanceConfig(
    val isMaintenance: Boolean = false,
    val maintenanceMessage: String = "",
    val updatedByEmail: String = ""
)

@Keep
@IgnoreExtraProperties
data class CloudFounderMessage(
    val active: Boolean = false,
    val message: String = "",
    val updatedByEmail: String = ""
)

/**
 * Repositori sinkronisasi daftar Gmail admin di Cloud Firestore (`/app_admins/{adminEmail}`),
 * konfigurasi pembaruan APK global (`/app_config/update`), mode maintenance server (`/app_config/maintenance`),
 * serta kata-kata singkat live dari Founder (`/app_config/founder_message`).
 */
class AdminCloudRepository(private val db: FirebaseFirestore) {

    private fun adminsCollection() = db.collection("app_admins")
    private fun updateConfigDoc() = db.collection("app_config").document("update")
    private fun maintenanceConfigDoc() = db.collection("app_config").document("maintenance")
    private fun founderMessageDoc() = db.collection("app_config").document("founder_message")

    fun observeIsEmailCloudAdmin(email: String): Flow<Boolean> {
        val normalized = email.trim().lowercase()
        if (normalized.isBlank()) return flowOf(false)
        if (normalized in AdminDefaults.BUILTIN_ADMINS) return flowOf(true)
        val path = "app_admins/$normalized"
        return callbackFlow {
            val reg = adminsCollection().document(normalized)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.GET, path)
                        trySend(false)
                        return@addSnapshotListener
                    }
                    trySend(snap != null && snap.exists())
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.GET, path)
            emit(false)
        }
    }

    fun observeMyCloudAdminRecord(email: String): Flow<CloudAdminRecord?> {
        val normalized = email.trim().lowercase()
        if (normalized.isBlank()) return flowOf(null)
        if (normalized in AdminDefaults.BUILTIN_ADMINS) {
            return flowOf(
                CloudAdminRecord(
                    email = normalized,
                    addedByEmail = normalized,
                    adminTier = "LEGACY",
                    aiAccessMode = "FORCE_UNLIMITED",
                    requiredUsageHours = 0L,
                    note = "Founder"
                )
            )
        }
        val path = "app_admins/$normalized"
        return callbackFlow {
            val reg = adminsCollection().document(normalized)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.GET, path)
                        trySend(null)
                        return@addSnapshotListener
                    }
                    if (snap == null || !snap.exists()) {
                        trySend(null)
                    } else {
                        trySend(
                            CloudAdminRecord(
                                email = (snap.getString("email") ?: snap.id).trim().lowercase(),
                                addedByEmail = snap.getString("addedByEmail").orEmpty().trim().lowercase(),
                                adminTier = snap.getString("adminTier")?.trim()?.uppercase()?.ifBlank { "LEGACY" } ?: "LEGACY",
                                aiAccessMode = snap.getString("aiAccessMode")?.trim()?.uppercase()?.ifBlank { "AUTO" } ?: "AUTO",
                                requiredUsageHours = (snap.get("requiredUsageHours") as? Number)?.toLong()?.coerceIn(0L, 5000L) ?: 45L,
                                note = snap.getString("note").orEmpty().trim()
                            )
                        )
                    }
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.GET, path)
            emit(null)
        }
    }

    fun observeCloudAdmins(enabled: Boolean): Flow<List<CloudAdminRecord>> {
        if (!enabled) return flowOf(emptyList())
        val path = "app_admins"
        return callbackFlow {
            val reg = adminsCollection()
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.LIST, path)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val records = snap?.documents?.mapNotNull { doc ->
                        val docEmail = (doc.getString("email") ?: doc.id).trim().lowercase()
                        if (docEmail.isBlank()) null
                        else CloudAdminRecord(
                            email = docEmail,
                            addedByEmail = doc.getString("addedByEmail").orEmpty().trim().lowercase(),
                            adminTier = doc.getString("adminTier")?.trim()?.uppercase()?.ifBlank { "LEGACY" } ?: "LEGACY",
                            aiAccessMode = doc.getString("aiAccessMode")?.trim()?.uppercase()?.ifBlank { "AUTO" } ?: "AUTO",
                            requiredUsageHours = (doc.get("requiredUsageHours") as? Number)?.toLong()?.coerceIn(0L, 5000L) ?: 45L,
                            note = doc.getString("note").orEmpty().trim()
                        )
                    }?.sortedBy { it.email }.orEmpty()
                    trySend(records)
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.LIST, path)
            emit(emptyList())
        }
    }

    fun observeCloudUpdateConfig(): Flow<CloudAppUpdateConfig?> {
        val path = "app_config/update"
        return callbackFlow {
            val reg = updateConfigDoc().addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.GET, path)
                    trySend(null)
                    return@addSnapshotListener
                }
                if (snap == null || !snap.exists()) {
                    trySend(null)
                    return@addSnapshotListener
                }
                val cfg = CloudAppUpdateConfig(
                    updateUrl = snap.getString("updateUrl").orEmpty().trim()
                        .ifBlank { AdminDefaults.DEFAULT_VERSION_URL },
                    latestVersionCode = (snap.get("latestVersionCode") as? Number)?.toInt() ?: 0,
                    latestVersionName = snap.getString("latestVersionName").orEmpty().trim(),
                    apkUrl = snap.getString("apkUrl").orEmpty().trim(),
                    releaseUrl = snap.getString("releaseUrl").orEmpty().trim(),
                    sha256 = snap.getString("sha256").orEmpty().trim().lowercase(),
                    sizeBytes = (snap.get("sizeBytes") as? Number)?.toLong() ?: 0L,
                    releaseNotes = snap.getString("releaseNotes").orEmpty().trim(),
                    publishedAt = snap.getString("publishedAt").orEmpty().trim(),
                    updatedByEmail = snap.getString("updatedByEmail").orEmpty().trim().lowercase()
                )
                trySend(cfg)
            }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.GET, path)
            emit(null)
        }
    }

    fun observeCloudMaintenanceConfig(): Flow<CloudMaintenanceConfig?> {
        val path = "app_config/maintenance"
        return callbackFlow {
            val reg = maintenanceConfigDoc().addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.GET, path)
                    trySend(null)
                    return@addSnapshotListener
                }
                if (snap == null || !snap.exists()) {
                    trySend(null)
                    return@addSnapshotListener
                }
                val cfg = CloudMaintenanceConfig(
                    isMaintenance = snap.getBoolean("isMaintenance") ?: false,
                    maintenanceMessage = snap.getString("maintenanceMessage").orEmpty().trim(),
                    updatedByEmail = snap.getString("updatedByEmail").orEmpty().trim().lowercase()
                )
                trySend(cfg)
            }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.GET, path)
            emit(null)
        }
    }

    fun observeCloudFounderMessage(): Flow<CloudFounderMessage?> {
        val path = "app_config/founder_message"
        return callbackFlow {
            val reg = founderMessageDoc().addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.GET, path)
                    trySend(null)
                    return@addSnapshotListener
                }
                if (snap == null || !snap.exists()) {
                    trySend(null)
                    return@addSnapshotListener
                }
                val active = snap.getBoolean("active") ?: false
                val message = snap.getString("message").orEmpty().trim().take(240)
                if (!active || message.isBlank()) {
                    trySend(null)
                    return@addSnapshotListener
                }
                trySend(
                    CloudFounderMessage(
                        active = true,
                        message = message,
                        updatedByEmail = snap.getString("updatedByEmail").orEmpty().trim().lowercase()
                    )
                )
            }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.GET, path)
            emit(null)
        }
    }

    suspend fun setMaintenanceMode(
        isMaintenance: Boolean,
        maintenanceMessage: String,
        adminUid: String,
        adminEmail: String
    ): Result<Unit> {
        val callerEmail = adminEmail.trim().lowercase().take(150)
        val cleanMsg = maintenanceMessage.trim().take(500)
        if (adminUid.isBlank() || callerEmail.isBlank()) {
            return Result.failure(IllegalStateException("Akun admin belum terverifikasi."))
        }
        val path = "app_config/maintenance"
        return try {
            val docRef = maintenanceConfigDoc()
            val existing = runCatching { docRef.get(com.google.firebase.firestore.Source.SERVER).await() }
                .getOrElse { docRef.get().await() }

            val data = hashMapOf<String, Any>(
                "isMaintenance" to isMaintenance,
                "maintenanceMessage" to cleanMsg,
                "updatedByUid" to adminUid.take(128),
                "updatedByEmail" to callerEmail,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(data).await()
            } else {
                data["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncCloudUpdateConfig(
        updateUrl: String,
        latestVersion: RemoteAppVersion?,
        updatedByUid: String,
        updatedByEmail: String
    ): Result<Unit> {
        val cleanUrl = updateUrl.trim().ifBlank { AdminDefaults.DEFAULT_VERSION_URL }.take(500)
        val callerEmail = updatedByEmail.trim().lowercase().take(150)
        if (updatedByUid.isBlank() || callerEmail.isBlank()) {
            return Result.failure(IllegalStateException("Akun admin belum terverifikasi."))
        }
        val path = "app_config/update"
        return try {
            val docRef = updateConfigDoc()
            val existing = runCatching { docRef.get(com.google.firebase.firestore.Source.SERVER).await() }
                .getOrElse { docRef.get().await() }

            val existingVersionCode = (existing.get("latestVersionCode") as? Number)?.toInt() ?: 0
            val keepExistingRelease = latestVersion == null ||
                (existing.exists() && existingVersionCode > latestVersion.versionCode)

            val resolvedCode = when {
                keepExistingRelease && existing.exists() -> existingVersionCode
                latestVersion != null -> latestVersion.versionCode.coerceIn(0, 1_000_000)
                else -> 0
            }
            val resolvedName = when {
                keepExistingRelease && existing.exists() -> existing.getString("latestVersionName").orEmpty()
                latestVersion != null -> latestVersion.versionName
                else -> ""
            }.take(40)
            val resolvedApkUrl = when {
                keepExistingRelease && existing.exists() -> existing.getString("apkUrl").orEmpty()
                latestVersion != null -> latestVersion.apkUrl
                else -> ""
            }.take(1000)
            val resolvedReleaseUrl = when {
                keepExistingRelease && existing.exists() -> existing.getString("releaseUrl").orEmpty()
                latestVersion != null -> latestVersion.releaseUrl
                else -> ""
            }.take(1000)
            val resolvedSha256 = when {
                keepExistingRelease && existing.exists() -> existing.getString("sha256").orEmpty()
                latestVersion != null -> latestVersion.sha256
                else -> ""
            }.take(128)
            val resolvedSize = when {
                keepExistingRelease && existing.exists() -> (existing.get("sizeBytes") as? Number)?.toLong() ?: 0L
                latestVersion != null -> latestVersion.sizeBytes.coerceIn(0L, 500_000_000L)
                else -> 0L
            }
            val resolvedNotes = when {
                keepExistingRelease && existing.exists() -> existing.getString("releaseNotes").orEmpty()
                latestVersion != null -> latestVersion.releaseNotes
                else -> ""
            }.take(1500)
            val resolvedPublishedAt = when {
                keepExistingRelease && existing.exists() -> existing.getString("publishedAt").orEmpty()
                latestVersion != null -> latestVersion.publishedAt
                else -> ""
            }.take(64)

            if (existing.exists()) {
                docRef.update(
                    hashMapOf<String, Any>(
                        "updateUrl" to cleanUrl,
                        "latestVersionCode" to resolvedCode,
                        "latestVersionName" to resolvedName,
                        "apkUrl" to resolvedApkUrl,
                        "releaseUrl" to resolvedReleaseUrl,
                        "sha256" to resolvedSha256,
                        "sizeBytes" to resolvedSize,
                        "releaseNotes" to resolvedNotes,
                        "publishedAt" to resolvedPublishedAt,
                        "updatedByUid" to updatedByUid.take(128),
                        "updatedByEmail" to callerEmail,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    hashMapOf<String, Any>(
                        "updateUrl" to cleanUrl,
                        "latestVersionCode" to resolvedCode,
                        "latestVersionName" to resolvedName,
                        "apkUrl" to resolvedApkUrl,
                        "releaseUrl" to resolvedReleaseUrl,
                        "sha256" to resolvedSha256,
                        "sizeBytes" to resolvedSize,
                        "releaseNotes" to resolvedNotes,
                        "publishedAt" to resolvedPublishedAt,
                        "updatedByUid" to updatedByUid.take(128),
                        "updatedByEmail" to callerEmail,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addCloudAdmin(
        email: String,
        addedByUid: String,
        addedByEmail: String,
        adminTier: String = "LEGACY",
        aiAccessMode: String = "AUTO",
        requiredUsageHours: Long = 45L,
        note: String = ""
    ): Result<Unit> {
        val normalized = email.trim().lowercase()
        val callerNormalized = addedByEmail.trim().lowercase()
        val cleanTier = if (adminTier.uppercase() == "NEW") "NEW" else "LEGACY"
        val cleanMode = when (aiAccessMode.uppercase()) {
            "FORCE_UNLIMITED", "FORCE_LIMITED" -> aiAccessMode.uppercase()
            else -> "AUTO"
        }
        val cleanHours = requiredUsageHours.coerceIn(0L, 5000L)
        val cleanNote = note.trim().take(200)
        if (normalized.length < 5 || normalized.length > 150 || !normalized.contains("@")) {
            return Result.failure(IllegalArgumentException("Format email admin tidak valid."))
        }
        if (addedByUid.isBlank() || callerNormalized.isBlank()) {
            return Result.failure(IllegalStateException("Akun Google pengirim belum terverifikasi."))
        }
        val path = "app_admins/$normalized"
        return try {
            val docRef = adminsCollection().document(normalized)
            val existing = docRef.get(com.google.firebase.firestore.Source.SERVER).let {
                runCatching { it.await() }.getOrElse { docRef.get().await() }
            }
            if (existing.exists()) {
                docRef.update(
                    hashMapOf<String, Any>(
                        "adminTier" to cleanTier,
                        "aiAccessMode" to cleanMode,
                        "requiredUsageHours" to cleanHours,
                        "note" to cleanNote,
                        "addedByUid" to addedByUid.take(128),
                        "addedByEmail" to callerNormalized.take(150),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    hashMapOf<String, Any>(
                        "email" to normalized,
                        "adminTier" to cleanTier,
                        "aiAccessMode" to cleanMode,
                        "requiredUsageHours" to cleanHours,
                        "note" to cleanNote,
                        "addedByUid" to addedByUid.take(128),
                        "addedByEmail" to callerNormalized.take(150),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeCloudAdmin(email: String): Result<Unit> {
        val normalized = email.trim().lowercase()
        if (normalized in AdminDefaults.BUILTIN_ADMINS) {
            return Result.failure(IllegalArgumentException("Owner utama tidak dapat dihapus."))
        }
        val path = "app_admins/$normalized"
        return try {
            adminsCollection().document(normalized).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        @Suppress("unused")
        private fun DocumentSnapshot.safeEmail(): String =
            (getString("email") ?: id).trim().lowercase()
    }
}
