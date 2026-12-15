package com.example.stesenwarisan

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.example.stesenwarisan.storage.ThemePreferences

class HeritageApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Apply the saved choice before Android creates the first activity.
        AppCompatDelegate.setDefaultNightMode(ThemePreferences(this).nightMode())
    }
}
