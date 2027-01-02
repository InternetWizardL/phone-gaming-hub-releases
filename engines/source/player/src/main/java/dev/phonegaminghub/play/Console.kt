package dev.phonegaminghub.play

/** What the player has to know about a console. */
class Console(
    /** As in JoyRide's catalog. Saves go by it. */
    val id: String,
    val name: String,
    /** The library of its engine, such as "libmgba_libretro.so". */
    val library: String,
    /** How its games' file names can end. */
    val endings: Set<String>,
    /** Its games are too large for memory, and can be several files. */
    val onDisc: Boolean = false,
    /** The controller has two sticks and four buttons at the back, so the game needs all of ours. */
    val allButtons: Boolean = false,
    /** What the engine calls that controller. 1 is a plain one. */
    val controller: Int = 1,
    /** Files in the bios folder that its engine can use. */
    val bios: Regex? = null,
    /** Settings of the engine that differ from its own. */
    val options: Map<String, String> = emptyMap(),
    /** One that the player can change in the menu, for each game. */
    val switch: Switch? = null,
)

/** A setting of the engine that is either one thing or another. */
class Switch(
    val label: String,
    val description: String,
    /** What the engine calls it, and what it has to be set to. */
    val option: String,
    val on: String,
    val off: String,
    /** Something that shakes the controller, which JoyRide's settings can forbid. */
    val shakes: Boolean,
    /** What is best for a game that the player hasn't decided on. */
    val suggest: (game: ByteArray) -> Boolean,
)
