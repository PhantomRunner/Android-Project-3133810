package com.example.cyberpunktcg.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Keep a card's border colour the same in Light and Dark mode.
internal val CardFrameRed = Color(0xFFD64550)
internal val CardFrameYellow = Color(0xFFA67C00)
internal val CardFrameBlue = Color(0xFF357AC4)
internal val CardFrameGreen = Color(0xFF27844A)

// Draw behind the system bars. Use a dark background for older navigation bars if needed.
internal val TransparentSystemBar = Color.Transparent
internal val LegacyNavigationBarScrim = Color.Black

// Both themes use the same Material colour names, so screens can use them in either mode.
internal val DarkColors = darkColorScheme(
    primary = Color(0xFF88F3DB),
    onPrimary = Color(0xFF062C25),
    primaryContainer = Color(0xFF173F39),
    onPrimaryContainer = Color(0xFFB6F9EA),
    secondary = Color(0xFFBAC6D9),
    onSecondary = Color(0xFF243143),
    secondaryContainer = Color(0xFF293649),
    onSecondaryContainer = Color(0xFFDEE8F8),
    tertiary = Color(0xFFD2C2FF),
    onTertiary = Color(0xFF382759),
    tertiaryContainer = Color(0xFF483963),
    onTertiaryContainer = Color(0xFFEADDFF),
    background = Color(0xFF0D1119),
    onBackground = Color(0xFFF0F4FA),
    surface = Color(0xFF0D1119),
    onSurface = Color(0xFFF0F4FA),
    surfaceVariant = Color(0xFF303A4B),
    onSurfaceVariant = Color(0xFFB3BFD0),
    surfaceTint = Color(0xFF88F3DB),
    surfaceDim = Color(0xFF0D1119),
    surfaceBright = Color(0xFF303A4B),
    surfaceContainerLowest = Color(0xFF090D14),
    surfaceContainerLow = Color(0xFF141B27),
    surfaceContainer = Color(0xFF1A2331),
    surfaceContainerHigh = Color(0xFF232E3E),
    surfaceContainerHighest = Color(0xFF2C394B),
    outline = Color(0xFF8290A4),
    outlineVariant = Color(0xFF303B4C),
    inverseSurface = Color(0xFFE6EDF7),
    inverseOnSurface = Color(0xFF293446),
    inversePrimary = Color(0xFF006B5C),
)

internal val LightColors = lightColorScheme(
    primary = Color(0xFF006B5C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1F5EC),
    onPrimaryContainer = Color(0xFF0A382F),
    secondary = Color(0xFF4A5D75),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDFE8F4),
    onSecondaryContainer = Color(0xFF25364A),
    tertiary = Color(0xFF624E92),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEBE2FF),
    onTertiaryContainer = Color(0xFF2C1C52),
    background = Color(0xFFF5F7FB),
    onBackground = Color(0xFF131C2B),
    surface = Color(0xFFF5F7FB),
    onSurface = Color(0xFF131C2B),
    surfaceVariant = Color(0xFFE0E7F1),
    onSurfaceVariant = Color(0xFF4D5C70),
    surfaceTint = Color(0xFF006B5C),
    surfaceDim = Color(0xFFD4DDE8),
    surfaceBright = Color(0xFFF5F7FB),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFEDF1F7),
    surfaceContainer = Color(0xFFE7EDF5),
    surfaceContainerHigh = Color(0xFFE0E7F1),
    surfaceContainerHighest = Color(0xFFD7E1ED),
    outline = Color(0xFF68788C),
    outlineVariant = Color(0xFFCBD6E3),
    inverseSurface = Color(0xFF293446),
    inverseOnSurface = Color(0xFFF0F4FA),
    inversePrimary = Color(0xFF88F3DB),
)
