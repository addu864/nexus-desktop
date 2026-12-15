package com.nexus.desktop.data.files

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.nexus.desktop.domain.FileNode
import com.nexus.desktop.domain.FileRules
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** Shared storage via java.io.File. Only usable with All files access (or legacy storage on Android 10). */
class LocalFileSource(private val context: Context) : FileSource {
    override val key = KEY

    override fun list(dirId: String): List<FileNode> {
        val files = File(dirId).listFiles() ?: throw IOException("Can't read this folder")
        return FileRules.sort(files.map { it.toNode() })
    }

    override fun createFolder(dirId: String, name: String): String {
        val f = File(dirId, name)
        if (!f.mkdir()) throw IOException("Couldn't create folder " + name)
        return f.absolutePath
    }

    override fun createFile(dirId: String, name: String, mime: String): String {
        val f = File(dirId, name)
        if (!f.createNewFile()) throw IOException("Couldn't create " + name)
        return f.absolutePath
    }

    override fun rename(node: FileNode, newName: String): String {
        val src = File(node.id)
        val dst = File(src.parentFile, newName)
        if (!src.renameTo(dst)) throw IOException("Couldn't rename " + node.name)
        return dst.absolutePath
    }

    override fun delete(node: FileNode) {
        if (!File(node.id).deleteRecursively()) throw IOException("Couldn't delete " + node.name)
    }

    override fun openInput(id: String): InputStream = File(id).inputStream()
    override fun openOutput(id: String): OutputStream = File(id).outputStream()

    override fun moveFast(node: FileNode, fromDirId: String, toDirId: String): Boolean {
        val src = File(node.id)
        val dst = File(toDirId, src.name)
        return !dst.exists() && src.renameTo(dst)
    }

    override fun isInsideOrSame(childId: String, parentId: String) =
        FileRules.isInsideOrSame(File(childId).absolutePath, File(parentId).absolutePath)

    override fun viewUri(node: FileNode): Uri =
        FileProvider.getUriForFile(context, context.packageName + ".files", File(node.id))

    private fun File.toNode() = FileNode(
        id = absolutePath, name = name, isDir = isDirectory,
        size = if (isDirectory) 0 else length(), modified = lastModified(),
        mime = if (isDirectory) null else mimeFor(name),
    )

    companion object {
        const val KEY = "local"
        fun mimeFor(name: String): String =
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase()) ?: "application/octet-stream"

        fun requireExists(path: String) { if (!File(path).exists()) throw FileNotFoundException(path) }
    }
}
