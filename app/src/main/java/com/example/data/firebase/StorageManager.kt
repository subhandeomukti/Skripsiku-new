package com.example.data.firebase

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.export.FileImportHelper
import com.google.firebase.Firebase
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageReference
import com.google.firebase.storage.storage
import com.google.firebase.storage.storageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.io.File

data class CloudFileInfo(
    val name: String,
    val storagePath: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val contentType: String
)

class StorageManager(
    private val storageProvider: () -> StorageReference = { Firebase.storage.reference }
) {
    private val maxUploadBytes = 15L * 1024L * 1024L

    private fun safeSegment(raw: String, fallback: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._\\-]"), "_").trim('_').take(80).ifBlank { fallback }

    private fun logoRef(uid: String, docKey: String): StorageReference =
        storageProvider()
            .child("users")
            .child(uid)
            .child("documents")
            .child(safeSegment(docKey, "doc"))
            .child("logo.png")

    private fun templateFolderRef(uid: String, docKey: String): StorageReference =
        storageProvider()
            .child("users")
            .child(uid)
            .child("documents")
            .child(safeSegment(docKey, "doc"))
            .child("templates")

    private fun coverFolderRef(uid: String, docKey: String): StorageReference =
        storageProvider()
            .child("users")
            .child(uid)
            .child("documents")
            .child(safeSegment(docKey, "doc"))
            .child("covers")

    suspend fun uploadLogoFile(
        uid: String,
        docKey: String,
        localFile: File,
        onProgress: (Float) -> Unit = {}
    ): Result<CloudFileInfo> = runCloudCall("Gagal mengunggah logo ke Firebase Storage.") {
        if (uid.isBlank()) throw IllegalStateException("Sesi pengguna tidak ditemukan.")
        if (!localFile.exists() || localFile.length() == 0L) {
            throw IllegalStateException("File logo kosong atau tidak ditemukan.")
        }
        if (localFile.length() > maxUploadBytes) {
            throw IllegalStateException("Ukuran logo melebihi batas 15 MB.")
        }

        val ref = logoRef(uid, docKey)
        val metadata = storageMetadata {
            contentType = "image/png"
            setCustomMetadata("category", "logo")
            setCustomMetadata("docKey", safeSegment(docKey, "doc"))
            setCustomMetadata("originalName", localFile.name)
        }
        val task = ref.putFile(Uri.fromFile(localFile), metadata)
        task.addOnProgressListener { snap ->
            if (snap.totalByteCount > 0L) {
                onProgress((snap.bytesTransferred.toFloat() / snap.totalByteCount.toFloat()).coerceIn(0f, 1f))
            }
        }
        task.await()
        val url = ref.downloadUrl.await().toString()
        CloudFileInfo(
            name = "logo.png",
            storagePath = ref.path,
            downloadUrl = url,
            sizeBytes = localFile.length(),
            contentType = "image/png"
        )
    }

    suspend fun uploadTemplateFile(
        uid: String,
        docKey: String,
        localFile: File,
        displayName: String,
        onProgress: (Float) -> Unit = {}
    ): Result<CloudFileInfo> = runCloudCall("Gagal mengunggah template ke Firebase Storage.") {
        if (uid.isBlank()) throw IllegalStateException("Sesi pengguna tidak ditemukan.")
        if (!localFile.exists() || localFile.length() == 0L) {
            throw IllegalStateException("File template kosong atau tidak ditemukan.")
        }
        if (localFile.length() > maxUploadBytes) {
            throw IllegalStateException("Ukuran template melebihi batas 15 MB.")
        }

        val safeName = safeSegment(displayName, localFile.name)
        val contentTypeStr = guessMimeType(safeName)
        val ref = templateFolderRef(uid, docKey).child(safeName)
        val metadata = storageMetadata {
            contentType = contentTypeStr
            setCustomMetadata("category", "template")
            setCustomMetadata("docKey", safeSegment(docKey, "doc"))
            setCustomMetadata("originalName", displayName.take(150))
        }
        val task = ref.putFile(Uri.fromFile(localFile), metadata)
        task.addOnProgressListener { snap ->
            if (snap.totalByteCount > 0L) {
                onProgress((snap.bytesTransferred.toFloat() / snap.totalByteCount.toFloat()).coerceIn(0f, 1f))
            }
        }
        task.await()
        val url = ref.downloadUrl.await().toString()
        CloudFileInfo(
            name = displayName.ifBlank { safeName },
            storagePath = ref.path,
            downloadUrl = url,
            sizeBytes = localFile.length(),
            contentType = contentTypeStr
        )
    }

    suspend fun uploadCoverUri(
        context: Context,
        uid: String,
        docKey: String,
        uri: Uri,
        onProgress: (Float) -> Unit = {}
    ): Result<CloudFileInfo> = runCloudCall("Gagal mengunggah berkas cover ke Firebase Storage.") {
        if (uid.isBlank()) throw IllegalStateException("Sesi pengguna tidak ditemukan.")
        val originalName = FileImportHelper.queryDisplayName(context, uri)
        val safeName = safeSegment(originalName, "cover_${System.currentTimeMillis()}")
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Tidak dapat membaca berkas cover.")
        if (bytes.isEmpty()) throw IllegalStateException("Berkas cover kosong.")
        if (bytes.size.toLong() > maxUploadBytes) {
            throw IllegalStateException("Ukuran berkas cover melebihi batas 15 MB.")
        }

        val mime = context.contentResolver.getType(uri)?.takeIf { it.isNotBlank() } ?: guessMimeType(safeName)
        val ref = coverFolderRef(uid, docKey).child(safeName)
        val metadata = storageMetadata {
            contentType = mime
            setCustomMetadata("category", "cover")
            setCustomMetadata("docKey", safeSegment(docKey, "doc"))
            setCustomMetadata("originalName", originalName.take(150))
        }
        val task = ref.putBytes(bytes, metadata)
        task.addOnProgressListener { snap ->
            if (snap.totalByteCount > 0L) {
                onProgress((snap.bytesTransferred.toFloat() / snap.totalByteCount.toFloat()).coerceIn(0f, 1f))
            }
        }
        task.await()
        val url = ref.downloadUrl.await().toString()
        CloudFileInfo(
            name = originalName.ifBlank { safeName },
            storagePath = ref.path,
            downloadUrl = url,
            sizeBytes = bytes.size.toLong(),
            contentType = mime
        )
    }

    suspend fun listDocumentFiles(uid: String, docKey: String): Result<List<CloudFileInfo>> {
        if (uid.isBlank()) return Result.success(emptyList())
        return try {
            val items = mutableListOf<CloudFileInfo>()
            val logo = logoRef(uid, docKey)
            runCatching {
                val meta = logo.metadata.await()
                val url = logo.downloadUrl.await().toString()
                items.add(
                    CloudFileInfo(
                        name = meta.getCustomMetadata("originalName")?.ifBlank { null } ?: "logo.png",
                        storagePath = logo.path,
                        downloadUrl = url,
                        sizeBytes = meta.sizeBytes,
                        contentType = meta.contentType.orEmpty()
                    )
                )
            }

            runCatching { listFolderItems(templateFolderRef(uid, docKey), items) }
            runCatching { listFolderItems(coverFolderRef(uid, docKey), items) }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(emptyList())
        }
    }

    suspend fun downloadLogoIfMissing(context: Context, uid: String, docKey: String, localPath: String): String {
        val current = localPath.takeIf { it.isNotBlank() }?.let { File(it) }
        if (current != null && current.exists() && current.length() > 0L) return current.absolutePath
        if (uid.isBlank() || docKey.isBlank()) return localPath

        return try {
            val dir = File(context.filesDir, "logos").apply { mkdirs() }
            val dest = File(dir, "logo_${safeSegment(docKey, "doc")}.png")
            logoRef(uid, docKey).getFile(dest).await()
            if (dest.exists() && dest.length() > 0L) dest.absolutePath else localPath
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            localPath
        }
    }

    suspend fun downloadTemplateIfMissing(
        context: Context,
        uid: String,
        docKey: String,
        templateName: String
    ): File? {
        if (uid.isBlank() || docKey.isBlank() || templateName.isBlank()) return null
        val dir = File(context.filesDir, "templates").apply { mkdirs() }
        val safeName = safeSegment(templateName, "template.docx")
        val dest = File(dir, "tpl_${safeSegment(docKey, "doc")}_$safeName")
        if (dest.exists() && dest.length() > 0L) return dest

        return try {
            templateFolderRef(uid, docKey).child(safeName).getFile(dest).await()
            dest.takeIf { it.exists() && it.length() > 0L }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun deleteFile(storagePath: String): Result<Unit> =
        runCloudCall("Gagal menghapus berkas dari Firebase Storage.") {
            if (storagePath.isBlank()) return@runCloudCall Unit
            storageProvider().child(storagePath.trimStart('/')).delete().await()
            Unit
        }

    suspend fun deleteDocumentFolder(uid: String, docId: String) {
        if (uid.isBlank() || docId.isBlank()) return
        runCatching {
            val files = listDocumentFiles(uid, docId).getOrDefault(emptyList())
            for (f in files) {
                runCatching { storageProvider().child(f.storagePath.trimStart('/')).delete().await() }
            }
        }
    }

    suspend fun uploadReportAttachment(
        context: Context,
        uid: String,
        reportId: String,
        folder: String,
        uri: Uri,
        onProgress: (Float) -> Unit = {}
    ): Result<CloudFileInfo> = runCloudCall("Gagal mengunggah berkas laporan ke Firebase Storage.") {
        if (uid.isBlank()) throw IllegalStateException("Sesi pengguna tidak ditemukan.")
        val originalName = FileImportHelper.queryDisplayName(context, uri)
        val safeName = safeSegment(originalName, "file_${System.currentTimeMillis()}")
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Tidak dapat membaca berkas yang dipilih.")
        if (bytes.isEmpty()) throw IllegalStateException("Berkas kosong.")
        if (bytes.size.toLong() > maxUploadBytes) {
            throw IllegalStateException("Ukuran berkas melebihi batas 15 MB.")
        }
        val mime = context.contentResolver.getType(uri)?.takeIf { it.isNotBlank() } ?: guessMimeType(safeName)
        val allowed = mime.startsWith("image/") ||
            mime == "application/pdf" ||
            mime == "text/plain" ||
            mime == "application/msword" ||
            mime == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" ||
            mime == "application/octet-stream"
        if (!allowed) {
            throw IllegalStateException("Format berkas tidak didukung. Gunakan PDF, DOCX, DOC, atau gambar.")
        }
        val ref = storageProvider()
            .child("reports")
            .child(uid)
            .child(safeSegment(reportId, "rep"))
            .child(safeSegment(folder, "files"))
            .child(safeName)
        val metadata = storageMetadata {
            contentType = mime
            setCustomMetadata("category", safeSegment(folder, "report"))
            setCustomMetadata("originalName", originalName.take(150))
        }
        val task = ref.putBytes(bytes, metadata)
        task.addOnProgressListener { snap ->
            if (snap.totalByteCount > 0L) {
                onProgress((snap.bytesTransferred.toFloat() / snap.totalByteCount.toFloat()).coerceIn(0f, 1f))
            }
        }
        task.await()
        val url = ref.downloadUrl.await().toString()
        CloudFileInfo(
            name = originalName.ifBlank { safeName },
            storagePath = ref.path,
            downloadUrl = url,
            sizeBytes = bytes.size.toLong(),
            contentType = mime
        )
    }

    private suspend fun listFolderItems(folder: StorageReference, out: MutableList<CloudFileInfo>) {
        val list = runCatching { folder.listAll().await() }.getOrNull() ?: return
        for (item in list.items) {
            runCatching {
                val meta = item.metadata.await()
                val url = item.downloadUrl.await().toString()
                out.add(
                    CloudFileInfo(
                        name = meta.getCustomMetadata("originalName")?.ifBlank { null } ?: item.name,
                        storagePath = item.path,
                        downloadUrl = url,
                        sizeBytes = meta.sizeBytes,
                        contentType = meta.contentType.orEmpty()
                    )
                )
            }
        }
    }

    private suspend fun <T> runCloudCall(fallbackMsg: String, block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("StorageManager", fallbackMsg, e)
            Result.failure(IllegalStateException(readableStorageMessage(e, fallbackMsg), e))
        }
    }

    private fun guessMimeType(name: String): String {
        val lower = name.lowercase()
        return when {
            lower.endsWith(".png") -> "image/png"
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
            lower.endsWith(".webp") -> "image/webp"
            lower.endsWith(".pdf") -> "application/pdf"
            lower.endsWith(".docx") -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            lower.endsWith(".doc") -> "application/msword"
            lower.endsWith(".txt") -> "text/plain"
            else -> "application/octet-stream"
        }
    }
}

fun readableStorageMessage(error: Throwable, fallback: String = "Terjadi kesalahan Firebase Storage."): String {
    return when (error) {
        is StorageException -> when (error.errorCode) {
            StorageException.ERROR_BUCKET_NOT_FOUND,
            StorageException.ERROR_PROJECT_NOT_FOUND ->
                "Firebase Storage belum diaktifkan di konsol Firebase (bucket tidak ditemukan)."
            StorageException.ERROR_NOT_AUTHENTICATED ->
                "Kamu harus masuk terlebih dahulu untuk mengunggah berkas."
            StorageException.ERROR_NOT_AUTHORIZED ->
                "Izin Firebase Storage ditolak. Terapkan aturan storage.rules di Firebase Console."
            StorageException.ERROR_OBJECT_NOT_FOUND ->
                "Berkas tidak ditemukan di Firebase Storage."
            StorageException.ERROR_QUOTA_EXCEEDED ->
                "Kuota penyimpanan Firebase Storage telah penuh."
            StorageException.ERROR_RETRY_LIMIT_EXCEEDED ->
                "Koneksi terputus saat mengunggah. Silakan coba lagi."
            else -> error.localizedMessage ?: fallback
        }
        else -> error.localizedMessage ?: fallback
    }
}
