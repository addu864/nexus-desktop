package com.nexus.desktop.ui

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexus.desktop.domain.NexusWindow
import com.nexus.desktop.domain.WindowState
import com.nexus.desktop.ui.theme.FluentIcons
import com.nexus.desktop.ui.theme.Nx
import com.nexus.desktop.ui.theme.PanelColor

/**
 * Task View: overview of open Nexus windows (switch or close) and real apps Nexus has an honest
 * activity hint for. Android doesn't let a launcher list or close other apps' tasks.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskView(
    windows: List<NexusWindow>,
    apps: List<TaskbarAppItem>,
    onSelect: (Int) -> Unit,
    onClose: (Int) -> Unit,
    onApp: (TaskbarAppItem) -> Unit,
    onShowDesktop: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier.fillMaxSize().background(Color.Black.copy(alpha = if (Nx.isDark) 0.45f else 0.25f))
            .pointerInput(Unit) { detectTapGestures { onDismiss() } },
    ) {
        Column(
            Modifier.align(Alignment.Center).widthIn(max = 1100.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Task View", color = Color.White, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(20.dp))
            if (windows.isEmpty()) {
                AcrylicSurface(tint = PanelColor) {
                    Text("No Nexus windows are open. Open File Explorer, Settings or Notes from Start.",
                        color = Nx.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(20.dp))
                }
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    windows.forEach { w -> WindowCard(w, { onSelect(w.id) }, { onClose(w.id) }) }
                }
            }
            if (apps.isNotEmpty()) {
                Spacer(Modifier.height(28.dp))
                Text("Recently opened apps", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.titleSmall)
                Text("Android doesn't let launchers see which apps are still running. These are hints from Nexus's own launches or Usage access.",
                    color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp, bottom = 10.dp).widthIn(max = 560.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(apps) { _, a ->
                        AcrylicSurface(tint = PanelColor, elevation = 6.dp, shape = RoundedCornerShape(8.dp)) {
                            SubtleButton({ onApp(a) }, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(a.app.icon, null, Modifier.size(24.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(a.app.label, color = Nx.text, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            AcrylicSurface(tint = PanelColor, elevation = 6.dp, shape = RoundedCornerShape(6.dp)) {
                SubtleButton(onShowDesktop, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FIcon(FluentIcons.Desktop, null, size = 16.dp); Spacer(Modifier.width(8.dp))
                        Text("Show desktop", color = Nx.text, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun WindowCard(w: NexusWindow, onSelect: () -> Unit, onClose: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    Column(
        Modifier.width(260.dp).clip(RoundedCornerShape(8.dp))
            .border(if (hovered) 2.dp else 1.dp, if (hovered) Nx.accent else Color.White.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
            .hoverable(src).clickable(onClick = onSelect)
            .semantics(mergeDescendants = false) { contentDescription = "Switch to " + w.title },
    ) {
        Row(Modifier.fillMaxWidth().background(Nx.windowAlt).padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            FIcon(themedWindowIcon(w.kind), null, size = 14.dp, tint = Nx.accent)
            Spacer(Modifier.width(8.dp))
            Text(w.title, color = Nx.text, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            SubtleButton(onClose, contentPadding = PaddingValues(8.dp), hoverColor = Color(0xFFC42B1C)) { FIcon(FluentIcons.Dismiss, "Close " + w.title, size = 12.dp) }
        }
        Box(Modifier.fillMaxWidth().height(150.dp).background(Nx.window), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FIcon(themedWindowIcon(w.kind), null, size = 40.dp, tint = Nx.accent.copy(alpha = 0.8f))
                Spacer(Modifier.height(8.dp))
                Text(
                    when (w.state) { WindowState.Minimized -> "Minimized"; WindowState.Maximized -> "Maximized"; else -> w.snap?.label ?: "Open" },
                    color = Nx.textSecondary, style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}
