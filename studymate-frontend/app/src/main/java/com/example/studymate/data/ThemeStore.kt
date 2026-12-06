package com.example.studymate.data

import android.content.Context

object ThemeStore {
    private const val PREFS_NAME = "studymate_theme_prefs"
    private const val KEY_DARK_MODE = "is_dark_mode"

    fun saveDarkMode(context: Context, isDarkMode: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK_MODE, isDarkMode)
            .apply()
    }

    fun loadDarkMode(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_DARK_MODE, false)
    }
}
