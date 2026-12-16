package com.nexus.desktop.ui.themes

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nexus.desktop.domain.WindowKind
import com.nexus.desktop.domain.themes.ThemeIds
import com.nexus.desktop.ui.theme.NexusColors

/** What a procedural wallpaper may use besides its canvas size. */
class WallpaperContext(val userName: String, val initial: String, val textMeasurer: TextMeasurer?)

/** One original, procedurally drawn wallpaper; scales to any size and aspect ratio. */
class ThemeWallpaper(val name: String, val light: Boolean = false, val draw: DrawScope.(WallpaperContext) -> Unit)

@Immutable
data class ThemeShapes(val small: Shape, val medium: Shape, val large: Shape)

/** Theme-specific chrome on top of the shared Fluent layout. null = standard look. */
@Immutable
data class ThemeChrome(
    /** Hairline border of glass panels (Start, taskbar, flyouts, menus). */
    val panelBorder: Brush? = null,
    /** Thin accent line along the taskbar's inner edge. */
    val taskbarAccent: Brush? = null,
    /** Background band behind the Start menu's search bar. */
    val startHeader: Brush? = null,
    /** Outline of the Start search bar. */
    val searchBorder: Brush? = null,
    /** Colour of the running-app pill on the taskbar. */
    val runningPill: Color? = null,
    /** Colour of the clock's time line. */
    val clockTime: Color? = null,
    /** Draw a glass plate behind app icons on the desktop and in Start. */
    val iconPlate: Boolean = false,
    /** Optional subtle motif painted in a panel's corner (e.g. a compass rose). */
    val panelMotif: (DrawScope.(Color) -> Unit)? = null,
)

@Immutable
data class ThemeMotion(val easing: Easing = FastOutSlowInEasing, val durationScale: Float = 1f, val flyoutOffsetFraction: Float = 0.2f)

/** Optional UI sounds (none ship in Phase 1; the hook exists so a theme can add them). */
interface ThemeSounds {
    fun play(event: SoundEvent)
}

enum class SoundEvent { StartOpen, StartClose, Notification, ThemeApplied }

/** Glyphs a theme may replace. null = Fluent default. */
interface ThemeIcons {
    @Composable fun StartButton(modifier: Modifier, size: Dp)
    fun search(): ImageVector? = null
    fun taskView(): ImageVector? = null
    fun window(kind: WindowKind): ImageVector? = null
}

/**
 * A complete Nexus theme. Implement this in its own package (ui/themes/<name>/) and register it in
 * [ThemeSpecs]; the shell reads everything through [LocalThemeSpec].
 */
interface ThemeSpec {
    val id: String
    /** Force a colour scheme (anime themes are designed for one), or null to follow the user's choice. */
    val forceDark: Boolean?
    fun palette(base: NexusColors): NexusColors
    fun typography(base: Typography): Typography = base
    val shapes: ThemeShapes
    val wallpapers: List<ThemeWallpaper>
    val icons: ThemeIcons
    val chrome: ThemeChrome
    val motion: ThemeMotion
    val sounds: ThemeSounds? get() = null
}

val StandardShapes = ThemeShapes(RoundedCornerShape(4.dp), RoundedCornerShape(8.dp), RoundedCornerShape(10.dp))

object ThemeSpecs {
    private val specs: Map<String, ThemeSpec> by lazy {
        listOf(FluentThemeSpec, com.nexus.desktop.ui.themes.onepiece.OnePieceTheme).associateBy { it.id }
    }

    fun forId(id: String?): ThemeSpec = specs[id] ?: FluentThemeSpec

    fun has(id: String): Boolean = specs.containsKey(id)
}

val LocalThemeSpec = staticCompositionLocalOf<ThemeSpec> { FluentThemeSpec }

/** Gentle "swell" easing used by nautical motion (quick start, long soft landing). */
val SwellEasing: Easing = CubicBezierEasing(0.16f, 0.84f, 0.3f, 1f)

@Suppress("unused")
private val keepThemeIdsReferenced = ThemeIds.FLUENT
