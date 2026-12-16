package com.nexus.desktop.data

import com.nexus.desktop.domain.NexusSettings
import com.nexus.desktop.domain.SettingsRules
import org.json.JSONObject

/**
 * Settings export/import as JSON. Import is tolerant: unknown keys are ignored, missing or
 * invalid values fall back to defaults, numbers are clamped. Contains preferences only, no
 * personal data (no app lists, notes or file locations).
 */
object SettingsJson {
    const val FORMAT = "nexus-desktop-settings"
    const val VERSION = 1

    fun encode(s: NexusSettings): String {
        val o = JSONObject()
        o.put("format", FORMAT)
        o.put("version", VERSION)
        o.put("settings", JSONObject().apply {
            put("showRecentApps", s.showRecentApps)
            put("openAppsInWindow", s.openAppsInWindow)
            put("themeMode", s.themeMode.name)
            put("accent", s.accent.name)
            put("transparency", s.transparency.toDouble())
            put("wallpaperFit", s.wallpaperFit.name)
            put("wallpaperDim", s.wallpaperDim.toDouble())
            put("wallpaperBlur", s.wallpaperBlur.toDouble())
            put("iconSize", s.iconSize.name)
            put("gridDensity", s.gridDensity.name)
            put("showIconLabels", s.showIconLabels)
            put("taskbarPosition", s.taskbarPosition.name)
            put("taskbarAlignment", s.taskbarAlignment.name)
            put("taskbarAutoHide", s.taskbarAutoHide)
            put("clockFormat", s.clockFormat.name)
            put("showSeconds", s.showSeconds)
            put("animations", s.animations)
            put("animationSpeed", s.animationSpeed.toDouble())
            put("animeTheme", s.animeTheme)
        })
        return o.toString(2)
    }

    /** @throws IllegalArgumentException if the text isn't a Nexus settings file. */
    fun decode(text: String): NexusSettings {
        val root = runCatching { JSONObject(text) }.getOrElse { throw IllegalArgumentException("Not a valid JSON file") }
        if (root.optString("format") != FORMAT) throw IllegalArgumentException("Not a Nexus Desktop settings file")
        val j = root.optJSONObject("settings") ?: throw IllegalArgumentException("The file has no settings")
        val d = NexusSettings()
        fun b(k: String, def: Boolean) = if (j.has(k)) j.optBoolean(k, def) else def
        fun f(k: String, def: Float) = if (j.has(k)) j.optDouble(k, def.toDouble()).toFloat() else def
        return SettingsRules.sanitize(NexusSettings(
            showRecentApps = b("showRecentApps", d.showRecentApps),
            openAppsInWindow = b("openAppsInWindow", d.openAppsInWindow),
            themeMode = enumOr(j.optString("themeMode"), d.themeMode),
            accent = enumOr(j.optString("accent"), d.accent),
            transparency = f("transparency", d.transparency),
            wallpaperFit = enumOr(j.optString("wallpaperFit"), d.wallpaperFit),
            wallpaperDim = f("wallpaperDim", d.wallpaperDim),
            wallpaperBlur = f("wallpaperBlur", d.wallpaperBlur),
            iconSize = enumOr(j.optString("iconSize"), d.iconSize),
            gridDensity = enumOr(j.optString("gridDensity"), d.gridDensity),
            showIconLabels = b("showIconLabels", d.showIconLabels),
            taskbarPosition = enumOr(j.optString("taskbarPosition"), d.taskbarPosition),
            taskbarAlignment = enumOr(j.optString("taskbarAlignment"), d.taskbarAlignment),
            taskbarAutoHide = b("taskbarAutoHide", d.taskbarAutoHide),
            clockFormat = enumOr(j.optString("clockFormat"), d.clockFormat),
            showSeconds = b("showSeconds", d.showSeconds),
            animations = b("animations", d.animations),
            animationSpeed = f("animationSpeed", d.animationSpeed),
            animeTheme = j.optString("animeTheme", d.animeTheme),
        ))
    }

    inline fun <reified E : Enum<E>> enumOr(name: String?, def: E): E =
        enumValues<E>().firstOrNull { it.name == name } ?: def
}
