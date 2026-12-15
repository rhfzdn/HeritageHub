package com.example.stesenwarisan.storage

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

class ThemePreferences(context: Context, fileName: String = "heritage_hub_settings") {
    private val settings = context.getSharedPreferences(fileName, Context.MODE_PRIVATE)

    private companion object {
        const val DARK_MODE = "dark_mode_enabled"
    }

    fun nightMode(): Int = when {
        !settings.contains(DARK_MODE) -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        settings.getBoolean(DARK_MODE, false) -> AppCompatDelegate.MODE_NIGHT_YES
        else -> AppCompatDelegate.MODE_NIGHT_NO
    }

    fun saveDarkMode(enabled: Boolean) {
        settings.edit().putBoolean(DARK_MODE, enabled).apply()
    }
}
