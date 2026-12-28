package com.aistudio.skripsiku.admin.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.aistudio.skripsiku.admin.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

data class AdminRemoteVersion(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val releaseUrl: String,
    val sha256: String,
    val sizeBytes: Long,
    val releaseNotes: String,
    val publishedAt: String
) {
    val isUpdateAvailable: Boolean
        get() = versionCode > BuildConfig.VERSION_CODE
}

data class AdminSelfUpdateUiState(
    val isChecking: Boolean = false,
    val availableUpdate: AdminRemoteVersion? = null,
    val showDialog: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val readyApkFile: File? = null,
    val needsInstallPermission: Boolean = false,
    val errorMessage: String? = null,
    val lastCheckedLabel: String = ""
)

class AdminSelfUpdateManager {

    companion object {
        const val ADMIN_VERSION_JSON_URL =
            "https://github.com/subhandeomukti/Skripsiku-new/releases/download/admin-latest/admin-version.json"
        const val ADMIN_RELEASES_API_URL =
            "https://api.github.com/repos/subhandeomukti/Skripsiku-new/releases/tags/admin-latest"
        const val ADMIN_FALLBACK_APK_URL =
            "https://github.com/subhandeomukti/Skripsiku-new/releases/download/admin-latest/KALAM-Admin-v1.1.0.apk"

        private const val PREFS_NAME = "kalam_admin_self_update"
        private const val KEY_DISMISSED_VC = "dismissed_update_vc"
    }

    fun getDismissedVersionCode(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_DISMISSED_VC, 0)

