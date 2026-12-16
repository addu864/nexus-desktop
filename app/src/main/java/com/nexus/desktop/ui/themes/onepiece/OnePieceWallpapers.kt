package com.nexus.desktop.ui.themes.onepiece

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.nexus.desktop.domain.themes.Bounty
import com.nexus.desktop.ui.themes.ThemeWallpaper
import com.nexus.desktop.ui.themes.WallpaperContext
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Original procedural wallpapers for the One Piece-inspired theme. Everything is drawn from
 * shapes and gradients at the screen's real size, so it fits any resolution and aspect ratio.
 * No official artwork, characters, logos or series fonts.
 */
object OnePieceWallpapers {
    val all: List<ThemeWallpaper> = listOf(
        ThemeWallpaper("Grand Line Dusk") { grandLine() },
        ThemeWallpaper("Golden Caravel") { caravel() },
        ThemeWallpaper("Straw Hat") { strawHat() },
        ThemeWallpaper("Sun God", light = true) { sunGod() },
        ThemeWallpaper("Wanted") { ctx -> wanted(ctx) },
        ThemeWallpaper("Log Pose Chart") { chart() },
    )

    const val WANTED_INDEX = 4
}

private val DrawScope.m get() = min(size.width, size.height)

private fun DrawScope.stars(seed: Int, count: Int, maxY: Float, color: Color = OP.Foam) {
    val r = Random(seed)
    repeat(count) {
        val x = r.nextFloat() * size.width
        val y = r.nextFloat() * maxY
        val a = 0.15f + r.nextFloat() * 0.55f * (1f - y / maxY)
        drawCircle(color.copy(alpha = a), m * (0.0012f + r.nextFloat() * 0.0022f), Offset(x, y))
    }
}

private fun DrawScope.waveLines(top: Float, bottom: Float, color: Color, seed: Int, rows: Int = 22) {
    val r = Random(seed)
    val w = size.width
    for (i in 0 until rows) {
        val t = i / (rows - 1f)
        val y = top + (bottom - top) * t * t
        val segs = 3 + (t * 6).toInt()
        repeat(segs) {
            val cx = r.nextFloat() * w
            val len = w * (0.04f + 0.10f * t) * (0.5f + r.nextFloat())
            val amp = m * (0.002f + 0.006f * t)
            val p = Path().apply {
                moveTo(cx - len / 2, y)
                quadraticTo(cx - len / 4, y - amp, cx, y)
                quadraticTo(cx + len / 4, y + amp, cx + len / 2, y)
            }
            drawPath(p, color.copy(alpha = color.alpha * (0.25f + 0.75f * t)), style = Stroke(m * (0.0012f + 0.0025f * t), cap = StrokeCap.Round))
        }
    }
}

/** Dusk over open sea: horizon glow, setting sun, gold path on the water, stars, faint compass. */
private fun DrawScope.grandLine() {
    val w = size.width; val h = size.height
    val horizon = h * 0.6f
    drawRect(Brush.verticalGradient(0f to Color(0xFF040B1C), 0.45f to Color(0xFF0C2449), 0.85f to Color(0xFF34466F), 1f to Color(0xFFD0905A), startY = 0f, endY = horizon))
    stars(11, 140, horizon * 0.7f)
    drawCompassRose(Offset(w * 0.16f, h * 0.24f), m * 0.20f, OP.GoldLight.copy(alpha = 0.07f))
    val sun = Offset(w * 0.68f, horizon - m * 0.035f)
    drawCircle(Brush.radialGradient(listOf(OP.Gold.copy(alpha = 0.55f), Color.Transparent), sun, m * 0.45f), m * 0.45f, sun)
    clipRect(bottom = horizon) { drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFE6A3), OP.Gold), sun.y - m * 0.07f, sun.y + m * 0.07f), m * 0.07f, sun) }
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0E2B52), OP.Abyss), horizon, h), Offset(0f, horizon), Size(w, h - horizon))
    // Gold path of the sun on the water.
    val r = Random(5)
    var y = horizon + m * 0.004f
    while (y < h) {
        val t = (y - horizon) / (h - horizon)
        val half = m * (0.03f + 0.22f * t) * (0.5f + r.nextFloat() * 0.6f)
        drawLine(OP.GoldLight.copy(alpha = 0.65f * (1f - t) + 0.05f), Offset(sun.x - half, y), Offset(sun.x + half, y), m * (0.002f + 0.004f * t), StrokeCap.Round)
        y += m * (0.006f + 0.02f * t)
    }
    waveLines(horizon + m * 0.01f, h, OP.SkyGlow.copy(alpha = 0.22f), 9)
    drawLine(OP.GoldLight.copy(alpha = 0.35f), Offset(0f, horizon), Offset(w, horizon), m * 0.0015f)
}

