package com.nexus.desktop.domain.themes

/**
 * "Nexus Anime Worlds": the list of theme slots. Pure data (no Android, unit-tested).
 *
 * Adding a theme: add a slot here, implement [com.nexus.desktop.ui.themes.ThemeSpec] in its own
 * package (ui/themes/<name>/), and register it in [com.nexus.desktop.ui.themes.ThemeSpecs].
 * Nothing else in the app needs to change.
 */
enum class ThemeAvailability { Available, ComingSoon }

data class ThemeSlot(
    val id: String,
    val title: String,
    val tagline: String,
    val availability: ThemeAvailability,
    /** True for fan-made themes inspired by a third-party series. */
    val fanMade: Boolean,
)

object ThemeIds {
    const val FLUENT = "fluent"
    const val ONE_PIECE = "one_piece"
    const val JUJUTSU_KAISEN = "jujutsu_kaisen"
    const val MY_HERO_ACADEMIA = "my_hero_academia"
    const val SOLO_LEVELING = "solo_leveling"
}

object ThemeRegistry {
    val all: List<ThemeSlot> = listOf(
        ThemeSlot(ThemeIds.FLUENT, "Nexus (standard)", "The clean Fluent look, light or dark, with your accent colour.", ThemeAvailability.Available, fanMade = false),
        ThemeSlot(ThemeIds.ONE_PIECE, "One Piece-inspired", "Deep ocean blues, straw-hat gold and red, nautical details.", ThemeAvailability.Available, fanMade = true),
        ThemeSlot(ThemeIds.JUJUTSU_KAISEN, "Jujutsu Kaisen-inspired", "Coming soon", ThemeAvailability.ComingSoon, fanMade = true),
        ThemeSlot(ThemeIds.MY_HERO_ACADEMIA, "My Hero Academia-inspired", "Coming soon", ThemeAvailability.ComingSoon, fanMade = true),
        ThemeSlot(ThemeIds.SOLO_LEVELING, "Solo Leveling-inspired", "Coming soon", ThemeAvailability.ComingSoon, fanMade = true),
    )

    const val DEFAULT = ThemeIds.FLUENT

    const val FAN_MADE_NOTE = "Anime themes are fan-made and not affiliated with or endorsed by Eiichiro Oda, Shueisha or Toei Animation " +
        "(or the creators and publishers of any other series named here). All artwork in Nexus Desktop is original."

    fun slot(id: String?): ThemeSlot? = all.firstOrNull { it.id == id }

    fun isSelectable(id: String?): Boolean = slot(id)?.availability == ThemeAvailability.Available

    /** A stored id that is unknown or not available yet falls back to the standard theme. */
    fun resolve(id: String?): String = if (isSelectable(id)) id!! else DEFAULT

    val available: List<ThemeSlot> get() = all.filter { it.availability == ThemeAvailability.Available }
    val comingSoon: List<ThemeSlot> get() = all.filter { it.availability == ThemeAvailability.ComingSoon }
}

/** Original bounty figure for the wanted-poster wallpaper, stable per name (no series currency symbol). */
object Bounty {
    fun forName(name: String): Long {
        val h = name.trim().lowercase().fold(1125899906842597L) { acc, c -> 31 * acc + c.code }
        val millions = 30 + Math.floorMod(h, 3000L) // 30M .. 3,029M
        return millions * 1_000_000L
    }

    fun format(v: Long): String = String.format(java.util.Locale.US, "%,d", v) + " -"
}
