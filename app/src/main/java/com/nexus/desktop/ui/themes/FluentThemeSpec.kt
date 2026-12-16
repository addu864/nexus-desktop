package com.nexus.desktop.ui.themes

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.Dp
import com.nexus.desktop.domain.themes.ThemeIds
import com.nexus.desktop.ui.StartGlyph
import com.nexus.desktop.ui.theme.NexusColors

/** The standard Nexus look (v1.1 Fluent design): user's light/dark mode and accent, global wallpapers. */
object FluentThemeSpec : ThemeSpec {
    override val id = ThemeIds.FLUENT
    override val forceDark: Boolean? = null
    override fun palette(base: NexusColors) = base
    override val shapes = StandardShapes
    override val wallpapers: List<ThemeWallpaper> = emptyList()
    override val chrome = ThemeChrome()
    override val motion = ThemeMotion()
    override val icons = object : ThemeIcons {
        @Composable override fun StartButton(modifier: Modifier, size: Dp) = StartGlyph(modifier.size(size))
    }
}