/** An original caravel with a sun-maned lion figurehead, sailing at golden hour. */
private fun DrawScope.caravel() {
    val w = size.width; val h = size.height
    val horizon = h * 0.64f
    drawRect(Brush.verticalGradient(0f to Color(0xFF0A2A52), 0.55f to Color(0xFF2E6C9E), 0.9f to Color(0xFFE7C58A), 1f to Color(0xFFF2D59A), startY = 0f, endY = horizon))
    // Soft clouds.
    val r = Random(21)
    repeat(7) {
        val cx = r.nextFloat() * w; val cy = horizon * (0.18f + r.nextFloat() * 0.5f)
        val cw = m * (0.25f + r.nextFloat() * 0.35f)
        for (k in 0 until 5) drawOval(Color.White.copy(alpha = 0.06f), Offset(cx - cw / 2 + k * cw * 0.12f, cy - cw * 0.06f + (k % 2) * cw * 0.02f), Size(cw * 0.55f, cw * 0.16f))
    }
    drawRect(Brush.verticalGradient(listOf(Color(0xFF14456F), OP.DeepSea), horizon, h), Offset(0f, horizon), Size(w, h - horizon))
    waveLines(horizon + m * 0.01f, h, OP.SkyGlow.copy(alpha = 0.25f), 4)
    val s = m * 0.62f
    val base = Offset(w * 0.6f, horizon + s * 0.03f)
    // Reflection.
    withTransform({ scale(1f, -0.45f, base) }) { drawShip(base, s, alpha = 0.18f) }
    drawShip(base, s, alpha = 1f)
}

