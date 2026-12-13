package com.example.cyberpunktcg.ui.theme

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.example.cyberpunktcg.data.local.ThemePreferences
import com.example.cyberpunktcg.data.model.ThemeMode

// Load the last saved theme so the Activity can use it when it opens.
internal class ThemeViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = ThemePreferences(application)

    // Compose reads this mode to update the app colours and system bars.
    var mode by mutableStateOf(preferences.themeMode())
        private set

    // Save the choice so the next Activity uses the same theme.
    fun changeMode(mode: ThemeMode) {
        if (this.mode == mode) return

        preferences.saveThemeMode(mode)
        this.mode = mode
    }
}
