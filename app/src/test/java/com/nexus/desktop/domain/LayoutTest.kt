package com.nexus.desktop.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutTest {
    @Test fun classes() {
        assertEquals(LayoutClass.Compact, LayoutClass.of(360))
        assertEquals(LayoutClass.Medium, LayoutClass.of(700))
        assertEquals(LayoutClass.Expanded, LayoutClass.of(1280))
    }
    @Test fun phoneOpensMaximized() {
        val s = WindowRules.open(WindowsState(), WindowKind.Notes, Area(360f, 640f))
        assertEquals(WindowState.Maximized, s.windows.single().state)
        val t = WindowRules.open(WindowsState(), WindowKind.Notes, Area(1200f, 700f))
        assertEquals(WindowState.Normal, t.windows.single().state)
    }
    @Test fun dateOnlyWithRoom() { assertFalse(LayoutRules.showDate(LayoutClass.Compact)); assertTrue(LayoutRules.showDate(LayoutClass.Expanded)) }
    @Test fun codecRoundTrip() {
        val area = Area(1000f, 700f)
        var s = WindowRules.open(WindowsState(), WindowKind.Files, area)
        s = WindowRules.open(s, WindowKind.Notes, area)
        s = WindowRules.minimize(WindowRules.toggleMaximize(s, 1), 1)
        assertEquals(s, WindowsCodec.decode(WindowsCodec.encode(s)))
    }
    @Test fun codecTolerant() {
        assertEquals(WindowsState(), WindowsCodec.decode(null))
        assertEquals(WindowsState(), WindowsCodec.decode("garbage"))
        val s = WindowsCodec.decode("v1;1\n5,Notes,Normal,1,2,300,200,false\n6,Gone,Normal,1,2,3,4,false\nbad")
        assertEquals(listOf(5), s.windows.map { it.id })
        assertEquals(6, s.nextId)
    }
}
