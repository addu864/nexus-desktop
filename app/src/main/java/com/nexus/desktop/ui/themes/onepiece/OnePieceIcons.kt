package com.nexus.desktop.ui.themes.onepiece

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Original nautical glyphs for the One Piece-inspired theme (24 dp grid, single colour, tinted by
 * the caller). Generic motifs only: spyglass, log-pose-style compass, ship's wheel, treasure map,
 * logbook, compass, anchor. No series logos or characters.
 */
object OnePieceIcons {
    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(block).build()

    private fun ImageVector.Builder.line(w: Float, cap: StrokeCap = StrokeCap.Round, d: PathBuilder.() -> Unit) =
        path(stroke = SolidColor(Color.Black), strokeLineWidth = w, strokeLineCap = cap, strokeLineJoin = StrokeJoin.Round, pathBuilder = d)

    private fun ImageVector.Builder.solid(d: PathBuilder.() -> Unit) = path(fill = SolidColor(Color.Black), pathBuilder = d)

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx - r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = cx + r, y1 = cy)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = cx - r, y1 = cy)
        close()
    }

    val Spyglass: ImageVector by lazy {
        icon("op_spyglass") {
            line(2.2f) { moveTo(4.5f, 19.5f); lineTo(7.6f, 16.4f) }
            line(3f, StrokeCap.Butt) { moveTo(8.4f, 15.6f); lineTo(12.6f, 11.4f) }
            line(3.9f, StrokeCap.Butt) { moveTo(13.4f, 10.6f); lineTo(18.6f, 5.4f) }
            line(1.4f) { moveTo(17.2f, 3.6f); lineTo(20.4f, 6.8f) }
        }
    }

    val LogPose: ImageVector by lazy {
        icon("op_logpose") {
            line(1.6f) { circle(12f, 9f, 5.6f) }
            solid { moveTo(12f, 4.9f); lineTo(13.3f, 9f); lineTo(12f, 13.1f); lineTo(10.7f, 9f); close() }
            line(1.6f) { moveTo(9.2f, 13.9f); lineTo(9.2f, 16.6f); moveTo(14.8f, 13.9f); lineTo(14.8f, 16.6f) }
            line(1.6f) { moveTo(5f, 16.8f); lineTo(19f, 16.8f); lineTo(19f, 20.2f); lineTo(5f, 20.2f); close() }
        }
    }

    val Helm: ImageVector by lazy {
        icon("op_helm") {
            line(1.6f) { circle(12f, 12f, 5.8f) }
            solid { circle(12f, 12f, 1.9f) }
            line(1.7f) {
                for (i in 0 until 8) {
                    val a = Math.toRadians(45.0 * i)
                    moveTo(12f + 1.9f * cos(a).toFloat(), 12f + 1.9f * sin(a).toFloat())
                    lineTo(12f + 9.6f * cos(a).toFloat(), 12f + 9.6f * sin(a).toFloat())
                }
            }
            solid {
                for (i in 0 until 8) {
                    val a = Math.toRadians(45.0 * i)
                    circle(12f + 9.7f * cos(a).toFloat(), 12f + 9.7f * sin(a).toFloat(), 1.25f)
                }
            }
        }
    }

    val TreasureMap: ImageVector by lazy {
        icon("op_map") {
            line(1.5f) { moveTo(6.2f, 6.8f); lineTo(6.2f, 17.2f); moveTo(17.8f, 6.8f); lineTo(17.8f, 17.2f) }
            line(1.5f) { moveTo(4.6f, 4.4f); lineTo(19.4f, 4.4f); lineTo(19.4f, 6.8f); lineTo(4.6f, 6.8f); close() }
            line(1.5f) { moveTo(4.6f, 17.2f); lineTo(19.4f, 17.2f); lineTo(19.4f, 19.6f); lineTo(4.6f, 19.6f); close() }
            solid { circle(8.8f, 14.6f, 0.75f); circle(10.6f, 12.9f, 0.75f); circle(11.6f, 10.8f, 0.75f) }
            line(1.5f) { moveTo(13.4f, 8.6f); lineTo(15.8f, 11f); moveTo(15.8f, 8.6f); lineTo(13.4f, 11f) }
        }
    }

    val Logbook: ImageVector by lazy {
        icon("op_logbook") {
            line(1.5f) { moveTo(6.5f, 3.5f); lineTo(18f, 3.5f); lineTo(18f, 20.5f); lineTo(6.5f, 20.5f); close() }
            line(1.5f) { moveTo(9f, 3.5f); lineTo(9f, 20.5f) }
            solid { moveTo(13.6f, 3f); lineTo(16.4f, 3f); lineTo(16.4f, 9.6f); lineTo(15f, 8.3f); lineTo(13.6f, 9.6f); close() }
            line(1.4f) { moveTo(11.2f, 13f); lineTo(15.8f, 13f); moveTo(11.2f, 16f); lineTo(15.8f, 16f) }
        }
    }

    val Compass: ImageVector by lazy {
        icon("op_compass") {
            line(1.5f) { circle(12f, 12f, 8.6f) }
            solid { moveTo(12f, 5.2f); lineTo(13.7f, 12f); lineTo(12f, 18.8f); lineTo(10.3f, 12f); close() }
            line(1.4f) { moveTo(5.6f, 12f); lineTo(7.2f, 12f); moveTo(16.8f, 12f); lineTo(18.4f, 12f) }
        }
    }

    val Anchor: ImageVector by lazy {
        icon("op_anchor") {
            line(1.6f) { circle(12f, 4.9f, 1.8f) }
            line(1.7f) { moveTo(12f, 6.7f); lineTo(12f, 19.6f); moveTo(8.4f, 9.4f); lineTo(15.6f, 9.4f) }
            line(1.7f) {
                moveTo(5.4f, 13.4f); quadTo(6.4f, 19.6f, 12f, 19.6f); quadTo(17.6f, 19.6f, 18.6f, 13.4f)
                moveTo(5.4f, 13.4f); lineTo(3.9f, 15.2f); moveTo(5.4f, 13.4f); lineTo(7.4f, 14.3f)
                moveTo(18.6f, 13.4f); lineTo(20.1f, 15.2f); moveTo(18.6f, 13.4f); lineTo(16.6f, 14.3f)
            }
        }
    }
}

