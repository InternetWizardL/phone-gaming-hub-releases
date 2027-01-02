package dev.phonegaminghub.play

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import java.io.IOException
import java.io.InputStream

/** A folder the user picked, and everything below it. */
class Folder(val resolver: ContentResolver, private val tree: Uri) {
    class Entry(val id: String, val name: String, val isFolder: Boolean, val modified: Long, val size: Long = 0)

    val rootId: String = DocumentsContract.getTreeDocumentId(tree)

    fun uri(id: String): Uri = DocumentsContract.buildDocumentUriUsingTree(tree, id)

    fun children(id: String): List<Entry> {
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, id)
        val columns = arrayOf(
            Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE, Document.COLUMN_LAST_MODIFIED, Document.COLUMN_SIZE,
        )
        return resolver.query(uri, columns, null, null)?.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(Entry(cursor.getString(0), cursor.getString(1), cursor.getString(2) == Document.MIME_TYPE_DIR, cursor.getLong(3), cursor.getLong(4)))
                }
            }
        }.orEmpty()
    }

    /** The folder at the end of [path], or null if there's none. */
    fun find(vararg path: String): String? = path.fold(rootId as String?) { id, step ->
        id?.let { children(it).firstOrNull { entry -> entry.isFolder && entry.name.equals(step, ignoreCase = true) }?.id }
    }

    /** Creates it if it isn't there. */
    fun folder(parentId: String, name: String): String =
        children(parentId).firstOrNull { it.isFolder && it.name.equals(name, ignoreCase = true) }?.id ?: create(parentId, name)

    fun create(parentId: String, name: String, type: String = Document.MIME_TYPE_DIR): String {
        val created = DocumentsContract.createDocument(resolver, uri(parentId), type, name) ?: throw IOException("Couldn't create $name")
        return DocumentsContract.getDocumentId(created)
    }

    /** Adds a file, and returns false if one with this name is already there. */
    fun add(folderId: String, name: String, content: InputStream): Boolean {
        if (children(folderId).any { it.name.equals(name, ignoreCase = true) }) return false
        val uri = uri(create(folderId, name, "application/octet-stream"))
        try {
            val output = resolver.openOutputStream(uri) ?: throw IOException("Couldn't open $name for writing")
            output.use { content.copyTo(it, 256 * 1024) }
        } catch (e: Exception) {
            runCatching { DocumentsContract.deleteDocument(resolver, uri) } // Don't leave half a file behind.
            throw e
        }
        return true
    }

    fun delete(id: String) {
        if (!DocumentsContract.deleteDocument(resolver, uri(id))) throw IOException("Android refused")
    }

    class Save(val data: ByteArray, val modified: Long)

    /** A save of the player, in saves/joyride. */
    fun readSave(systemId: String, name: String): Save? {
        val id = find("saves", "joyride", systemId) ?: return null
        val file = children(id).firstOrNull { !it.isFolder && it.name == name } ?: return null
        val data = resolver.openInputStream(uri(file.id))?.use { it.readBytes() } ?: return null
        return Save(data, file.modified)
    }

    fun writeSave(systemId: String, name: String, data: ByteArray) {
        val folder = listOf("saves", "joyride", systemId).fold(rootId) { parent, step -> folder(parent, step) }
        val file = children(folder).firstOrNull { !it.isFolder && it.name == name }?.id ?: create(folder, name, "application/octet-stream")
        val output = resolver.openOutputStream(uri(file), "wt") ?: throw IOException("Couldn't open $name for writing")
        output.use { it.write(data) }
    }
}
