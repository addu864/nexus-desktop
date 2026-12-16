package com.nexus.desktop.ui

import androidx.compose.foundation.layout.fillMaxSize
import com.nexus.desktop.ui.theme.LocalNexusSettings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nexus.desktop.domain.GridMath
import com.nexus.desktop.domain.SettingsRules
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.vector.ImageVector
import com.nexus.desktop.ui.theme.Nx
import kotlin.math.roundToInt


/** Desktop shortcut grid: tap to open, long-press for menu, drag to move (snaps to grid). */
@Composable
fun DesktopGrid(
    items: List<DesktopItem>,
    pinned: List<String>,
    actions: AppActions,
    onMove: (DesktopItem, Int, Int) -> Unit,
    onGridSize: (Int, Int) -> Unit,
    onEmptyTap: () -> Unit,
    desktopMenu: List<DesktopMenuEntry>,
    refreshKey: Int = 0,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuAt by remember { mutableStateOf<Offset?>(null) }
    val settingsNow = LocalNexusSettings.current
    val fade = remember { Animatable(1f) }
    LaunchedEffect(refreshKey) {
        val ms = SettingsRules.durationMs(260, settingsNow)
        if (refreshKey > 0 && ms > 0) { fade.snapTo(0.25f); fade.animateTo(1f, tween(ms)) }
    }
    BoxWithConstraints(
        modifier
            .graphicsLayer { alpha = fade.value }
            .onSecondaryClick { menuAt = it }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { menuAt = null; onEmptyTap() }, onLongPress = { menuAt = it })
            }
            .pointerInput(Unit) {
                // Swipe up on empty desktop opens Start, swipe down opens quick settings.
                var total = 0f
                val threshold = 80.dp.toPx()
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = { if (total < -threshold) onSwipeUp() else if (total > threshold) onSwipeDown() },
                ) { change, dy -> change.consume(); total += dy }
            }
    ) {
        menuAt?.let { at ->
            Box(Modifier.offset { IntOffset(at.x.roundToInt(), at.y.roundToInt()) }) {
                NxDropdownMenu(expanded = true, onDismissRequest = { menuAt = null }) {
                    desktopMenu.forEach { e ->
                        DropdownMenuItem(
                            text = { Text(e.label) },
                            leadingIcon = { if (e.icon != null) FIcon(e.icon, null, size = 16.dp) else androidx.compose.foundation.layout.Spacer(Modifier.size(16.dp)) },
                            trailingIcon = if (e.checked) ({ FIcon(com.nexus.desktop.ui.theme.FluentIcons.Checkmark, null, size = 14.dp, tint = Nx.accent) }) else null,
                            onClick = { menuAt = null; e.action() },
                        )
                        if (e.dividerAfter) HorizontalDivider(color = Nx.divider)
                    }
                }
            }
        }
        val grid = LocalNexusSettings.current.gridDensity
        val columns = (maxWidth / grid.cellW.dp).toInt().coerceAtLeast(1)
        val rows = (maxHeight / grid.cellH.dp).toInt().coerceAtLeast(1)
        LaunchedEffect(columns, rows) { onGridSize(columns, rows) }

        // Spread spare space evenly so the grid fills the area.
        val cellW = maxWidth / columns
        val cellH = maxHeight / rows
        val density = LocalDensity.current
        val cellWpx = with(density) { cellW.toPx() }
        val cellHpx = with(density) { cellH.toPx() }

        val byComponent = remember(items) { items.associateBy { it.shortcut.component } }
        val resolved = remember(items, columns, rows) {
            GridMath.resolveForDisplay(items.map { it.shortcut }, columns, rows)
        }
        resolved.forEach { sc ->
            val item = byComponent[sc.component] ?: return@forEach
            key(sc.component) {
                DesktopShortcut(
                    item = item,
                    col = sc.col, row = sc.row,
                    columns = columns, rows = rows,
                    cellWpx = cellWpx, cellHpx = cellHpx,
                    isPinned = item.app.component in pinned,
                    actions = actions,
                    onMove = onMove,
                    modifier = Modifier.size(cellW, cellH),
                )
            }
        }
    }
}

@Composable
private fun DesktopShortcut(
    item: DesktopItem,
    col: Int, row: Int,
    columns: Int, rows: Int,
    cellWpx: Float, cellHpx: Float,
    isPinned: Boolean,
    actions: AppActions,
    onMove: (DesktopItem, Int, Int) -> Unit,
    modifier: Modifier,
) {
    var drag by remember { mutableStateOf(Offset.Zero) }
    var dragging by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val currentItem by rememberUpdatedState(item)
    val currentOnMove by rememberUpdatedState(onMove)
    val baseX = col * cellWpx
    val baseY = row * cellHpx

    Box(
        modifier
            .offset { IntOffset((baseX + drag.x).roundToInt(), (baseY + drag.y).roundToInt()) }
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer { if (dragging) { scaleX = 1.08f; scaleY = 1.08f; alpha = 0.9f } }
            .pointerInput(col, row, columns, rows, cellWpx, cellHpx) {
                detectDragGestures(
                    onDragStart = { dragging = true; menuOpen = false },
                    onDragEnd = {
                        val nc = ((baseX + drag.x) / cellWpx).roundToInt().coerceIn(0, columns - 1)
                        val nr = ((baseY + drag.y) / cellHpx).roundToInt().coerceIn(0, rows - 1)
                        drag = Offset.Zero
                        dragging = false
                        if (nc != col || nr != row) currentOnMove(currentItem, nc, nr)
                    },
                    onDragCancel = { drag = Offset.Zero; dragging = false },
                ) { change, amount ->
                    change.consume()
                    drag += amount
                }
            }
            .onSecondaryClick { menuOpen = true }
            .hoverHighlight(RoundedCornerShape(12.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { actions.launch(currentItem.app) },
                    onLongPress = { menuOpen = true },
                )
            }
    ) {
        DesktopIconContent(item.app, Modifier.fillMaxSize())
        NxDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(text = { Text("Open") }, onClick = { menuOpen = false; actions.launch(item.app) })
            actions.openInWindow?.let { open -> DropdownMenuItem(text = { Text("Open in window") }, onClick = { menuOpen = false; open(item.app) }) }
            DropdownMenuItem(text = { Text("Remove from desktop") }, onClick = { menuOpen = false; actions.removeFromDesktop(item.app) })
            DropdownMenuItem(
                text = { Text(if (isPinned) "Unpin from taskbar" else "Pin to taskbar") },
                onClick = { menuOpen = false; if (isPinned) actions.unpin(item.app) else actions.pin(item.app) },
            )
            DropdownMenuItem(text = { Text("App info") }, onClick = { menuOpen = false; actions.appInfo(item.app) })
        }
    }
}

/** One entry in the desktop right-click / long-press menu. */
data class DesktopMenuEntry(
    val label: String,
    val icon: ImageVector? = null,
    val checked: Boolean = false,
    val dividerAfter: Boolean = false,
    val action: () -> Unit,
)
