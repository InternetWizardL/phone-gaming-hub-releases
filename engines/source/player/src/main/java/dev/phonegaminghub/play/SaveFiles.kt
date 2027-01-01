package dev.phonegaminghub.play

import java.io.File
import java.io.IOException

/**
 * The saves of one game: in the app's own storage, which can be trusted, and copied to the JoyRide folder,
 * where the user can get at them. A save the user puts there is picked up if it's newer.
 */
class SaveFiles(private val local: File, private val folder: Folder?, private val systemId: String, private val game: String) {
    private val dir = File(local, systemId).apply { mkdirs() }

    private fun file(kind: String) = File(dir, "$game.$kind")

    /** Exists from before a copy to the folder starts until after it's complete. */
    private fun unfinished(kind: String) = File(dir, "$game.$kind.copying")

    fun read(kind: String): ByteArray? {
        val mine = file(kind).takeIf { it.isFile }
        val theirs = try {
            folder?.readSave(systemId, "$game.$kind")
        } catch (e: Exception) {
            null // The folder may be gone or on an SD card that isn't in. Our own copy is what counts.
        }
        if (theirs == null || theirs.data.isEmpty() || unfinished(kind).exists()) return mine?.readBytes()
        if (mine == null) return theirs.data
        val data = mine.readBytes()
        if (data.contentEquals(theirs.data) || theirs.modified <= mine.lastModified()) return data
        mine.copyTo(File(dir, "$game.$kind.bak"), overwrite = true)
        return theirs.data
    }

    /** When it was saved, or null if there's nothing. */
    fun time(kind: String): Long? = file(kind).takeIf { it.isFile }?.lastModified()

    /** Throws if it couldn't be saved on the phone. Returns false if only the copy in the folder failed. */
    fun write(kind: String, data: ByteArray): Boolean {
        val temporary = File(dir, "$game.$kind.new")
        temporary.outputStream().use {
            it.write(data)
            it.fd.sync()
        }
        if (!temporary.renameTo(file(kind))) throw IOException("The save couldn't be put in place")
        if (folder == null) return true
        return try {
            unfinished(kind).createNewFile()
            folder.writeSave(systemId, "$game.$kind", data)
            unfinished(kind).delete()
            true
        } catch (e: Exception) {
            false
        }
    }

    companion object {
        const val BATTERY = "srm"

        /** Where the game was when it was last left. */
        const val LEFT = "auto.state"
        fun slot(number: Int) = "$number.state"
    }
}
