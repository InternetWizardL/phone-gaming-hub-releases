package dev.phonegaminghub.engines

/**
 * A Nintendo 64 controller has room for a Rumble Pak or a Memory Pak. [list] has the games that use the first and can save without the
 * second, by the checksum in their header. tools/list_paks.py makes it.
 */
class Paks(list: String) {
    private val games = list.lineSequence().filter { it.isNotBlank() && !it.startsWith("#") }.toSet()

    fun rumble(game: ByteArray): Boolean = checksum(game) in games

    companion object {
        /** Cartridges were read in three different orders of bytes. The first four, which are always the same, tell which. */
        fun checksum(game: ByteArray): String? {
            if (game.size < 64) return null
            val swap = when (game[0].toInt() and 255) { 0x80 -> 0; 0x37 -> 1; 0x40 -> 3; else -> return null }
            return (0x10 until 0x18).joinToString("") { "%02X".format(game[it xor swap]) }
        }
    }
}
