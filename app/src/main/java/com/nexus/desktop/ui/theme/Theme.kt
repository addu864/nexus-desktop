package com.nexus.desktop.ui.theme

import android.os.Build
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nexus.desktop.R
import com.nexus.desktop.domain.NexusSettings
import com.nexus.desktop.domain.SettingsRules
import com.nexus.desktop.domain.ThemeMode

/** Current settings, available to every composable for live appearance changes. */
val LocalNexusSettings = staticCompositionLocalOf { NexusSettings() }

/**
 * Fluent-style colour tokens for the light and dark themes. Every surface and text colour in the
 * UI comes from here so both themes stay consistent.
 */
@Immutable
data class NexusColors(
    val isDark: Boolean,
    val text: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    /** Opaque base of flyouts (Start, Quick Settings); tinted with the transparency setting. */
    val panel: Color,
    /** Window body background. */
    val window: Color,
    /** Window title bar / sidebar layer. */
    val windowAlt: Color,
    val taskbar: Color,
    /** Card on top of a panel. */
    val card: Color,
    val cardSolid: Color,
    /** Hover and pressed fills for subtle buttons. */
    val subtle: Color,
    val subtlePressed: Color,
    val stroke: Color,
    val divider: Color,
    val accent: Color,
    val onAccent: Color,
    val danger: Color,
    val scrim: Color,
    val controlFill: Color,
)

fun nexusColors(dark: Boolean, accentArgb: Long): NexusColors {
    val raw = Color(accentArgb)
    return if (dark) NexusColors(
        isDark = true,
        text = Color.White,
        textSecondary = Color(0xC8FFFFFF),
        textTertiary = Color(0x8BFFFFFF),
        panel = Color(0xFF202020),
        window = Color(0xFF1F1F1F),
        windowAlt = Color(0xFF191919),
        taskbar = Color(0xFF1C1C1C),
        card = Color(0x0FFFFFFF),
        cardSolid = Color(0xFF2B2B2B),
        subtle = Color(0x14FFFFFF),
        subtlePressed = Color(0x0BFFFFFF),
        stroke = Color(0x1AFFFFFF),
        divider = Color(0x17FFFFFF),
        accent = lerp(raw, Color.White, 0.28f),
        onAccent = Color.Black,
        danger = Color(0xFFC42B1C),
        scrim = Color(0x66000000),
        controlFill = Color(0x10FFFFFF),
    ) else NexusColors(
        isDark = false,
        text = Color(0xE6000000),
        textSecondary = Color(0x9E000000),
        textTertiary = Color(0x72000000),
        panel = Color(0xFFF2F2F2),
        window = Color(0xFFFAFAFA),
        windowAlt = Color(0xFFF0F0F0),
        taskbar = Color(0xFFEEEEEE),
        card = Color(0xB3FFFFFF),
        cardSolid = Color(0xFFFFFFFF),
        subtle = Color(0x0D000000),
        subtlePressed = Color(0x07000000),
        stroke = Color(0x14000000),
        divider = Color(0x12000000),
        accent = lerp(raw, Color.Black, 0.28f),
        onAccent = Color.White,
        danger = Color(0xFFC42B1C),
        scrim = Color(0x33000000),
        controlFill = Color(0xB3FFFFFF),
    )
}

val LocalNexusColors = staticCompositionLocalOf { nexusColors(true, 0xFF0A84D8) }

/** Shorthand: `Nx.text`, `Nx.accent` … */
val Nx: NexusColors
    @Composable @ReadOnlyComposable get() = LocalNexusColors.current

val Accent: Color
    @Composable @ReadOnlyComposable get() = LocalNexusColors.current.accent

/** Flyout background with the user's transparency (acrylic tint). */
val PanelColor: Color
    @Composable @ReadOnlyComposable get() = LocalNexusColors.current.panel.copy(alpha = SettingsRules.panelAlpha(LocalNexusSettings.current))

val TaskbarColor: Color
    @Composable @ReadOnlyComposable get() = LocalNexusColors.current.taskbar.copy(alpha = SettingsRules.panelAlpha(LocalNexusSettings.current) * 0.94f)

/** True when the acrylic backdrop blur is available (RenderEffect, Android 12+). */
val BlurSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Selawik: open-source (OFL) Segoe-metric-compatible family; Segoe UI itself is not bundled. */
val Selawik = FontFamily(
    Font(R.font.selawik_semilight, FontWeight.Light),
    Font(R.font.selawik_regular, FontWeight.Normal),
    Font(R.font.selawik_semibold, FontWeight.Medium),
    Font(R.font.selawik_semibold, FontWeight.SemiBold),
    Font(R.font.selawik_bold, FontWeight.Bold),
)

