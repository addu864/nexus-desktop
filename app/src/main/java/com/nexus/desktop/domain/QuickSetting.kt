package com.nexus.desktop.domain

/**
 * Tiles in the Nexus quick-settings flyout. Each one opens a real system panel or settings
 * page (third-party apps can't toggle radios directly since Android 10), except [Wallpaper],
 * which opens Nexus's own wallpaper picker.
 */
enum class QuickSetting(val title: String, val subtitle: String) {
    Internet("Internet", "Wi-Fi & mobile data"),
    Wifi("Wi-Fi", "Networks"),
    Bluetooth("Bluetooth", "Devices"),
    Airplane("Airplane mode", "Radios"),
    BatterySaver("Battery saver", "Power"),
    Volume("Volume", "Media, ring, alarm"),
    Display("Display", "Brightness & theme"),
    Battery("Battery", "Usage & saver"),
    Nfc("NFC", "Tap to pay & share"),
    HomeApp("Home app", "Default launcher"),
    Wallpaper("Wallpaper", "Nexus background"),
    AllSettings("All settings", "System settings"),
}
