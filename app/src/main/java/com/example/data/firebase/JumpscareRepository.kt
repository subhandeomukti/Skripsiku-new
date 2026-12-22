package com.example.data.firebase

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.export.FileImportHelper
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.storage.StorageReference
import com.google.firebase.storage.storage
import com.google.firebase.storage.storageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max

enum class JumpscareMediaType(val raw: String, val label: String) {
    NONE("NONE", "Belum ada media"),
    IMAGE("IMAGE", "Foto"),
    VIDEO("VIDEO", "Video");

    companion object {
        fun fromRaw(raw: String?): JumpscareMediaType =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class JumpscareStorageMode(val raw: String, val label: String) {
    NONE("NONE", "-"),
    URL("URL", "Firebase Storage"),
    INLINE("INLINE", "Cloud Firestore"),
    CHUNKS("CHUNKS", "Cloud Firestore");

    companion object {
        fun fromRaw(raw: String?): JumpscareStorageMode =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: NONE
    }
}

data class JumpscareConfig(
    val active: Boolean = false,
    val triggerNonce: Int = 0,
    val mediaType: JumpscareMediaType = JumpscareMediaType.NONE,
    val storageMode: JumpscareStorageMode = JumpscareStorageMode.NONE,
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
    val updatedByEmail: String = ""
) {
    val hasMedia: Boolean
        get() = mediaType != JumpscareMediaType.NONE && (
            (storageMode == JumpscareStorageMode.URL && mediaUrl.isNotBlank()) ||
                (storageMode == JumpscareStorageMode.INLINE && mediaBase64.isNotBlank()) ||
                (storageMode == JumpscareStorageMode.CHUNKS && chunkCount > 0)
            )
}

/**
 * Repositori sinkronisasi fitur jumpscare khusus Founder (`/app_config/jumpscare`).
 * Mendukung upload foto & video via Firebase Storage, dengan fallback otomatis ke
 * Cloud Firestore (inline terkompresi untuk foto / potongan chunk untuk video <= 6 MB)
 * agar tetap berfungsi meskipun aturan Storage belum diaktifkan di konsol Firebase.
 */
class JumpscareRepository(
    private val db: FirebaseFirestore,
    private val storageProvider: () -> StorageReference = { Firebase.storage.reference }
) {
    private val configDoc get() = db.collection("app_config").document("jumpscare")
    private val chunksCol get() = configDoc.collection("chunks")

    companion object {
        private const val TAG = "JumpscareRepo"
        private const val MAX_STORAGE_BYTES = 19L * 1024L * 1024L
        private const val MAX_INLINE_BASE64_CHARS = 620_000
        private const val MAX_CHUNK_BASE64_CHARS = 450_000
        private const val MAX_CHUNKS = 18 // ~6 MB raw video fallback
        private const val MAX_IMAGE_DIM = 1080
    }

    fun observeJumpscareConfig(): Flow<JumpscareConfig?> {
        val path = "app_config/jumpscare"
        return callbackFlow {
            val reg = configDoc.addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.GET, path)
                    trySend(null)
                    return@addSnapshotListener
                }
                if (snap == null || !snap.exists()) {
                    trySend(null)
                    return@addSnapshotListener
                }
                val cfg = JumpscareConfig(
                    active = snap.getBoolean("active") ?: false,
                    triggerNonce = (snap.get("triggerNonce") as? Number)?.toInt() ?: 0,
                    mediaType = JumpscareMediaType.fromRaw(snap.getString("mediaType")),
                    storageMode = JumpscareStorageMode.fromRaw(snap.getString("storageMode")),
                    mediaUrl = snap.getString("mediaUrl").orEmpty().trim(),
                    storagePath = snap.getString("storagePath").orEmpty().trim(),
                    mediaBase64 = snap.getString("mediaBase64").orEmpty(),
                    mimeType = snap.getString("mimeType").orEmpty().trim(),
                    fileName = snap.getString("fileName").orEmpty().trim(),
                    fileSizeBytes = (snap.get("fileSizeBytes") as? Number)?.toLong() ?: 0L,
                    chunkCount = (snap.get("chunkCount") as? Number)?.toInt() ?: 0,
                    mediaVersion = (snap.get("mediaVersion") as? Number)?.toInt() ?: 0,
                    caption = snap.getString("caption").orEmpty().trim(),
                    durationSeconds = ((snap.get("durationSeconds") as? Number)?.toInt() ?: 5).coerceIn(1, 30),
                    playSound = snap.getBoolean("playSound") ?: true,
                    enableShake = snap.getBoolean("enableShake") ?: true,
                    triggeredAtMillis = snap.getTimestamp("triggeredAt")?.toDate()?.time ?: 0L,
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

    suspend fun uploadAndSaveMedia(
        context: Context,
        uri: Uri,
        isVideo: Boolean,
        caption: String,
        durationSeconds: Int,
        playSound: Boolean,
        enableShake: Boolean,
        founderUid: String,
        founderEmail: String,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): Result<JumpscareConfig> = withContext(Dispatchers.IO) {
        val cleanEmail = founderEmail.trim().lowercase().take(150)
        if (founderUid.isBlank() || cleanEmail.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Akun Founder belum terverifikasi."))
        }
        val path = "app_config/jumpscare"
        try {
            onProgress(0.05f, "Membaca berkas media…")
            val originalName = FileImportHelper.queryDisplayName(context, uri)
                .ifBlank { if (isVideo) "jumpscare.mp4" else "jumpscare.jpg" }
                .take(180)
            val rawMime = context.contentResolver.getType(uri).orEmpty().trim().lowercase()
            val resolvedMime = when {
                isVideo -> rawMime.takeIf { it.startsWith("video/") } ?: "video/mp4"
                else -> rawMime.takeIf { it.startsWith("image/") } ?: "image/jpeg"
            }

            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalStateException("Tidak dapat membaca media yang dipilih."))
            if (rawBytes.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Berkas media kosong."))
            }
            if (rawBytes.size.toLong() > MAX_STORAGE_BYTES) {
                return@withContext Result.failure(
                    IllegalStateException("Ukuran media melebihi batas 19 MB. Pilih file yang lebih ringkas.")
                )
            }

            val existingSnap = runCatching { configDoc.get(Source.SERVER).await() }
                .getOrElse { configDoc.get().await() }
            val oldStoragePath = existingSnap.getString("storagePath").orEmpty()
            val oldChunkCount = (existingSnap.get("chunkCount") as? Number)?.toInt() ?: 0
            val existingNonce = (existingSnap.get("triggerNonce") as? Number)?.toInt() ?: 0
            val nextVersion = ((existingSnap.get("mediaVersion") as? Number)?.toInt() ?: 0) + 1

            val uploadBytes = if (!isVideo) {
                onProgress(0.15f, "Mengoptimalkan foto…")
                compressImageForUpload(rawBytes) ?: rawBytes
            } else {
                rawBytes
            }
            val uploadMime = if (!isVideo) "image/jpeg" else resolvedMime
            val ext = if (isVideo) {
                when {
                    uploadMime.contains("webm") -> "webm"
                    uploadMime.contains("quicktime") || originalName.lowercase().endsWith(".mov") -> "mov"
                    else -> "mp4"
                }
            } else "jpg"

            var storageMode = JumpscareStorageMode.NONE
            var mediaUrl = ""
            var newStoragePath = ""
            var inlineBase64 = ""
            var chunkCount = 0

            // 1) Coba upload utama ke Firebase Storage
            onProgress(0.25f, "Mengunggah ke Firebase Storage…")
            val candidatePath = "jumpscare_media/active_${nextVersion}_${System.currentTimeMillis()}.$ext"
            val storageAttempt = runCatching {
                val ref = storageProvider().child(candidatePath)
                val meta = storageMetadata {
                    contentType = uploadMime
                    setCustomMetadata("category", "jumpscare")
                    setCustomMetadata("originalName", originalName.take(120))
                }
                val task = ref.putBytes(uploadBytes, meta)
                task.addOnProgressListener { snap ->
                    if (snap.totalByteCount > 0L) {
                        val frac = snap.bytesTransferred.toFloat() / snap.totalByteCount.toFloat()
                        onProgress(0.25f + frac * 0.55f, "Mengunggah media (${(frac * 100).toInt()}%)…")
                    }
                }
                task.await()
                val dlUrl = ref.downloadUrl.await().toString()
                Pair(dlUrl, ref.path)
            }

            if (storageAttempt.isSuccess) {
                val (dlUrl, sp) = storageAttempt.getOrThrow()
                storageMode = JumpscareStorageMode.URL
                mediaUrl = dlUrl
                newStoragePath = sp
            } else {
                val storageErr = storageAttempt.exceptionOrNull()
                Log.w(TAG, "Storage upload gagal, mencoba fallback Firestore", storageErr)
                if (!isVideo) {
                    // Fallback inline JPEG terkompresi untuk foto
                    onProgress(0.50f, "Menyimpan foto ke Cloud Firestore…")
                    val compactBytes = compressImageUnderLimit(rawBytes, maxBase64Chars = MAX_INLINE_BASE64_CHARS)
                        ?: return@withContext Result.failure(
                            IllegalStateException("Foto terlalu besar untuk disimpan otomatis. Pilih foto lain atau terapkan storage.rules.")
                        )
                    inlineBase64 = Base64.encodeToString(compactBytes, Base64.NO_WRAP)
                    storageMode = JumpscareStorageMode.INLINE
                } else {
                    // Fallback potongan chunk Base64 untuk video pendek (<= ~6 MB)
                    val encoded = Base64.encodeToString(uploadBytes, Base64.NO_WRAP)
                    val totalChunks = (encoded.length + MAX_CHUNK_BASE64_CHARS - 1) / MAX_CHUNK_BASE64_CHARS
                    if (totalChunks > MAX_CHUNKS) {
                        return@withContext Result.failure(
                            IllegalStateException(
                                "Firebase Storage belum mengizinkan upload video dan ukuran video terlalu besar (> 6 MB) untuk cadangan Firestore. " +
                                    "Gunakan video lebih pendek (<= 6 MB) atau terapkan file storage.rules di Firebase Console."
                            )
                        )
                    }
                    for (idx in 0 until totalChunks) {
                        val start = idx * MAX_CHUNK_BASE64_CHARS
                        val end = (start + MAX_CHUNK_BASE64_CHARS).coerceAtMost(encoded.length)
                        val chunkStr = encoded.substring(start, end)
                        val chunkData = hashMapOf<String, Any>(
                            "index" to idx,
                            "mediaVersion" to nextVersion,
                            "data" to chunkStr,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        chunksCol.document("chunk_$idx").set(chunkData).await()
                        val frac = (idx + 1).toFloat() / totalChunks.toFloat()
                        onProgress(0.35f + frac * 0.50f, "Menyimpan video (${idx + 1}/$totalChunks)…")
                    }
                    storageMode = JumpscareStorageMode.CHUNKS
                    chunkCount = totalChunks
                }
            }

            onProgress(0.90f, "Menyimpan konfigurasi…")
            val mediaType = if (isVideo) JumpscareMediaType.VIDEO else JumpscareMediaType.IMAGE
            val cleanCaption = caption.trim().take(160)
            val safeDuration = durationSeconds.coerceIn(1, 30)
            val finalSizeBytes = when (storageMode) {
                JumpscareStorageMode.INLINE -> (inlineBase64.length * 3L) / 4L
                else -> uploadBytes.size.toLong()
            }.coerceIn(0L, 25_000_000L)

            val docData = hashMapOf<String, Any>(
                "active" to false,
                "triggerNonce" to existingNonce.coerceIn(0, 10_000_000),
                "mediaType" to mediaType.raw,
                "storageMode" to storageMode.raw,
                "mediaUrl" to mediaUrl.take(1500),
                "storagePath" to newStoragePath.take(400),
                "mediaBase64" to inlineBase64,
                "mimeType" to uploadMime.take(120),
                "fileName" to originalName.take(200),
                "fileSizeBytes" to finalSizeBytes,
                "chunkCount" to chunkCount,
                "mediaVersion" to nextVersion,
                "caption" to cleanCaption,
                "durationSeconds" to safeDuration,
                "playSound" to playSound,
                "enableShake" to enableShake,
                "updatedByUid" to founderUid.take(128),
                "updatedByEmail" to cleanEmail,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingSnap.exists()) {
                configDoc.update(docData).await()
            } else {
                docData["createdAt"] = FieldValue.serverTimestamp()
                configDoc.set(docData).await()
            }

            // Bersihkan berkas lama di background best-effort
            if (oldStoragePath.isNotBlank() && oldStoragePath != newStoragePath) {
                runCatching { storageProvider().child(oldStoragePath.trimStart('/')).delete().await() }
            }
            if (oldChunkCount > chunkCount) {
                for (i in chunkCount until oldChunkCount) {
                    runCatching { chunksCol.document("chunk_$i").delete().await() }
                }
            }

            onProgress(1f, "Media tersimpan!")
            Result.success(
                JumpscareConfig(
                    active = false,
                    triggerNonce = existingNonce,
                    mediaType = mediaType,
                    storageMode = storageMode,
                    mediaUrl = mediaUrl,
                    storagePath = newStoragePath,
                    mediaBase64 = inlineBase64,
                    mimeType = uploadMime,
                    fileName = originalName,
                    fileSizeBytes = finalSizeBytes,
                    chunkCount = chunkCount,
                    mediaVersion = nextVersion,
                    caption = cleanCaption,
                    durationSeconds = safeDuration,
                    playSound = playSound,
                    enableShake = enableShake,
                    updatedByEmail = cleanEmail
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Gagal mengunggah media jumpscare.", e))
        }
    }

    suspend fun triggerJumpscare(
        caption: String,
        durationSeconds: Int,
        playSound: Boolean,
        enableShake: Boolean,
        founderUid: String,
        founderEmail: String
    ): Result<Int> {
        val cleanEmail = founderEmail.trim().lowercase().take(150)
        if (founderUid.isBlank() || cleanEmail.isBlank()) {
            return Result.failure(IllegalStateException("Akun Founder belum terverifikasi."))
        }
        val path = "app_config/jumpscare"
        return try {
            val snap = runCatching { configDoc.get(Source.SERVER).await() }
                .getOrElse { configDoc.get().await() }
            if (!snap.exists() || JumpscareMediaType.fromRaw(snap.getString("mediaType")) == JumpscareMediaType.NONE) {
                return Result.failure(IllegalStateException("Upload foto atau video jumpscare terlebih dahulu."))
            }
            val nextNonce = ((snap.get("triggerNonce") as? Number)?.toInt() ?: 0) + 1
            configDoc.update(
                hashMapOf<String, Any>(
                    "active" to true,
                    "triggerNonce" to nextNonce,
                    "caption" to caption.trim().take(160),
                    "durationSeconds" to durationSeconds.coerceIn(1, 30),
                    "playSound" to playSound,
                    "enableShake" to enableShake,
                    "triggeredAt" to FieldValue.serverTimestamp(),
                    "updatedByUid" to founderUid.take(128),
                    "updatedByEmail" to cleanEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(nextNonce)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Gagal memicu jumpscare.", e))
        }
    }

    suspend fun deactivateJumpscare(
        founderUid: String,
        founderEmail: String
    ): Result<Unit> {
        val cleanEmail = founderEmail.trim().lowercase().take(150)
        val path = "app_config/jumpscare"
        return try {
            val snap = runCatching { configDoc.get(Source.SERVER).await() }
                .getOrElse { configDoc.get().await() }
            if (!snap.exists()) return Result.success(Unit)
            configDoc.update(
                hashMapOf<String, Any>(
                    "active" to false,
                    "updatedByUid" to founderUid.take(128),
                    "updatedByEmail" to cleanEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteJumpscareMedia(
        founderUid: String,
        founderEmail: String
    ): Result<Unit> {
        val cleanEmail = founderEmail.trim().lowercase().take(150)
        val path = "app_config/jumpscare"
        return try {
            val snap = runCatching { configDoc.get(Source.SERVER).await() }
                .getOrElse { configDoc.get().await() }
            if (!snap.exists()) return Result.success(Unit)
            val oldStoragePath = snap.getString("storagePath").orEmpty()
            val oldChunkCount = (snap.get("chunkCount") as? Number)?.toInt() ?: 0
            if (oldStoragePath.isNotBlank()) {
                runCatching { storageProvider().child(oldStoragePath.trimStart('/')).delete().await() }
            }
            for (i in 0 until oldChunkCount) {
                runCatching { chunksCol.document("chunk_$i").delete().await() }
            }
            configDoc.update(
                hashMapOf<String, Any>(
                    "active" to false,
                    "mediaType" to JumpscareMediaType.NONE.raw,
                    "storageMode" to JumpscareStorageMode.NONE.raw,
                    "mediaUrl" to "",
                    "storagePath" to "",
                    "mediaBase64" to "",
                    "mimeType" to "",
                    "fileName" to "",
                    "fileSizeBytes" to 0L,
                    "chunkCount" to 0,
                    "caption" to "",
                    "updatedByUid" to founderUid.take(128),
                    "updatedByEmail" to cleanEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveChunkedMediaToFile(context: Context, config: JumpscareConfig): File? =
        withContext(Dispatchers.IO) {
            if (config.storageMode != JumpscareStorageMode.CHUNKS || config.chunkCount <= 0) return@withContext null
            val ext = when {
                config.mimeType.contains("webm") -> "webm"
                config.mimeType.contains("quicktime") -> "mov"
                config.mediaType == JumpscareMediaType.VIDEO -> "mp4"
                else -> "jpg"
            }
            val dir = File(context.cacheDir, "jumpscare_media").apply { mkdirs() }
            val outFile = File(dir, "js_v${config.mediaVersion}.$ext")
            if (outFile.exists() && outFile.length() > 0L) return@withContext outFile

            try {
                val sb = StringBuilder(config.chunkCount * MAX_CHUNK_BASE64_CHARS)
                for (i in 0 until config.chunkCount) {
                    val doc = chunksCol.document("chunk_$i").get().await()
                    val part = doc.getString("data").orEmpty()
                    if (part.isBlank()) return@withContext null
                    sb.append(part)
                }
                val bytes = Base64.decode(sb.toString(), Base64.DEFAULT)
                if (bytes.isEmpty()) return@withContext null
                // Bersihkan file cache versi lama
                dir.listFiles()?.filter { it.name != outFile.name }?.forEach { runCatching { it.delete() } }
                outFile.writeBytes(bytes)
                outFile
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gagal menyusun ulang video jumpscare dari Firestore chunks", e)
                null
            }
        }

    private fun compressImageForUpload(rawBytes: ByteArray): ByteArray? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        val maxSrc = max(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (maxSrc / sample > MAX_IMAGE_DIM * 2) sample *= 2
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts) ?: return null
        val scaled = scaleBitmapDown(bmp, MAX_IMAGE_DIM)
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        if (scaled !== bmp) scaled.recycle()
        bmp.recycle()
        out.toByteArray()
    }.getOrNull()

    private fun compressImageUnderLimit(rawBytes: ByteArray, maxBase64Chars: Int): ByteArray? = runCatching {
        val maxRawBytes = (maxBase64Chars * 3) / 4
        val dims = listOf(1024, 860, 720, 600)
        val qualities = listOf(80, 68, 56, 44, 34)
        for (dim in dims) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val maxSrc = max(bounds.outWidth, bounds.outHeight)
            var sample = 1
            while (maxSrc / sample > dim * 2) sample *= 2
            val bmp = BitmapFactory.decodeByteArray(
                rawBytes,
                0,
                rawBytes.size,
                BitmapFactory.Options().apply { inSampleSize = sample }
            ) ?: return null
            val scaled = scaleBitmapDown(bmp, dim)
            for (q in qualities) {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
                val arr = out.toByteArray()
                if (arr.size <= maxRawBytes) {
                    if (scaled !== bmp) scaled.recycle()
                    bmp.recycle()
                    return arr
                }
            }
            if (scaled !== bmp) scaled.recycle()
            bmp.recycle()
        }
        null
    }.getOrNull()

    private fun scaleBitmapDown(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        val longest = max(w, h)
        if (longest <= maxDim || longest <= 0) return src
        val ratio = maxDim.toFloat() / longest.toFloat()
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, newW, newH, true)
    }
}
