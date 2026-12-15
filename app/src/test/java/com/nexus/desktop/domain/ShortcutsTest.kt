package com.nexus.desktop.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortcutsTest {
    private val desk = ShortcutContext(filesFocused = false, menuOpen = false)
    private val files = ShortcutContext(filesFocused = true, menuOpen = false)
    private fun r(c: KeyChord, ctx: ShortcutContext = desk) = Shortcuts.resolve(c, ctx)

    @Test fun global() {
        assertEquals(ShortcutAction.ToggleStart, r(KeyChord(NKey.Search)))
        assertEquals(ShortcutAction.ToggleStart, r(KeyChord(NKey.Escape, ctrl = true)))
        assertEquals(ShortcutAction.Escape, r(KeyChord(NKey.Escape)))
        assertEquals(ShortcutAction.SwitchNext, r(KeyChord(NKey.Tab, alt = true)))
        assertEquals(ShortcutAction.SwitchPrevious, r(KeyChord(NKey.Tab, alt = true, shift = true)))
        assertEquals(ShortcutAction.CloseWindow, r(KeyChord(NKey.F4, alt = true)))
        assertEquals(ShortcutAction.CloseWindow, r(KeyChord(NKey.W, ctrl = true)))
        assertEquals(ShortcutAction.ShowDesktop, r(KeyChord(NKey.D, meta = true)))
        assertEquals(ShortcutAction.ShowShortcuts, r(KeyChord(NKey.F1)))
    }
    @Test fun plainTabAndLettersIgnored() {
        assertNull(r(KeyChord(NKey.Tab)))
        assertNull(r(KeyChord(NKey.C)))
        assertNull(r(KeyChord(NKey.D)))
    }
    @Test fun fileShortcutsOnlyWhenFilesFocused() {
        assertNull(r(KeyChord(NKey.C, ctrl = true)))
        assertEquals(ShortcutAction.FilesCopy, r(KeyChord(NKey.C, ctrl = true), files))
        assertEquals(ShortcutAction.FilesRename, r(KeyChord(NKey.F2), files))
        assertEquals(ShortcutAction.FilesDelete, r(KeyChord(NKey.Delete), files))
        assertEquals(ShortcutAction.FilesUp, r(KeyChord(NKey.Up, alt = true), files))
        assertNull(r(KeyChord(NKey.C, ctrl = true), files.copy(menuOpen = true)))
    }
    @Test fun globalWinsOverFiles() = assertEquals(ShortcutAction.CloseWindow, r(KeyChord(NKey.W, ctrl = true), files))
    @Test fun helpListsEveryGroup() = assertTrue(Shortcuts.help.map { it.first }.containsAll(listOf("Desktop", "Windows", "Files")))
}
