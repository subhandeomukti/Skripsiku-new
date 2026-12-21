package com.example.data.firebase

import android.os.Build
import androidx.annotation.Keep
import com.example.BuildConfig
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class UserActivityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val deviceModel: String = "",
    val appVersion: String = "",
    val loginCount: Long = 0L,
    val totalUsageSeconds: Long = 0L,
    val lastSessionSeconds: Long = 0L,
    val aiQuotaUsedWords: Long = 0L,
    val aiQuotaResetCount: Long = 0L,
    val aiQuotaResetByEmail: String = "",
    val firstLoginAt: Timestamp? = null,
    val lastLoginAt: Timestamp? = null,
    val lastActiveAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

object ActivityTimeFormatter {
    fun formatDuration(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        if (safe < 60L) return "$safe dtk"
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        val secs = safe % 60L
        return when {
            hours >= 24L -> {
                val days = hours / 24L
                val remHours = hours % 24L
                if (remHours > 0L) "$days hr $remHours jam" else "$days hr"
            }
            hours > 0L -> if (minutes > 0L) "$hours jam $minutes mnt" else "$hours jam"
            secs > 0L -> "$minutes mnt $secs dtk"
            else -> "$minutes mnt"
        }
    }

    fun formatTimestamp(timestamp: Timestamp?): String {
        val ms = timestamp?.toDate()?.time ?: return "—"
        val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))
        return fmt.format(Date(ms))
    }

    fun formatRelativeStatus(lastActiveAt: Timestamp?, nowMillis: Long = System.currentTimeMillis()): String {
        val ms = lastActiveAt?.toDate()?.time ?: return "Belum tercatat"
        val diffSec = ((nowMillis - ms) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 90L -> "Aktif sekarang"
            diffSec < 3600L -> "${diffSec / 60L} mnt lalu"
            diffSec < 86400L -> "${diffSec / 3600L} jam lalu"
            else -> "${diffSec / 86400L} hr lalu"
        }
    }

    fun isRecentlyActive(lastActiveAt: Timestamp?, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val ms = lastActiveAt?.toDate()?.time ?: return false
        return (nowMillis - ms) in 0L..90_000L
    }

    fun buildDeviceModelLabel(): String {
        val manu = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val combined = when {
            model.isBlank() -> manu.ifBlank { "Perangkat Android" }
            manu.isBlank() -> model
            model.startsWith(manu, ignoreCase = true) -> model
            else -> "$manu $model"
        }
        val os = Build.VERSION.RELEASE.orEmpty().trim()
        val label = if (os.isNotBlank()) "$combined (Android $os)" else combined
        return label.take(120)
    }

    fun buildAppVersionLabel(): String =
        "v${BuildConfig.VERSION_NAME} (#${BuildConfig.VERSION_CODE})".take(60)
}

/**
 * Repositori pencatatan log login Gmail dan pemantauan durasi pemakaian APK
 * pada koleksi `/user_activity_logs/{userId}`.
 */
class UserActivityRepository(private val db: FirebaseFirestore) {

    private val writeMutex = Mutex()

    private fun logsRef() = db.collection("user_activity_logs")

