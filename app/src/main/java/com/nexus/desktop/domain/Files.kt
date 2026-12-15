package com.nexus.desktop.domain

import java.util.Locale

/** A file or folder from any storage source. [id] is a document URI or an absolute path. */
data class FileNode(
    val id: String,
    val name: String,
    val isDir: Boolean,
    val size: Long,
    val modified: Long,
    val mime: String?,
)

enum class ClipMode { Copy, Cut }

/** Files copied or cut in the file manager, with the source and folder they came from. */
data class FileClipboard(val mode: ClipMode, val sourceKey: String, val fromDirId: String, val items: List<FileNode>)

/** Pure file-name and listing rules for the file manager. */
object FileRules {
    private val forbidden = charArrayOf('/', '\u0000')

    /** Returns an error message, or null if [name] is a valid new file or folder name. */
    fun validateName(name: String, existing: Collection<String> = emptyList()): String? {
        val n = name.trim()
        return when {
            n.isEmpty() -> "Name can't be empty"
            n == "." || n == ".." -> "That name is reserved"
            n.any { it in forbidden } -> "Name can't contain /"
            n.toByteArray().size > 255 -> "Name is too long"
            existing.any { it.equals(n, ignoreCase = true) } -> "Something with that name already exists"
            else -> null
        }
    }

    /** "report.pdf" -> "report (1).pdf", "report (2).pdf"... until it doesn't clash (case-insensitive). */
    fun uniqueName(name: String, existing: Collection<String>): String {
        val lower = existing.map { it.lowercase(Locale.ROOT) }.toSet()
        if (name.lowercase(Locale.ROOT) !in lower) return name
        val dot = name.lastIndexOf('.')
        val (stem, ext) = if (dot > 0) name.substring(0, dot) to name.substring(dot) else name to ""
        var i = 1
        while (true) {
            val candidate = "$stem ($i)$ext"
            if (candidate.lowercase(Locale.ROOT) !in lower) return candidate
            i++
        }
    }

    /** Folders first, then case-insensitive natural-ish name order. */
    fun sort(nodes: List<FileNode>): List<FileNode> =
        nodes.sortedWith(compareBy<FileNode>({ !it.isDir }, { it.name.lowercase(Locale.ROOT) }))

    /** True if [childId] is [parentId] or inside it (ids are paths or document ids using '/'). */
    fun isInsideOrSame(childId: String, parentId: String): Boolean {
        val c = childId.trimEnd('/')
        val p = parentId.trimEnd('/')
        return c == p || c.startsWith("$p/")
    }

    fun formatSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val units = listOf("KB", "MB", "GB", "TB")
        var v = bytes / 1024.0
        var u = 0
        while (v >= 1024 && u < units.lastIndex) { v /= 1024; u++ }
        return String.format(Locale.US, if (v < 10) "%.1f %s" else "%.0f %s", v, units[u])
    }

    fun hidden(node: FileNode) = node.name.startsWith(".")
}