private fun DrawScope.drawShip(o: Offset, s: Float, alpha: Float) {
    fun p(x: Float, y: Float) = Offset(o.x + x * s, o.y + y * s)
    val hull = Path().apply {
        val a = p(-0.42f, -0.05f); moveTo(a.x, a.y)
        val b = p(0.36f, -0.05f); lineTo(b.x, b.y)
        val c1 = p(0.37f, 0.05f); val c2 = p(0.24f, 0.10f); val e = p(0.08f, 0.10f); cubicTo(c1.x, c1.y, c2.x, c2.y, e.x, e.y)
        val f = p(-0.30f, 0.10f); lineTo(f.x, f.y)
        val d1 = p(-0.39f, 0.09f); val d2 = p(-0.43f, 0.03f); cubicTo(d1.x, d1.y, d2.x, d2.y, a.x, a.y)
        close()
    }
    drawPath(hull, OP.Hull.copy(alpha = alpha))
    drawLine(OP.Gold.copy(alpha = 0.8f * alpha), p(-0.41f, -0.02f), p(0.355f, -0.02f), s * 0.006f)
    // Stern cabin and railing.
    drawRoundRect(OP.Hull.copy(alpha = alpha), p(-0.40f, -0.13f), Size(s * 0.14f, s * 0.09f), CornerRadius(s * 0.01f))
    drawLine(OP.Hull.copy(alpha = alpha), p(-0.26f, -0.085f), p(0.34f, -0.085f), s * 0.006f)
    for (i in 0..12) { val x = -0.26f + i * 0.05f; drawLine(OP.Hull.copy(alpha = alpha), p(x, -0.085f), p(x, -0.05f), s * 0.004f) }
    // Masts and sails.
    drawLine(OP.Hull.copy(alpha = alpha), p(0.0f, -0.05f), p(0.0f, -0.70f), s * 0.012f)
    drawLine(OP.Hull.copy(alpha = alpha), p(-0.25f, -0.13f), p(-0.25f, -0.48f), s * 0.009f)
    val main = Path().apply {
        val a = p(-0.01f, -0.64f); moveTo(a.x, a.y)
        val b = p(0.27f, -0.61f); val bc = p(0.15f, -0.66f); quadraticTo(bc.x, bc.y, b.x, b.y)
        val c = p(0.25f, -0.20f); val cc = p(0.36f, -0.42f); quadraticTo(cc.x, cc.y, c.x, c.y)
        val d = p(-0.01f, -0.18f); val dc = p(0.12f, -0.15f); quadraticTo(dc.x, dc.y, d.x, d.y)
        close()
    }
    drawPath(main, Brush.horizontalGradient(listOf(OP.Foam.copy(alpha = alpha), OP.Parchment.copy(alpha = alpha)), p(0f, 0f).x, p(0.3f, 0f).x))
    drawLine(OP.Red.copy(alpha = 0.9f * alpha), p(0.02f, -0.42f), p(0.30f, -0.40f), s * 0.012f)
    val aft = Path().apply {
        val a = p(-0.26f, -0.45f); moveTo(a.x, a.y)
        val b = p(-0.08f, -0.43f); lineTo(b.x, b.y)
        val c = p(-0.09f, -0.17f); val cc = p(-0.02f, -0.30f); quadraticTo(cc.x, cc.y, c.x, c.y)
        val d = p(-0.26f, -0.16f); lineTo(d.x, d.y); close()
    }
    drawPath(aft, OP.Foam.copy(alpha = 0.92f * alpha))
    // Plain pennant (no emblem).
    val flag = Path().apply { val a = p(0f, -0.70f); moveTo(a.x, a.y); val b = p(0.12f, -0.675f); lineTo(b.x, b.y); val c = p(0f, -0.65f); lineTo(c.x, c.y); close() }
    drawPath(flag, OP.Red.copy(alpha = alpha))
    // Figurehead: a sun-like lion mane at the bow.
    val fc = p(0.39f, -0.085f)
    val fr = s * 0.045f
    for (i in 0 until 14) {
        val a = Math.toRadians(360.0 / 14 * i)
        val tip = Offset(fc.x + fr * 1.75f * cos(a).toFloat(), fc.y + fr * 1.75f * sin(a).toFloat())
        val l = Offset(fc.x + fr * cos(a - 0.22).toFloat(), fc.y + fr * sin(a - 0.22).toFloat())
        val rr = Offset(fc.x + fr * cos(a + 0.22).toFloat(), fc.y + fr * sin(a + 0.22).toFloat())
        drawPath(Path().apply { moveTo(l.x, l.y); lineTo(tip.x, tip.y); lineTo(rr.x, rr.y); close() }, OP.Gold.copy(alpha = alpha))
    }
    drawCircle(OP.GoldLight.copy(alpha = alpha), fr, fc)
    drawCircle(OP.GoldDeep.copy(alpha = alpha), fr * 0.55f, fc, style = Stroke(fr * 0.18f))
}

/** A straw hat resting under a soft spotlight on deep blue. */
private fun DrawScope.strawHat() {
    val w = size.width; val h = size.height
    drawRect(Brush.radialGradient(listOf(Color(0xFF173E6B), Color(0xFF0A1F3B), OP.Abyss), Offset(w * 0.5f, h * 0.42f), max(w, h) * 0.75f))
    // Rope border, inset.
    val inset = m * 0.05f
    val rope = Stroke(m * 0.006f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(m * 0.012f, m * 0.008f)))
    drawRoundRect(OP.Gold.copy(alpha = 0.22f), Offset(inset, inset), Size(w - inset * 2, h - inset * 2), CornerRadius(m * 0.03f), style = rope)
    waveLines(h * 0.78f, h, OP.SkyGlow.copy(alpha = 0.12f), 3, rows = 12)
    val c = Offset(w * 0.5f, h * 0.55f)
    drawOval(Color.Black.copy(alpha = 0.35f), Offset(c.x - m * 0.36f, c.y + m * 0.08f), Size(m * 0.72f, m * 0.10f))
    drawStrawHat(c, m * 0.7f, tilt = -8f, rim = OP.GoldLight.copy(alpha = 0.5f))
    // Weave texture hint on the brim.
    for (i in 1..4) drawArc(OP.GoldDeep.copy(alpha = 0.35f), 200f, 140f, false, Offset(c.x - m * 0.08f * i, c.y - m * 0.012f * i + m * 0.02f), Size(m * 0.16f * i, m * 0.05f * i), style = Stroke(m * 0.002f))
}

