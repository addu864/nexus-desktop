package com.nexus.desktop.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.desktop.ui.theme.Accent
import com.nexus.desktop.ui.theme.PanelColor

/**
 * Window switcher: Nexus windows (most recent first), then real apps with an activity hint.
 * Choosing a real app relaunches it; Android brings its existing task forward if it has one.
 */
@Composable
fun Switcher(targets: List<SwitchTarget>, selected: Int, onSelect: (SwitchTarget) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.widthIn(max = 720.dp).clip(RoundedCornerShape(18.dp)).background(PanelColor)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp)).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (targets.isEmpty()) {
            Text("No open windows. Open Files, Notes, System info or Settings from Start.", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
            return@Column
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(targets) { i, t ->
                val sel = i == selected
                Column(
                    Modifier.size(width = 112.dp, height = 104.dp).clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = if (sel) 0.14f else 0.05f))
                        .border(1.dp, if (sel) Accent.copy(alpha = 0.6f) else Color.Transparent, RoundedCornerShape(12.dp))
                        .clickable { onSelect(t) }.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    when (t) {
                        is SwitchTarget.Window -> {
                            Box(Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)).border(1.dp, Accent, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
                                Text(t.title.take(1), color = Accent)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(t.title, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Nexus window", color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp)
                        }
                        is SwitchTarget.App -> {
                            Image(t.item.app.icon, contentDescription = null, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(6.dp))
                            Text(t.item.app.label, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(t.item.activity?.source?.label.orEmpty(), color = Color.White.copy(alpha = 0.5f), fontSize = 9.sp,
                                maxLines = 2, lineHeight = 10.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}
