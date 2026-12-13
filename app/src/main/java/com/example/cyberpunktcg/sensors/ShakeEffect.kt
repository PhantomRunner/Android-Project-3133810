package com.example.cyberpunktcg.sensors

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.Flow

// Link the shake shortcut to this screen so it cannot fire while the screen is paused.
@Composable
internal fun ShakeEffect(events: Flow<Unit>, enabled: Boolean, onShake: () -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // Use the newest action without stopping and starting the sensor listener.
    val currentAction by rememberUpdatedState(onShake)
    LaunchedEffect(events, lifecycle, enabled) {
        if (enabled) {
            // Listen only while the screen is resumed and the shortcut is on.
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                events.collect { currentAction() }
            }
        }
    }
}
