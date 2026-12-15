package com.nexus.desktop.data.files

import android.net.Uri
import com.nexus.desktop.domain.FileNode
import com.nexus.desktop.domain.FileRules
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream

/** In-memory file tree keyed by path. */
private class FakeSource(override val key: String = "fake") : FileSource {
    val dirs = sortedSetOf("/")
    val files = HashMap<String, ByteArray>()
    var fastMoves = 0
    private fun parent(p: String) = p.substringBeforeLast('/').ifEmpty { "/" }
    private fun join(d: String, n: String) = if (d == "/") "/$n" else "$d/$n"
    private fun node(p: String) = FileNode(p, p.substringAfterLast('/'), p in dirs, files[p]?.size?.toLong() ?: 0, 0, null)
    override fun list(dirId: String) = FileRules.sort((dirs.filter { it != "/" && parent(it) == dirId } + files.keys.filter { parent(it) == dirId }).map(::node))
    override fun createFolder(dirId: String, name: String) = join(dirId, name).also { dirs += it }
    override fun createFile(dirId: String, name: String, mime: String) = join(dirId, name).also { files[it] = ByteArray(0) }
    override fun rename(node: FileNode, newName: String) = throw UnsupportedOperationException()
    override fun delete(node: FileNode) {
        dirs.removeAll { FileRules.isInsideOrSame(it, node.id) }
        files.keys.removeAll { FileRules.isInsideOrSame(it, node.id) }
    }
    override fun openInput(id: String): InputStream = ByteArrayInputStream(files.getValue(id))
    override fun openOutput(id: String): OutputStream = object : ByteArrayOutputStream() {
        override fun close() { files[id] = toByteArray() }
    }
    override fun moveFast(node: FileNode, fromDirId: String, toDirId: String): Boolean {
        fastMoves++
        val target = join(toDirId, node.name)
        val prefix = node.id
        dirs.filter { FileRules.isInsideOrSame(it, prefix) }.forEach { dirs -= it; dirs += target + it.removePrefix(prefix) }
        files.keys.filter { FileRules.isInsideOrSame(it, prefix) }.forEach { k -> files[target + k.removePrefix(prefix)] = files.remove(k)!! }
        return true
    }
    override fun isInsideOrSame(childId: String, parentId: String) = FileRules.isInsideOrSame(childId, parentId)
    override fun viewUri(node: FileNode): Uri = throw UnsupportedOperationException()
}

class FileOperationsTest {
    private val ops = FileOperations()
    private fun fs() = FakeSource().apply {
        dirs += listOf("/a", "/a/sub", "/b")
        files["/a/x.txt"] = "hello".toByteArray()
        files["/a/sub/y.txt"] = "deep".toByteArray()
        files["/b/x.txt"] = "other".toByteArray()
    }
    private fun FakeSource.n(p: String) = list(p.substringBeforeLast('/').ifEmpty { "/" }).first { it.id == p }

    @Test fun copyFileRenamesOnClash() = runBlocking {
        val s = fs()
        ops.copy(listOf(s.n("/a/x.txt")), s, s, "/b", "Copying") {}
        assertEquals("hello", String(s.files.getValue("/b/x (1).txt")))
        assertEquals("other", String(s.files.getValue("/b/x.txt")))
    }
    @Test fun copyFolderRecursivelyWithProgress() = runBlocking {
        val s = fs()
        var last = OpProgress("", 0, 0, "")
        ops.copy(listOf(s.n("/a")), s, s, "/b", "Copying") { last = it }
        assertTrue("/b/a/sub" in s.dirs)
        assertEquals("deep", String(s.files.getValue("/b/a/sub/y.txt")))
        assertEquals(last.total, last.done)
        assertEquals(4, last.total) // a, sub, x.txt, y.txt
    }
    @Test fun copyIntoItselfRejected() = runBlocking {
        val s = fs()
        try { ops.copy(listOf(s.n("/a")), s, s, "/a/sub", "Copying") {}; fail() } catch (_: IllegalArgumentException) { }
    }
    @Test fun moveUsesFastPathWithoutClash() = runBlocking {
        val s = fs()
        ops.move(listOf(s.n("/a/sub")), s, "/a", s, "/b") {}
        assertEquals(1, s.fastMoves)
        assertEquals("deep", String(s.files.getValue("/b/sub/y.txt")))
        assertTrue("/a/sub" !in s.dirs)
    }
    @Test fun moveWithClashCopiesThenDeletes() = runBlocking {
        val s = fs()
        ops.move(listOf(s.n("/a/x.txt")), s, "/a", s, "/b") {}
        assertEquals(0, s.fastMoves)
        assertEquals("hello", String(s.files.getValue("/b/x (1).txt")))
        assertTrue("/a/x.txt" !in s.files)
    }
    @Test fun crossSourceCopy() = runBlocking {
        val a = fs(); val b = FakeSource("other")
        ops.copy(listOf(a.n("/a")), a, b, "/", "Copying") {}
        assertEquals("hello", String(b.files.getValue("/a/x.txt")))
    }
    @Test fun deleteRemovesAll() = runBlocking {
        val s = fs()
        ops.delete(listOf(s.n("/a")), s) {}
        assertTrue(s.files.keys.none { it.startsWith("/a") })
    }
}
