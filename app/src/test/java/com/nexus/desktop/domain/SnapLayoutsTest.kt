package com.nexus.desktop.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SnapLayoutsTest {
    private val wide = Area(1280f, 744f)
    private val small = Area(600f, 360f)
    private val portrait = Area(800f, 1200f)

    @Test fun layoutsAdaptToScreen() {
        val w = SnapLayouts.layoutsFor(wide).map { it.name }
        assertEquals(listOf("Halves", "Two-thirds left", "Thirds", "Quarters"), w)
        assertEquals(listOf("Halves"), SnapLayouts.layoutsFor(small).map { it.name })
        val p = SnapLayouts.layoutsFor(portrait).map { it.name }
        assertEquals("Top and bottom", p.first())
        assertFalse(p.contains("Thirds"))
        assertTrue(p.contains("Quarters"))
    }

    @Test fun zoneFramesTileTheArea() {
        for (layout in SnapLayouts.layoutsFor(wide)) {
            val total = layout.zones.sumOf { SnapLayouts.frame(it, wide).let { f -> (f.w * f.h).toDouble() } }
            assertEquals(layout.name, (wide.w * wide.h).toDouble(), total, 1.0)
        }
        assertEquals(WindowFrame(640f, 0f, 640f, 744f), SnapLayouts.frame(SnapZone.RightHalf, wide))
        val third = SnapLayouts.frame(SnapZone.CenterThird, wide)
        assertEquals(426.67f, third.x, 0.01f); assertEquals(426.67f, third.w, 0.01f)
        assertEquals(WindowFrame(640f, 372f, 640f, 372f), SnapLayouts.frame(SnapZone.BottomRight, wide))
    }

    @Test fun gapOnlyBetweenWindows() {
        val l = SnapLayouts.frame(SnapZone.LeftHalf, wide, gap = 8f)
        val r = SnapLayouts.frame(SnapZone.RightHalf, wide, gap = 8f)
        assertEquals(0f, l.x); assertEquals(636f, l.w)
        assertEquals(644f, r.x); assertEquals(1280f, r.x + r.w)
    }

    @Test fun edgeZones() {
        assertEquals(SnapZone.LeftHalf, SnapLayouts.edgeZone(2f, 300f, wide))
        assertEquals(SnapZone.RightHalf, SnapLayouts.edgeZone(1279f, 300f, wide))
        assertEquals(SnapZone.Maximize, SnapLayouts.edgeZone(600f, 0f, wide))
        assertEquals(SnapZone.TopLeft, SnapLayouts.edgeZone(0f, 10f, wide))
        assertEquals(SnapZone.BottomRight, SnapLayouts.edgeZone(1280f, 740f, wide))
        assertNull(SnapLayouts.edgeZone(600f, 300f, wide))
        // Small screen: no quarters, corners snap halves.
        assertEquals(SnapZone.LeftHalf, SnapLayouts.edgeZone(0f, 5f, small))
        assertEquals(SnapZone.BottomHalf, SnapLayouts.edgeZone(400f, 1199f, portrait))
    }

    @Test fun snapAndUnsnapRestoresSize() {
        var s = WindowRules.open(WindowsState(), WindowKind.Notes, wide)
        val id = s.windows[0].id
        val before = s.windows[0].frame
        s = WindowRules.snap(s, id, SnapZone.LeftHalf, wide)
        assertEquals(SnapLayouts.frame(SnapZone.LeftHalf, wide), s.windows[0].frame)
        assertEquals(before, s.windows[0].restoreFrame)
        // Snapping again keeps the original restore size.
        s = WindowRules.snap(s, id, SnapZone.TopRight, wide)
        assertEquals(before, s.windows[0].restoreFrame)
        s = WindowRules.move(s, id, 10f, 10f, wide, grabX = 100f)
        assertEquals(before.w, s.windows[0].frame.w)
        assertEquals(before.h, s.windows[0].frame.h)
        assertNull(s.windows[0].restoreFrame)
        s = WindowRules.snap(s, id, SnapZone.Maximize, wide)
        assertEquals(WindowState.Maximized, s.windows[0].state)
    }

    @Test fun snappedWindowsFollowAreaChanges() {
        var s = WindowRules.open(WindowsState(), WindowKind.Notes, wide)
        s = WindowRules.snap(s, s.windows[0].id, SnapZone.RightHalf, wide)
        s = WindowRules.fit(s, Area(1000f, 700f))
        assertEquals(WindowFrame(500f, 0f, 500f, 700f), s.windows[0].frame)
    }

    @Test fun resizeFromLeftAndTopEdges() {
        var s = WindowRules.open(WindowsState(), WindowKind.Notes, wide)
        val id = s.windows[0].id
        val f = s.windows[0].frame
        s = WindowRules.resizeEdges(s, id, -20f, -10f, 0f, 0f, wide)
        val g = s.windows[0].frame
        assertEquals(f.x - 20f, g.x); assertEquals(f.w + 20f, g.w)
        assertEquals(f.y - 10f, g.y); assertEquals(f.h + 10f, g.h)
        // Can't shrink below the minimum from the left: right edge stays put.
        s = WindowRules.resizeEdges(s, id, 5000f, 0f, 0f, 0f, wide)
        val h = s.windows[0].frame
        assertEquals(WindowRules.MIN_W, h.w)
        assertEquals(g.x + g.w, h.x + h.w, 0.01f)
    }

    @Test fun snapShortcuts() {
        val ctx = ShortcutContext(false, false)
        assertEquals(ShortcutAction.SnapLeft, Shortcuts.resolve(KeyChord(NKey.Left, meta = true), ctx))
        assertEquals(ShortcutAction.SnapRight, Shortcuts.resolve(KeyChord(NKey.Right, meta = true), ctx))
        assertEquals(ShortcutAction.TaskView, Shortcuts.resolve(KeyChord(NKey.Tab, meta = true), ctx))
        assertEquals(ShortcutAction.OpenSearch, Shortcuts.resolve(KeyChord(NKey.S, meta = true), ctx))
        assertEquals(ShortcutAction.SwitchNext, Shortcuts.resolve(KeyChord(NKey.Tab, alt = true), ctx))
    }
}
