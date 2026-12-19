package com.example.data.prayer

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class AdzanCacheStatus(
    val regularReady: Boolean,
    val fajrReady: Boolean,
    val customReady: Boolean,
    val totalCachedBytes: Long
) {
    val allDefaultReady: Boolean get() = regularReady && fajrReady
}

object AdzanAudioManager {
    private const val DIR_NAME = "adzan"
    private const val REGULAR_FILE = "adzan_regular.mp3"
    private const val FAJR_FILE = "adzan_subuh.mp3"
    private const val CUSTOM_FILE = "adzan_custom.audio"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private fun dir(context: Context): File = File(context.filesDir, DIR_NAME).apply { mkdirs() }

    fun regularFile(context: Context): File = File(dir(context), REGULAR_FILE)
    fun fajrFile(context: Context): File = File(dir(context), FAJR_FILE)
    fun customFile(context: Context): File = File(dir(context), CUSTOM_FILE)

    fun getCacheStatus(context: Context, customPath: String): AdzanCacheStatus {
        val reg = regularFile(context)
        val fajr = fajrFile(context)
        val custom = if (customPath.isNotBlank()) File(customPath) else customFile(context)
        val regOk = reg.exists() && reg.length() > 10_000L
        val fajrOk = fajr.exists() && fajr.length() > 10_000L
        val customOk = custom.exists() && custom.length() > 10_000L
        val total = (if (regOk) reg.length() else 0L) +
            (if (fajrOk) fajr.length() else 0L) +
            (if (customOk) custom.length() else 0L)
        return AdzanCacheStatus(regOk, fajrOk, customOk, total)
    }

    /**
     * Resolves local file path first (custom -> cached default), else returns HTTPS URL to stream.
     */
    fun resolveSource(context: Context, prayer: PrayerName, customPath: String): String {
        if (customPath.isNotBlank()) {
            val custom = File(customPath)
            if (custom.exists() && custom.length() > 10_000L) {
                return custom.absolutePath
            }
        }
        val cached = if (prayer == PrayerName.SUBUH) fajrFile(context) else regularFile(context)
        if (cached.exists() && cached.length() > 10_000L) {
            return cached.absolutePath
        }
        return if (prayer == PrayerName.SUBUH) PrayerDefaults.ADZAN_FAJR_URL else PrayerDefaults.ADZAN_REGULAR_URL
    }

    suspend fun downloadDefaultAudios(context: Context): Result<AdzanCacheStatus> = withContext(Dispatchers.IO) {
        try {
            val regOk = downloadFile(PrayerDefaults.ADZAN_REGULAR_URL, regularFile(context))
            val fajrOk = downloadFile(PrayerDefaults.ADZAN_FAJR_URL, fajrFile(context))
            if (!regOk && !fajrOk) {
                return@withContext Result.failure(
                    IllegalStateException("Gagal mengunduh audio adzan. Periksa koneksi internet Anda lalu coba lagi.")
                )
            }
            Result.success(getCacheStatus(context, ""))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Gagal mengunduh audio adzan.", e))
        }
    }

    private fun downloadFile(url: String, target: File): Boolean {
        val temp = File(target.parentFile, "${target.name}.tmp")
        return try {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return false
                val body = resp.body ?: return false
                body.byteStream().use { input ->
                    FileOutputStream(temp).use { output ->
                        input.copyTo(output)
                        output.flush()
                    }
                }
            }
            if (temp.length() > 10_000L) {
                if (target.exists()) target.delete()
                temp.renameTo(target)
                true
            } else {
                temp.delete()
                false
            }
        } catch (_: Exception) {
            temp.delete()
            false
        }
    }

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
