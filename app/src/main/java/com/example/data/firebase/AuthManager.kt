package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

const val EXPECTED_FIREBASE_SHA1 = "21:8A:CD:A4:42:94:93:F0:A0:6A:A3:79:AA:CA:EE:F6:96:31:BC:EC"

@Volatile
private var activeAutoSignInJob: Job? = null

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun resolveDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId == 0) return null
    return try {
        context.getString(resId).takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

fun hasDefaultWebClientId(context: Context): Boolean = resolveDefaultWebClientId(context) != null

@Suppress("DEPRECATION")
fun getAppSigningSha1(context: Context): String? {
    return try {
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
    } catch (e: Exception) {
        Log.w("Auth", "Failed to read app signing SHA-1", e)
        null
    }
}

fun isSha1MatchingExpected(sha1: String?): Boolean {
    if (sha1.isNullOrBlank()) return true
    return sha1.equals(EXPECTED_FIREBASE_SHA1, ignoreCase = true)
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun mapFirebaseAuthError(
    e: Exception,
    fallback: String = "Terjadi kendala otentikasi Google.",
    sha1: String? = null
): String {
    val shaSuffix = if (!sha1.isNullOrBlank()) "\nSHA-1 APK ini: $sha1" else ""
    return when (e) {
        is NoCredentialException ->
            "Tidak ada akun Google yang tersedia di perangkat/emulator ini. Pastikan akun Google sudah masuk di Pengaturan lalu coba lagi."
        is GetCredentialException -> {
            val detail = e.errorMessage?.toString().orEmpty()
            val type = e.type
            when {
                detail.contains("28444") ||
                    detail.contains("Developer console", ignoreCase = true) ||
                    detail.contains("10:", ignoreCase = false) ||
                    detail.contains("DEVELOPER_ERROR", ignoreCase = true) ->
                    "SHA-1 keystore APK ini belum cocok dengan Firebase Console. Tambahkan SHA-1 berikut ke Firebase Console → Project Settings → Android App.$shaSuffix"
                detail.contains("network", ignoreCase = true) || detail.contains("7:", ignoreCase = false) ->
                    "Tidak ada koneksi internet atau Play Services tidak dapat menjangkau server Google. Periksa jaringan lalu coba lagi."
                detail.isNotBlank() ->
                    "Gagal masuk dengan Google ($type): $detail$shaSuffix"
                else -> "$fallback ($type)$shaSuffix"
            }
        }
        is FirebaseNetworkException -> "Tidak ada koneksi internet. Periksa jaringan lalu coba lagi."
        is FirebaseAuthException -> when (e.errorCode) {
            "ERROR_USER_DISABLED" -> "Akun ini telah dinonaktifkan."
            "ERROR_TOO_MANY_REQUESTS" -> "Terlalu banyak percobaan. Tunggu sebentar lalu coba lagi."
            "ERROR_OPERATION_NOT_ALLOWED" -> "Login Google belum diaktifkan di Firebase Console."
            else -> "${e.localizedMessage ?: fallback} (${e.errorCode})"
        }
        else -> e.localizedMessage ?: fallback
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    activeAutoSignInJob?.cancel()
    activeAutoSignInJob = scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: (String?) -> Unit = {}
) {
    activeAutoSignInJob?.cancel()
    activeAutoSignInJob = null

    val activity = context.findActivity() ?: run {
        onAuthError("Konteks Activity tidak tersedia untuk Google Sign-In.")
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onAuthError("Konfigurasi google-services.json (default_web_client_id) belum terpasang pada build ini.")
        return
    }
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(GetSignInWithGoogleOption.Builder(serverClientId = clientId).build())
        .build()
    val fallbackRequest = GetCredentialRequest.Builder()
        .addCredentialOption(
            GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(clientId)
                .build()
        )
        .build()

    scope.launch {
        val sha1 = getAppSigningSha1(context)
        try {
            val cred = try {
                credentialManager.getCredential(activity, primaryRequest).credential
            } catch (primaryErr: GetCredentialCancellationException) {
                throw primaryErr
            } catch (primaryErr: CancellationException) {
                throw primaryErr
            } catch (primaryErr: GetCredentialException) {
                val msg = primaryErr.errorMessage?.toString().orEmpty()
                if (msg.contains("28444") || msg.contains("Developer console", ignoreCase = true)) {
                    throw primaryErr
                }
                Log.w("Auth", "Primary GetSignInWithGoogleOption failed, trying GetGoogleIdOption fallback", primaryErr)
                credentialManager.getCredential(activity, fallbackRequest).credential
            }

            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Tipe kredensial Google tidak dikenali (${cred.type}).")
            }
        } catch (e: GetCredentialCancellationException) {
            val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
            Log.w("Auth", "Google Sign-In cancelled: $detail (sha1=$sha1)", e)
            onAuthCancelled(detail)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed (sha1=$sha1)", e)
            onAuthError(mapFirebaseAuthError(e, "Gagal masuk dengan Google.", sha1 = sha1))
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    activeAutoSignInJob?.cancel()
    activeAutoSignInJob = null
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
