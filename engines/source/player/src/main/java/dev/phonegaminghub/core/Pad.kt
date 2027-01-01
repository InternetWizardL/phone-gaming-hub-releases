package dev.phonegaminghub.core

enum class PadAction {
    CONFIRM, BACK, OPTIONS, FAVORITE, SEARCH,

    /** The filter at the top of a page, such as the system in the library. */
    PREVIOUS_FILTER, NEXT_FILTER,
}

/** Maps Android key codes (the values of android.view.KeyEvent) to what the hub does with them. */
object Pad {
    const val VENDOR_8BITDO = 0x2DC8

    private const val A = 96
    private const val B = 97
    private const val X = 99
    private const val Y = 100
    private const val L1 = 102
    private const val R1 = 103
    const val L2 = 104
    const val R2 = 105
    private const val START = 108

    /** [swapConfirm] makes the right-hand button confirm, as on Nintendo controllers. */
    fun action(keyCode: Int, swapConfirm: Boolean): PadAction? = when (keyCode) {
        A -> if (swapConfirm) PadAction.BACK else PadAction.CONFIRM
        B -> if (swapConfirm) PadAction.CONFIRM else PadAction.BACK
        X -> PadAction.OPTIONS
        Y -> PadAction.FAVORITE
        START -> PadAction.SEARCH
        L1 -> PadAction.PREVIOUS_FILTER
        R1 -> PadAction.NEXT_FILTER
        else -> null
    }

    /**
     * 8BitDo pads can pose as other brands depending on the mode they were switched on in, so the
     * name counts as well as the vendor ID. False means "can't tell", not "another brand".
     */
    fun is8BitDo(vendorId: Int, name: String): Boolean =
        vendorId == VENDOR_8BITDO || name.contains("8bitdo", ignoreCase = true)
}

/**
 * One trigger, L2 or R2. Pads report these as a button, as an axis, or as both at slightly different
 * times; this turns any of that into a single press.
 */
class Trigger {
    private var button = false
    private var axis = false

    /** Each returns true when this is the moment the trigger went down. */
    fun onButton(down: Boolean): Boolean = update { button = down }

    fun onAxis(value: Float): Boolean = update {
        // Two thresholds, so that a finger resting halfway doesn't press it again and again.
        if (value > 0.6f) axis = true else if (value < 0.3f) axis = false
    }

    val isDown: Boolean get() = button || axis

    private fun update(change: () -> Unit): Boolean {
        val before = button || axis
        change()
        return !before && (button || axis)
    }
}
