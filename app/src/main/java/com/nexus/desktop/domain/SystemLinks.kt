package com.nexus.desktop.domain

/**
 * System Settings screens Nexus deep-links to for things an app can't change itself. Each entry
 * lists public Settings intent actions, tried in order (the first one that exists opens).
 */
enum class SystemLink(val label: String, val actions: List<String>, val withPackage: Boolean = false) {
    Display("Display", listOf("android.settings.DISPLAY_SETTINGS")),
    Sound("Sound & volume", listOf("android.settings.panel.action.VOLUME", "android.settings.SOUND_SETTINGS")),
    Notifications("Notifications", listOf("android.settings.ALL_APPS_NOTIFICATION_SETTINGS", "android.settings.NOTIFICATION_SETTINGS", "android.settings.SETTINGS")),
    Battery("Battery", listOf("android.intent.action.POWER_USAGE_SUMMARY", "android.settings.BATTERY_SAVER_SETTINGS")),
    BatterySaver("Battery saver", listOf("android.settings.BATTERY_SAVER_SETTINGS")),
    Storage("Storage", listOf("android.settings.INTERNAL_STORAGE_SETTINGS", "android.settings.MEMORY_CARD_SETTINGS")),
    HomeApp("Default home app", listOf("android.settings.HOME_SETTINGS", "android.settings.MANAGE_DEFAULT_APPS_SETTINGS")),
    DefaultApps("Default apps", listOf("android.settings.MANAGE_DEFAULT_APPS_SETTINGS", "android.settings.APPLICATION_SETTINGS")),
    Bluetooth("Bluetooth", listOf("android.settings.BLUETOOTH_SETTINGS")),
    Nfc("NFC", listOf("android.settings.panel.action.NFC", "android.settings.NFC_SETTINGS")),
    Input("Keyboard & input", listOf("android.settings.HARD_KEYBOARD_SETTINGS", "android.settings.INPUT_METHOD_SETTINGS")),
    InternetPanel("Internet", listOf("android.settings.panel.action.INTERNET_CONNECTIVITY", "android.settings.WIRELESS_SETTINGS")),
    Wifi("Wi-Fi", listOf("android.settings.panel.action.WIFI", "android.settings.WIFI_SETTINGS")),
    Airplane("Airplane mode", listOf("android.settings.AIRPLANE_MODE_SETTINGS", "android.settings.WIRELESS_SETTINGS")),
    Vpn("VPN", listOf("android.settings.VPN_SETTINGS")),
    DataUsage("Data usage", listOf("android.settings.DATA_USAGE_SETTINGS", "android.settings.WIRELESS_SETTINGS")),
    AllApps("All apps (system)", listOf("android.settings.MANAGE_APPLICATIONS_SETTINGS", "android.settings.APPLICATION_SETTINGS")),
    NexusAppInfo("Nexus Desktop app info", listOf("android.settings.APPLICATION_DETAILS_SETTINGS"), withPackage = true),
    Accounts("Accounts on this device", listOf("android.settings.SYNC_SETTINGS", "android.settings.ADD_ACCOUNT_SETTINGS")),
    Accessibility("Accessibility", listOf("android.settings.ACCESSIBILITY_SETTINGS")),
    Captions("Captions", listOf("android.settings.CAPTIONING_SETTINGS", "android.settings.ACCESSIBILITY_SETTINGS")),
    Security("Security", listOf("android.settings.SECURITY_SETTINGS")),
    Privacy("Privacy", listOf("android.settings.PRIVACY_SETTINGS", "android.settings.SECURITY_SETTINGS")),
    Location("Location", listOf("android.settings.LOCATION_SOURCE_SETTINGS")),
    UsageAccess("Usage access", listOf("android.settings.USAGE_ACCESS_SETTINGS")),
    AllFilesAccess("All files access", listOf("android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION", "android.settings.MANAGE_ALL_FILES_ACCESS_PERMISSION"), withPackage = true),
    NotificationAccess("Notification access", listOf("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")),
    ModifySystemSettings("Modify system settings", listOf("android.settings.action.MANAGE_WRITE_SETTINGS"), withPackage = true),
    DeviceInfo("About phone", listOf("android.settings.DEVICE_INFO_SETTINGS")),
    DateTime("Date & time", listOf("android.settings.DATE_SETTINGS")),
    Language("Languages", listOf("android.settings.LOCALE_SETTINGS")),
    AllSettings("All system settings", listOf("android.settings.SETTINGS")),
}

