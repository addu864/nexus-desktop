package com.nexus.desktop.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KnownFoldersTest {
    private val root = "/storage/emulated/0"
    private val docs = PickedTree("content://t/docs", "primary:Documents", "Documents")
    private val whole = PickedTree("content://t/root", "primary:", "Internal storage")
    private val sd = PickedTree("content://t/sd", "1234-ABCD:", "SD card")

    @Test fun allFilesAccessMapsToRealSharedStoragePaths() {
        assertEquals(FolderLocation.Local("/storage/emulated/0/Download"), KnownFolders.resolve(KnownFolder.Downloads, true, root, emptyList()))
        assertEquals(FolderLocation.Local("/storage/emulated/0/Pictures"), KnownFolders.resolve(KnownFolder.Pictures, true, "$root/", listOf(docs)))
        val desktop = KnownFolders.resolve(KnownFolder.Desktop, true, root, emptyList()) { false }
        assertEquals(FolderLocation.Local("/storage/emulated/0/Desktop", exists = false), desktop)
    }

    @Test fun pickedFoldersWhenNoFullAccess() {
        assertEquals(FolderLocation.Saf(docs, "primary:Documents"), KnownFolders.resolve(KnownFolder.Documents, false, root, listOf(sd, docs)))
        assertEquals(FolderLocation.Saf(whole, "primary:Pictures"), KnownFolders.resolve(KnownFolder.Pictures, false, root, listOf(whole)))
        // Exact pick wins over an ancestor.
        assertEquals(FolderLocation.Saf(docs, "primary:Documents"), KnownFolders.resolve(KnownFolder.Documents, false, root, listOf(whole, docs)))
    }

    @Test fun honestlyNotAvailable() {
        assertEquals(FolderLocation.NotAvailable(KnownFolder.Downloads), KnownFolders.resolve(KnownFolder.Downloads, false, root, listOf(docs, sd)))
        assertEquals(FolderLocation.NotAvailable(KnownFolder.Desktop), KnownFolders.resolve(KnownFolder.Desktop, false, root, emptyList()))
    }

    @Test fun ancestorMatchingRespectsBoundariesAndVolumes() {
        assertTrue(KnownFolders.isAncestor("primary:", "primary:Download"))
        assertTrue(KnownFolders.isAncestor("primary:Documents", "primary:Documents/Work"))
        assertFalse(KnownFolders.isAncestor("primary:Doc", "primary:Documents"))
        assertFalse(KnownFolders.isAncestor("1234-ABCD:", "primary:Download"))
        assertFalse(KnownFolders.isAncestor("primary:Documents", "primary:Documents"))
        assertEquals(KnownFolder.Pictures, KnownFolders.knownFor("primary:Pictures"))
        assertNull(KnownFolders.knownFor("primary:DCIM"))
        assertEquals("Download › Music", KnownFolders.displayPath("primary:Download/Music"))
    }

    @Test fun noWindowsPathsAnywhere() = KnownFolder.entries.forEach {
        assertFalse(it.relPath.contains(':') || it.relPath.contains('\\'))
    }
}

class ExplorerRulesTest {
    private fun f(name: String, size: Long = 0, mod: Long = 0, dir: Boolean = false) = FileNode("/x/$name", name, dir, size, mod, null)
    private val nodes = listOf(f("b.txt", 30, 3), f("A.jpg", 10, 5), f("zeta", dir = true, mod = 1), f("alpha", dir = true, mod = 9), f("c.PDF", 20, 1))

    @Test fun foldersFirstThenKey() {
        assertEquals(listOf("alpha", "zeta", "A.jpg", "b.txt", "c.PDF"), ExplorerRules.sort(nodes, SortOrder(SortKey.Name)).map { it.name })
        assertEquals(listOf("zeta", "alpha", "c.PDF", "b.txt", "A.jpg"), ExplorerRules.sort(nodes, SortOrder(SortKey.Name, true)).map { it.name })
        assertEquals(listOf("alpha", "zeta", "A.jpg", "c.PDF", "b.txt"), ExplorerRules.sort(nodes, SortOrder(SortKey.Size)).map { it.name })
        assertEquals(listOf("zeta", "alpha", "c.PDF", "b.txt", "A.jpg"), ExplorerRules.sort(nodes, SortOrder(SortKey.Modified)).map { it.name })
        assertEquals(listOf("alpha", "zeta", "A.jpg", "c.PDF", "b.txt"), ExplorerRules.sort(nodes, SortOrder(SortKey.Type)).map { it.name })
    }

    @Test fun searchAndTypes() {
        assertEquals(listOf("A.jpg", "alpha"), ExplorerRules.filter(nodes, " a").map { it.name }.filter { it.startsWith("A", true) })
        assertEquals(nodes, ExplorerRules.filter(nodes, ""))
        assertEquals("PDF file", ExplorerRules.typeLabel(f("c.PDF")))
        assertEquals("File folder", ExplorerRules.typeLabel(f("d", dir = true)))
        assertEquals("File", ExplorerRules.typeLabel(f("README")))
    }

    @Test fun addressParsingStaysInSharedStorage() {
        val root = "/storage/emulated/0"
        assertEquals("/storage/emulated/0/Download/Music", ExplorerRules.parseAddress("Download/Music", root))
        assertEquals("/storage/emulated/0/Download", ExplorerRules.parseAddress("/storage/emulated/0/Download/x/..", root))
        assertEquals("/storage/emulated/0", ExplorerRules.parseAddress("/storage/emulated/0/", root))
        assertNull(ExplorerRules.parseAddress("C:\\Users", root))
        assertNull(ExplorerRules.parseAddress("/data/data", root))
        assertNull(ExplorerRules.parseAddress("../../..", root))
        assertNull(ExplorerRules.parseAddress("  ", root))
    }

    @Test fun crumbs() {
        val c = ExplorerRules.crumbs("/storage/emulated/0/Download/Music", "/storage/emulated/0", "This device")
        assertEquals(listOf("This device", "Download", "Music"), c.map { it.second })
        assertEquals("/storage/emulated/0/Download", c[1].first)
    }
}
