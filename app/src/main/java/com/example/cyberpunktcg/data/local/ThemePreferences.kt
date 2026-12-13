package com.example.cyberpunktcg.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.cyberpunktcg.data.model.ThemeMode

// Both Activities read the last theme from the same file.
internal class ThemePreferences(private val preferences: SharedPreferences) {
    constructor(context: Context) : this(context.getSharedPreferences("theme_preferences", Context.MODE_PRIVATE))

    // Read the saved theme by name so changing the order of the choices will not break old
    // settings.
    fun themeMode(): ThemeMode {
        // Older installs saved only whether dark mode was on.
        val savedMode = preferences.getString("theme_mode", null)
        return ThemeMode.entries.firstOrNull { it.name == savedMode }
            ?: if (preferences.getBoolean("dark_theme", true)) ThemeMode.DARK else ThemeMode.LIGHT
    }

    fun saveThemeMode(mode: ThemeMode) {
        // apply() changes the value now and saves it to disk in the background.
        preferences.edit().putString("theme_mode", mode.name).apply()
    }
}
