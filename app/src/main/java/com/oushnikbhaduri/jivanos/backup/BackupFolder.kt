package com.oushnikbhaduri.jivanos.backup

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import java.io.IOException

class StoredFile(val id: String, val name: String)

/** A folder the user chose. Any call can fail, for example when storage is full or removed. */
interface BackupFolder {
    fun files(): List<StoredFile>
    fun write(name: String, bytes: ByteArray): StoredFile
    fun read(file: StoredFile): ByteArray
    fun delete(file: StoredFile)
}

class DocumentFolder(private val files: ContentResolver, private val tree: Uri) : BackupFolder {
    private val folderId = DocumentsContract.getTreeDocumentId(tree)

    private fun uriOf(id: String) = DocumentsContract.buildDocumentUriUsingTree(tree, id)

    override fun files(): List<StoredFile> {
        val columns = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        )
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, folderId)
        return files.query(children, columns, null, null, null)?.use { rows ->
            buildList { while (rows.moveToNext()) add(StoredFile(rows.getString(0), rows.getString(1).orEmpty())) }
        } ?: throw IOException("The folder cannot be read")
    }

    override fun write(name: String, bytes: ByteArray): StoredFile {
        val uri = DocumentsContract.createDocument(files, uriOf(folderId), "application/json", name)
            ?: throw IOException("The file cannot be created")
        (files.openOutputStream(uri, "wt") ?: throw IOException("The file cannot be written")).use { it.write(bytes) }
        return StoredFile(DocumentsContract.getDocumentId(uri), name)
    }

    override fun read(file: StoredFile): ByteArray =
        (files.openInputStream(uriOf(file.id)) ?: throw IOException("The file cannot be read")).use { it.readBytes() }

    override fun delete(file: StoredFile) {
        DocumentsContract.deleteDocument(files, uriOf(file.id))
    }
}
