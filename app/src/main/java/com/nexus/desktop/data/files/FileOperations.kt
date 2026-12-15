package com.nexus.desktop.data.files

import com.nexus.desktop.domain.FileNode
import com.nexus.desktop.domain.FileRules
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

/** Progress of a long file operation: [done] of [total] files, current item name. */
data class OpProgress(val label: String, val done: Int, val total: Int, val current: String)

/**
 * Copy / move / delete across sources, recursively, with progress and cancellation. Must be
 * called from a background coroutine.
 */
class FileOperations {

    suspend fun copy(
        items: List<FileNode>, from: FileSource, to: FileSource, destDir: String,
        label: String, onProgress: (OpProgress) -> Unit,
    ) {
        for (item in items) {
            if (from === to && item.isDir && from.isInsideOrSame(destDir, item.id)) {
                throw IllegalArgumentException("Can't copy a folder into itself")
            }
        }
        val total = items.sumOf { countFiles(from, it) }
        var done = 0
        val existing = to.list(destDir).map { it.name }.toMutableList()
        for (item in items) {
            val name = FileRules.uniqueName(item.name, existing)
            existing += name
            copyNode(item, name, from, to, destDir) { current ->
                done++
                onProgress(OpProgress(label, done, total, current))
            }
        }
    }

    /** Moves each item: provider move when possible, otherwise copy then delete. */
    suspend fun move(
        items: List<FileNode>, from: FileSource, fromDir: String, to: FileSource, destDir: String,
        onProgress: (OpProgress) -> Unit,
    ) {
        val total = items.size
        items.forEachIndexed { i, item ->
            coroutineContext.ensureActive()
            if (item.isDir && from === to && from.isInsideOrSame(destDir, item.id)) {
                throw IllegalArgumentException("Can't move a folder into itself")
            }
            onProgress(OpProgress("Moving", i, total, item.name))
            val clash = to.list(destDir).any { it.name.equals(item.name, ignoreCase = true) }
            val fast = from === to && !clash && from.moveFast(item, fromDir, destDir)
            if (!fast) {
                copy(listOf(item), from, to, destDir, "Moving") { p -> onProgress(p.copy(done = i, total = total)) }
                from.delete(item)
            }
            onProgress(OpProgress("Moving", i + 1, total, item.name))
        }
    }

    suspend fun delete(items: List<FileNode>, source: FileSource, onProgress: (OpProgress) -> Unit) {
        items.forEachIndexed { i, item ->
            coroutineContext.ensureActive()
            onProgress(OpProgress("Deleting", i, items.size, item.name))
            source.delete(item)
        }
        onProgress(OpProgress("Deleting", items.size, items.size, ""))
    }

    private suspend fun countFiles(src: FileSource, node: FileNode): Int {
        coroutineContext.ensureActive()
        return if (!node.isDir) 1 else 1 + src.list(node.id).sumOf { countFiles(src, it) }
    }

    private suspend fun copyNode(
        node: FileNode, name: String, from: FileSource, to: FileSource, destDir: String, tick: (String) -> Unit,
    ) {
        coroutineContext.ensureActive()
        if (node.isDir) {
            val newDir = to.createFolder(destDir, name)
            tick(node.name)
            for (child in from.list(node.id)) copyNode(child, child.name, from, to, newDir, tick)
        } else {
            val target = to.createFile(destDir, name, node.mime ?: "application/octet-stream")
            from.openInput(node.id).use { input ->
                to.openOutput(target).use { output ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        output.write(buf, 0, n)
                    }
                }
            }
            tick(node.name)
        }
    }
}
