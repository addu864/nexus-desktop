package com.nexus.desktop.ui

import com.nexus.desktop.domain.LayoutClass
import com.nexus.desktop.domain.LayoutRules
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.LaunchedEffect
import com.nexus.desktop.domain.ClockRules
import com.nexus.desktop.ui.theme.LocalNexusSettings
import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.desktop.domain.NexusWindow
import com.nexus.desktop.domain.WindowState
import androidx.compose.foundation.border
import com.nexus.desktop.data.BatteryState
import com.nexus.desktop.ui.theme.Accent
import com.nexus.desktop.ui.theme.TaskbarColor
import kotlinx.coroutines.delay
import java.util.Date

val TaskbarHeight = 52.dp

/** Callbacks for internal window entries in the taskbar. */
class TaskbarWindowActions(
    val click: (Int) -> Unit,
    val minimize: (Int) -> Unit,
    val toggleMaximize: (Int) -> Unit,
    val close: (Int) -> Unit,
)

@Composable
fun Taskbar(
    startMenuOpen: Boolean,
    apps: List<TaskbarAppItem>,
    windows: List<NexusWindow>,
    focusedWindow: Int?,
    windowActions: TaskbarWindowActions,
    battery: BatteryState?,
    actions: AppActions,
    onStartClick: () -> Unit,
    switcherOpen: Boolean,
    onSwitcherClick: () -> Unit,
    quickSettingsOpen: Boolean,
    onQuickSettingsClick: () -> Unit,
    atTop: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().background(TaskbarColor)
            .then(if (atTop) Modifier.statusBarsPadding() else Modifier.navigationBarsPadding())
            .height(TaskbarHeight).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StartButton(highlighted = startMenuOpen, onClick = onStartClick)
        TaskViewButton(highlighted = switcherOpen, onClick = onSwitcherClick)
        Spacer(Modifier.width(4.dp))
        LazyRow(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(apps, key = { "a_" + it.app.component }) { item -> TaskbarAppButton(item, actions) }
            if (windows.isNotEmpty()) {
                item(key = "sep") { Box(Modifier.padding(horizontal = 4.dp).size(width = 1.dp, height = 24.dp).background(Color.White.copy(alpha = 0.15f))) }
            }
            items(windows, key = { "w_" + it.id }) { w -> TaskbarWindowButton(w, focusedWindow == w.id, windowActions) }
        }
        QuickSettingsButton(highlighted = quickSettingsOpen, onClick = onQuickSettingsClick)
        Spacer(Modifier.width(6.dp))
        if (battery != null) {
            BatteryIndicator(battery)
            Spacer(Modifier.width(10.dp))
        }
        ClockDate()
        Spacer(Modifier.width(4.dp))
    }
}

@Composable
private fun StartButton(highlighted: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
            .background(if (highlighted) Color.White.copy(alpha = 0.18f) else Color.Transparent)
            .hoverHighlight()
            .pointerInput(Unit) { detectTapGestures(onTap = { onClick() }) }
            .semantics { contentDescription = "Start" },
        contentAlignment = Alignment.Center,
    ) {
        val accent = Accent
        Canvas(Modifier.size(22.dp)) {
            val gap = size.width * 0.1f
            val s = (size.width - gap) / 2
            for (i in 0..1) for (j in 0..1) {
                drawRoundRect(accent, Offset(i * (s + gap), j * (s + gap)), Size(s, s), CornerRadius(s * 0.2f))
            }
        }
    }
}

/** Opens the quick-settings flyout. Drawn as three slider lines. */
@Composable
private fun QuickSettingsButton(highlighted: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
            .background(if (highlighted) Color.White.copy(alpha = 0.18f) else Color.Transparent)
            .hoverHighlight()
            .pointerInput(Unit) { detectTapGestures(onTap = { onClick() }) }
            .semantics { contentDescription = "Quick settings" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(20.dp)) {
            val stroke = 1.8.dp.toPx()
            val knob = 2.6.dp.toPx()
            val knobs = listOf(0.3f, 0.7f, 0.45f)
            for (i in 0..2) {
                val y = size.height * (0.2f + 0.3f * i)
                drawLine(Color.White.copy(alpha = 0.85f), Offset(0f, y), Offset(size.width, y), stroke)
                drawCircle(Color.White, knob, Offset(size.width * knobs[i], y))
            }
        }
    }
}

/** Opens the window switcher. Drawn as two overlapping frames. */
@Composable
private fun TaskViewButton(highlighted: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
            .background(if (highlighted) Color.White.copy(alpha = 0.18f) else Color.Transparent)
            .hoverHighlight()
            .pointerInput(Unit) { detectTapGestures(onTap = { onClick() }) }
            .semantics { contentDescription = "Switch windows" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(20.dp)) {
            val s = Stroke(1.6.dp.toPx())
            drawRoundRect(Color.White.copy(alpha = 0.55f), Offset(size.width * 0.28f, 0f), Size(size.width * 0.72f, size.height * 0.62f), CornerRadius(3.dp.toPx()), style = s)
            drawRoundRect(Color.White, Offset(0f, size.height * 0.34f), Size(size.width * 0.72f, size.height * 0.62f), CornerRadius(3.dp.toPx()), style = s)
        }
    }
}

