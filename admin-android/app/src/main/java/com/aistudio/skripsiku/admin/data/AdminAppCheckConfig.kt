package com.aistudio.skripsiku.admin.data

import android.content.Context
import android.content.Intent
import android.util.Log
import com.aistudio.skripsiku.admin.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AdminAppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val META_PREFS_NAME = "kalam_admin_appcheck_meta"
private const val KEY_PINNED_MANUAL_TOKEN = "pinned_manual_debug_token"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

fun isCiDebugTokenEmbedded(): Boolean = BuildConfig.CI_APP_CHECK_DEBUG_TOKEN.trim().isNotBlank()

fun isManualDebugTokenPinned(context: Context): Boolean =
    !context.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_PINNED_MANUAL_TOKEN, null)
        .isNullOrBlank()

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        if (FirebaseApp.getApps(context).isEmpty()) {
            Log.w(TAG, "FirebaseApp could not be initialized.")
            return
        }

        if (BuildConfig.DEBUG) {
            val intentToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim().orEmpty()
            val sharedCiToken = BuildConfig.CI_APP_CHECK_DEBUG_TOKEN.trim()
            val pinnedManualToken = context.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_PINNED_MANUAL_TOKEN, null)
                ?.trim()
                .orEmpty()
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val prefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            when {
                intentToken.isNotEmpty() -> {
                    prefs.edit()
                        .putString(DEBUG_SECRET_KEY, intentToken)
                        .commit()
                    Log.d(TAG, "App Check debug secret saved from intent.")
                }
                pinnedManualToken.isNotEmpty() -> {
                    if (prefs.getString(DEBUG_SECRET_KEY, null) != pinnedManualToken) {
                        prefs.edit()
                            .putString(DEBUG_SECRET_KEY, pinnedManualToken)
                            .commit()
                    }
                    Log.d(TAG, "App Check debug secret applied from pinned manual token.")
                }
                sharedCiToken.isNotEmpty() -> {
                    if (prefs.getString(DEBUG_SECRET_KEY, null) != sharedCiToken) {
                        prefs.edit()
                            .putString(DEBUG_SECRET_KEY, sharedCiToken)
                            .commit()
                    }
                    Log.d(TAG, "App Check debug secret saved from CI config.")
                }
            }
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

fun getStoredAppCheckDebugToken(context: Context): String? {
    if (!BuildConfig.DEBUG) return null
    return try {
        if (FirebaseApp.getApps(context).isEmpty()) return null
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val prefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )
        prefs.getString(DEBUG_SECRET_KEY, null)?.trim()?.takeIf { it.isNotBlank() }
    } catch (e: Exception) {
        Log.w(TAG, "Unable to read App Check debug secret", e)
        null
    }
}

fun savePermanentDebugToken(context: Context, rawToken: String): Boolean {
    if (!BuildConfig.DEBUG) return false
    val cleaned = rawToken.trim().replace(Regex("\\s+"), "")
    if (cleaned.length < 16) return false
    return try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        context.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PINNED_MANUAL_TOKEN, cleaned)
            .commit()
        context.getSharedPreferences("$DEBUG_STORE_PREFIX$persistenceKey", Context.MODE_PRIVATE)
            .edit()
            .putString(DEBUG_SECRET_KEY, cleaned)
            .commit()
        true
    } catch (e: Exception) {
        Log.e(TAG, "Failed to save permanent debug token", e)
        false
    }
}

fun clearPinnedDebugToken(context: Context) {
    try {
        context.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_PINNED_MANUAL_TOKEN)
            .commit()
        val ciToken = BuildConfig.CI_APP_CHECK_DEBUG_TOKEN.trim()
        if (ciToken.isNotEmpty() && FirebaseApp.getApps(context).isNotEmpty()) {
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            context.getSharedPreferences("$DEBUG_STORE_PREFIX$persistenceKey", Context.MODE_PRIVATE)
                .edit()
                .putString(DEBUG_SECRET_KEY, ciToken)
                .commit()
        }
    } catch (e: Exception) {
        Log.w(TAG, "Failed to clear pinned debug token", e)
    }
}
