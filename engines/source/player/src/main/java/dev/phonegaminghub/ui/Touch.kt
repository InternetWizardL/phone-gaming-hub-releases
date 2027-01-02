package dev.phonegaminghub.ui

import android.app.Activity
import android.view.KeyEvent
import android.view.ViewGroup

/**
 * After a touch Android hides what is selected, and only the D-pad brings it back, with a press that does nothing else.
 * This lets every button of a controller bring it back.
 */
class TouchMode(private val activity: Activity) {
    private var ignored = 0

    fun leave(event: KeyEvent) {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) ignored = 0 // A new press
        if (event.action != KeyEvent.ACTION_DOWN || !KeyEvent.isGamepadButton(event.keyCode) || !activity.window.decorView.isInTouchMode) return
        // The top left of the page is selected first, and what should be a moment later.
        activity.findViewById<ViewGroup>(android.R.id.content)?.getChildAt(0)?.requestFocusFromTouch()
        ignored = event.keyCode
    }

    /** Whether this press was used up by [leave]. For those that click what is selected: nobody could see what that was. */
    fun usedUp(event: KeyEvent): Boolean {
        if (event.keyCode != ignored) return false
        if (event.action == KeyEvent.ACTION_UP) ignored = 0
        return true
    }
}
