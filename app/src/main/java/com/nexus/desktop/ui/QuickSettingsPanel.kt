package com.nexus.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexus.desktop.data.MediaInfo
import com.nexus.desktop.domain.BluetoothPower
import com.nexus.desktop.domain.NetworkKind
import com.nexus.desktop.domain.QuickSetting
import com.nexus.desktop.domain.TrayRules
import com.nexus.desktop.domain.TrayState
import com.nexus.desktop.ui.theme.FluentIcons
import com.nexus.desktop.ui.theme.Nx
import com.nexus.desktop.ui.theme.PanelColor

class QuickSettingsCallbacks(
    val openTile: (QuickSetting) -> Unit,
    val setVolume: (Float) -> Unit,
    val setBrightness: (Float) -> Unit,
    val requestWriteSettings: () -> Unit,
    val toggleDarkTheme: () -> Unit,
    val playPause: () -> Unit,
    val next: () -> Unit,
    val previous: () -> Unit,
    val openNexusSettings: () -> Unit,
)

/**
 * Win11-style Quick Settings. Only real controls: tiles show live state and open the matching
 * system panel (apps can't toggle radios since Android 10); the theme tile and sliders act directly.
 */
@Composable
fun QuickSettingsPanel(
    tiles: List<QuickSetting>,
    tray: TrayState,
    dark: Boolean,
    brightness: Float,
    systemBrightness: Boolean,
    media: MediaInfo?,
    cb: QuickSettingsCallbacks,
    modifier: Modifier = Modifier,
) {
    AcrylicSurface(modifier.width(360.dp), tint = PanelColor) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Column(Modifier.padding(16.dp)) {
                Text("Quick settings", color = Nx.text, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(12.dp))
                val wifiOn = tray.network.kind == NetworkKind.Wifi
                val main = listOf(
                    TileSpec("Wi-Fi", if (wifiOn) (if (tray.network.validated) "Connected" else "No internet") else "Not in use",
                        if (wifiOn) FluentIcons.Wifi else FluentIcons.WifiOff, wifiOn) { cb.openTile(QuickSetting.Wifi) },
                    TileSpec("Bluetooth", TrayRules.bluetoothLabel(tray.bluetooth), FluentIcons.Bluetooth, tray.bluetooth == BluetoothPower.On) { cb.openTile(QuickSetting.Bluetooth) },
                    TileSpec("Airplane mode", if (tray.airplane) "On" else "Off", FluentIcons.Airplane, tray.airplane) { cb.openTile(QuickSetting.Airplane) },
                    TileSpec("Battery saver", if (tray.power.powerSave) "On" else "Off", FluentIcons.BatterySaver, tray.power.powerSave) { cb.openTile(QuickSetting.BatterySaver) },
                    TileSpec("Dark theme", "Nexus", FluentIcons.Moon, dark, opensSettings = false, onClick = cb.toggleDarkTheme),
                    TileSpec("Wallpaper", "Nexus", FluentIcons.Image, false, opensSettings = false) { cb.openTile(QuickSetting.Wallpaper) },
                )
                main.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { Tile(it, Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                // Remaining system shortcuts as compact chips (all open real system pages).
                val extra = tiles.filter { it !in setOf(QuickSetting.Wifi, QuickSetting.Bluetooth, QuickSetting.Airplane, QuickSetting.BatterySaver, QuickSetting.Wallpaper, QuickSetting.AllSettings) }
                extra.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { q ->
                            Box(Modifier.weight(1f).clip(FluentCornerSmall).background(Nx.card).border(1.dp, Nx.stroke, FluentCornerSmall)) {
                                SubtleButton({ cb.openTile(q) }, Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp)) {
                                    Text(q.title, color = Nx.text, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                Spacer(Modifier.height(8.dp))
                SliderRow(FluentIcons.Brightness, if (systemBrightness) "Brightness" else "Nexus window brightness", brightness, cb.setBrightness)
                if (!systemBrightness) {
                    Text(
                        if (com.nexus.desktop.Edition.lite) "Dims only the Nexus window (the Lite edition can't change system brightness)." else "Dims only the Nexus window. Allow \"Modify system settings\" to change system brightness.",
                        color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 34.dp, bottom = 4.dp),
                    )
                    if (!com.nexus.desktop.Edition.lite) Text("Allow system brightness", color = Nx.accent, style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 34.dp).clip(FluentCornerSmall).clickable(onClick = cb.requestWriteSettings).padding(vertical = 4.dp))
                }
                SliderRow(if (tray.volume.muted) FluentIcons.SpeakerMute else FluentIcons.Speaker, "Media volume", tray.volume.fraction, cb.setVolume, TrayRules.volumePercent(tray.volume).toString() + "%")
                if (media != null) {
                    Spacer(Modifier.height(10.dp))
                    MediaCard(media, cb)
                }
            }
            Row(
                Modifier.fillMaxWidth().background(Nx.subtlePressed).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (tray.power.percent != null) {
                    BatteryGlyph(tray.power)
                    Spacer(Modifier.width(8.dp))
                    Text(TrayRules.batteryLabel(tray.power), color = Nx.text, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.weight(1f))
                SubtleButton(cb.openNexusSettings, contentPadding = PaddingValues(8.dp)) { FIcon(FluentIcons.Settings, "Nexus settings", size = 16.dp) }
                SubtleButton({ cb.openTile(QuickSetting.AllSettings) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                    Text("All settings", color = Nx.text, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

private class TileSpec(
    val title: String,
    val state: String,
    val icon: ImageVector,
    val on: Boolean,
    val opensSettings: Boolean = true,
    val onClick: () -> Unit,
)

@Composable
private fun Tile(t: TileSpec, modifier: Modifier) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    val bg = when {
        t.on -> if (hovered) Nx.accent.copy(alpha = 0.9f) else Nx.accent
        hovered -> Nx.subtle
        else -> Nx.card
    }
    Column(modifier.semantics(mergeDescendants = true) {
        contentDescription = t.title + if (t.opensSettings) ", opens system settings" else ""
        stateDescription = t.state
    }) {
        Box(
            Modifier.fillMaxWidth().height(48.dp).clip(FluentCornerSmall).background(bg)
                .border(1.dp, if (t.on) Nx.accent else Nx.stroke, FluentCornerSmall)
                .hoverable(src)
                .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = t.onClick)
                .pressScale(src),
            contentAlignment = Alignment.Center,
        ) {
            FIcon(t.icon, null, size = 18.dp, tint = if (t.on) Nx.onAccent else Nx.text)
            if (t.opensSettings) FIcon(FluentIcons.ChevronRight, null, size = 12.dp, tint = if (t.on) Nx.onAccent.copy(alpha = 0.7f) else Nx.textTertiary,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp))
        }
        Text(t.title, color = Nx.text, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp))
        Text(t.state, color = Nx.textSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SliderRow(icon: ImageVector, label: String, value: Float, onChange: (Float) -> Unit, trailing: String? = null) {
    var dragging by remember { mutableStateOf(false) }
    var local by remember { mutableFloatStateOf(value) }
    val shown = if (dragging) local else value
    Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
        FIcon(icon, null, size = 18.dp)
        Spacer(Modifier.width(16.dp))
        Slider(
            value = shown,
            onValueChange = { dragging = true; local = it; onChange(it) },
            onValueChangeFinished = { dragging = false },
            colors = SliderDefaults.colors(thumbColor = Nx.accent, activeTrackColor = Nx.accent, inactiveTrackColor = Nx.textTertiary.copy(alpha = 0.4f)),
            modifier = Modifier.weight(1f).semantics { contentDescription = label },
        )
        if (trailing != null) Text(trailing, color = Nx.textSecondary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(40.dp).padding(start = 8.dp))
    }
}

@Composable
private fun MediaCard(m: MediaInfo, cb: QuickSettingsCallbacks) {
    Column(Modifier.fillMaxWidth().clip(FluentCorner).background(Nx.card).border(1.dp, Nx.stroke, FluentCorner).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FIcon(FluentIcons.Music, null, size = 14.dp, tint = Nx.textSecondary)
            Spacer(Modifier.width(6.dp))
            Text(m.appLabel, color = Nx.textSecondary, style = MaterialTheme.typography.labelSmall)
        }
        Spacer(Modifier.height(6.dp))
        Text(m.title, color = Nx.text, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (m.artist.isNotBlank()) Text(m.artist, color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.Center) {
            SubtleButton(cb.previous, enabled = m.canPrevious) { FIcon(FluentIcons.Previous, "Previous track") }
            SubtleButton(cb.playPause) { FIcon(if (m.playing) FluentIcons.Pause else FluentIcons.Play, if (m.playing) "Pause" else "Play") }
            SubtleButton(cb.next, enabled = m.canNext) { FIcon(FluentIcons.Next, "Next track") }
        }
    }
}