/** Radiant white-and-gold burst with cloud swirls (an original "sun god" mood piece). */
private fun DrawScope.sunGod() {
    val w = size.width; val h = size.height
    val c = Offset(w * 0.5f, h * 0.46f)
    val R = max(w, h) * 0.9f
    drawRect(Brush.radialGradient(listOf(Color(0xFFFFFDF6), Color(0xFFF9EBC8), Color(0xFFE9C77B), Color(0xFFC9963F)), c, R))
    for (i in 0 until 48) {
        val a0 = Math.toRadians(360.0 / 48 * i); val a1 = Math.toRadians(360.0 / 48 * (i + 0.5))
        val p = Path().apply {
            moveTo(c.x, c.y)
            lineTo(c.x + R * cos(a0).toFloat(), c.y + R * sin(a0).toFloat())
            lineTo(c.x + R * cos(a1).toFloat(), c.y + R * sin(a1).toFloat())
            close()
        }
        drawPath(p, Color.White.copy(alpha = if (i % 2 == 0) 0.22f else 0.10f))
    }
    for (k in 1..5) drawCircle(Color.White.copy(alpha = 0.35f - k * 0.05f), m * 0.12f * k, c, style = Stroke(m * 0.004f))
    drawCircle(Brush.radialGradient(listOf(Color.White, Color.White.copy(alpha = 0f)), c, m * 0.22f), m * 0.22f, c)
    // Cloud swirls along the bottom and around the burst.
    val r = Random(33)
    fun cloud(cx: Float, cy: Float, s: Float) {
        for (k in 0 until 6) {
            val off = Offset(cx + (k - 2.5f) * s * 0.32f, cy - (if (k % 2 == 0) s * 0.10f else 0f))
            drawCircle(Color(0x33B07A2A), s * 0.28f, off + Offset(0f, s * 0.06f))
            drawCircle(Color.White.copy(alpha = 0.92f), s * 0.28f, off)
        }
        drawArc(Color(0x55C9963F), 200f, 140f, false, Offset(cx - s * 0.5f, cy - s * 0.22f), Size(s, s * 0.5f), style = Stroke(s * 0.025f, cap = StrokeCap.Round))
    }
    var x = -m * 0.1f
    while (x < w + m * 0.2f) { cloud(x, h * (0.92f + r.nextFloat() * 0.05f), m * (0.22f + r.nextFloat() * 0.1f)); x += m * 0.2f }
    cloud(w * 0.18f, h * 0.30f, m * 0.18f)
    cloud(w * 0.84f, h * 0.22f, m * 0.16f)
    repeat(40) {
        val p = Offset(r.nextFloat() * w, r.nextFloat() * h * 0.8f)
        val s = m * (0.004f + r.nextFloat() * 0.006f)
        drawLine(Color.White, p - Offset(s, 0f), p + Offset(s, 0f), s * 0.35f, StrokeCap.Round)
        drawLine(Color.White, p - Offset(0f, s), p + Offset(0f, s), s * 0.35f, StrokeCap.Round)
    }
}

