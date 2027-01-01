package dev.phonegaminghub.play

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipInputStream

/** [name] is the one it has inside a zip file: engines tell some systems apart by its ending. */
class GameFile(val name: String, val data: ByteArray) {
    companion object {
        private const val LARGEST = 64 * 1024 * 1024

        /** Reads a game, out of its zip file if it's in one. */
        fun read(name: String, console: Console, input: InputStream): GameFile {
            if (name.endsWith(".7z", ignoreCase = true)) throw IOException("Unpack this .7z file first, or pick another emulator with X")
            if (!name.endsWith(".zip", ignoreCase = true)) return GameFile(name, input.readUpTo(LARGEST))
            ZipInputStream(input).use { zip ->
                generateSequence { zip.nextEntry }.forEach { entry ->
                    val extension = entry.name.substringAfterLast('.', "").lowercase()
                    if (!entry.isDirectory && extension in console.endings && extension !in setOf("zip", "7z")) return GameFile(entry.name.substringAfterLast('/'), zip.readUpTo(LARGEST))
                }
            }
            throw IOException("There's no ${console.name} game in this zip file")
        }

        private fun InputStream.readUpTo(limit: Int): ByteArray {
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = read(buffer)
                if (read < 0) return output.toByteArray()
                output.write(buffer, 0, read)
                if (output.size() > limit) throw IOException("The file is too large to be a game for this system")
            }
        }
    }
}
