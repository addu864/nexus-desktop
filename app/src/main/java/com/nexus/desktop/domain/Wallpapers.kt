package com.nexus.desktop.domain

/** Persisted wallpaper choice. */
sealed interface WallpaperChoice {
    data class Preset(val index: Int) : WallpaperChoice
    /** Absolute path of an image copied into the app's private storage. */
    data class Image(val path: String) : WallpaperChoice

    companion object {
        val Default: WallpaperChoice = Preset(0)

        fun encode(choice: WallpaperChoice): String = when (choice) {
            is Preset -> "preset:" + choice.index
            is Image -> "image:" + choice.path
        }

        fun decode(raw: String?): WallpaperChoice = when {
            raw == null -> Default
            raw.startsWith("preset:") -> Preset(raw.removePrefix("preset:").toIntOrNull() ?: 0)
            raw.startsWith("image:") -> Image(raw.removePrefix("image:"))
            else -> Default
        }
    }
}

data class GradientPreset(val name: String, val colors: List<Long>)

object WallpaperPresets {
    val all = listOf(
        GradientPreset("Obsidian", listOf(0xFF000000, 0xFF0D0F12, 0xFF1B1E24)),
        GradientPreset("Graphite", listOf(0xFF111214, 0xFF26282C)),
        GradientPreset("Midnight", listOf(0xFF05070D, 0xFF0E1726, 0xFF1A2333)),
        GradientPreset("Slate", listOf(0xFF0B0C0E, 0xFF1F252B, 0xFF2E353D)),
        GradientPreset("Ember", listOf(0xFF070505, 0xFF1A1210, 0xFF2A1C17)),
        GradientPreset("Nebula", listOf(0xFF05060A, 0xFF121624, 0xFF221A30)),
    )

    fun get(index: Int): GradientPreset = all.getOrElse(index) { all[0] }
}
