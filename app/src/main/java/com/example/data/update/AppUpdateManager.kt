package com.example.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

private val Context.adminDataStore by preferencesDataStore(name = "skripsiku_admin_prefs")

object AdminDefaults {
    const val PRIMARY_ADMIN_EMAIL = "subhandeomukti@gmail.com"
    const val DEFAULT_VERSION_URL = "https://subhandeomukti.github.io/Skripsiku-new/version.json"
    val BUILTIN_ADMINS = setOf(PRIMARY_ADMIN_EMAIL)
}

data class RemoteAppVersion(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val releaseUrl: String,
    val sha256: String,
    val sizeBytes: Long,
    val releaseNotes: String,
    val publishedAt: String,
    val adminEmails: Set<String>
) {
    val isUpdateAvailable: Boolean
        get() = versionCode > BuildConfig.VERSION_CODE
}

data class AdminSettings(
    val updateUrl: String = AdminDefaults.DEFAULT_VERSION_URL,
    val extraAdminEmails: Set<String> = emptySet()
)

class AdminSettingsStore(private val context: Context) {
    private val keyUpdateUrl = stringPreferencesKey("update_version_url")
    private val keyExtraAdmins = stringSetPreferencesKey("extra_admin_emails")

    val settingsFlow: Flow<AdminSettings> = context.adminDataStore.data.map { prefs ->
        val rawUrl = prefs[keyUpdateUrl]?.trim().orEmpty()
        val extras = prefs[keyExtraAdmins]
            .orEmpty()
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .toSet()
        AdminSettings(
            updateUrl = rawUrl.ifBlank { AdminDefaults.DEFAULT_VERSION_URL },
            extraAdminEmails = extras
        )
    }

    suspend fun saveUpdateUrl(url: String) {
        val clean = url.trim().ifBlank { AdminDefaults.DEFAULT_VERSION_URL }
        context.adminDataStore.edit { prefs ->
            prefs[keyUpdateUrl] = clean
        }
    }

    suspend fun resetUpdateUrl() {
        context.adminDataStore.edit { prefs ->
            prefs.remove(keyUpdateUrl)
        }
    }

    suspend fun addAdminEmail(email: String) {
        val normalized = email.trim().lowercase()
        if (normalized.isBlank()) return
        context.adminDataStore.edit { prefs ->
            val current = prefs[keyExtraAdmins].orEmpty().toMutableSet()
            current.add(normalized)
            prefs[keyExtraAdmins] = current
        }
    }

    suspend fun removeAdminEmail(email: String) {
        val normalized = email.trim().lowercase()
        context.adminDataStore.edit { prefs ->
            val current = prefs[keyExtraAdmins].orEmpty().toMutableSet()
            current.remove(normalized)
            prefs[keyExtraAdmins] = current
        }
    }
}

fun isAdminUser(
    email: String?,
    remoteAdmins: Set<String> = emptySet(),
    localExtraAdmins: Set<String> = emptySet()
): Boolean {
    val normalized = email?.trim()?.lowercase().orEmpty()
    if (normalized.isBlank()) return false
    return normalized in AdminDefaults.BUILTIN_ADMINS ||
        normalized in remoteAdmins.map { it.trim().lowercase() }.toSet() ||
        normalized in localExtraAdmins.map { it.trim().lowercase() }.toSet()
}

