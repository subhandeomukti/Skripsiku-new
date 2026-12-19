package com.example.data.prayer

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class AdzanCacheStatus(
    val bundledReady: Boolean = true,
    val customReady: Boolean = false,
    val totalCachedBytes: Long = 0L
) {
    val allDefaultReady: Boolean get() = bundledReady
}

object AdzanAudioManager {
    private const val DIR_NAME = "adzan"
    private const val CUSTOM_FILE = "adzan_custom.audio"

    private fun dir(context: Context): File = File(context.filesDir, DIR_NAME).apply { mkdirs() }

    fun customFile(context: Context): File = File(dir(context), CUSTOM_FILE)

    fun getCacheStatus(context: Context, customPath: String): AdzanCacheStatus {
        val custom = if (customPath.isNotBlank()) File(customPath) else customFile(context)
        val customOk = custom.exists() && custom.length() > 10_000L
        return AdzanCacheStatus(
            bundledReady = true,
            customReady = customOk,
            totalCachedBytes = if (customOk) custom.length() else 0L
        )
    }

    /**
     * Returns a custom local file path if the user picked one and it exists;
     * otherwise returns null to play the bundled Makkah Adzan (`R.raw.adzan_mecca`).
     */
    fun resolveCustomFile(customPath: String): File? {
        if (customPath.isBlank()) return null
        val custom = File(customPath)
        return if (custom.exists() && custom.length() > 10_000L) custom else null
    }

    val bundledRawResId: Int get() = R.raw.adzan_mecca

    suspend fun importCustomAudio(context: Context, uri: Uri): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            try {
                val displayName = queryDisplayName(context, uri).ifBlank { "Adzan Kustom" }
                val dest = customFile(context)
                val temp = File(dest.parentFile, "${dest.name}.tmp")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(temp).use { output ->
                        input.copyTo(output)
                        output.flush()
                    }
                } ?: return@withContext Result.failure(IllegalStateException("File audio tidak dapat dibaca."))
                if (temp.length() <= 10_000L) {
                    temp.delete()
                    return@withContext Result.failure(IllegalStateException("Ukuran file audio terlalu kecil atau rusak."))
                }
                if (dest.exists()) dest.delete()
                temp.renameTo(dest)
                Result.success(dest.absolutePath to displayName)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(IllegalStateException(e.localizedMessage ?: "Gagal menyimpan file audio adzan.", e))
            }
        }

    fun clearCustomAudio(context: Context) {
        val file = customFile(context)
        if (file.exists()) file.delete()
    }

    private fun queryDisplayName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) c.getString(idx).orEmpty() else ""
            }.orEmpty()
        }.getOrDefault("")
    }
}
