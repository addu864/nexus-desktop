package com.nexus.desktop.ui

import com.nexus.desktop.ui.theme.LocalNexusSettings
import com.nexus.desktop.domain.WallpaperFit
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.draw.blur
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.nexus.desktop.domain.WallpaperChoice
import com.nexus.desktop.domain.WallpaperPresets
import com.nexus.desktop.ui.theme.Accent
import java.io.File
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.nexus.desktop.domain.WallpaperArt

/** Draws original abstract artwork (soft ribbons, dunes, orbits, aurora) scaled to the canvas. */
fun DrawScope.drawWallpaperArt(art: WallpaperArt, colors: List<Color>) {
    if (art == WallpaperArt.None || colors.isEmpty()) return
    val w = size.width
    val h = size.height
    fun c(i: Int) = colors[i % colors.size]
    when (art) {
        WallpaperArt.Ribbons -> for (i in 0 until 5) {
            val t = i / 4f
            val path = Path().apply {
                moveTo(-0.1f * w, h * (0.95f - 0.12f * i))
                cubicTo(w * 0.25f, h * (0.55f - 0.1f * i), w * 0.55f, h * (1.05f - 0.14f * i), w * 1.1f, h * (0.35f - 0.08f * i))
                lineTo(w * 1.1f, h * (0.48f - 0.08f * i))
                cubicTo(w * 0.6f, h * (1.15f - 0.14f * i), w * 0.3f, h * (0.7f - 0.1f * i), -0.1f * w, h * (1.1f - 0.12f * i))
                close()
            }
            drawPath(path, Brush.linearGradient(listOf(c(i).copy(alpha = 0.10f + 0.12f * t), c(i + 1).copy(alpha = 0.45f - 0.06f * i)), Offset(0f, h), Offset(w, 0f)))
        }
        WallpaperArt.Dunes -> for (i in 0 until 4) {
            val y = h * (0.45f + 0.15f * i)
            val path = Path().apply {
                moveTo(0f, y)
                cubicTo(w * 0.3f, y - h * 0.18f, w * 0.6f, y + h * 0.12f, w, y - h * (0.1f + 0.03f * i))
                lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(path, Brush.verticalGradient(listOf(c(i).copy(alpha = 0.55f), c(i + 1).copy(alpha = 0.85f)), y - h * 0.2f, h))
        }
        WallpaperArt.Orbit -> {
            val center = Offset(w * 0.72f, h * 0.38f)
            val base = minOf(w, h)
            drawCircle(Brush.radialGradient(listOf(c(0).copy(alpha = 0.55f), Color.Transparent), center, base * 0.6f), base * 0.6f, center)
            for (i in 1..6) drawCircle(c(i).copy(alpha = 0.32f - i * 0.04f), base * (0.12f + 0.11f * i), center, style = Stroke(base * 0.012f))
            drawCircle(c(1), base * 0.05f, center)
        }
        WallpaperArt.Aurora -> for (i in 0 until 3) {
            val center = Offset(w * (0.25f + 0.28f * i), h * (0.3f + 0.2f * (i % 2)))
            val r = maxOf(w, h) * (0.45f - 0.07f * i)
            drawCircle(Brush.radialGradient(listOf(c(i).copy(alpha = 0.5f), Color.Transparent), center, r), r, center)
        }
        WallpaperArt.None -> Unit
    }
}

fun presetBrush(index: Int): Brush =
    Brush.linearGradient(WallpaperPresets.get(index).colors.map { Color(it) })

/** A preset: gradient plus its original procedural artwork. */
@Composable
fun PresetArt(index: Int, modifier: Modifier = Modifier) {
    val p = WallpaperPresets.get(index)
    Canvas(modifier.background(presetBrush(index))) { drawWallpaperArt(p.art, p.artColors.map { Color(it) }) }
}

/** User name and initial for wallpapers that use them (the wanted poster). */
val LocalWallpaperContext = androidx.compose.runtime.staticCompositionLocalOf { com.nexus.desktop.ui.themes.WallpaperContext("Nexus user", "N", null) }

/** An anime theme's procedural wallpaper, drawn at the real size (any resolution or aspect ratio). */
@Composable
fun ThemeArtLayer(themeId: String, index: Int, modifier: Modifier = Modifier) {
    val spec = com.nexus.desktop.ui.themes.ThemeSpecs.forId(themeId)
    val art = spec.wallpapers.getOrNull(index) ?: spec.wallpapers.firstOrNull()
    val base = LocalWallpaperContext.current
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val ctx = remember(base, measurer) { com.nexus.desktop.ui.themes.WallpaperContext(base.userName, base.initial, measurer) }
    if (art == null) { Box(modifier.background(Color.Black)); return }
    Canvas(modifier) { art.draw(this, ctx) }
}

@Composable
fun WallpaperLayer(choice: WallpaperChoice?, modifier: Modifier = Modifier, dim: Boolean = true) {
    val s = LocalNexusSettings.current
    // Own render layer: the wallpaper is re-drawn only when it changes, not when UI above it does.
    Box(modifier.fillMaxSize().graphicsLayer()) {
        when (choice) {
            null -> Box(Modifier.fillMaxSize().background(Color.Black))
            is WallpaperChoice.Preset -> PresetArt(choice.index, Modifier.fillMaxSize())
            is WallpaperChoice.ThemeArt -> ThemeArtLayer(choice.themeId, choice.index, Modifier.fillMaxSize())
            is WallpaperChoice.Image -> {
                var failed by remember(choice.path) { mutableStateOf(false) }
                Box(Modifier.fillMaxSize().background(if (s.wallpaperFit == WallpaperFit.Fit) SolidColor(Color.Black) else presetBrush(0))) {
                    if (!failed) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current).data(File(choice.path)).crossfade(s.animations).build(),
                            contentDescription = null,
                            // Theme custom pictures are always centre-cropped to fill any aspect ratio.
                            contentScale = if (s.wallpaperFit == WallpaperFit.Fit && !choice.path.contains("/theme_wallpapers/")) ContentScale.Fit else ContentScale.Crop,
                            onError = { failed = true },
                            // Blur needs Android 12+; on older versions this is a no-op.
                            modifier = Modifier.fillMaxSize().then(if (s.wallpaperBlur > 0.5f) Modifier.blur(s.wallpaperBlur.dp) else Modifier),
                        )
                    }
                }
            }
        }
        if (dim && s.wallpaperDim > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = s.wallpaperDim)))
    }
}

