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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.nexus.desktop.domain.WallpaperChoice
import com.nexus.desktop.domain.WallpaperPresets
import com.nexus.desktop.ui.theme.Accent
import java.io.File

fun presetBrush(index: Int): Brush =
    Brush.linearGradient(WallpaperPresets.get(index).colors.map { Color(it) })

@Composable
fun WallpaperLayer(choice: WallpaperChoice?, modifier: Modifier = Modifier) {
    val s = LocalNexusSettings.current
    Box(modifier.fillMaxSize()) {
        when (choice) {
            null -> Box(Modifier.fillMaxSize().background(Color.Black))
            is WallpaperChoice.Preset -> Box(Modifier.fillMaxSize().background(presetBrush(choice.index)))
            is WallpaperChoice.Image -> {
                var failed by remember(choice.path) { mutableStateOf(false) }
                Box(Modifier.fillMaxSize().background(if (s.wallpaperFit == WallpaperFit.Fit) SolidColor(Color.Black) else presetBrush(0))) {
                    if (!failed) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current).data(File(choice.path)).crossfade(s.animations).build(),
                            contentDescription = null,
                            contentScale = if (s.wallpaperFit == WallpaperFit.Fit) ContentScale.Fit else ContentScale.Crop,
                            onError = { failed = true },
                            // Blur needs Android 12+; on older versions this is a no-op.
                            modifier = Modifier.fillMaxSize().then(if (s.wallpaperBlur > 0.5f) Modifier.blur(s.wallpaperBlur.dp) else Modifier),
                        )
                    }
                }
            }
        }
        if (s.wallpaperDim > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = s.wallpaperDim)))
    }
}

/** Built-in gradients + system photo picker (no storage permission; falls back to SAF on old devices). */
@Composable
fun WallpaperPickerDialog(
    current: WallpaperChoice?,
    onPreset: (Int) -> Unit,
    onImage: (android.net.Uri) -> Unit,
    onDismiss: () -> Unit,
) {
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
                                    .background(presetBrush(i))
                                    .border(if (selected) 3.dp else 0.dp, if (selected) Accent else Color.Transparent, RoundedCornerShape(12.dp))
                                    .clickable { onPreset(i); onDismiss() },
                                contentAlignment = Alignment.BottomStart,
                            ) {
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