    fun saveDismissedVersionCode(context: Context, versionCode: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_DISMISSED_VC, versionCode.coerceAtLeast(0))
            .apply()
    }

    private fun withCacheBuster(url: String): String {
        val sep = if ("?" in url) "&" else "?"
        return "$url${sep}_cb=${System.currentTimeMillis()}"
    }

    private fun openGet(urlStr: String, accept: String, connectTimeoutMs: Int = 18_000, readTimeoutMs: Int = 25_000): HttpURLConnection {
        var current = urlStr
        var redirects = 0
        while (redirects < 6) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                useCaches = false
                setRequestProperty("Accept", accept)
                setRequestProperty("Cache-Control", "no-cache, no-store, max-age=0")
                setRequestProperty("Pragma", "no-cache")
                setRequestProperty("User-Agent", "KALAM-Admin/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code in 301..308) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) return conn
                current = if (loc.startsWith("http")) loc else URL(URL(current), loc).toString()
                redirects++
                continue
            }
            return conn
        }
        error("Terlalu banyak pengalihan URL.")
    }

    private fun fetchManifestJson(): AdminRemoteVersion? {
        var conn: HttpURLConnection? = null
        return try {
            conn = openGet(withCacheBuster(ADMIN_VERSION_JSON_URL), "application/json")
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            if (body.isBlank()) return null
            val json = JSONObject(body)
            val versionCode = json.optInt("versionCode", 0)
            val apkUrl = json.optString("apkUrl", "").trim().ifBlank { ADMIN_FALLBACK_APK_URL }
            if (versionCode <= 0 || apkUrl.isBlank()) return null
            AdminRemoteVersion(
                versionCode = versionCode,
                versionName = json.optString("versionName", "1.1.$versionCode").ifBlank { "1.1.$versionCode" },
                apkUrl = apkUrl,
                releaseUrl = json.optString("releaseUrl", apkUrl).trim().ifBlank { apkUrl },
                sha256 = json.optString("sha256", "").trim().lowercase(),
                sizeBytes = json.optLong("sizeBytes", 0L),
                releaseNotes = json.optString("releaseNotes", "").trim(),
                publishedAt = json.optString("publishedAt", "").trim()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun fetchFromGitHubReleaseTag(): AdminRemoteVersion? {
        var conn: HttpURLConnection? = null
        return try {
            conn = openGet(withCacheBuster(ADMIN_RELEASES_API_URL), "application/vnd.github+json")
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            if (body.isBlank()) return null
            val json = JSONObject(body)
            val name = json.optString("name", "")
            val notes = json.optString("body", "").trim()
            val buildCode = Regex("""Build\s*#?(\d+)""", RegexOption.IGNORE_CASE)
                .find("$name\n$notes")
                ?.groupValues
                ?.getOrNull(1)
                ?.toIntOrNull()
                ?: return null
            val assets = json.optJSONArray("assets") ?: return null
            var apkUrl = ""
            var apkSize = 0L
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val assetName = asset.optString("name", "")
                val url = asset.optString("browser_download_url", "").trim()
                if (assetName.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                    apkUrl = url
                    apkSize = asset.optLong("size", 0L)
                    break
                }
            }
            if (apkUrl.isBlank()) return null
            val verNameMatch = Regex("""v(\d+\.\d+\.\d+)""", RegexOption.IGNORE_CASE).find(name)?.groupValues?.getOrNull(1)
            AdminRemoteVersion(
                versionCode = buildCode,
                versionName = verNameMatch ?: "1.1.$buildCode",
                apkUrl = apkUrl,
                releaseUrl = json.optString("html_url", apkUrl).trim().ifBlank { apkUrl },
                sha256 = "",
                sizeBytes = apkSize,
                releaseNotes = notes.ifBlank { "Pembaruan KALAM Admin Build #$buildCode." },
                publishedAt = json.optString("published_at", "").trim()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun fetchLatestAdminVersion(): Result<AdminRemoteVersion> = withContext(Dispatchers.IO) {
        try {
            val fromManifest = fetchManifestJson()
            val fromApi = if (fromManifest == null || !fromManifest.isUpdateAvailable) {
                fetchFromGitHubReleaseTag()
            } else {
                null
            }
            val best = listOfNotNull(fromManifest, fromApi).maxWithOrNull(
                Comparator { a, b ->
                    if (a.versionCode != b.versionCode) {
                        a.versionCode.compareTo(b.versionCode)
                    } else {
                        val aScore = if (a.sha256.isNotBlank()) 1 else 0
                        val bScore = if (b.sha256.isNotBlank()) 1 else 0
                        aScore.compareTo(bScore)
                    }
                }
            )
            if (best != null) {
                Result.success(best)
            } else {
                Result.failure(IllegalStateException("Belum bisa terhubung ke server rilis KALAM Admin."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Gagal memeriksa pembaruan."))
        }
    }

    private fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(16 * 1024)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    suspend fun downloadAdminApk(
        context: Context,
        version: AdminRemoteVersion,
        onProgress: (Float, Long, Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val candidates = listOf(version.apkUrl, ADMIN_FALLBACK_APK_URL)
            .map { it.trim() }
            .filter { it.startsWith("https://") || it.startsWith("http://") }
            .distinct()

        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val targetName = "KALAM-Admin-v${version.versionCode}.apk"
        dir.listFiles()?.forEach { existing ->
            if (existing.isFile && existing.name != targetName) {
                existing.delete()
            }
        }

        val outFile = File(dir, targetName)
        if (outFile.exists() && outFile.length() > 100_000L && version.sha256.isNotBlank()) {
            val cachedHash = runCatching { computeSha256(outFile) }.getOrNull()
            if (cachedHash != null && cachedHash.equals(version.sha256, ignoreCase = true)) {
                val len = outFile.length()
                onProgress(1f, len, len)
                return@withContext Result.success(outFile)
            } else {
                outFile.delete()
            }
        }

        var lastError: Throwable? = null
        for (url in candidates) {
            val tmpFile = File(dir, "$targetName.tmp")
            if (tmpFile.exists()) tmpFile.delete()
            var conn: HttpURLConnection? = null
            try {
                conn = openGet(url, "application/vnd.android.package-archive,application/octet-stream,*/*", readTimeoutMs = 120_000)
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("Gagal mengunduh APK Admin (HTTP ${conn.responseCode}).")
                }
                val contentType = conn.contentType.orEmpty().lowercase()
                if (contentType.contains("text/html")) {
                    throw IllegalStateException("Server mengembalikan halaman HTML, bukan file APK.")
                }
                val total = conn.contentLengthLong.takeIf { it > 0L } ?: version.sizeBytes
                val digest = MessageDigest.getInstance("SHA-256")
                var downloaded = 0L
                val buf = ByteArray(16 * 1024)
                conn.inputStream.use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            digest.update(buf, 0, read)
                            downloaded += read
                            val ratio = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                            onProgress(ratio, downloaded, total)
                        }
                        output.flush()
                    }
                }
                if (tmpFile.length() < 100_000L) {
                    tmpFile.delete()
                    throw IllegalStateException("Ukuran file APK terlalu kecil atau rusak.")
                }
                if (version.sha256.isNotBlank()) {
                    val computed = digest.digest().joinToString("") { "%02x".format(it) }
                    if (!computed.equals(version.sha256, ignoreCase = true)) {
                        tmpFile.delete()
                        throw IllegalStateException("Verifikasi SHA-256 gagal. Unduhan dibatalkan demi keamanan.")
                    }
                }
                if (outFile.exists()) outFile.delete()
                if (!tmpFile.renameTo(outFile)) {
                    tmpFile.copyTo(outFile, overwrite = true)
                    tmpFile.delete()
                }
                return@withContext Result.success(outFile)
            } catch (e: CancellationException) {
                tmpFile.delete()
                throw e
            } catch (e: Exception) {
                tmpFile.delete()
                lastError = e
            } finally {
                conn?.disconnect()
            }
        }
        Result.failure(
            IllegalStateException(
                lastError?.localizedMessage ?: "Gagal mengunduh pembaruan KALAM Admin."
            )
        )
    }

    @Suppress("DEPRECATION")
    fun checkApkSignatureMatch(context: Context, apkFile: File): Pair<Boolean, String?> {
        return try {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
            val installedInfo = pm.getPackageInfo(context.packageName, flags)
            val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
                ?: return Pair(false, "File APK tidak dapat dibaca oleh Android.")

            fun extractSha1(info: PackageInfo): String? {
                val bytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val s = info.signingInfo ?: return null
                    val sig = if (s.hasMultipleSigners()) s.apkContentsSigners.firstOrNull()
                    else s.signingCertificateHistory.firstOrNull()
                    sig?.toByteArray()
                } else {
                    info.signatures?.firstOrNull()?.toByteArray()
                } ?: return null
                return MessageDigest.getInstance("SHA-1").digest(bytes).joinToString(":") { "%02X".format(it) }
            }

            val installedSha1 = extractSha1(installedInfo)
            val archiveSha1 = extractSha1(archiveInfo)
            if (installedSha1 != null && archiveSha1 != null && !installedSha1.equals(archiveSha1, ignoreCase = true)) {
                Pair(
                    false,
                    "Tanda tangan APK berbeda dengan versi terinstal. Hapus KALAM Admin lama sekali lalu pasang APK terbaru agar pembaruan berikutnya otomatis."
                )
            } else {
                Pair(true, null)
            }
        } catch (_: Exception) {
            Pair(true, null)
        }
    }

    fun canInstallPackages(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> = runCatching {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            error("File APK belum tersedia. Silakan unduh ulang.")
        }
        val (sigOk, sigError) = checkApkSignatureMatch(context, apkFile)
        if (!sigOk && !sigError.isNullOrBlank()) {
            error(sigError)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
            putExtra(Intent.EXTRA_RETURN_RESULT, false)
        }
        if (intent.resolveActivity(context.packageManager) == null) {
            error("Tidak ditemukan pemasang APK di perangkat ini.")
        }
        context.startActivity(intent)
    }

    fun openBrowserFallback(context: Context, url: String) {
        val clean = url.trim().ifBlank { ADMIN_FALLBACK_APK_URL }
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
