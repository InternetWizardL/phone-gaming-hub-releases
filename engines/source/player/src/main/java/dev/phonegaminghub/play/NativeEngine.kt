package dev.phonegaminghub.play

import android.view.Surface

/** Runs a game. There is one per process, because that's how many the cores allow. */
interface Engine {
    /** Returns null, or what went wrong. */
    fun open(core: String, systemDir: String, saveDir: String, names: Array<String>, descriptors: IntArray): String?

    /** One of the engine's own settings, in its words. After [open]; some can also change while the game runs. */
    fun setOption(name: String, value: String)

    /** Without [game] it's the one called [name] among those that [open] was given. [disc] and [discName] are what to begin with. */
    fun load(name: String, game: ByteArray, controller: Int, disc: Int, discName: String): Boolean
    fun start()
    fun close()
    fun setPaused(paused: Boolean)
    fun setFast(fast: Boolean)
    fun setButtons(buttons: Int)

    /** From -32767 to 32767. */
    fun setSticks(leftX: Int, leftY: Int, rightX: Int, rightY: Int)
    fun setSurface(surface: Surface?)
    fun aspectRatio(): Float

    /** How hard the two motors should run: the strong one in the upper 16 bits, the weak one in the lower. */
    fun rumble(): Int
    fun reset()

    /** How many discs the game has, and which one is in. */
    fun discs(): Int
    fun disc(): Int
    fun setDisc(index: Int): Boolean

    /** What the cartridge's battery would keep: the game's own saves. Null if it has none. */
    fun battery(): ByteArray?
    fun setBattery(data: ByteArray)

    /** The whole machine at this moment, to go back to later. */
    fun state(): ByteArray?
    fun setState(data: ByteArray): Boolean
}

/** Implemented in cpp/android.cpp. */
object NativeEngine : Engine {
    init {
        System.loadLibrary("joyride")
    }

    external override fun open(core: String, systemDir: String, saveDir: String, names: Array<String>, descriptors: IntArray): String?
    external override fun setOption(name: String, value: String)
    external override fun load(name: String, game: ByteArray, controller: Int, disc: Int, discName: String): Boolean
    external override fun start()
    external override fun close()
    external override fun setPaused(paused: Boolean)
    external override fun setFast(fast: Boolean)
    external override fun setButtons(buttons: Int)
    external override fun setSticks(leftX: Int, leftY: Int, rightX: Int, rightY: Int)
    external override fun setSurface(surface: Surface?)
    external override fun aspectRatio(): Float
    external override fun rumble(): Int
    external override fun reset()
    external override fun discs(): Int
    external override fun disc(): Int
    external override fun setDisc(index: Int): Boolean
    external override fun battery(): ByteArray?
    external override fun setBattery(data: ByteArray)
    external override fun state(): ByteArray?
    external override fun setState(data: ByteArray): Boolean
}
