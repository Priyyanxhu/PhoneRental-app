package com.phonerental.app.util

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object ThemeManager {
    private const val PREFS_NAME = "phonerent_theme_prefs"
    private const val KEY_THEME_MODE = "theme_mode" // "light", "dark", "system"

    var themeMode by mutableStateOf("light")
        private set

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        themeMode = prefs.getString(KEY_THEME_MODE, "light") ?: "light"
    }

    fun setTheme(context: Context, mode: String) {
        themeMode = mode
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode)
            .apply()
    }
}
