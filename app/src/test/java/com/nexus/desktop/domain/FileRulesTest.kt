package com.nexus.desktop.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FileRulesTest {
    @Test fun validate() {
        assertNull(FileRules.validateName("Photos"))
        assertNotNull(FileRules.validateName("  "))
        assertNotNull(FileRules.validateName(".."))
        assertNotNull(FileRules.validateName("a/b"))
        assertNotNull(FileRules.validateName("x".repeat(256)))
        assertNotNull(FileRules.validateName("photos", listOf("Photos")))
    }
    @Test fun uniqueNames() {
        assertEquals("a.txt", FileRules.uniqueName("a.txt", listOf("b.txt")))
        assertEquals("a (1).txt", FileRules.uniqueName("a.txt", listOf("A.txt")))
        assertEquals("a (2).txt", FileRules.uniqueName("a.txt", listOf("a.txt", "a (1).txt")))
        assertEquals("Folder (1)", FileRules.uniqueName("Folder", listOf("Folder")))
        assertEquals(".bashrc (1)", FileRules.uniqueName(".bashrc", listOf(".bashrc")))
    }
    @Test fun sortFoldersFirst() {
        fun n(name: String, dir: Boolean) = FileNode(name, name, dir, 0, 0, null)
        assertEquals(listOf("b", "Z", "a.txt", "C.txt"),
            FileRules.sort(listOf(n("C.txt", false), n("Z", true), n("a.txt", false), n("b", true))).map { it.name })
    }
    @Test fun inside() {
        assertTrue(FileRules.isInsideOrSame("/sd/a/b", "/sd/a"))
        assertTrue(FileRules.isInsideOrSame("/sd/a", "/sd/a/"))
        assertFalse(FileRules.isInsideOrSame("/sd/ab", "/sd/a"))
        assertTrue(FileRules.isInsideOrSame("primary:Download/x", "primary:Download"))
    }
    @Test fun sizes() {
        assertEquals("512 B", FileRules.formatSize(512))
        assertEquals("1.5 KB", FileRules.formatSize(1536))
        assertEquals("20 MB", FileRules.formatSize(20L * 1024 * 1024))
    }
}