/** Built-in gradients + system photo picker (no storage permission; falls back to SAF on old devices). */
@Composable
fun WallpaperPickerDialog(
    current: WallpaperChoice?,
    onPreset: (Int) -> Unit,
    onImage: (android.net.Uri) -> Unit,
    onDismiss: () -> Unit,
    themeId: String = com.nexus.desktop.domain.themes.ThemeIds.FLUENT,
    themeCurrent: WallpaperChoice? = null,
    onThemeArt: (Int) -> Unit = {},
    onThemeImage: (android.net.Uri) -> Unit = {},
) {
    if (themeId != com.nexus.desktop.domain.themes.ThemeIds.FLUENT) {
        Dialog(onDismissRequest = onDismiss) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.widthIn(max = 520.dp)) {
                Column(Modifier.padding(20.dp)) {
                    Text("Theme wallpaper", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    ThemeWallpaperGrid(themeId, themeCurrent, { onThemeArt(it); onDismiss() }, { onThemeImage(it); onDismiss() })
                    TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Close") }
                }
            }
        }
        return
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) { onImage(uri); onDismiss() }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.widthIn(max = 460.dp)) {
            Column(Modifier.padding(20.dp)) {
                Text("Wallpaper", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(16.dp))
                WallpaperPresets.all.indices.chunked(3).forEach { rowIdx ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowIdx.forEach { i ->
                            val selected = current is WallpaperChoice.Preset && current.index == i
                            Box(
                                Modifier.weight(1f).aspectRatio(1.4f).clip(RoundedCornerShape(12.dp))
                                    .border(if (selected) 3.dp else 0.dp, if (selected) Accent else Color.Transparent, RoundedCornerShape(12.dp))
                                    .clickable { onPreset(i); onDismiss() },
                                contentAlignment = Alignment.BottomStart,
                            ) {
                                PresetArt(i, Modifier.matchParentSize())
                                Text(WallpaperPresets.all[i].name, color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(6.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Choose from photos") }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Close") }
            }
        }
    }
}


/**
 * An anime theme's wallpapers plus "Custom wallpaper": any picture from the photo picker or the
 * system file picker (SAF). Custom pictures are centre-cropped and the themed glass UI stays on top.
 */
@Composable
fun ThemeWallpaperGrid(themeId: String, current: WallpaperChoice?, onArt: (Int) -> Unit, onImage: (android.net.Uri) -> Unit) {
    val spec = com.nexus.desktop.ui.themes.ThemeSpecs.forId(themeId)
    val photo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) onImage(uri) }
    val file = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) onImage(uri) }
    val selectedIndex = (current as? WallpaperChoice.ThemeArt)?.index ?: if (current == null) 0 else -1
    val nx = com.nexus.desktop.ui.theme.LocalNexusColors.current
    Column {
        spec.wallpapers.indices.chunked(3).forEach { rowIdx ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowIdx.forEach { i ->
                    val selected = i == selectedIndex
                    Box(
                        Modifier.weight(1f).aspectRatio(1.5f).clip(spec.shapes.medium)
                            .border(if (selected) 2.dp else 1.dp, if (selected) nx.accent else nx.stroke, spec.shapes.medium)
                            .clickable { onArt(i) }
                            .semantics { contentDescription = spec.wallpapers[i].name + " wallpaper" },
                        contentAlignment = Alignment.BottomStart,
                    ) {
                        ThemeArtLayer(themeId, i, Modifier.matchParentSize())
                        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)))))
                        Text(spec.wallpapers[i].name, color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(6.dp))
                    }
                }
                repeat(3 - rowIdx.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(10.dp))
        }
        val custom = current is WallpaperChoice.Image
        Text(if (custom) "Custom wallpaper: in use" else "Custom wallpaper", color = nx.text, style = MaterialTheme.typography.titleSmall)
        Text("Use any picture from your phone. It's centre-cropped to fit the screen and the theme's glass panels stay on top.",
            color = nx.textSecondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { photo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Choose photo") }
            TextButton(onClick = { file.launch(arrayOf("image/*")) }) { Text("Browse files") }
        }
    }
}