private fun style(size: Int, weight: FontWeight = FontWeight.Normal, line: Int = size + 6) =
    TextStyle(fontFamily = Selawik, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

/** Fluent type ramp: caption 12, body 14, body strong 14, subtitle 20, title 28, display 40. */
val NexusTypography = Typography(
    displaySmall = style(40, FontWeight.SemiBold, 52),
    headlineLarge = style(32, FontWeight.SemiBold, 40),
    headlineMedium = style(28, FontWeight.SemiBold, 36),
    headlineSmall = style(24, FontWeight.SemiBold, 32),
    titleLarge = style(20, FontWeight.SemiBold, 28),
    titleMedium = style(16, FontWeight.SemiBold, 22),
    titleSmall = style(14, FontWeight.SemiBold, 20),
    bodyLarge = style(15, line = 22),
    bodyMedium = style(14, line = 20),
    bodySmall = style(12, line = 16),
    labelLarge = style(14, FontWeight.Medium, 20),
    labelMedium = style(12, line = 16),
    labelSmall = style(11, line = 14),
)

/** Tween scaled by the animation speed setting (instant when animations are off). */
@Composable @ReadOnlyComposable
fun <T> nexusTween(baseMs: Int = 220): FiniteAnimationSpec<T> {
    val motion = com.nexus.desktop.ui.themes.LocalThemeSpec.current.motion
    return tween(SettingsRules.durationMs((baseMs * motion.durationScale).toInt(), LocalNexusSettings.current), easing = motion.easing)
}

/** Flyout enter/exit (slide up + fade); [fromTop] for a taskbar at the top of the screen. */
@Composable @ReadOnlyComposable
fun flyoutEnter(fromTop: Boolean = false): EnterTransition {
    val s = LocalNexusSettings.current
    if (!s.animations) return EnterTransition.None
    val f = com.nexus.desktop.ui.themes.LocalThemeSpec.current.motion.flyoutOffsetFraction
    return fadeIn(nexusTween(200)) + slideInVertically(nexusTween(260)) { ((if (fromTop) -it else it) * f).toInt() }
}

@Composable @ReadOnlyComposable
fun flyoutExit(toTop: Boolean = false): ExitTransition {
    val s = LocalNexusSettings.current
    if (!s.animations) return ExitTransition.None
    return fadeOut(nexusTween(140)) + slideOutVertically(nexusTween(160)) { if (toTop) -it / 6 else it / 6 }
}

/** Window open/close: scale + fade. */
@Composable @ReadOnlyComposable
fun windowEnter(): EnterTransition {
    val s = LocalNexusSettings.current
    if (!s.animations) return EnterTransition.None
    return fadeIn(nexusTween(180)) + scaleIn(nexusTween(200), initialScale = 0.92f)
}

@Composable @ReadOnlyComposable
fun windowExit(): ExitTransition {
    val s = LocalNexusSettings.current
    if (!s.animations) return ExitTransition.None
    return fadeOut(nexusTween(140)) + scaleOut(nexusTween(160), targetScale = 0.92f)
}

/** Resolves [ThemeMode.System] against the device setting. */
@Composable
fun isDarkTheme(settings: NexusSettings): Boolean = when (settings.themeMode) {
    ThemeMode.System -> isSystemInDarkTheme()
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

@Composable
fun NexusTheme(settings: NexusSettings = NexusSettings(), content: @Composable () -> Unit) {
    val spec = com.nexus.desktop.ui.themes.ThemeSpecs.forId(settings.animeTheme)
    val dark = spec.forceDark ?: isDarkTheme(settings)
    val tokens = remember(dark, settings.accent, spec) { spec.palette(nexusColors(dark, settings.accent.argb)) }
    val typography = remember(spec) { spec.typography(NexusTypography) }
    val colors = if (dark) darkColorScheme(
        primary = tokens.accent,
        onPrimary = tokens.onAccent,
        secondary = tokens.accent,
        surface = tokens.panel,
        onSurface = tokens.text,
        onSurfaceVariant = tokens.textSecondary,
        surfaceContainer = tokens.cardSolid,
        surfaceContainerHigh = Color(0xFF2E2E2E),
        surfaceContainerHighest = Color(0xFF333333),
        outline = Color(0x33FFFFFF),
        outlineVariant = tokens.divider,
        error = Color(0xFFFF99A4),
        background = Color.Black,
    ) else lightColorScheme(
        primary = tokens.accent,
        onPrimary = tokens.onAccent,
        secondary = tokens.accent,
        surface = Color(0xFFF9F9F9),
        onSurface = tokens.text,
        onSurfaceVariant = tokens.textSecondary,
        surfaceContainer = Color(0xFFFFFFFF),
        surfaceContainerHigh = Color(0xFFF5F5F5),
        surfaceContainerHighest = Color(0xFFEDEDED),
        outline = Color(0x29000000),
        outlineVariant = tokens.divider,
        error = Color(0xFFC42B1C),
        background = Color.White,
    )
    CompositionLocalProvider(LocalNexusSettings provides settings, LocalNexusColors provides tokens, com.nexus.desktop.ui.themes.LocalThemeSpec provides spec) {
        MaterialTheme(colorScheme = colors, typography = typography, content = content)
    }
}