    fun observeAllUserLogs(enabled: Boolean): Flow<List<UserActivityLog>> {
        if (!enabled) return flowOf(emptyList())
        val path = "user_activity_logs"
        return callbackFlow {
            val reg = logsRef()
                .orderBy("lastActiveAt", Query.Direction.DESCENDING)
                .limit(250)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.LIST, path)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { doc ->
                        doc.toUserActivityLog()
                    }.orEmpty()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.LIST, path)
            emit(emptyList())
        }
    }

    fun observeMyActivityLog(uid: String): Flow<UserActivityLog?> {
        if (uid.isBlank()) return flowOf(null)
        val path = "user_activity_logs/$uid"
        return callbackFlow {
            val reg = logsRef().document(uid)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.GET, path)
                        trySend(null)
                        return@addSnapshotListener
                    }
                    trySend(snap?.takeIf { it.exists() }?.toUserActivityLog())
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.GET, path)
            emit(null)
        }
    }

    suspend fun recordSessionStart(
        uid: String,
        email: String,
        displayName: String,
        deviceModel: String = ActivityTimeFormatter.buildDeviceModelLabel(),
        appVersion: String = ActivityTimeFormatter.buildAppVersionLabel()
    ): Result<Unit> = writeMutex.withLock {
        if (uid.isBlank()) {
            return@withLock Result.failure(IllegalArgumentException("UID pengguna kosong."))
        }
        val cleanEmail = email.trim().lowercase().take(150)
        val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@").ifBlank { "Pengguna" } }.take(120)
        val cleanDevice = deviceModel.trim().ifBlank { "Android" }.take(120)
        val cleanVersion = appVersion.trim().ifBlank { "v${BuildConfig.VERSION_NAME}" }.take(60)
        val path = "user_activity_logs/$uid"
        return@withLock try {
            val docRef = logsRef().document(uid)
            val snap = runCatching { docRef.get(Source.SERVER).await() }
                .getOrElse { docRef.get().await() }

            if (!snap.exists()) {
                val payload = hashMapOf<String, Any>(
                    "userId" to uid.take(128),
                    "email" to cleanEmail,
                    "displayName" to cleanName,
                    "deviceModel" to cleanDevice,
                    "appVersion" to cleanVersion,
                    "loginCount" to 1L,
                    "totalUsageSeconds" to 0L,
                    "lastSessionSeconds" to 0L,
                    "aiQuotaUsedWords" to 0L,
                    "aiQuotaResetCount" to 0L,
                    "aiQuotaResetByEmail" to "",
                    "firstLoginAt" to FieldValue.serverTimestamp(),
                    "lastLoginAt" to FieldValue.serverTimestamp(),
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = hashMapOf<String, Any>(
                    "email" to cleanEmail,
                    "displayName" to cleanName,
                    "deviceModel" to cleanDevice,
                    "appVersion" to cleanVersion,
                    "loginCount" to FieldValue.increment(1L),
                    "lastSessionSeconds" to 0L,
                    "lastLoginAt" to FieldValue.serverTimestamp(),
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun flushUsageDuration(
        uid: String,
        email: String,
        displayName: String,
        deltaSeconds: Long,
        sessionSeconds: Long,
        deviceModel: String = ActivityTimeFormatter.buildDeviceModelLabel(),
        appVersion: String = ActivityTimeFormatter.buildAppVersionLabel()
    ): Result<Unit> = writeMutex.withLock {
        if (uid.isBlank()) return@withLock Result.success(Unit)
        val safeDelta = deltaSeconds.coerceIn(0L, 3600L)
        val safeSession = sessionSeconds.coerceIn(0L, 10_000_000L)
        if (safeDelta <= 0L && safeSession <= 0L) return@withLock Result.success(Unit)

        val cleanEmail = email.trim().lowercase().take(150)
        val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@").ifBlank { "Pengguna" } }.take(120)
        val cleanDevice = deviceModel.trim().ifBlank { "Android" }.take(120)
        val cleanVersion = appVersion.trim().ifBlank { "v${BuildConfig.VERSION_NAME}" }.take(60)
        val path = "user_activity_logs/$uid"
        return@withLock try {
            val docRef = logsRef().document(uid)
            val snap = runCatching { docRef.get(Source.SERVER).await() }
                .getOrElse { docRef.get().await() }

            if (!snap.exists()) {
                val payload = hashMapOf<String, Any>(
                    "userId" to uid.take(128),
                    "email" to cleanEmail,
                    "displayName" to cleanName,
                    "deviceModel" to cleanDevice,
                    "appVersion" to cleanVersion,
                    "loginCount" to 1L,
                    "totalUsageSeconds" to safeDelta,
                    "lastSessionSeconds" to safeSession,
                    "firstLoginAt" to FieldValue.serverTimestamp(),
                    "lastLoginAt" to FieldValue.serverTimestamp(),
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = hashMapOf<String, Any>(
                    "email" to cleanEmail,
                    "displayName" to cleanName,
                    "deviceModel" to cleanDevice,
                    "appVersion" to cleanVersion,
                    "totalUsageSeconds" to FieldValue.increment(safeDelta),
                    "lastSessionSeconds" to safeSession,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncAiQuotaUsedWords(
        uid: String,
        usedWords: Long
    ): Result<Unit> = writeMutex.withLock {
        if (uid.isBlank()) return@withLock Result.success(Unit)
        val safeUsed = usedWords.coerceIn(0L, 10_000_000L)
        val path = "user_activity_logs/$uid"
        return@withLock try {
            val docRef = logsRef().document(uid)
            val snap = runCatching { docRef.get(Source.SERVER).await() }
                .getOrElse { docRef.get().await() }
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "aiQuotaUsedWords" to safeUsed,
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

    suspend fun resetUserAiQuota(
        targetUserId: String,
        adminEmail: String
    ): Result<Unit> {
        if (targetUserId.isBlank()) return Result.failure(IllegalArgumentException("UID pengguna kosong."))
        val cleanAdmin = adminEmail.trim().lowercase().take(150)
        if (cleanAdmin.isBlank()) return Result.failure(IllegalArgumentException("Email admin kosong."))
        val path = "user_activity_logs/$targetUserId"
        return try {
            logsRef().document(targetUserId).update(
                mapOf(
                    "aiQuotaUsedWords" to 0L,
                    "aiQuotaResetCount" to FieldValue.increment(1L),
                    "aiQuotaResetByEmail" to cleanAdmin,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserLog(targetUserId: String): Result<Unit> {
        if (targetUserId.isBlank()) return Result.failure(IllegalArgumentException("UID kosong."))
        val path = "user_activity_logs/$targetUserId"
        return try {
            logsRef().document(targetUserId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun DocumentSnapshot.toUserActivityLog(): UserActivityLog? {
        val uid = (getString("userId") ?: id).trim()
        if (uid.isBlank()) return null
        val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        return UserActivityLog(
            id = id,
            userId = uid,
            email = getString("email").orEmpty().trim().lowercase(),
            displayName = getString("displayName").orEmpty().trim(),
            deviceModel = getString("deviceModel").orEmpty().trim(),
            appVersion = getString("appVersion").orEmpty().trim(),
            loginCount = (get("loginCount") as? Number)?.toLong() ?: 0L,
            totalUsageSeconds = (get("totalUsageSeconds") as? Number)?.toLong() ?: 0L,
            lastSessionSeconds = (get("lastSessionSeconds") as? Number)?.toLong() ?: 0L,
            aiQuotaUsedWords = (get("aiQuotaUsedWords") as? Number)?.toLong() ?: 0L,
            aiQuotaResetCount = (get("aiQuotaResetCount") as? Number)?.toLong() ?: 0L,
            aiQuotaResetByEmail = getString("aiQuotaResetByEmail").orEmpty().trim().lowercase(),
            firstLoginAt = getTimestamp("firstLoginAt", est),
            lastLoginAt = getTimestamp("lastLoginAt", est),
            lastActiveAt = getTimestamp("lastActiveAt", est),
            updatedAt = getTimestamp("updatedAt", est)
        )
    }
}
