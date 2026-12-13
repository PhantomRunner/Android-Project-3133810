package com.example.cyberpunktcg.sensors

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

// Let the screens in this Activity read the sensors through one ViewModel.
internal class SensorsViewModel(application: Application) : AndroidViewModel(application) {
    private val lightSensor = AmbientLightSensor(application)
    private val accelerometer = AccelerometerSensor(application)

    val accelerometerAvailable: Boolean get() = accelerometer.isAvailable
    val shakes = accelerometer.shakes

    // Use one light listener in this Activity. Stop it and clear the last reading when the last
    // screen stops listening.
    val light = lightSensor.readings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 0, replayExpirationMillis = 0),
        initialValue = LightSensorState(available = lightSensor.isAvailable),
    )
}
