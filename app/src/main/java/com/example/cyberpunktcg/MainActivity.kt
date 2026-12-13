package com.example.cyberpunktcg

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.cyberpunktcg.navigation.CompanionApp
import com.example.cyberpunktcg.ui.scanner.ScannerActivity
import com.example.cyberpunktcg.ui.theme.setCompanionContent

// This is the first Activity Android opens. The collection and deck screens live here.
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setCompanionContent { theme, sensors ->
            CompanionApp(
                themeMode = theme.mode,
                onThemeModeChange = theme::changeMode,
                sensors = sensors,
                // Open the scanner on top of the main Activity so Back returns to the current screen.
                onOpenScanner = {
                    startActivity(Intent(this, ScannerActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP))
                },
            )
        }
    }
}