/** A generic wanted poster with the device user's name and initial (no character portrait). */
private fun DrawScope.wanted(ctx: WallpaperContext) {
    val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0C2340), OP.Abyss)))
    // Faint planks behind the poster.
    var y = 0f
    val plank = h / 9f
    while (y < h) { drawLine(Color.Black.copy(alpha = 0.25f), Offset(0f, y), Offset(w, y), m * 0.003f); y += plank }
    drawCompassRose(Offset(w * 0.88f, h * 0.82f), m * 0.16f, OP.GoldLight.copy(alpha = 0.06f))
    // Poster size: fit a 0.7 aspect sheet into 84% of the height or 86% of the width.
    var ph = h * 0.84f
    var pw = ph * 0.70f
    if (pw > w * 0.86f) { pw = w * 0.86f; ph = pw / 0.70f }
    val tl = Offset((w - pw) / 2, (h - ph) / 2)
    drawRect(Color.Black.copy(alpha = 0.35f), tl + Offset(pw * 0.02f, pw * 0.025f), Size(pw, ph))
    drawRect(Brush.radialGradient(listOf(OP.Parchment, OP.ParchmentDark), tl + Offset(pw / 2, ph * 0.45f), max(pw, ph) * 0.75f), tl, Size(pw, ph))
    val r = Random(77)
    repeat(60) { drawCircle(OP.Ink.copy(alpha = 0.04f + r.nextFloat() * 0.05f), pw * (0.005f + r.nextFloat() * 0.03f), tl + Offset(r.nextFloat() * pw, r.nextFloat() * ph)) }
    drawRect(OP.Ink.copy(alpha = 0.55f), tl + Offset(pw * 0.04f, pw * 0.04f), Size(pw * 0.92f, ph - pw * 0.08f), style = Stroke(pw * 0.006f))
    drawCircle(Color(0xFF6E5A44), pw * 0.018f, tl + Offset(pw / 2, pw * 0.03f))
    val tm = ctx.textMeasurer
    val ink = OP.Ink
    fun text(s: String, top: Float, sizePx: Float, weight: FontWeight, spacing: Float = 0f): Float {
        if (tm == null) return top + sizePx
        val style = TextStyle(color = ink, fontFamily = FontFamily.Serif, fontWeight = weight, fontSize = (sizePx / density).sp,
            letterSpacing = (spacing / density).sp, textAlign = TextAlign.Center)
        val maxW = pw * 0.86f
        var layout = tm.measure(s, style, maxLines = 1, softWrap = false)
        if (layout.size.width > maxW) {
            // Shrink to fit so long names and the headline never clip at any poster size.
            val k = maxW / layout.size.width
            layout = tm.measure(s, style.copy(fontSize = style.fontSize * k, letterSpacing = style.letterSpacing * k), maxLines = 1, softWrap = false)
        }
        drawText(layout, topLeft = Offset(tl.x + (pw - layout.size.width) / 2, top))
        return top + layout.size.height
    }
    var cy = tl.y + ph * 0.05f
    cy = text("WANTED", cy, pw * 0.19f, FontWeight.Black, pw * 0.01f)
    // Portrait frame: the user's initial under a straw-hat silhouette. Not a character.
    val frameTop = cy + ph * 0.01f
    val frame = Size(pw * 0.78f, ph * 0.44f)
    val fl = Offset(tl.x + (pw - frame.width) / 2, frameTop)
    drawRect(Brush.verticalGradient(listOf(Color(0xFFD9C8A0), Color(0xFFC4AE7E)), fl.y, fl.y + frame.height), fl, frame)
    drawRect(ink.copy(alpha = 0.8f), fl, frame, style = Stroke(pw * 0.008f))
    val fc = Offset(fl.x + frame.width / 2, fl.y + frame.height * 0.58f)
    drawCircle(ink.copy(alpha = 0.12f), frame.height * 0.34f, fc)
    drawStrawHat(Offset(fc.x, fl.y + frame.height * 0.31f), frame.width * 0.40f, rim = ink.copy(alpha = 0.5f))
    if (tm != null) {
        val st = TextStyle(color = ink.copy(alpha = 0.85f), fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = (frame.height * 0.36f / density).sp)
        val l = tm.measure(ctx.initial, st)
        drawText(l, topLeft = Offset(fc.x - l.size.width / 2, fc.y - l.size.height * 0.32f))
    }
    cy = fl.y + frame.height + ph * 0.015f
    cy = text("DEAD OR ALIVE", cy, pw * 0.072f, FontWeight.Bold, pw * 0.006f)
    cy += ph * 0.01f
    cy = text(ctx.userName.uppercase().ifBlank { "NEXUS USER" }, cy, pw * 0.085f, FontWeight.Black, pw * 0.004f)
    cy += ph * 0.005f
    text(Bounty.format(Bounty.forName(ctx.userName)), cy, pw * 0.08f, FontWeight.Bold, pw * 0.003f)
    text("ISSUED BY THE NEXUS FLEET", tl.y + ph - pw * 0.04f - pw * 0.05f, pw * 0.03f, FontWeight.Normal, pw * 0.006f)
}

