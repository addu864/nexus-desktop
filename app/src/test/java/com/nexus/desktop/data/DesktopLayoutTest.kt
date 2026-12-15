package com.nexus.desktop.data

import com.nexus.desktop.domain.GridMath
import com.nexus.desktop.domain.Shortcut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DesktopLayoutTest {
    @Test fun codecRoundTrip() {
        val list = listOf(Shortcut("a/.A", 0, 0), Shortcut("b/.B", 2, 3))
        assertEquals(list, LayoutCodec.decodeShortcuts(LayoutCodec.encodeShortcuts(list)))
        assertEquals(emptyList<Shortcut>(), LayoutCodec.decodeShortcuts("garbage\nx\t1"))
        assertEquals(listOf("a", "b"), LayoutCodec.decodeList("a\n\nb\na"))
    }

    @Test fun firstFreeFillsColumnsFirst() {
        assertEquals(0 to 1, GridMath.firstFreeCell(setOf(0 to 0), 3, 3))
        assertEquals(1 to 0, GridMath.firstFreeCell(setOf(0 to 0, 0 to 1), 3, 2))
        assertNull(GridMath.firstFreeCell(setOf(0 to 0), 1, 1))
    }

    @Test fun moveSwapsWithOccupant() {
        val list = listOf(Shortcut("a", 0, 0), Shortcut("b", 1, 0))
        val moved = GridMath.move(list, "a", 1, 0)
        assertEquals(listOf(Shortcut("a", 1, 0), Shortcut("b", 0, 0)), moved)
    }

    @Test fun resolveRelocatesOutOfBounds() {
        val list = listOf(Shortcut("a", 0, 0), Shortcut("b", 5, 5), Shortcut("c", 0, 0))
        val shown = GridMath.resolveForDisplay(list, 2, 2)
        assertEquals(listOf(Shortcut("a", 0, 0), Shortcut("b", 0, 1), Shortcut("c", 1, 0)), shown)
        assertEquals(1, GridMath.resolveForDisplay(list, 1, 1).size)
    }
}
