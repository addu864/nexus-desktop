package com.nexus.desktop.data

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
        GradientPreset("Nebula", listOf(0xFF0F2027, 0xFF203A43, 0xFF2C5364)),
        GradientPreset("Dusk", listOf(0xFF41295A, 0xFF2F0743)),
        GradientPreset("Sunset", listOf(0xFF0B486B, 0xFFF56217)),
        GradientPreset("Forest", listOf(0xFF134E5E, 0xFF71B280)),
        GradientPreset("Ocean", listOf(0xFF1A2980, 0xFF26D0CE)),
        GradientPreset("Graphite", listOf(0xFF232526, 0xFF414345)),
    )

    fun get(index: Int): GradientPreset = all.getOrElse(index) { all[0] }
}