/** Night-blue nautical chart: rhumb lines, islands, a dotted route and a detailed compass rose. */
private fun DrawScope.chart() {
    val w = size.width; val h = size.height
    drawRect(Brush.linearGradient(listOf(Color(0xFF0B2B40), Color(0xFF071A2B), Color(0xFF0A2036)), Offset.Zero, Offset(w, h)))
    val grid = m / 8f
    var x = 0f
    while (x < w) { drawLine(OP.Parchment.copy(alpha = 0.05f), Offset(x, 0f), Offset(x, h), 1f); x += grid }
    var y = 0f
    while (y < h) { drawLine(OP.Parchment.copy(alpha = 0.05f), Offset(0f, y), Offset(w, y), 1f); y += grid }
    val rose = Offset(w * 0.78f, h * 0.68f)
    for (i in 0 until 32) {
        val a = Math.toRadians(360.0 / 32 * i)
        val L = max(w, h) * 1.5f
        drawLine(OP.Gold.copy(alpha = if (i % 4 == 0) 0.14f else 0.06f), rose, Offset(rose.x + L * cos(a).toFloat(), rose.y + L * sin(a).toFloat()), m * 0.0012f)
    }
    val r = Random(101)
    val islands = listOf(Offset(0.18f, 0.28f), Offset(0.36f, 0.62f), Offset(0.55f, 0.24f), Offset(0.12f, 0.78f), Offset(0.62f, 0.86f))
    islands.forEach { f ->
        val c = Offset(f.x * w, f.y * h)
        val rad = m * (0.04f + r.nextFloat() * 0.05f)
        val pts = 14
        val path = Path()
        for (k in 0..pts) {
            val a = Math.PI * 2 * k / pts
            val rr = rad * (0.7f + r.nextFloat() * 0.5f)
            val p = Offset(c.x + rr * cos(a).toFloat(), c.y + rr * 0.7f * sin(a).toFloat())
            if (k == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        path.close()
        drawPath(path, OP.Parchment.copy(alpha = 0.10f))
        drawPath(path, OP.GoldLight.copy(alpha = 0.35f), style = Stroke(m * 0.002f))
        drawPath(path, OP.GoldLight.copy(alpha = 0.10f), style = Stroke(m * 0.012f))
    }
    // Dotted route through the islands.
    val route = islands.sortedBy { it.x }.map { Offset(it.x * w, it.y * h) }
    for (i in 0 until route.size - 1) {
        val a = route[i]; val b = route[i + 1]
        val steps = ((b - a).getDistance() / (m * 0.02f)).toInt().coerceAtLeast(1)
        for (k in 0..steps) {
            val t = k / steps.toFloat()
            val mid = Offset((a.x + b.x) / 2, (a.y + b.y) / 2 - m * 0.06f)
            val p = Offset((1 - t) * (1 - t) * a.x + 2 * (1 - t) * t * mid.x + t * t * b.x, (1 - t) * (1 - t) * a.y + 2 * (1 - t) * t * mid.y + t * t * b.y)
            drawCircle(OP.Red.copy(alpha = 0.7f), m * 0.003f, p)
        }
    }
    val end = route.last()
    drawLine(OP.Red, end + Offset(-m * 0.015f, -m * 0.015f), end + Offset(m * 0.015f, m * 0.015f), m * 0.005f, StrokeCap.Round)
    drawLine(OP.Red, end + Offset(m * 0.015f, -m * 0.015f), end + Offset(-m * 0.015f, m * 0.015f), m * 0.005f, StrokeCap.Round)
    drawCompassRose(rose, m * 0.22f, OP.GoldLight.copy(alpha = 0.55f))
    drawCircle(OP.Red, m * 0.008f, rose)
}
