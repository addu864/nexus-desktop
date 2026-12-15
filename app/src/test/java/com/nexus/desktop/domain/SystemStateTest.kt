package com.nexus.desktop.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemStateTest {
    @Test fun networkGlyphFollowsTransport() {
        assertEquals(NetworkGlyph.Wifi, TrayRules.networkGlyph(TrayState(network = NetworkState(NetworkKind.Wifi, true))))
        assertEquals(NetworkGlyph.Cellular, TrayRules.networkGlyph(TrayState(network = NetworkState(NetworkKind.Cellular, true))))
        assertEquals(NetworkGlyph.Airplane, TrayRules.networkGlyph(TrayState(airplane = true)))
        assertEquals(NetworkGlyph.Offline, TrayRules.networkGlyph(TrayState()))
        // Wi-Fi with airplane mode on (Wi-Fi re-enabled) still shows Wi-Fi.
        assertEquals(NetworkGlyph.Wifi, TrayRules.networkGlyph(TrayState(network = NetworkState(NetworkKind.Wifi), airplane = true)))
    }

    @Test fun networkLabelsAreHonest() {
        assertEquals("Wi-Fi, internet access", TrayRules.networkLabel(NetworkState(NetworkKind.Wifi, validated = true)))
        assertEquals("Mobile data, no internet", TrayRules.networkLabel(NetworkState(NetworkKind.Cellular, validated = false)))
        assertEquals("Not connected", TrayRules.networkLabel(NetworkState()))
        assertEquals("Airplane mode", TrayRules.networkLabel(NetworkState(), airplane = true))
    }

    @Test fun volumeMath() {
        assertEquals(VolumeGlyph.Mute, TrayRules.volumeGlyph(VolumeState(0, 15)))
        assertEquals(VolumeGlyph.Low, TrayRules.volumeGlyph(VolumeState(3, 15)))
        assertEquals(VolumeGlyph.Medium, TrayRules.volumeGlyph(VolumeState(8, 15)))
        assertEquals(VolumeGlyph.High, TrayRules.volumeGlyph(VolumeState(15, 15)))
        assertEquals(50, TrayRules.volumePercent(VolumeState(5, 10)))
        assertEquals(0, TrayRules.volumeIndex(-1f, 15))
        assertEquals(15, TrayRules.volumeIndex(2f, 15))
        assertEquals(8, TrayRules.volumeIndex(0.5f, 15))
        assertEquals(0f, VolumeState(3, 0).fraction)
    }

    @Test fun brightnessRoundTrip() {
        assertEquals(255, TrayRules.brightnessSystem(1f))
        assertTrue(TrayRules.brightnessSystem(0f) > 0) // never fully black
        assertEquals(1f, TrayRules.brightnessFraction(400))
    }

    @Test fun batteryAndTrayDescription() {
        assertEquals("80% · charging", TrayRules.batteryLabel(PowerState(80, charging = true)))
        assertEquals("No battery", TrayRules.batteryLabel(PowerState()))
        val d = TrayRules.trayDescription(TrayState(network = NetworkState(NetworkKind.Wifi, true), volume = VolumeState(15, 15), power = PowerState(42)))
        assertEquals("Wi-Fi, internet access, Volume 100%, Battery 42%", d)
    }
}

class TaskbarRulesTest {
    private fun win(id: Int, state: WindowState = WindowState.Normal) = NexusWindow(id, WindowKind.Notes, WindowFrame(0f, 0f, 100f, 100f), state)

    @Test fun pills() {
        assertEquals(TaskbarPill.Focused, TaskbarRules.windowPill(win(1), 1))
        assertEquals(TaskbarPill.Running, TaskbarRules.windowPill(win(2), 1))
        assertEquals(TaskbarPill.Running, TaskbarRules.windowPill(win(1, WindowState.Minimized), 1))
        assertEquals(TaskbarPill.None, TaskbarRules.appPill(TaskbarApp("a/b", true, null)))
        assertEquals(TaskbarPill.Running, TaskbarRules.appPill(TaskbarApp("a/b", true, AppActivity("a", 1, ActivitySource.LaunchedThisSession))))
    }

    @Test fun systemButtonsAndCapacity() {
        assertEquals(listOf(TaskbarItemKind.Start, TaskbarItemKind.Search, TaskbarItemKind.TaskView), TaskbarRules.systemButtons(false))
        assertEquals(listOf(TaskbarItemKind.Start, TaskbarItemKind.TaskView), TaskbarRules.systemButtons(true))
        assertEquals(0, TaskbarRules.maxAppButtons(200f))
        assertEquals(10, TaskbarRules.maxAppButtons(780f))
    }

    @Test fun newSettingsDefaults() {
        val s = NexusSettings()
        assertEquals(ThemeMode.System, s.themeMode)
        assertEquals(TaskbarAlignment.Center, s.taskbarAlignment)
    }
}
