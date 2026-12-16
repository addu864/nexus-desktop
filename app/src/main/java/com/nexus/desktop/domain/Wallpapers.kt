package com.nexus.desktop.domain

/** Persisted wallpaper choice. */
sealed interface WallpaperChoice {
    data class Preset(val index: Int) : WallpaperChoice
    /** Absolute path of an image copied into the app's private storage. */
    data class Image(val path: String) : WallpaperChoice
    /** One of an anime theme's own procedural wallpapers. */
    data class ThemeArt(val themeId: String, val index: Int) : WallpaperChoice

    companion object {
        /** First of the v1.1 original abstract wallpapers. */
        val Default: WallpaperChoice = Preset(WallpaperPresets.FIRST_ART)

        fun encode(choice: WallpaperChoice): String = when (choice) {
            is Preset -> "preset:" + choice.index
            is Image -> "image:" + choice.path
            is ThemeArt -> "theme:" + choice.themeId + ":" + choice.index
        }

        fun decode(raw: String?): WallpaperChoice = when {
            raw == null -> Default
            raw.startsWith("preset:") -> Preset(raw.removePrefix("preset:").toIntOrNull() ?: 0)
            raw.startsWith("image:") -> Image(raw.removePrefix("image:"))
            raw.startsWith("theme:") -> raw.removePrefix("theme:").split(":").let { p ->
                if (p.size == 2 && p[1].toIntOrNull() != null) ThemeArt(p[0], p[1].toInt()) else Default
            }
            else -> Default
        }
    }
}

/** Procedural, original abstract artwork drawn on top of a preset's gradient. */
enum class WallpaperArt { None, Ribbons, Dunes, Orbit, Aurora }

data class GradientPreset(
    val name: String,
    val colors: List<Long>,
    val art: WallpaperArt = WallpaperArt.None,
    /** Accent-ish colours used by the artwork. */
    val artColors: List<Long> = emptyList(),
    val light: Boolean = false,
)

object WallpaperPresets {
    val all = listOf(
        GradientPreset("Obsidian", listOf(0xFF000000, 0xFF0D0F12, 0xFF1B1E24)),
        GradientPreset("Graphite", listOf(0xFF111214, 0xFF26282C)),
        GradientPreset("Midnight", listOf(0xFF05070D, 0xFF0E1726, 0xFF1A2333)),
        GradientPreset("Slate", listOf(0xFF0B0C0E, 0xFF1F252B, 0xFF2E353D)),
        GradientPreset("Ember", listOf(0xFF070505, 0xFF1A1210, 0xFF2A1C17)),
        GradientPreset("Nebula", listOf(0xFF05060A, 0xFF121624, 0xFF221A30)),
        // v1.1: original abstract artwork (procedurally drawn; no third-party images).
        GradientPreset("Flow", listOf(0xFF050B1A, 0xFF0B1E3D, 0xFF0F2C5A), WallpaperArt.Ribbons, listOf(0xFF2E7BEA, 0xFF55B6FF, 0xFF8FD4FF)),
        GradientPreset("Flow Light", listOf(0xFFDCE9F7, 0xFFC6DDF5, 0xFFB5D2F2), WallpaperArt.Ribbons, listOf(0xFF3D8BEB, 0xFF79B8F7, 0xFFFFFFFF), light = true),
        GradientPreset("Dunes", listOf(0xFF140B1E, 0xFF2A1238, 0xFF4A1E4A), WallpaperArt.Dunes, listOf(0xFFE07A5F, 0xFFB5495B, 0xFF6D2E5E)),
        GradientPreset("Dawn", listOf(0xFFFBE7D8, 0xFFF4CDB8, 0xFFEAB3A5), WallpaperArt.Dunes, listOf(0xFFF2A07B, 0xFFE07A72, 0xFFC4637A), light = true),
        GradientPreset("Orbit", listOf(0xFF04110F, 0xFF0A2420, 0xFF0E3A31), WallpaperArt.Orbit, listOf(0xFF2BC4A0, 0xFF7EE3C6, 0xFF1A8A73)),
        GradientPreset("Aurora", listOf(0xFF03040C, 0xFF0A0F26, 0xFF141A3A), WallpaperArt.Aurora, listOf(0xFF6E5BFF, 0xFF2FD4C4, 0xFFB46CFF)),
    )

    const val FIRST_ART = 6

    fun get(index: Int): GradientPreset = all.getOrElse(index) { all[0] }
}
