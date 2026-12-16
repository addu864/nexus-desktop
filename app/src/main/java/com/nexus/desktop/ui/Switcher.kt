package com.nexus.desktop.ui

import androidx.compose.ui.draw.shadow
import com.nexus.desktop.ui.theme.Nx
import androidx.compose.runtime.remember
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
        modifier.widthIn(max = 900.dp).shadow(24.dp, RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp)).background(PanelColor.copy(alpha = 1f))
            .border(1.dp, Nx.stroke, RoundedCornerShape(10.dp)).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (targets.isEmpty()) {
            Text("No open windows. Open File Explorer, Notes, System info or Settings from Start.", color = Nx.textSecondary, fontSize = 13.sp)
            return@Column
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(targets) { i, t ->
                val sel = i == selected
                Column(
                    Modifier.size(width = 168.dp, height = 128.dp).clip(RoundedCornerShape(8.dp))
                        .background(if (sel) Nx.subtle else Nx.card)
                        .border(if (sel) 2.dp else 1.dp, if (sel) Nx.accent else Nx.stroke, RoundedCornerShape(8.dp))
                        .clickable { onSelect(t) }.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    when (t) {
                        is SwitchTarget.Window -> {
                            val kind = remember(t.title) { com.nexus.desktop.domain.WindowKind.entries.firstOrNull { it.title == t.title } }
                            FIcon(if (kind != null) themedWindowIcon(kind) else com.nexus.desktop.ui.theme.FluentIcons.Window, null, size = 36.dp, tint = Nx.accent)
                            Spacer(Modifier.height(6.dp))
                            Text(t.title, color = Nx.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Nexus window", color = Nx.textSecondary, fontSize = 10.sp)
                        }
                        is SwitchTarget.App -> {
                            Image(t.item.app.icon, contentDescription = null, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(6.dp))
                            Text(t.item.app.label, color = Nx.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(t.item.activity?.source?.label.orEmpty(), color = Nx.textSecondary, fontSize = 9.sp,
                                maxLines = 2, lineHeight = 10.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}
