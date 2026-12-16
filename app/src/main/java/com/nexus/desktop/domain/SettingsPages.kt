package com.nexus.desktop.domain

/** Pages of the Nexus Settings app (left navigation), in order. */
enum class SettingsPage(val title: String, val keywords: List<String>) {
    System("System", listOf("display", "battery", "storage", "power", "screen", "brightness", "sound", "volume", "notifications", "home app", "default launcher")),
    BluetoothDevices("Bluetooth & devices", listOf("bluetooth", "devices", "mouse", "keyboard", "printer", "nfc")),
    NetworkInternet("Network & internet", listOf("wifi", "wi-fi", "network", "internet", "mobile data", "airplane", "vpn", "ethernet", "hotspot")),
    Personalization("Personalization", listOf("theme", "dark", "light", "accent", "colour", "color", "wallpaper", "background", "taskbar", "transparency", "animations", "icons", "desktop", "clock", "export", "import", "reset", "font")),
    AnimeThemes("Anime Themes", listOf("anime", "theme", "one piece", "pirate", "ocean", "wanted", "straw hat", "nexus anime worlds", "jujutsu kaisen", "my hero academia", "solo leveling", "custom wallpaper")),
    Apps("Apps", listOf("installed apps", "app info", "uninstall", "default apps", "open in window", "freeform", "recent apps")),
    Accounts("Accounts", listOf("profile", "name", "avatar", "picture", "account", "user", "sign in")),
    Accessibility("Accessibility", listOf("text size", "contrast", "screen reader", "talkback", "magnification", "keyboard shortcuts", "motion")),
    PrivacySecurity("Privacy & security", listOf("permissions", "usage access", "all files access", "notification access", "modify system settings", "history", "clear", "security", "privacy")),
    About("About", listOf("device", "model", "android version", "build", "version", "licenses", "nexus")),
}

data class SettingsHit(val page: SettingsPage, val label: String)

object SettingsSearch {
    /** Matches page titles first, then keywords (as "Page › keyword"). */
    fun find(query: String, max: Int = 6): List<SettingsHit> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val titles = SettingsPage.entries.filter { it.title.lowercase().contains(q) }.map { SettingsHit(it, it.title) }
        val keys = SettingsPage.entries.flatMap { p ->
            p.keywords.filter { it.startsWith(q) || it.contains(" " + q) || (q.length >= 3 && it.contains(q)) }
                .map { SettingsHit(p, it.replaceFirstChar(Char::uppercase) + " · " + p.title) }
        }
        return (titles + keys).distinctBy { it.page to it.label }.take(max)
    }

    fun pageFor(name: String?): SettingsPage = SettingsPage.entries.firstOrNull { it.name == name } ?: SettingsPage.System
}
