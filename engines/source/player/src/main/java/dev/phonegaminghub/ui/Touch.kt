package dev.phonegaminghub.ui

import android.app.Activity
import android.view.KeyEvent
import android.view.ViewGroup

/**
 * After a touch Android hides what is selected, and only the D-pad brings it back, with a press that does nothing else.
 * This lets every button of a controller bring it back.
 */
fun Activity.leaveTouchMode(event: KeyEvent) {
    if (event.action != KeyEvent.ACTION_DOWN || !KeyEvent.isGamepadButton(event.keyCode) || !window.decorView.isInTouchMode) return
    findViewById<ViewGroup>(android.R.id.content)?.getChildAt(0)?.requestFocusFromTouch()
}
