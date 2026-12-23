package com.aistudio.skripsiku.admin.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.aistudio.skripsiku.admin.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

object AdminAuthHelper {

    private tailrec fun Context?.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    private fun resolveWebClientId(context: Context): String {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resId != 0) {
            runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return context.getString(R.string.admin_web_client_id)
    }

    @Suppress("DEPRECATION")
    fun getAppSigningSha1(context: Context): String? {
        return runCatching {
            val pm = context.packageManager
            val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo ?: return null
                val sig = if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners.firstOrNull()
                } else {
                    signingInfo.signingCertificateHistory.firstOrNull()
                }
                sig?.toByteArray()
            } else {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                info.signatures?.firstOrNull()?.toByteArray()
            } ?: return null

            val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
            digest.joinToString(":") { "%02X".format(it) }
        }.getOrNull()
    }

    suspend fun signInWithGoogle(context: Context, auth: FirebaseAuth): Result<String> {
        val activity = context.findActivity()
            ?: return Result.failure(IllegalStateException("Activity tidak ditemukan untuk login Google."))
        val webClientId = resolveWebClientId(activity)
        val sha1 = getAppSigningSha1(activity)
        val credentialManager = CredentialManager.create(activity)

        val primaryRequest = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build())
            .build()
        val fallbackRequest = GetCredentialRequest.Builder()
            .addCredentialOption(
                GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .build()
            )
            .build()

        return try {
            val response = try {
                credentialManager.getCredential(activity, primaryRequest)
            } catch (primaryErr: CancellationException) {
                throw primaryErr
            } catch (_: GetCredentialCancellationException) {
                credentialManager.getCredential(activity, fallbackRequest)
            } catch (_: GetCredentialException) {
                credentialManager.getCredential(activity, fallbackRequest)
            }

            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = auth.signInWithCredential(firebaseCred).await()
                val email = authResult.user?.email.orEmpty().trim().lowercase()
                Result.success(email)
            } else {
                Result.failure(IllegalStateException("Tipe kredensial Google tidak dikenali."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
            val hint = buildString {
                append("Login Google dibatalkan")
                if (!detail.isNullOrBlank()) append(" ($detail)")
                append(". Coba tombol \"Masuk lewat Browser (Chrome)\" di bawah")
                if (!sha1.isNullOrBlank()) append(" atau pastikan SHA-1 APK ini terdaftar: $sha1")
            }
            Result.failure(IllegalStateException(hint))
        } catch (e: NoCredentialException) {
            Result.failure(
                IllegalStateException(
                    "Tidak ada akun Google aktif di Credential Manager. Gunakan tombol \"Masuk lewat Browser (Chrome)\" di bawah."
                )
            )
        } catch (e: GetCredentialException) {
            val detail = e.errorMessage?.toString().orEmpty()
            val msg = if (detail.contains("28444") || detail.contains("Developer console", true) || detail.contains("10:")) {
                "SHA-1 APK belum terdaftar di Firebase Console (${sha1 ?: "-"}). Gunakan tombol \"Masuk lewat Browser (Chrome)\" di bawah atau salin SHA-1."
            } else {
                "Credential Manager gagal (${detail.ifBlank { e.type }}). Coba \"Masuk lewat Browser (Chrome)\" di bawah."
            }
            Result.failure(IllegalStateException(msg))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signInWithGoogleBrowser(context: Context, auth: FirebaseAuth): Result<String> {
        val activity = context.findActivity()
            ?: return Result.failure(IllegalStateException("Activity tidak ditemukan untuk login browser."))
        return try {
            val pending = auth.pendingAuthResult
            val result = if (pending != null) {
                pending.await()
            } else {
                val provider = OAuthProvider.newBuilder("google.com")
                    .addCustomParameter("prompt", "select_account")
                    .build()
                auth.startActivityForSignInWithProvider(activity, provider).await()
            }
            val email = result.user?.email.orEmpty().trim().lowercase()
            Result.success(email)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    e.localizedMessage ?: "Gagal masuk lewat browser. Pastikan browser Chrome tersedia dan koneksi aktif."
                )
            )
        }
    }

    suspend fun signOut(context: Context, auth: FirebaseAuth) {
        auth.signOut()
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
    }
}
