package com.example.cyberpunktcg.ui.theme

import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cyberpunktcg.data.model.ThemeMode
import com.example.cyberpunktcg.sensors.SensorsViewModel

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

// Use the same shapes and text styles in Light and Dark mode.
@Composable
fun CyberpunkTcgTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}

// Set up the theme and system bars the same way in both Activities.
internal fun ComponentActivity.setCompanionContent(
    content: @Composable (ThemeViewModel, SensorsViewModel) -> Unit,
) {
    // Get the ViewModels from the Activity so Compose can redraw without making new ones.
    val theme = ViewModelProvider(this)[ThemeViewModel::class.java]
    val sensors = ViewModelProvider(this)[SensorsViewModel::class.java]
    enableEdgeToEdge()
    setContent {
        val mode = theme.mode
        // For Auto theme, read the sensor only while the Activity is resumed.
        val light = if (mode == ThemeMode.AUTO) {
            sensors.light.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED).value
        } else null
        val darkTheme = mode.resolveDarkTheme(light?.automaticDarkTheme, isSystemInDarkTheme())
        // Check which edge has Android's navigation buttons. They can move when the phone
        // turns.
        val tappableInsets = WindowInsets.tappableElement
        val density = LocalDensity.current
        val direction = LocalLayoutDirection.current
        val buttonBarLeft = tappableInsets.getLeft(density, direction)
        val buttonBarRight = tappableInsets.getRight(density, direction)
        val buttonBarBottom = tappableInsets.getBottom(density)
        // On newer Android versions, use a dark strip behind the buttons in Light mode.
        val protectNavigationButtons = !darkTheme && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            (buttonBarLeft > 0 || buttonBarRight > 0 || buttonBarBottom > 0)
        // Use SideEffect to update the Activity's system bars after Compose applies the theme.
        SideEffect {
            enableEdgeToEdge(
                statusBarStyle = if (darkTheme) {
                    SystemBarStyle.dark(TransparentSystemBar.toArgb())
                } else {
                    SystemBarStyle.light(TransparentSystemBar.toArgb(), TransparentSystemBar.toArgb())
                },
                navigationBarStyle = if (darkTheme || protectNavigationButtons) {
                    SystemBarStyle.dark(TransparentSystemBar.toArgb())
                } else {
                    SystemBarStyle.light(TransparentSystemBar.toArgb(), LegacyNavigationBarScrim.toArgb())
                },
            )
        }
        CyberpunkTcgTheme(darkTheme = darkTheme) {
            Box(
                Modifier.fillMaxSize().drawWithContent {
                    drawContent()
                    // Keep the three navigation buttons easy to see in Light mode.
                    if (protectNavigationButtons) {
                        val backdrop = LightColors.inverseSurface
                        val left = buttonBarLeft.toFloat()
                        val right = buttonBarRight.toFloat()
                        val bottom = buttonBarBottom.toFloat()
                        drawRect(backdrop, size = Size(left, size.height))
                        drawRect(backdrop, Offset(size.width - right, 0f), Size(right, size.height))
                        drawRect(backdrop, Offset(0f, size.height - bottom), Size(size.width, bottom))
                    }
                },
            ) {
                content(theme, sensors)
            }
        }
    }
}
