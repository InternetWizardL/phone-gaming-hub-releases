package dev.phonegaminghub.play

import android.content.Context
import android.os.Build
import android.os.CombinedVibration
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.InputDevice
import dev.phonegaminghub.ui.Motors

/** Makes the controller, or else the phone, shake as the game wants. */
class Rumble(private val motors: Output, private val now: () -> Long = SystemClock::uptimeMillis) {
    interface Output {
        /** From 0 to 255 each, until told otherwise or for [LENGTH] at most. */
        fun run(strong: Int, weak: Int)
        fun stop()
    }

    private var running = 0
    private var since = 0L

    /** [wanted] is what the engine says: see [Engine.rumble]. Called many times a second. */
    fun set(wanted: Int) {
        if (wanted == running && (wanted == 0 || now() - since < LENGTH / 2)) return
        if (wanted == 0 && now() - since < SHORTEST) return // Asked again soon, and nobody would feel less than this.
        running = wanted
        since = now()
        val strong = (wanted ushr 24) and 255
        val weak = (wanted ushr 8) and 255
        if (strong == 0 && weak == 0) motors.stop() else motors.run(strong, weak)
    }

    fun stop() {
        if (running == 0) return
        running = 0
        motors.stop()
    }

    companion object {
        /** If the app stopped for any reason, the motor shouldn't go on for long. */
        const val LENGTH = 1000L
        private const val SHORTEST = 45L
    }
}

class PadRumble(private val context: Context, private val device: () -> Int) : Rumble.Output {
    private var used: Vibrator? = null
    private var pad: InputDevice? = null

    override fun run(strong: Int, weak: Int) {
        val found = InputDevice.getDevice(device())
        if (Build.VERSION.SDK_INT >= 31 && found != null) {
            val manager = found.vibratorManager
            val ids = manager.vibratorIds
            if (ids.size >= 2) { // Both motors apart, the strong one first
                val both = CombinedVibration.startParallel()
                if (strong > 0) both.addVibrator(ids[0], effect(strong))
                if (weak > 0) both.addVibrator(ids[1], effect(weak))
                pad = found
                manager.vibrate(both.combine())
                return
            }
        }
        val motor = Motors.of(found) ?: Motors.phone(context) ?: return
        used = motor
        // One motor for both. The weak one was a fast, light buzz.
        val strength = maxOf(strong, weak / 2)
        Motors.vibrate(motor, if (motor.hasAmplitudeControl()) effect(strength) else VibrationEffect.createOneShot(Rumble.LENGTH, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    private fun effect(strength: Int) = VibrationEffect.createOneShot(Rumble.LENGTH, strength.coerceIn(1, 255))

    override fun stop() {
        used?.cancel()
        used = null
        if (Build.VERSION.SDK_INT >= 31) pad?.vibratorManager?.cancel()
        pad = null
    }
}
