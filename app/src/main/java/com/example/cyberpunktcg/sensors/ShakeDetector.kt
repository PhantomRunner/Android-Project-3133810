package com.example.cyberpunktcg.sensors

import kotlin.math.sqrt

// Turn motion readings into single shake events for the deck shortcuts.
internal class ShakeDetector {
    // Wait for the motion to settle before the next spike can count.
    private var armed = false
    private var lastShakeNanos: Long? = null

    fun onAcceleration(x: Float, y: Float, z: Float, timestampNanos: Long): Boolean {
        if (!x.isFinite() || !y.isFinite() || !z.isFinite() || timestampNanos < 0) return false
        // Use all three axes and measure the result in g. This works even when the phone is
        // held at an angle.
        val gravity = sqrt(x.toDouble() * x + y.toDouble() * y + z.toDouble() * z) / 9.80665
        if (gravity < 1.3) armed = true
        if (gravity < 2.7 || !armed) return false

        // A reading that stays high counts as one shake, even after the wait is over.
        armed = false
        // Sensor times are in nanoseconds. Wait at least one second between shakes.
        val previous = lastShakeNanos
        if (previous != null && timestampNanos - previous < 1_000_000_000L) return false
        lastShakeNanos = timestampNanos
        return true
    }
}
