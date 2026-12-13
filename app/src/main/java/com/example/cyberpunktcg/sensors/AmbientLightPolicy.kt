package com.example.cyberpunktcg.sensors

// Keep the lux value and both decisions together for Auto theme and the camera hint.
internal data class LightSensorState(
    val available: Boolean,
    val lux: Float? = null,
    val automaticDarkTheme: Boolean? = null,
    val isLowLight: Boolean = false,
)

// The camera can warn about low light before Auto switches to Dark.
internal class AmbientLightPolicy {
    private var state = LightSensorState(available = true)

    // Ignore bad readings. Keep the last choice when the light is between the limits.
    fun update(lux: Float): LightSensorState {
        if (!lux.isFinite() || lux < 0f) return state

        // Use different limits for turning each choice on and off so small changes do not make
        // the screen flicker.
        val darkTheme = when {
            lux <= 40f -> true
            lux >= 80f -> false
            else -> state.automaticDarkTheme
        }
        val lowLight = when {
            lux < 50f -> true
            lux >= 80f -> false
            else -> state.isLowLight
        }
        state = LightSensorState(true, lux, darkTheme, lowLight)
        return state
    }
}
