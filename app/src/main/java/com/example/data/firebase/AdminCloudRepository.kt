package com.example.data.firebase

import android.util.Log
import com.example.data.update.AdminDefaults
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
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
    val addedByEmail: String = ""
)

/**
 * Repositori sinkronisasi daftar Gmail admin di Cloud Firestore (`/app_admins/{adminEmail}`)
 * agar email admin yang ditambahkan langsung aktif secara real-time di semua HP.
 */
class AdminCloudRepository(private val db: FirebaseFirestore) {

    private fun adminsCollection() = db.collection("app_admins")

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
                            addedByEmail = doc.getString("addedByEmail").orEmpty().trim().lowercase()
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

    suspend fun addCloudAdmin(
        email: String,
        addedByUid: String,
        addedByEmail: String
    ): Result<Unit> {
        val normalized = email.trim().lowercase()
        val callerNormalized = addedByEmail.trim().lowercase()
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
                        "addedByUid" to addedByUid.take(128),
                        "addedByEmail" to callerNormalized.take(150),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    hashMapOf<String, Any>(
                        "email" to normalized,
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
