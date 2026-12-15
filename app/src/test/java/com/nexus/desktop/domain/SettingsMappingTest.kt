package com.nexus.desktop.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsMappingTest {
    @Test fun everyPageHasRealSystemLinks() = SettingsPage.entries.forEach { p ->
        val links = SettingsMapping.links(p)
        assertTrue(p.name, links.isNotEmpty())
        links.forEach { l -> assertTrue(l.name, l.actions.isNotEmpty() && l.actions.all { it.startsWith("android.") }) }
    }

    @Test fun perAppLinksCarryPackage() {
        assertTrue(SystemLink.ModifySystemSettings.withPackage)
        assertTrue(SystemLink.AllFilesAccess.withPackage)
        assertTrue(SystemLink.NexusAppInfo.withPackage)
        assertTrue(!SystemLink.Bluetooth.withPackage)
    }

    @Test fun optionalAccessExplainsFallback() = OptionalAccess.entries.forEach {
        assertTrue(it.why.isNotBlank() && it.without.isNotBlank())
    }

    @Test fun storageAndSubtitles() {
        assertEquals("1.0 GB used of 4.0 GB (25%)", SettingsMapping.storageLabel(1L shl 30, 4L shl 30))
        assertEquals("Unknown", SettingsMapping.storageLabel(1, 0))
        assertEquals("Wi-Fi, internet access", SettingsMapping.pageSubtitle(SettingsPage.NetworkInternet, TrayState(network = NetworkState(NetworkKind.Wifi, true))))
        assertEquals("Bluetooth on", SettingsMapping.pageSubtitle(SettingsPage.BluetoothDevices, TrayState(bluetooth = BluetoothPower.On)))
    }
}