/** Optional permissions shown on Privacy & security, each with why Nexus wants it and the fallback. */
enum class OptionalAccess(val title: String, val why: String, val without: String, val link: SystemLink) {
    Usage("Usage access", "Marks apps you used in the last hour in the taskbar and Task View.", "Only apps opened from Nexus this session are marked.", SystemLink.UsageAccess),
    AllFiles("All files access", "Shows Desktop, Downloads, Documents and Pictures directly in File Explorer and allows typing paths.", "Use folders you pick in File Explorer.", SystemLink.AllFilesAccess),
    Notifications("Notification access", "Android requires it to read media sessions for the Quick Settings media card. Nexus reads no notification content.", "The media card is hidden.", SystemLink.NotificationAccess),
    WriteSettings("Modify system settings", "Lets the Quick Settings brightness slider change system brightness.", "The slider dims only the Nexus window.", SystemLink.ModifySystemSettings),
}

object SettingsMapping {
    /** Deep links shown at the bottom of each Settings page. */
    fun links(page: SettingsPage): List<SystemLink> = when (page) {
        SettingsPage.System -> listOf(SystemLink.Display, SystemLink.Sound, SystemLink.Notifications, SystemLink.Battery, SystemLink.Storage, SystemLink.HomeApp, SystemLink.DateTime, SystemLink.Language)
        SettingsPage.BluetoothDevices -> listOf(SystemLink.Bluetooth, SystemLink.Input, SystemLink.Nfc)
        SettingsPage.NetworkInternet -> listOf(SystemLink.InternetPanel, SystemLink.Wifi, SystemLink.Airplane, SystemLink.Vpn, SystemLink.DataUsage)
        SettingsPage.Personalization -> listOf(SystemLink.Display)
        SettingsPage.AnimeThemes -> listOf(SystemLink.Display)
        SettingsPage.Apps -> listOf(SystemLink.AllApps, SystemLink.DefaultApps, SystemLink.HomeApp)
        SettingsPage.Accounts -> listOf(SystemLink.Accounts)
        SettingsPage.Accessibility -> listOf(SystemLink.Accessibility, SystemLink.Captions, SystemLink.Display)
        SettingsPage.PrivacySecurity -> listOf(SystemLink.Privacy, SystemLink.Security, SystemLink.Location, SystemLink.NexusAppInfo)
        SettingsPage.About -> listOf(SystemLink.DeviceInfo, SystemLink.AllSettings)
    }

    fun storageLabel(usedBytes: Long, totalBytes: Long): String {
        if (totalBytes <= 0) return "Unknown"
        val pct = (usedBytes * 100 / totalBytes).toInt().coerceIn(0, 100)
        return gb(usedBytes) + " used of " + gb(totalBytes) + " (" + pct + "%)"
    }

    fun gb(b: Long): String = String.format(java.util.Locale.US, "%.1f GB", b / 1_073_741_824.0)

    /** Short status line under each left-nav entry's page header. */
    fun pageSubtitle(page: SettingsPage, tray: TrayState): String = when (page) {
        SettingsPage.NetworkInternet -> TrayRules.networkLabel(tray.network, tray.airplane)
        SettingsPage.BluetoothDevices -> "Bluetooth " + TrayRules.bluetoothLabel(tray.bluetooth).lowercase()
        SettingsPage.System -> TrayRules.batteryLabel(tray.power)
        else -> ""
    }
}
