package com.aistudio.skripsiku.admin.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object AdminThemeController {
    private const val PREFS_NAME = "kalam_admin_theme_prefs"
    private const val KEY_DARK_MODE = "is_dark_mode"

    var isDarkMode by mutableStateOf(false)
        private set

    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        isDarkMode = prefs.getBoolean(KEY_DARK_MODE, false)
        initialized = true
    }

    fun toggle(context: Context) {
        setDarkMode(context, !isDarkMode)
    }

    fun setDarkMode(context: Context, dark: Boolean) {
        isDarkMode = dark
        initialized = true
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK_MODE, dark)
            .apply()
    }
}
