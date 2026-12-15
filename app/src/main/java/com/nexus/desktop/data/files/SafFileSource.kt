package com.nexus.desktop.data.files

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import com.nexus.desktop.domain.FileNode
import com.nexus.desktop.domain.FileRules
import java.io.FileNotFoundException
import java.io.InputStream
import java.io.OutputStream

/**
 * Storage Access Framework folder the user picked (ACTION_OPEN_DOCUMENT_TREE) with a
 * persisted permission. Ids are document URIs built on that tree.
 */
class SafFileSource(private val context: Context, val treeUri: Uri) : FileSource {
    private val resolver = context.contentResolver
    override val key: String = "saf:" + treeUri

    val rootId: String =
        DocumentsContract.buildDocumentUriUsingTree(treeUri, DocumentsContract.getTreeDocumentId(treeUri)).toString()

    override fun list(dirId: String): List<FileNode> {
        val dir = Uri.parse(dirId)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, DocumentsContract.getDocumentId(dir))
        val cols = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE,
            Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED)
        val out = ArrayList<FileNode>()
        resolver.query(children, cols, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val docId = c.getString(0) ?: continue
                val mime = c.getString(2)
                out += FileNode(
                    id = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId).toString(),
                    name = c.getString(1) ?: docId.substringAfterLast('/'),
                    isDir = mime == Document.MIME_TYPE_DIR,
                    size = if (c.isNull(3)) 0 else c.getLong(3),
                    modified = if (c.isNull(4)) 0 else c.getLong(4),
                    mime = mime,
                )
            }
        } ?: throw FileNotFoundException("Can't read this folder. Its access may have been revoked.")
        return FileRules.sort(out)
    }

    override fun createFolder(dirId: String, name: String): String =
        DocumentsContract.createDocument(resolver, Uri.parse(dirId), Document.MIME_TYPE_DIR, name)?.toString()
            ?: throw FileNotFoundException("Couldn't create folder")

    override fun createFile(dirId: String, name: String, mime: String): String =
        DocumentsContract.createDocument(resolver, Uri.parse(dirId), mime, name)?.toString()
            ?: throw FileNotFoundException("Couldn't create file")

    override fun rename(node: FileNode, newName: String): String =
        DocumentsContract.renameDocument(resolver, Uri.parse(node.id), newName)?.toString() ?: node.id

    override fun delete(node: FileNode) {
        if (!DocumentsContract.deleteDocument(resolver, Uri.parse(node.id))) throw FileNotFoundException("Couldn't delete " + node.name)
    }

    override fun openInput(id: String): InputStream =
        resolver.openInputStream(Uri.parse(id)) ?: throw FileNotFoundException(id)

    override fun openOutput(id: String): OutputStream =
        resolver.openOutputStream(Uri.parse(id), "w") ?: throw FileNotFoundException(id)

    override fun moveFast(node: FileNode, fromDirId: String, toDirId: String): Boolean = runCatching {
        DocumentsContract.moveDocument(resolver, Uri.parse(node.id), Uri.parse(fromDirId), Uri.parse(toDirId)) != null
    }.getOrDefault(false)

    override fun isInsideOrSame(childId: String, parentId: String): Boolean = runCatching {
        FileRules.isInsideOrSame(DocumentsContract.getDocumentId(Uri.parse(childId)), DocumentsContract.getDocumentId(Uri.parse(parentId)))
    }.getOrDefault(false)

    override fun viewUri(node: FileNode): Uri = Uri.parse(node.id)
}
