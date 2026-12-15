package com.nexus.desktop.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class DesktopSortTest {
    @Test fun sortsColumnMajor() {
        val list = listOf(Shortcut("c", 5, 5), Shortcut("a", 3, 1), Shortcut("B", 0, 0))
        val out = GridMath.sortByName(list, { it }, columns = 4, rows = 2)
        assertEquals(listOf(Shortcut("a", 0, 0), Shortcut("B", 0, 1), Shortcut("c", 1, 0)), out)
    }

    @Test fun overflowKeepsPosition() {
        val list = listOf(Shortcut("a", 0, 0), Shortcut("b", 0, 1), Shortcut("z", 9, 9))
        assertEquals(Shortcut("z", 9, 9), GridMath.sortByName(list, { it }, 1, 2)[2])
    }

    @Test fun emptyGridIsNoOp() {
        val list = listOf(Shortcut("a", 2, 2))
        assertEquals(list, GridMath.sortByName(list, { it }, 0, 0))
    }
}
