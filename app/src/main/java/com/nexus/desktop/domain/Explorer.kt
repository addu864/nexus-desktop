package com.nexus.desktop.domain

import java.util.Locale

/** File Explorer sidebar folders, mapped to real Android shared-storage folders (no invented paths). */
enum class KnownFolder(val title: String, val relPath: String) {
    Desktop("Desktop", "Desktop"),
    Downloads("Downloads", "Download"),
    Documents("Documents", "Documents"),
    Pictures("Pictures", "Pictures"),
}

/** A folder the user picked through the system picker (SAF), with its tree document id. */
data class PickedTree(val treeUri: String, val treeDocId: String, val label: String)

sealed interface FolderLocation {
    /** Real path; needs All files access. [exists] false means the folder hasn't been created yet. */
    data class Local(val path: String, val exists: Boolean = true) : FolderLocation
    /** Inside a picked folder: [docId] is a document in [tree]. */
    data class Saf(val tree: PickedTree, val docId: String) : FolderLocation
    /** No access yet; the UI offers to pick the folder or grant All files access. */
    data class NotAvailable(val folder: KnownFolder) : FolderLocation
}

object KnownFolders {
    /** Primary-storage document ids look like "primary:Download/Sub". */
    const val PRIMARY = "primary:"

    fun resolve(
        folder: KnownFolder,
        allFilesAccess: Boolean,
        storageRoot: String,
        picked: List<PickedTree>,
        exists: (String) -> Boolean = { true },
    ): FolderLocation {
        if (allFilesAccess) {
            val path = storageRoot.trimEnd('/') + "/" + folder.relPath
            return FolderLocation.Local(path, exists(path))
        }
        val target = PRIMARY + folder.relPath
        // Exact pick first, then a picked ancestor (e.g. the whole internal storage).
        picked.firstOrNull { it.treeDocId.equals(target, ignoreCase = true) }?.let { return FolderLocation.Saf(it, it.treeDocId) }
        picked.firstOrNull { isAncestor(it.treeDocId, target) }?.let { return FolderLocation.Saf(it, target) }
        return FolderLocation.NotAvailable(folder)
    }

    /** True if [ancestor] contains [docId] (same storage volume, path prefix on a "/" boundary). */
    fun isAncestor(ancestor: String, docId: String): Boolean {
        val a = ancestor.substringBefore(':') to ancestor.substringAfter(':', "").trim('/')
        val d = docId.substringBefore(':') to docId.substringAfter(':', "").trim('/')
        if (!a.first.equals(d.first, ignoreCase = true)) return false
        if (a.second.isEmpty()) return d.second.isNotEmpty()
        return d.second.lowercase(Locale.ROOT).startsWith(a.second.lowercase(Locale.ROOT) + "/")
    }

    /** Which known folder a picked tree corresponds to, if any (for labelling the sidebar). */
    fun knownFor(treeDocId: String): KnownFolder? =
        KnownFolder.entries.firstOrNull { (PRIMARY + it.relPath).equals(treeDocId, ignoreCase = true) }

    /** Display path for a document id inside a tree: "Download › Sub". */
    fun displayPath(docId: String): String = docId.substringAfter(':', "").trim('/').split('/').filter { it.isNotEmpty() }.joinToString(" › ")
}

enum class SortKey(val label: String) { Name("Name"), Modified("Date modified"), Size("Size"), Type("Type") }
enum class ViewMode(val label: String) { List("Details"), Grid("Large icons") }

data class SortOrder(val key: SortKey = SortKey.Name, val descending: Boolean = false)

object ExplorerRules {
    /** Folders always first (as in desktop file managers), then by [order]. */
    fun sort(nodes: List<FileNode>, order: SortOrder): List<FileNode> {
        val byKey: Comparator<FileNode> = when (order.key) {
            SortKey.Name -> compareBy { it.name.lowercase(Locale.ROOT) }
            SortKey.Modified -> compareBy<FileNode> { it.modified }.thenBy { it.name.lowercase(Locale.ROOT) }
            SortKey.Size -> compareBy<FileNode> { if (it.isDir) 0L else it.size }.thenBy { it.name.lowercase(Locale.ROOT) }
            SortKey.Type -> compareBy<FileNode> { extension(it) }.thenBy { it.name.lowercase(Locale.ROOT) }
        }
        val ordered = if (order.descending) byKey.reversed() else byKey
        return nodes.sortedWith(compareBy<FileNode> { !it.isDir }.then(ordered))
    }

    fun extension(n: FileNode): String = if (n.isDir) "" else n.name.substringAfterLast('.', "").lowercase(Locale.ROOT)

    /** In-folder search: case-insensitive name match. */
    fun filter(nodes: List<FileNode>, query: String): List<FileNode> {
        val q = query.trim()
        return if (q.isEmpty()) nodes else nodes.filter { it.name.contains(q, ignoreCase = true) }
    }

    /** Type column text. */
    fun typeLabel(n: FileNode): String = when {
        n.isDir -> "File folder"
        extension(n).isEmpty() -> "File"
        else -> extension(n).uppercase(Locale.ROOT) + " file"
    }

    /**
     * Parses a typed address for local browsing. Accepts an absolute path inside [root] or a path
     * relative to it ("Download/x"). Returns the normalised absolute path, or null if it's outside
     * shared storage (Nexus never invents paths such as C:\).
     */
    fun parseAddress(input: String, root: String): String? {
        val r = root.trimEnd('/')
        var p = input.trim().replace('\\', '/')
        if (p.isEmpty()) return null
        if (p.contains(':')) return null
        if (!p.startsWith("/")) p = "$r/$p"
        val parts = ArrayDeque<String>()
        for (seg in p.split('/')) when (seg) {
            "", "." -> {}
            ".." -> if (parts.isNotEmpty()) parts.removeLast()
            else -> parts.addLast(seg)
        }
        val norm = "/" + parts.joinToString("/")
        return if (norm == r || norm.startsWith("$r/")) norm else null
    }

    /** Breadcrumbs (path, name) from [root] down to [path]; the root is shown as [rootName]. */
    fun crumbs(path: String, root: String, rootName: String): List<Pair<String, String>> {
        val r = root.trimEnd('/')
        val out = mutableListOf(r to rootName)
        if (!path.startsWith("$r/")) return out
        var acc = r
        for (seg in path.removePrefix("$r/").split('/').filter { it.isNotEmpty() }) { acc = "$acc/$seg"; out += acc to seg }
        return out
    }
}
