package com.nexus.desktop.ui.themes.onepiece

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.desktop.domain.WindowKind
import com.nexus.desktop.domain.themes.ThemeIds
import com.nexus.desktop.ui.theme.NexusColors
import com.nexus.desktop.ui.themes.SwellEasing
import com.nexus.desktop.ui.themes.ThemeChrome
import com.nexus.desktop.ui.themes.ThemeIcons
import com.nexus.desktop.ui.themes.ThemeMotion
import com.nexus.desktop.ui.themes.ThemeShapes
import com.nexus.desktop.ui.themes.ThemeSpec

/**
 * "One Piece-inspired" theme (fan-made): a modern OS from a seafaring world. Deep ocean glass,
 * straw-hat gold and red accents, nautical glyphs and original procedural wallpapers.
 */
object OnePieceTheme : ThemeSpec {
    override val id = ThemeIds.ONE_PIECE
    override val forceDark = true

    override fun palette(base: NexusColors) = base.copy(
        isDark = true,
        text = Color(0xFFF4EFE3),
        textSecondary = Color(0xC8F4EFE3),
        textTertiary = Color(0x8CF4EFE3),
        panel = Color(0xFF0A1C33),
        window = Color(0xFF0C1E36),
        windowAlt = Color(0xFF08172B),
        taskbar = Color(0xFF071528),
        card = Color(0x14F5D98B),
        cardSolid = Color(0xFF12294A),
        subtle = Color(0x1FF5D98B),
        subtlePressed = Color(0x12F5D98B),
        stroke = Color(0x40E8B84A),
        divider = Color(0x2EE8B84A),
        accent = OP.Gold,
        onAccent = Color(0xFF1B1204),
        danger = OP.Red,
        scrim = Color(0x8C020A16),
        controlFill = Color(0x17FFFFFF),
    )

    override fun typography(base: Typography) = base.copy(
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp),
        titleSmall = base.titleSmall.copy(letterSpacing = 0.3.sp),
    )

    override val shapes = ThemeShapes(RoundedCornerShape(6.dp), RoundedCornerShape(10.dp), RoundedCornerShape(14.dp))

    override val wallpapers = OnePieceWallpapers.all

    override val chrome = ThemeChrome(
        panelBorder = Brush.linearGradient(listOf(OP.Gold.copy(alpha = 0.55f), OP.Gold.copy(alpha = 0.12f), OP.Red.copy(alpha = 0.35f)), Offset.Zero, Offset(900f, 900f)),
        taskbarAccent = Brush.horizontalGradient(listOf(Color.Transparent, OP.Red.copy(alpha = 0.8f), OP.Gold, OP.Red.copy(alpha = 0.8f), Color.Transparent)),
        startHeader = Brush.verticalGradient(listOf(OP.Tide.copy(alpha = 0.55f), Color.Transparent)),
        searchBorder = Brush.horizontalGradient(listOf(OP.Gold.copy(alpha = 0.85f), OP.GoldLight.copy(alpha = 0.5f), OP.Red.copy(alpha = 0.6f))),
        runningPill = OP.Gold,
        clockTime = OP.GoldLight,
        iconPlate = true,
        panelMotif = { color -> drawCompassRose(Offset(size.width - size.minDimension * 0.5f, size.minDimension * 0.5f), size.minDimension * 0.45f, color, detail = true) },
    )

    override val motion = ThemeMotion(easing = SwellEasing, durationScale = 1.15f, flyoutOffsetFraction = 0.12f)

    override val icons = object : ThemeIcons {
        @Composable override fun StartButton(modifier: Modifier, size: Dp) = StrawHatGlyph(modifier, size + 2.dp)
        override fun search() = OnePieceIcons.Spyglass
        override fun taskView() = OnePieceIcons.LogPose
        override fun window(kind: WindowKind) = when (kind) {
            WindowKind.Files -> OnePieceIcons.TreasureMap
            WindowKind.Notes -> OnePieceIcons.Logbook
            WindowKind.SystemInfo -> OnePieceIcons.Compass
            WindowKind.Settings -> OnePieceIcons.Helm
            WindowKind.Shortcuts -> OnePieceIcons.Anchor
        }
    }
}
