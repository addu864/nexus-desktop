package com.nexus.desktop.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.nexus.desktop.domain.NexusSettings
import com.nexus.desktop.domain.SettingsRules

/** Current settings, available to every composable for live appearance changes. */
val LocalNexusSettings = staticCompositionLocalOf { NexusSettings() }

val Accent: Color
    @Composable @ReadOnlyComposable get() = Color(LocalNexusSettings.current.accent.argb)

/** Flyout and window background: charcoal with the user's transparency. */
val PanelColor: Color
    @Composable @ReadOnlyComposable get() = Color(0xFF14171C).copy(alpha = SettingsRules.panelAlpha(LocalNexusSettings.current))

val TaskbarColor: Color
    @Composable @ReadOnlyComposable get() = Color(0xFF0A0C0F).copy(alpha = SettingsRules.panelAlpha(LocalNexusSettings.current) * 0.92f)

/** Tween scaled by the animation speed setting (instant when animations are off). */
@Composable @ReadOnlyComposable
fun <T> nexusTween(baseMs: Int = 220): FiniteAnimationSpec<T> = tween(SettingsRules.durationMs(baseMs, LocalNexusSettings.current))

/** Flyout enter/exit; [fromTop] for a taskbar at the top of the screen. */
@Composable @ReadOnlyComposable
fun flyoutEnter(fromTop: Boolean = false): EnterTransition {
    val s = LocalNexusSettings.current
    if (!s.animations) return EnterTransition.None
    return fadeIn(nexusTween()) + slideInVertically(nexusTween()) { if (fromTop) -it / 6 else it / 6 }
}

@Composable @ReadOnlyComposable
fun flyoutExit(toTop: Boolean = false): ExitTransition {
    val s = LocalNexusSettings.current
    if (!s.animations) return ExitTransition.None
    return fadeOut(nexusTween(160)) + slideOutVertically(nexusTween(160)) { if (toTop) -it / 6 else it / 6 }
}

@Composable
fun NexusTheme(settings: NexusSettings = NexusSettings(), content: @Composable () -> Unit) {
    val accent = Color(settings.accent.argb)
    val colors = darkColorScheme(
        primary = accent,
        onPrimary = Color(0xFF0B0D10),
        secondary = accent,
        surface = Color(0xFF15181D),
        surfaceContainer = Color(0xFF1B1F25),
        surfaceContainerHigh = Color(0xFF1F242B),
        background = Color.Black,
    )
    CompositionLocalProvider(LocalNexusSettings provides settings) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}
