package com.nexus.desktop.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ClockRulesTest {
    @Test fun patterns() {
        assertEquals("HH:mm", ClockRules.timePattern(ClockFormat.System, true, false))
        assertEquals("h:mm a", ClockRules.timePattern(ClockFormat.System, false, false))
        assertEquals("HH:mm:ss", ClockRules.timePattern(ClockFormat.H24, false, true))
        assertEquals("h:mm:ss a", ClockRules.timePattern(ClockFormat.H12, true, true))
    }
    @Test fun ticks() {
        assertEquals(1_000L, ClockRules.delayToNextTick(5_000L, true))
        assertEquals(250L, ClockRules.delayToNextTick(5_750L, true))
        assertEquals(55_000L, ClockRules.delayToNextTick(65_000L, false))
    }
}
