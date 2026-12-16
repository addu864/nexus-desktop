package com.nexus.desktop.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.nexus.desktop.domain.WallpaperChoice
import com.nexus.desktop.ui.theme.BlurSupported
import com.nexus.desktop.ui.theme.LocalNexusSettings
import com.nexus.desktop.ui.theme.Nx
import com.nexus.desktop.ui.theme.nexusTween
import kotlin.math.cos
import kotlin.math.sin

/** What acrylic surfaces sample: the current wallpaper and the size of the root layout. */
@Stable
class Backdrop {
    var wallpaper by mutableStateOf<WallpaperChoice?>(null)
    var rootSize by mutableStateOf(IntSize.Zero)
}

val LocalBackdrop = staticCompositionLocalOf { Backdrop() }

val FluentCorner = RoundedCornerShape(8.dp)
val FluentCornerLarge = RoundedCornerShape(12.dp)
val FluentCornerSmall = RoundedCornerShape(4.dp)

/**
 * Acrylic-style surface. On Android 12+ it draws a blurred copy of the wallpaper aligned with the
 * screen behind its own bounds (RenderEffect blur), then a translucent tint. Below Android 12 there
 * is no blur, so it uses only the translucent tint. Respects the transparency setting.
 */
@Composable
fun AcrylicSurface(
    modifier: Modifier = Modifier,
    shape: Shape = FluentCornerLarge,
    tint: Color,
    elevation: Dp = 24.dp,
    border: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = LocalBackdrop.current
    val s = LocalNexusSettings.current
    val showBlur = BlurSupported && tint.alpha < 0.995f && backdrop.rootSize != IntSize.Zero && backdrop.wallpaper != null
    val pos = remember { mutableStateOf(Offset.Zero) }
    val stroke = Nx.stroke
    Box(
        modifier
            .shadow(elevation, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.3f), spotColor = Color.Black.copy(alpha = 0.35f))
            .clip(shape)
            .onGloballyPositioned { pos.value = it.positionInRoot() }
    ) {
        if (showBlur) {
            Box(
                Modifier.matchParentSize().layout { m, c ->
                    val root = backdrop.rootSize
                    val p = m.measure(Constraints.fixed(root.width, root.height))
                    layout(c.maxWidth, c.maxHeight) {
                        p.place(-pos.value.x.toInt(), -pos.value.y.toInt())
                    }
                }
            ) {
                WallpaperLayer(backdrop.wallpaper, Modifier.blur(48.dp), dim = false)
            }
        }
        // Without a live blur (Android 10/11 or no wallpaper) a see-through tint makes text hard to read, so keep it nearly opaque.
        val fill = when {
            showBlur -> tint
            s.transparency > 0f -> tint.copy(alpha = tint.alpha.coerceAtLeast(0.94f))
            else -> tint.copy(alpha = 1f)
        }
        Box(Modifier.matchParentSize().background(fill))
        val chromeBorder = com.nexus.desktop.ui.themes.LocalThemeSpec.current.chrome.panelBorder
        if (border) Box(Modifier.matchParentSize().then(if (chromeBorder != null) Modifier.border(1.dp, chromeBorder, shape) else Modifier.border(1.dp, stroke, shape)))
        content()
    }
}

/** Fluent icon tinted with the current text colour by default. */
@Composable
fun FIcon(icon: ImageVector, contentDescription: String?, modifier: Modifier = Modifier, size: Dp = 18.dp, tint: Color = Nx.text) {
    Icon(icon, contentDescription, modifier.size(size), tint = tint)
}

/** Scales the element down slightly while pressed (respects the animation setting). */
@Composable
fun Modifier.pressScale(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, nexusTween(110), label = "press")
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
}

/** Subtle (transparent until hovered/pressed) button used throughout title bars, taskbar and command bars. */
@Composable
fun SubtleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    shape: Shape = FluentCornerSmall,
    hoverColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(8.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    val pressed by src.collectIsPressedAsState()
    val target = when {
        !enabled -> Color.Transparent
        pressed -> Nx.subtlePressed
        hovered -> hoverColor ?: Nx.subtle
        selected -> Nx.subtle
        else -> Color.Transparent
    }
    val bg by animateColorAsState(target, nexusTween(90), label = "subtle")
    Box(
        modifier
            .clip(shape)
            .background(bg)
            .hoverable(src)
            .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
            .pressScale(src)
            .padding(contentPadding)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** Fluent command button: icon + optional label, used in command bars. */
@Composable
fun CommandButton(icon: ImageVector, label: String?, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, description: String? = label) {
    SubtleButton(onClick, modifier, enabled = enabled, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FIcon(icon, if (label == null) description else null, size = 16.dp)
            if (label != null) Text(label, color = Nx.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

/** Standard (card-coloured) or accent Fluent button. */
@Composable
fun FluentButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    val base = if (accent) Nx.accent else Nx.controlFill
    val bg = when {
        !enabled -> base.copy(alpha = base.alpha * 0.4f)
        hovered -> if (accent) lerp(base, if (Nx.isDark) Color.Black else Color.White, 0.1f) else lerp(base, Nx.text, 0.05f)
        else -> base
    }
    Row(
        modifier
            .defaultMinSize(minHeight = 32.dp)
            .clip(FluentCornerSmall)
            .background(bg)
            .border(1.dp, if (accent) Color.Transparent else Nx.stroke, FluentCornerSmall)
            .hoverable(src)
            .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
            .pressScale(src)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides if (accent) Nx.onAccent else Nx.text,
            ) { content() }
        },
    )
}

/**
 * Original Nexus Start glyph: a rounded hexagon with an accent gradient and an inner open ring
 * (a "node"). Deliberately not a four-pane window mark.
 */
@Composable
fun StartGlyph(modifier: Modifier = Modifier.size(22.dp), accent: Color = Nx.accent) {
    val light = lerp(accent, Color.White, 0.45f)
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension / 2
        val hex = Path().apply {
            for (i in 0 until 6) {
                val a = Math.toRadians(60.0 * i - 90.0)
                val p = Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat())
                if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
            close()
        }
        drawPath(hex, Brush.linearGradient(listOf(light, accent), Offset(0f, 0f), Offset(size.width, size.height)))
        drawPath(hex, Color.White.copy(alpha = 0.25f), style = Stroke(r * 0.12f, join = StrokeJoin.Round))
        drawCircle(Color.White, radius = r * 0.36f, center = c, style = Stroke(r * 0.17f))
        drawCircle(Color.White, radius = r * 0.1f, center = Offset(c.x + r * 0.36f, c.y - r * 0.36f))
    }
}


/** Theme hook: a glass plate behind app icons when the theme asks for one (e.g. One Piece-inspired). */
@Composable
fun IconPlate(iconSize: Dp, content: @Composable () -> Unit) {
    val spec = com.nexus.desktop.ui.themes.LocalThemeSpec.current
    if (!spec.chrome.iconPlate) {
        Box(Modifier.size(iconSize), contentAlignment = Alignment.Center) { content() }
        return
    }
    val shape = spec.shapes.medium
    val accent = Nx.accent
    Box(
        Modifier.size(iconSize + iconSize / 3).clip(shape)
            .background(Brush.radialGradient(listOf(Color(0x5A1F5C8A), Color(0x660A1C33))))
            .border(1.dp, Brush.linearGradient(listOf(accent.copy(alpha = 0.6f), accent.copy(alpha = 0.1f))), shape),
        contentAlignment = Alignment.Center,
    ) { Box(Modifier.size(iconSize), contentAlignment = Alignment.Center) { content() } }
}
