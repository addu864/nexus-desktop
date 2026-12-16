package com.nexus.desktop.domain

enum class WallpaperFit(val label: String) { Fill("Fill"), Fit("Fit") }

/** Restrained accent palette (no saturated RGB). */
enum class AccentColor(val label: String, val argb: Long) {
    Azure("Azure", 0xFF0A84D8),
    Ice("Ice", 0xFF7FB8D8),
    Silver("Silver", 0xFFB8C0CC),
    Sage("Sage", 0xFF8FB8A0),
    Sand("Sand", 0xFFCDB58E),
    Rose("Rose", 0xFFC9A0A8),
    Lavender("Lavender", 0xFFA9A3CF),
}

enum class IconSize(val label: String, val iconDp: Int) { Small("Small", 36), Medium("Medium", 44), Large("Large", 54) }

enum class GridDensity(val label: String, val cellW: Int, val cellH: Int) {
    Compact("Compact", 76, 92), Comfortable("Comfortable", 88, 104), Spacious("Spacious", 104, 120)
}

enum class TaskbarPosition(val label: String) { Bottom("Bottom"), Top("Top") }

enum class TaskbarAlignment(val label: String) { Center("Center"), Left("Left") }

/** Light/dark appearance; [System] follows the device setting. */
enum class ThemeMode(val label: String) { System("Use system setting"), Light("Light"), Dark("Dark") }

enum class ClockFormat(val label: String) { System("System"), H12("12-hour"), H24("24-hour") }

/** All user preferences, persisted in DataStore and applied live. */
data class NexusSettings(
    // Workspace
    val showRecentApps: Boolean = true,
    val openAppsInWindow: Boolean = false,
    // Appearance
    val themeMode: ThemeMode = ThemeMode.System,
    val accent: AccentColor = AccentColor.Azure,
    /** 0 = solid panels, 1 = most see-through. */
    val transparency: Float = 0.35f,
    // Wallpaper
    val wallpaperFit: WallpaperFit = WallpaperFit.Fill,
    val wallpaperDim: Float = 0.15f,
    val wallpaperBlur: Float = 0f,
    // Desktop
    val iconSize: IconSize = IconSize.Medium,
    val gridDensity: GridDensity = GridDensity.Comfortable,
    val showIconLabels: Boolean = true,
    // Taskbar
    val taskbarPosition: TaskbarPosition = TaskbarPosition.Bottom,
    val taskbarAlignment: TaskbarAlignment = TaskbarAlignment.Center,
    val taskbarAutoHide: Boolean = false,
    val clockFormat: ClockFormat = ClockFormat.System,
    val showSeconds: Boolean = false,
    // Motion
    val animations: Boolean = true,
    /** Animation speed multiplier: 0.5 = slower, 2 = faster. */
    val animationSpeed: Float = 1f,
    // Anime Worlds theme (see domain/themes/ThemeRegistry); "fluent" is the standard Nexus look.
    val animeTheme: String = com.nexus.desktop.domain.themes.ThemeRegistry.DEFAULT,
)

/** Ranges and clamping for numeric settings. */
object SettingsRules {
    val transparencyRange = 0f..0.8f
    val dimRange = 0f..0.7f
    val blurRange = 0f..24f
    val speedRange = 0.5f..2f

    fun sanitize(s: NexusSettings): NexusSettings = s.copy(
        animeTheme = com.nexus.desktop.domain.themes.ThemeRegistry.resolve(s.animeTheme),
        transparency = s.transparency.safe(transparencyRange, 0.35f),
        wallpaperDim = s.wallpaperDim.safe(dimRange, 0.15f),
        wallpaperBlur = s.wallpaperBlur.safe(blurRange, 0f),
        animationSpeed = s.animationSpeed.safe(speedRange, 1f),
    )

    /** Base duration scaled by the speed setting; 0 when animations are off. */
    fun durationMs(base: Int, s: NexusSettings): Int =
        if (!s.animations) 0 else (base / s.animationSpeed.safe(speedRange, 1f)).toInt()

    /** Panel background alpha for the transparency setting. */
    fun panelAlpha(s: NexusSettings): Float = 1f - s.transparency.safe(transparencyRange, 0.35f) * 0.6f

    private fun Float.safe(r: ClosedFloatingPointRange<Float>, d: Float) = if (isNaN()) d else coerceIn(r.start, r.endInclusive)
}
