package dev.phonegaminghub.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.InputDevice
import android.view.KeyEvent
import androidx.annotation.VisibleForTesting
import androidx.compose.runtime.staticCompositionLocalOf
import dev.phonegaminghub.player.R

/** Lets someone with a controller feel and hear what they do in the menus. With both switched off it holds on to nothing. */
class Feedback(@VisibleForTesting var output: Output, private val now: () -> Long = SystemClock::uptimeMillis) {
    enum class Kind { MOVE, CHOOSE, BACK }

    interface Output {
        /** In the controller that [device] is the number of, or in the phone if that can't. */
        fun vibrate(kind: Kind, device: Int)
        fun sound(kind: Kind)

        /** Gets the sounds ready, so that the first one isn't missed. */
        fun prepare()

        /** Gives back what it needed. It may be used again afterwards. */
        fun stop()
    }

    var vibration = false
    var sounds = false
        set(value) {
            field = value
            if (value) output.prepare() else output.stop()
        }

    /** When the D-pad or stick was last pushed. What gets the focus soon after got it because of that. */
    private var pushed = -LONG_AGO
    private var device = -1
    private var last = -LONG_AGO

    fun onKey(event: KeyEvent) {
        device = event.deviceId
        if (event.action == KeyEvent.ACTION_DOWN && event.keyCode in KeyEvent.KEYCODE_DPAD_UP..KeyEvent.KEYCODE_DPAD_RIGHT) pushed = now()
    }

    /** Something has the focus. That only counts if someone moved there, and not when a page opens. */
    fun focused() {
        if (now() - pushed > SOON) return
        pushed = -LONG_AGO
        give(Kind.MOVE)
    }

    fun give(kind: Kind) {
        pushed = -LONG_AGO
        // Holding the D-pad goes through a list faster than a motor can follow.
        if (kind == Kind.MOVE && now() - last < SHORTEST) return
        last = now()
        if (vibration) output.vibrate(kind, device)
        if (sounds) output.sound(kind)
    }

    /** For when the menus come on screen, and when they leave it. */
    fun resume() {
        if (sounds) output.prepare()
    }

    fun stop() = output.stop()

    companion object {
        private const val LONG_AGO = 1_000_000L
        private const val SOON = 250L
        private const val SHORTEST = 45L
    }
}

val LocalFeedback = staticCompositionLocalOf<Feedback?> { null }

/** The real motors and speaker. */
class PhoneFeedback(private val context: Context) : Feedback.Output {
    private var pool: SoundPool? = null
    private val loaded = mutableMapOf<Feedback.Kind, Int>()
    private val ready = mutableSetOf<Int>()

    override fun vibrate(kind: Feedback.Kind, device: Int) {
        val pad = Motors.of(InputDevice.getDevice(device))
        val strong = kind != Feedback.Kind.MOVE
        val effect = when {
            // These are heavier motors, which need a moment to get going and know no finer effects.
            pad != null -> VibrationEffect.createOneShot(if (strong) 45 else 28, if (pad.hasAmplitudeControl()) (if (strong) 170 else 100) else VibrationEffect.DEFAULT_AMPLITUDE)
            Build.VERSION.SDK_INT >= 29 -> VibrationEffect.createPredefined(if (strong) VibrationEffect.EFFECT_CLICK else VibrationEffect.EFFECT_TICK)
            else -> VibrationEffect.createOneShot(if (strong) 20 else 10, VibrationEffect.DEFAULT_AMPLITUDE)
        }
        val motor = pad ?: Motors.phone(context) ?: return
        Motors.vibrate(motor, effect)
    }

    override fun sound(kind: Feedback.Kind) {
        prepare()
        // One that hasn't been read yet is left out. Late would be worse than never.
        loaded[kind]?.takeIf { it in ready }?.let { pool?.play(it, VOLUME, VOLUME, 0, 0, 1f) }
    }

    override fun prepare() {
        if (pool != null) return
        val new = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(attributes).build()
        pool = new
        new.setOnLoadCompleteListener { _, id, status -> if (status == 0) ready += id }
        loaded[Feedback.Kind.MOVE] = new.load(context, R.raw.move, 1)
        loaded[Feedback.Kind.CHOOSE] = new.load(context, R.raw.choose, 1)
        loaded[Feedback.Kind.BACK] = new.load(context, R.raw.back, 1)
    }

    override fun stop() {
        pool?.release()
        pool = null
        loaded.clear()
        ready.clear()
    }

    companion object {
        private const val VOLUME = 0.6f
        private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()

        /** What will vibrate, for the settings to say. */
        enum class Motor { CONTROLLER, PHONE, NONE }

        fun motor(context: Context): Motor {
            val pads = InputDevice.getDeviceIds().toList().mapNotNull(InputDevice::getDevice).filter { !it.isVirtual && it.supportsSource(InputDevice.SOURCE_GAMEPAD) }
            return if (pads.any { Motors.of(it) != null }) Motor.CONTROLLER else if (Motors.phone(context) != null) Motor.PHONE else Motor.NONE
        }
    }
}

object Motors {
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()

    fun of(pad: InputDevice?): Vibrator? {
        if (pad == null) return null
        @Suppress("DEPRECATION")
        val motor = if (Build.VERSION.SDK_INT >= 31) pad.vibratorManager.defaultVibrator else pad.vibrator
        return motor.takeIf { it.hasVibrator() }
    }

    fun phone(context: Context): Vibrator? {
        @Suppress("DEPRECATION")
        val motor = if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            context.getSystemService(Vibrator::class.java)
        }
        return motor?.takeIf { it.hasVibrator() }
    }

    /** As part of a game. As a touch it would depend on whether the keyboard may vibrate. */
    fun vibrate(motor: Vibrator, effect: VibrationEffect) {
        if (Build.VERSION.SDK_INT >= 33) {
            motor.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA))
        } else {
            @Suppress("DEPRECATION")
            motor.vibrate(effect, attributes)
        }
    }
}
