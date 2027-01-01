package dev.phonegaminghub.play

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import dev.phonegaminghub.core.Pad
import dev.phonegaminghub.core.PadAction

/** Plays one game. It has a process of its own, so that a crash in an engine doesn't take the rest of JoyRide with it. */
/** Plays the game it's started with. Each app says which consoles it can play. */
abstract class PlayerActivity : ComponentActivity() {
    private val play: PlayModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        play.open(intent, ::console)
        setContent { PlayScreen(play, credits, onBack = ::back, quit = ::finish) }
    }

    override fun onResume() {
        super.onResume()
        play.onShow()
    }

    override fun onPause() {
        play.onHide(leaving = isFinishing)
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    abstract fun console(id: String): Console?

    /** A file in assets with the notices of this app's engines, to be shown from the menu. JoyRide has a place for them already. */
    open val credits: String? = null

    private fun back() {
        when {
            play.phase == PlayModel.Phase.FAILED -> finish()
            play.reading -> play.reading = false
            play.menu -> play.resume()
            else -> play.openMenu()
        }
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean = play.onMotion(event) || super.dispatchGenericMotionEvent(event)

    // Public in android.app.Activity; only AndroidX's own override is marked internal.
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (play.onKey(event)) return true
        when (Pad.action(event.keyCode, intent.getBooleanExtra(PlayModel.SWAP_CONFIRM, false))) {
            // Passed on as the key that clicks whatever has focus.
            PadAction.CONFIRM -> return super.dispatchKeyEvent(
                KeyEvent(
                    event.downTime, event.eventTime, event.action, KeyEvent.KEYCODE_DPAD_CENTER, event.repeatCount,
                    event.metaState, event.deviceId, event.scanCode, event.flags, event.source,
                ),
            )
            // On release, so that the game doesn't see the other half of this press.
            PadAction.BACK -> { if (event.action == KeyEvent.ACTION_UP) back(); return true }
            else -> return super.dispatchKeyEvent(event)
        }
    }
}