/** Straw-hat silhouette with a red band; original drawing used as the Start button. */
@Composable
fun StrawHatGlyph(modifier: Modifier = Modifier, size: Dp = 22.dp) {
    Canvas(modifier.size(size)) { drawStrawHat(Offset(this.size.width / 2, this.size.height * 0.56f), this.size.width * 0.98f) }
}

/** Draws the straw hat centred on [c] with brim width [w]. Shared by the Start button and wallpapers. */
fun DrawScope.drawStrawHat(c: Offset, w: Float, tilt: Float = 0f, rim: Color? = null) {
    val brimH = w * 0.30f
    val crownW = w * 0.48f
    val crownH = w * 0.42f
    val brim = Rect(Offset(c.x - w / 2, c.y - brimH / 2 + w * 0.06f), Size(w, brimH))
    val crown = Path().apply {
        moveTo(c.x - crownW / 2, c.y + w * 0.08f)
        cubicTo(c.x - crownW * 0.52f, c.y - crownH * 0.55f, c.x - crownW * 0.30f, c.y - crownH, c.x, c.y - crownH)
        cubicTo(c.x + crownW * 0.30f, c.y - crownH, c.x + crownW * 0.52f, c.y - crownH * 0.55f, c.x + crownW / 2, c.y + w * 0.08f)
        close()
    }
    fun body() {
        // Brim: soft shadow underside, then the top face.
        drawOval(OP.GoldDeep, brim.topLeft + Offset(0f, w * 0.02f), brim.size)
        drawOval(Brush.verticalGradient(listOf(OP.GoldLight, OP.Gold), brim.top, brim.bottom), brim.topLeft, Size(brim.width, brim.height * 0.86f))
        drawPath(crown, Brush.verticalGradient(listOf(OP.GoldLight, OP.Gold, OP.GoldDeep), c.y - crownH, c.y + w * 0.08f))
        clipPath(crown) {
            drawRect(OP.Red, Offset(c.x - crownW, c.y - crownH * 0.30f), Size(crownW * 2, crownH * 0.30f))
            drawRect(OP.RedDeep, Offset(c.x - crownW, c.y - crownH * 0.02f), Size(crownW * 2, crownH * 0.05f))
        }
        if (rim != null) {
            drawPath(crown, rim, style = Stroke(w * 0.012f))
            drawOval(rim, brim.topLeft, Size(brim.width, brim.height * 0.86f), style = Stroke(w * 0.012f))
        }
    }
    if (tilt != 0f) rotate(tilt, c) { body() } else body()
}

/** Faint compass rose used as a panel motif and in wallpapers. */
fun DrawScope.drawCompassRose(c: Offset, r: Float, color: Color, detail: Boolean = true) {
    drawCircle(color, r, c, style = Stroke(r * 0.02f))
    drawCircle(color, r * 0.82f, c, style = Stroke(r * 0.012f))
    if (detail) for (i in 0 until 64) {
        val a = Math.toRadians(360.0 / 64 * i)
        val inner = if (i % 8 == 0) r * 0.86f else r * 0.92f
        drawLine(color, Offset(c.x + inner * cos(a).toFloat(), c.y + inner * sin(a).toFloat()), Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat()), r * 0.008f)
    }
    for (i in 0 until 16) {
        val a = Math.toRadians(22.5 * i - 90.0)
        val len = when { i % 4 == 0 -> r * 0.78f; i % 2 == 0 -> r * 0.52f; else -> r * 0.34f }
        val half = Math.toRadians(if (i % 4 == 0) 7.0 else 9.0)
        val tip = Offset(c.x + len * cos(a).toFloat(), c.y + len * sin(a).toFloat())
        val base = r * 0.10f
        val l = Offset(c.x + base * cos(a - half * 4).toFloat(), c.y + base * sin(a - half * 4).toFloat())
        val rr = Offset(c.x + base * cos(a + half * 4).toFloat(), c.y + base * sin(a + half * 4).toFloat())
        val p = Path().apply { moveTo(c.x, c.y); lineTo(l.x, l.y); lineTo(tip.x, tip.y); lineTo(rr.x, rr.y); close() }
        drawPath(p, color.copy(alpha = color.alpha * (if (i % 2 == 0) 1f else 0.6f)))
    }
}
