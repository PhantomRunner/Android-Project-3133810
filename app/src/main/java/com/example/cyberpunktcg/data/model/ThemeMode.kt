package com.example.cyberpunktcg.data.model

// Settings, saved preferences and both Activities use these three choices.
internal enum class ThemeMode {
    LIGHT, DARK, AUTO;

    // Follow the system theme in Auto until the light sensor can pick Light or Dark.
    fun resolveDarkTheme(automaticDarkTheme: Boolean?, systemDarkTheme: Boolean): Boolean = when (this) {
        LIGHT -> false
        DARK -> true
        AUTO -> automaticDarkTheme ?: systemDarkTheme
    }
}
