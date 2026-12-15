package com.nexus.desktop.ui.apps

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.desktop.domain.AccentColor
import com.nexus.desktop.domain.ClockFormat
import com.nexus.desktop.domain.GridDensity
import com.nexus.desktop.domain.IconSize
import com.nexus.desktop.domain.NexusSettings
import com.nexus.desktop.domain.SettingsRules
import com.nexus.desktop.domain.TaskbarPosition
import com.nexus.desktop.domain.WallpaperFit
import com.nexus.desktop.ui.theme.Accent
import kotlin.math.roundToInt

private val Dim = Color.White.copy(alpha = 0.6f)

/** Everything the Settings window needs. */
class SettingsCallbacks(
    val update: ((NexusSettings) -> NexusSettings) -> Unit,
    val chooseWallpaper: () -> Unit,
    val export: (Uri) -> Unit,
    val import: (Uri) -> Unit,
    val reset: () -> Unit,
    val requestUsageAccess: () -> Unit,
)

/** Nexus Settings window: every change is saved immediately and applied live. */
@Composable
fun SettingsApp(s: NexusSettings, usageGranted: Boolean, freeformSupported: Boolean, cb: SettingsCallbacks) {
    var confirmReset by remember { mutableStateOf(false) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> if (uri != null) cb.export(uri) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) cb.import(uri) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 4.dp)) {
        SettingsSection("Appearance") {
            Text("Accent", color = Color.White, fontSize = 14.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AccentColor.entries.forEach { a ->
                    val selected = a == s.accent
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { cb.update { it.copy(accent = a) } }) {
                        Box(Modifier.size(28.dp).clip(CircleShape).background(Color(a.argb))
                            .border(2.dp, if (selected) Color.White else Color.Transparent, CircleShape))
                        Text(a.label, color = if (selected) Color.White else Dim, fontSize = 11.sp)
                    }
                }
            }
            LabeledSlider("Transparency", s.transparency, SettingsRules.transparencyRange, percent(s.transparency / SettingsRules.transparencyRange.endInclusive)) { v -> cb.update { it.copy(transparency = v) } }
        }
        SettingsSection("Wallpaper") {
            OutlinedButton(onClick = cb.chooseWallpaper) { Text("Choose wallpaper…") }
            Choice("Picture", WallpaperFit.entries, s.wallpaperFit, { it.label }) { v -> cb.update { it.copy(wallpaperFit = v) } }
            LabeledSlider("Dim", s.wallpaperDim, SettingsRules.dimRange, percent(s.wallpaperDim)) { v -> cb.update { it.copy(wallpaperDim = v) } }
            val blurOk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            LabeledSlider("Blur (pictures)", s.wallpaperBlur, SettingsRules.blurRange, if (blurOk) s.wallpaperBlur.roundToInt().toString() + " dp" else "Needs Android 12", enabled = blurOk) { v -> cb.update { it.copy(wallpaperBlur = v) } }
        }
        SettingsSection("Desktop") {
            Choice("Icon size", IconSize.entries, s.iconSize, { it.label }) { v -> cb.update { it.copy(iconSize = v) } }
            Choice("Grid", GridDensity.entries, s.gridDensity, { it.label }) { v -> cb.update { it.copy(gridDensity = v) } }
            SettingSwitch("Show icon labels", null, s.showIconLabels) { v -> cb.update { it.copy(showIconLabels = v) } }
        }
        SettingsSection("Taskbar") {
            Choice("Position", TaskbarPosition.entries, s.taskbarPosition, { it.label }) { v -> cb.update { it.copy(taskbarPosition = v) } }
            SettingSwitch("Auto-hide", "Tap or swipe the thin strip at the screen edge to show it", s.taskbarAutoHide) { v -> cb.update { it.copy(taskbarAutoHide = v) } }
            Choice("Clock", ClockFormat.entries, s.clockFormat, { it.label }) { v -> cb.update { it.copy(clockFormat = v) } }
            SettingSwitch("Show seconds", null, s.showSeconds) { v -> cb.update { it.copy(showSeconds = v) } }
        }
        SettingsSection("Motion") {
            SettingSwitch("Animations", null, s.animations) { v -> cb.update { it.copy(animations = v) } }
            LabeledSlider("Speed", s.animationSpeed, SettingsRules.speedRange, String.format(java.util.Locale.US, "%.1f×", s.animationSpeed), enabled = s.animations) { v -> cb.update { it.copy(animationSpeed = v) } }
        }
        WorkspaceSettings(
            usageGranted = usageGranted,
            showRecentApps = s.showRecentApps,
            onShowRecentApps = { v -> cb.update { it.copy(showRecentApps = v) } },
            onRequestUsageAccess = cb.requestUsageAccess,
            freeformSupported = freeformSupported,
            openAppsInWindow = s.openAppsInWindow,
            onOpenAppsInWindow = { v -> cb.update { it.copy(openAppsInWindow = v) } },
        )
        SettingsSection("Backup") {
            Text("Export saves these settings as a small JSON file (no app lists, notes or files). Import applies a file exported from Nexus Desktop.",
                color = Dim, fontSize = 12.sp, lineHeight = 16.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { exporter.launch("nexus-desktop-settings.json") }) { Text("Export…") }
                OutlinedButton(onClick = { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) { Text("Import…") }
            }
            TextButton(onClick = { confirmReset = true }) { Text("Reset settings to defaults", color = Color(0xFFE57373)) }
        }
        Spacer(Modifier.height(16.dp))
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset settings?") },
            text = { Text("Appearance, desktop, taskbar and motion settings go back to defaults. Your desktop icons, pinned apps, favourites, wallpaper picture, notes and folders stay.") },
            confirmButton = { TextButton(onClick = { confirmReset = false; cb.reset() }) { Text("Reset") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
}

private fun percent(v: Float) = (v * 100).roundToInt().toString() + "%"

@Composable
private fun LabeledSlider(
    title: String, value: Float, range: ClosedFloatingPointRange<Float>, valueLabel: String,
    enabled: Boolean = true, onChange: (Float) -> Unit,
) {
    Column {
        Row {
            Text(title, color = if (enabled) Color.White else Dim, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Text(valueLabel, color = Dim, fontSize = 12.sp)
        }
        Slider(value = value.coerceIn(range), onValueChange = onChange, valueRange = range, enabled = enabled)
    }
}

/** Segmented single choice. */
@Composable
private fun <T> Choice(title: String, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Column {
        Text(title, color = Color.White, fontSize = 14.sp)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()).clip(RoundedCornerShape(9.dp)).background(Color.White.copy(alpha = 0.05f)).padding(3.dp)) {
            options.forEach { o ->
                val sel = o == selected
                Text(label(o), color = if (sel) Color.Black else Color.White.copy(alpha = 0.85f), fontSize = 12.sp,
                    modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(if (sel) Accent else Color.Transparent)
                        .clickable { onSelect(o) }.padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }
    }
}
