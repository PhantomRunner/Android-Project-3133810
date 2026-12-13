package com.example.cyberpunktcg.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

// Read Android's light sensor for Auto theme and the camera hint.
internal class AmbientLightSensor(context: Context) {
    private val manager = context.applicationContext.getSystemService(SensorManager::class.java)
    private val sensor = manager?.getDefaultSensor(Sensor.TYPE_LIGHT)
    val isAvailable: Boolean get() = sensor != null

    // callbackFlow passes Android's readings to the screen.
    // Add the listener when collection starts and remove it in awaitClose.
    val readings = callbackFlow {
        val sensorManager = manager
        val lightSensor = sensor
        if (sensorManager == null || lightSensor == null) {
            trySend(LightSensorState(available = false))
            close()
            return@callbackFlow
        }

        val policy = AmbientLightPolicy()
        trySend(LightSensorState(available = true))
        // The first sensor value is the light level in lux. Start without an old reading each
        // time.
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                trySend(policy.update(event.values[0]))
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        // If Android cannot start the listener, tell the screen the sensor is unavailable.
        if (!sensorManager.registerListener(listener, lightSensor, SensorManager.SENSOR_DELAY_NORMAL)) {
            trySend(LightSensorState(available = false))
            close()
            return@callbackFlow
        }
        awaitClose { sensorManager.unregisterListener(listener) }
    }.conflate()
}
