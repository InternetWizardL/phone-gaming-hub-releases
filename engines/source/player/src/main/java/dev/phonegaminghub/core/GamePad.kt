package dev.phonegaminghub.core

import kotlin.math.abs

/**
 * What is held down on the controller, as the bits that libretro engines expect. Buttons go by where they are: the
 * bottom one is B and the right one A, as on the old handhelds, whatever is printed on them.
 */
class GamePad(
    /** For consoles whose controller has all the buttons of ours. The others leave some to the player. */
    private val all: Boolean = false,
) {
    /** Lets the left stick do what the D-pad does. */
    var stickIsPad = !all

    private var keys = 0
    private var stick = 0

    /** Returns everything that's down now, or null if the game has no use for this key. */
    fun onKey(keyCode: Int, down: Boolean, swapAB: Boolean): Int? {
        val bit = when (keyCode) {
            96 -> if (swapAB) A else B // Bottom
            97 -> if (swapAB) B else A // Right
            99 -> Y // Left
            100 -> X // Top
            102 -> L
            103 -> R
            106 -> if (all) L3 else return null
            107 -> if (all) R3 else return null
            108 -> START
            109 -> SELECT
            19 -> UP
            20 -> DOWN
            21 -> LEFT
            22 -> RIGHT
            else -> return null
        }
        return set(bit, down)
    }

    fun set(bit: Int, down: Boolean): Int {
        keys = if (down) keys or bit else keys and bit.inv()
        return keys or stick
    }

    fun isDown(bit: Int): Boolean = keys and bit != 0

    /** The D-pad as most controllers report it, and the left stick, which does the same. */
    fun onStick(hatX: Float, hatY: Float, x: Float, y: Float): Int {
        val across = if (abs(hatX) > 0.5f || !stickIsPad) hatX else x
        val along = if (abs(hatY) > 0.5f || !stickIsPad) hatY else y
        stick = (if (across < -0.5f) LEFT else if (across > 0.5f) RIGHT else 0) or (if (along < -0.5f) UP else if (along > 0.5f) DOWN else 0)
        return keys or stick
    }

    fun release() {
        keys = 0
        stick = 0
    }

    companion object {
        const val B = 1 shl 0
        const val Y = 1 shl 1
        const val SELECT = 1 shl 2
        const val START = 1 shl 3
        const val UP = 1 shl 4
        const val DOWN = 1 shl 5
        const val LEFT = 1 shl 6
        const val RIGHT = 1 shl 7
        const val A = 1 shl 8
        const val X = 1 shl 9
        const val L = 1 shl 10
        const val R = 1 shl 11
        const val L2 = 1 shl 12
        const val R2 = 1 shl 13
        const val L3 = 1 shl 14
        const val R3 = 1 shl 15
    }
}
