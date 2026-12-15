package com.nexus.desktop.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowRulesTest {
    private val area = Area(800f, 600f)
    private fun two(): WindowsState = WindowRules.open(WindowRules.open(WindowsState(), WindowKind.Notes, area), WindowKind.SystemInfo, area)

    @Test fun openAddsOnTopWithFocus() {
        val s = two()
        assertEquals(2, s.windows.size)
        assertEquals(2, s.focusedId)
    }
    @Test fun singleInstanceRefocuses() {
        val s = WindowRules.open(two(), WindowKind.Notes, area)
        assertEquals(2, s.windows.size)
        assertEquals(1, s.focusedId)
    }
    @Test fun minimizeAndRestore() {
        var s = WindowRules.minimize(two(), 2)
        assertEquals(1, s.focusedId)
        assertEquals(WindowState.Minimized, s.windows.first { it.id == 2 }.state)
        s = WindowRules.taskbarClick(s, 2)
        assertEquals(2, s.focusedId)
        assertEquals(WindowState.Normal, s.windows.first { it.id == 2 }.state)
        s = WindowRules.taskbarClick(s, 2)
        assertEquals(WindowState.Minimized, s.windows.first { it.id == 2 }.state)
    }
    @Test fun maximizeRestoresAfterMinimize() {
        var s = WindowRules.toggleMaximize(two(), 1)
        s = WindowRules.minimize(s, 1)
        s = WindowRules.focus(s, 1)
        assertEquals(WindowState.Maximized, s.windows.first { it.id == 1 }.state)
    }
    @Test fun closeRemoves() {
        val s = WindowRules.close(two(), 2)
        assertEquals(listOf(1), s.windows.map { it.id })
        assertNull(WindowRules.close(s, 1).focusedId)
    }
    @Test fun moveClampsKeepingTitleVisible() {
        val s = WindowRules.move(two(), 1, 5000f, 5000f, area)
        val f = s.windows.first { it.id == 1 }.frame
        assertEquals(800f - WindowRules.KEEP_VISIBLE, f.x)
        assertEquals(600f - WindowRules.TITLE_H, f.y)
        val g = WindowRules.move(s, 1, -9000f, -9000f, area).windows.first { it.id == 1 }.frame
        assertEquals(-(g.w - WindowRules.KEEP_VISIBLE), g.x)
        assertEquals(0f, g.y)
    }
    @Test fun resizeRespectsMinAndArea() {
        val s = WindowRules.resize(two(), 1, -9000f, -9000f, area).windows.first { it.id == 1 }.frame
        assertEquals(WindowRules.MIN_W, s.w); assertEquals(WindowRules.MIN_H, s.h)
        val b = WindowRules.resize(two(), 1, 9000f, 9000f, area).windows.first { it.id == 1 }.frame
        assertEquals(area.w - b.x, b.w); assertEquals(area.h - b.y, b.h)
    }
    @Test fun maximizedWindowsDontMove() {
        val s = WindowRules.toggleMaximize(two(), 1)
        assertEquals(s, WindowRules.move(s, 1, 10f, 10f, area))
    }
    @Test fun fitShrinksToSmallerArea() {
        val small = Area(300f, 250f)
        val s = WindowRules.fit(two(), small)
        assertTrue(s.windows.all { it.frame.w <= 300f && it.frame.h <= 250f && it.frame.y <= 250f - WindowRules.TITLE_H })
    }
    @Test fun minimizeAllHidesEverything() {
        val s = WindowRules.minimizeAll(WindowRules.toggleMaximize(two(), 1))
        assertNull(s.focusedId)
        assertTrue(s.windows.first { it.id == 1 }.restoreMaximized)
    }
    @Test fun switchOrderIsMru() {
        val s = two()
        assertEquals(1, WindowRules.nextInSwitchOrder(s))
        assertEquals(2, WindowRules.nextInSwitchOrder(s, 2))
        assertNull(WindowRules.nextInSwitchOrder(WindowsState()))
    }
}
