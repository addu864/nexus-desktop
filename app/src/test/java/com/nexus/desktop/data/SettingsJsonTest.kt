package com.nexus.desktop.data

import com.nexus.desktop.domain.AccentColor
import com.nexus.desktop.domain.ClockFormat
import com.nexus.desktop.domain.GridDensity
import com.nexus.desktop.domain.NexusSettings
import com.nexus.desktop.domain.SettingsRules
import com.nexus.desktop.domain.TaskbarPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SettingsJsonTest {
    @Test fun roundTrip() {
        val s = NexusSettings(accent = AccentColor.Sage, transparency = 0.5f, taskbarPosition = TaskbarPosition.Top,
            clockFormat = ClockFormat.H24, showSeconds = true, gridDensity = GridDensity.Spacious, animations = false, wallpaperBlur = 12f,
            themeMode = com.nexus.desktop.domain.ThemeMode.Dark, taskbarAlignment = com.nexus.desktop.domain.TaskbarAlignment.Left)
        assertEquals(s, SettingsJson.decode(SettingsJson.encode(s)))
    }
    @Test fun tolerantImport() {
        val text = """{"format":"nexus-desktop-settings","version":9,"settings":{"accent":"Neon","transparency":5,"showSeconds":true,"extra":1}}"""
        val s = SettingsJson.decode(text)
        assertEquals(NexusSettings().accent, s.accent)
        assertEquals(SettingsRules.transparencyRange.endInclusive, s.transparency)
        assertEquals(true, s.showSeconds)
        assertEquals(NexusSettings().iconSize, s.iconSize)
    }
    @Test fun rejectsOtherFiles() {
        assertThrows(IllegalArgumentException::class.java) { SettingsJson.decode("not json") }
        assertThrows(IllegalArgumentException::class.java) { SettingsJson.decode("""{"format":"other"}""") }
    }
}
