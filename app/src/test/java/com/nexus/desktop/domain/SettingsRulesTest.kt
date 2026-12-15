package com.nexus.desktop.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsRulesTest {
    @Test fun sanitizeClamps() {
        val s = SettingsRules.sanitize(NexusSettings(transparency = -1f, wallpaperDim = 3f, wallpaperBlur = Float.NaN, animationSpeed = 10f))
        assertEquals(0f, s.transparency)
        assertEquals(0.7f, s.wallpaperDim)
        assertEquals(0f, s.wallpaperBlur)
        assertEquals(2f, s.animationSpeed)
    }
    @Test fun durations() {
        assertEquals(200, SettingsRules.durationMs(200, NexusSettings()))
        assertEquals(100, SettingsRules.durationMs(200, NexusSettings(animationSpeed = 2f)))
        assertEquals(0, SettingsRules.durationMs(200, NexusSettings(animations = false)))
    }
    @Test fun panelAlpha() {
        assertEquals(1f, SettingsRules.panelAlpha(NexusSettings(transparency = 0f)), 0.0001f)
        assertEquals(0.52f, SettingsRules.panelAlpha(NexusSettings(transparency = 0.8f)), 0.0001f)
    }
}