class AppUpdateManager {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun fetchLatestVersion(versionUrl: String): Result<RemoteAppVersion> = withContext(Dispatchers.IO) {
        try {
            val cleanUrl = versionUrl.trim()
            if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) {
                return@withContext Result.failure(IllegalArgumentException("URL version.json harus diawali https://"))
            }
            val request = Request.Builder()
                .url(cleanUrl)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val hint = if (resp.code == 404) {
                        "File version.json belum ditemukan di server (HTTP 404). Jalankan workflow GitHub Actions terlebih dahulu."
                    } else {
                        "Gagal memeriksa pembaruan (HTTP ${resp.code})."
                    }
                    return@withContext Result.failure(IllegalStateException(hint))
                }
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Respon version.json kosong."))
                }
                val json = JSONObject(body)
                val adminArray = json.optJSONArray("adminEmails")
                val remoteAdmins = mutableSetOf<String>()
                if (adminArray != null) {
                    for (i in 0 until adminArray.length()) {
                        val item = adminArray.optString(i).trim().lowercase()
                        if (item.isNotBlank()) remoteAdmins.add(item)
                    }
                }
                val info = RemoteAppVersion(
                    versionCode = json.optInt("versionCode", 0),
                    versionName = json.optString("versionName", "-").ifBlank { "-" },
                    apkUrl = json.optString("apkUrl", "").trim(),
                    releaseUrl = json.optString("releaseUrl", "").trim(),
                    sha256 = json.optString("sha256", "").trim().lowercase(),
                    sizeBytes = json.optLong("sizeBytes", 0L),
                    releaseNotes = json.optString("releaseNotes", "").trim(),
                    publishedAt = json.optString("publishedAt", "").trim(),
                    adminEmails = remoteAdmins
                )
                if (info.versionCode <= 0 || (info.apkUrl.isBlank() && info.releaseUrl.isBlank())) {
                    return@withContext Result.failure(IllegalStateException("Format version.json tidak lengkap."))
                }
                Result.success(info)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Gagal terhubung ke server pembaruan.", e))
        }
    }

    suspend fun downloadApk(
        context: Context,
        version: RemoteAppVersion,
        onProgress: (Float, Long, Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val targetUrl = version.apkUrl.ifBlank { version.releaseUrl }
        if (!targetUrl.startsWith("https://") && !targetUrl.startsWith("http://")) {
            return@withContext Result.failure(IllegalArgumentException("Tautan unduhan APK tidak valid."))
        }
        try {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            dir.listFiles()?.forEach { existing ->
                if (existing.isFile && existing.name.endsWith(".apk") && existing.name != "SkripsiKu-v${version.versionCode}.apk") {
                    existing.delete()
                }
            }
            val outFile = File(dir, "SkripsiKu-v${version.versionCode}.apk")
            val request = Request.Builder()
                .url(targetUrl)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Gagal mengunduh APK (HTTP ${resp.code})."))
                }
                val body = resp.body ?: return@withContext Result.failure(IllegalStateException("Isi APK kosong."))
                val total = if (body.contentLength() > 0L) body.contentLength() else version.sizeBytes
                val digest = MessageDigest.getInstance("SHA-256")
                var downloaded = 0L
                val buffer = ByteArray(16 * 1024)
                body.byteStream().use { input ->
                    FileOutputStream(outFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloaded += read
                            val ratio = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                            onProgress(ratio, downloaded, total)
                        }
                        output.flush()
                    }
                }
                if (version.sha256.isNotBlank()) {
                    val computed = digest.digest().joinToString("") { "%02x".format(it) }
                    if (!computed.equals(version.sha256, ignoreCase = true)) {
                        outFile.delete()
                        return@withContext Result.failure(
                            IllegalStateException("Verifikasi SHA-256 gagal. File unduhan dibatalkan demi keamanan.")
                        )
                    }
                }
            }
            Result.success(outFile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Gagal mengunduh pembaruan APK.", e))
        }
    }

    @Suppress("DEPRECATION")
    fun checkApkSignatureMatch(context: Context, apkFile: File): Pair<Boolean, String?> {
        return try {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                android.content.pm.PackageManager.GET_SIGNATURES
            }
            val installedInfo = pm.getPackageInfo(context.packageName, flags)
            val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
                ?: return Pair(false, "File APK tidak dapat dibaca oleh Android Package Manager.")

            fun extractSha1(info: android.content.pm.PackageInfo): String? {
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
                    "Tanda tangan keystore APK berbeda sehingga Android menolak update otomatis.\n" +
                        "Terinstal: $installedSha1\n" +
                        "Server: $archiveSha1\n" +
                        "Samakan secret DEBUG_KEYSTORE_BASE64 di GitHub Actions agar build berikutnya bisa langsung menimpa tanpa uninstall."
                )
            } else {
                Pair(true, null)
            }
        } catch (_: Exception) {
            Pair(true, null)
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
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

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> {
        return try {
            if (!apkFile.exists() || apkFile.length() <= 0L) {
                return Result.failure(IllegalStateException("File APK belum ada atau rusak. Silakan unduh ulang."))
            }
            val (sigOk, sigError) = checkApkSignatureMatch(context, apkFile)
            if (!sigOk && !sigError.isNullOrBlank()) {
                return Result.failure(IllegalStateException(sigError))
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            if (intent.resolveActivity(context.packageManager) == null) {
                return Result.failure(IllegalStateException("Tidak ditemukan aplikasi pemasang APK di perangkat ini."))
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Gagal membuka pemasang APK Android.", e))
        }
    }
}