/** Real app: pinned or recently active. The dot means "active" per the source in the menu header. */
@Composable
private fun TaskbarAppButton(item: TaskbarAppItem, actions: AppActions) {
    val app = item.app
    var menuOpen by remember { mutableStateOf(false) }
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
            .hoverHighlight()
            .onSecondaryClick { menuOpen = true }
            .pointerInput(app.component) {
                detectTapGestures(onTap = { actions.launch(app) }, onLongPress = { menuOpen = true })
            }
            .semantics { contentDescription = app.label + (item.activity?.let { ", " + it.source.label } ?: "") },
        contentAlignment = Alignment.Center,
    ) {
        Image(app.icon, contentDescription = null, modifier = Modifier.size(30.dp))
        if (item.activity != null) {
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp).size(width = 6.dp, height = 3.dp)
                .clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.7f)))
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            Text(app.label, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
            Text(item.activity?.source?.label ?: if (item.pinned) "Pinned" else "", color = Color.White.copy(alpha = 0.55f),
                fontSize = 11.sp, modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 6.dp))
            DropdownMenuItem(text = { Text("Open") }, onClick = { menuOpen = false; actions.launch(app) })
            actions.openInWindow?.let { open -> DropdownMenuItem(text = { Text("Open in window") }, onClick = { menuOpen = false; open(app) }) }
            DropdownMenuItem(
                text = { Text(if (item.pinned) "Unpin from taskbar" else "Pin to taskbar") },
                onClick = { menuOpen = false; if (item.pinned) actions.unpin(app) else actions.pin(app) },
            )
            DropdownMenuItem(text = { Text("Add to desktop") }, onClick = { menuOpen = false; actions.addToDesktop(app) })
            DropdownMenuItem(text = { Text("App info") }, onClick = { menuOpen = false; actions.appInfo(app) })
        }
    }
}

/** Internal Nexus window entry. Tap focuses or minimizes. */
@Composable
private fun TaskbarWindowButton(w: NexusWindow, focused: Boolean, a: TaskbarWindowActions) {
    var menuOpen by remember { mutableStateOf(false) }
    val minimized = w.state == WindowState.Minimized
    Box(
        Modifier.height(44.dp).clip(RoundedCornerShape(10.dp))
            .background(if (focused) Color.White.copy(alpha = 0.12f) else Color.Transparent)
            .hoverHighlight()
            .onSecondaryClick { menuOpen = true }
            .pointerInput(w.id) { detectTapGestures(onTap = { a.click(w.id) }, onLongPress = { menuOpen = true }) }
            .padding(horizontal = 10.dp)
            .semantics { contentDescription = w.title + " window" + if (minimized) ", minimized" else "" },
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)).border(1.dp, Accent.copy(alpha = 0.8f), RoundedCornerShape(5.dp)),
                contentAlignment = Alignment.Center) {
                Text(w.title.take(1), color = Accent, fontSize = 10.sp, lineHeight = 10.sp)
            }
            Spacer(Modifier.width(6.dp))
            Text(w.title, color = Color.White.copy(alpha = if (minimized) 0.55f else 0.9f), fontSize = 12.sp, maxLines = 1)
        }
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp)
            .size(width = if (focused) 16.dp else 6.dp, height = 3.dp).clip(RoundedCornerShape(2.dp))
            .background(if (focused) Accent else Color.White.copy(alpha = 0.5f)))
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            Text("Nexus window", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
            if (minimized) DropdownMenuItem(text = { Text("Restore") }, onClick = { menuOpen = false; a.click(w.id) })
            else DropdownMenuItem(text = { Text("Minimize") }, onClick = { menuOpen = false; a.minimize(w.id) })
            DropdownMenuItem(text = { Text(if (w.state == WindowState.Maximized) "Restore size" else "Maximize") }, onClick = { menuOpen = false; a.toggleMaximize(w.id) })
            DropdownMenuItem(text = { Text("Close") }, onClick = { menuOpen = false; a.close(w.id) })
        }
    }
}

@Composable
private fun BatteryIndicator(state: BatteryState) {
    val fillColor = when {
        state.charging -> Color(0xFF81C784)
        state.percent <= 15 -> Color(0xFFE57373)
        else -> Color.White
    }
    Row(verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics { contentDescription = "Battery " + state.percent + " percent" }) {
        Canvas(Modifier.size(width = 22.dp, height = 12.dp)) {
            val stroke = 1.5.dp.toPx()
            val bodyW = size.width - 2.dp.toPx()
            drawRoundRect(Color.White, size = Size(bodyW, size.height), cornerRadius = CornerRadius(2.dp.toPx()), style = Stroke(stroke))
            drawRect(Color.White, Offset(bodyW, size.height * 0.3f), Size(2.dp.toPx(), size.height * 0.4f))
            val inner = stroke * 1.5f
            drawRect(fillColor, Offset(inner, inner), Size((bodyW - inner * 2) * state.percent / 100f, size.height - inner * 2))
        }
        Spacer(Modifier.width(4.dp))
        Text((if (state.charging) "⚡" else "") + state.percent + "%", color = Color.White, fontSize = 12.sp)
    }
}

@Composable
private fun ClockDate() {
    val context = LocalContext.current
    val s = LocalNexusSettings.current
    var now by remember { mutableStateOf(Date()) }
    val seconds = s.showSeconds
    LaunchedEffect(seconds) {
        while (true) {
            now = Date()
            delay(ClockRules.delayToNextTick(System.currentTimeMillis(), seconds))
        }
    }
    val pattern = ClockRules.timePattern(s.clockFormat, DateFormat.is24HourFormat(context), s.showSeconds)
    val timeFormat = remember(pattern) { java.text.SimpleDateFormat(pattern, java.util.Locale.getDefault()) }
    Column(horizontalAlignment = Alignment.End) {
        Text(timeFormat.format(now), color = Color.White, fontSize = 13.sp, lineHeight = 15.sp)
        val layout = LayoutClass.of(LocalConfiguration.current.screenWidthDp)
        if (LayoutRules.showDate(layout)) {
            Text(DateFormat.getDateFormat(context).format(now), color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, lineHeight = 13.sp)
        }
    }
}
