package com.nexus.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexus.desktop.data.BatteryState
import com.nexus.desktop.domain.QuickSetting
import com.nexus.desktop.ui.theme.PanelColor

/** Quick-settings flyout above the taskbar: a grid of tiles that open system panels. */
@Composable
fun QuickSettingsPanel(
    tiles: List<QuickSetting>,
    battery: BatteryState?,
    onTile: (QuickSetting) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.widthIn(max = 360.dp).clip(shape).background(PanelColor)
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape).padding(14.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp)) {
            Text("Quick settings", color = Color.White, fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (battery != null) {
                Text((if (battery.charging) "Charging · " else "") + battery.percent + "%",
                    color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelMedium)
            }
        }
        Spacer(Modifier.height(10.dp))
        tiles.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { tile -> Tile(tile, onTile, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Text("Android doesn't let other apps toggle Wi-Fi, Bluetooth or brightness directly, so tiles open the system panel for each.",
            color = Color.White.copy(alpha = 0.45f), style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
    }
}

@Composable
private fun Tile(tile: QuickSetting, onTile: (QuickSetting) -> Unit, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.06f))
            .clickable { onTile(tile) }.padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(tile.title, color = Color.White, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(tile.subtitle, color = Color.White.copy(alpha = 0.55f), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
