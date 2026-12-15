package com.nexus.desktop.ui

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
import androidx.compose.runtime.produceState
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
import com.nexus.desktop.data.AppEntry
import com.nexus.desktop.data.BatteryState
import com.nexus.desktop.ui.theme.Accent
import com.nexus.desktop.ui.theme.TaskbarColor
import kotlinx.coroutines.delay
import java.util.Date

val TaskbarHeight = 52.dp

@Composable
fun Taskbar(
    startMenuOpen: Boolean,
    pinned: List<AppEntry>,
    battery: BatteryState?,
    actions: AppActions,
    onStartClick: () -> Unit,
    quickSettingsOpen: Boolean,
    onQuickSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().background(TaskbarColor).navigationBarsPadding()
            .height(TaskbarHeight).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StartButton(highlighted = startMenuOpen, onClick = onStartClick)
        Spacer(Modifier.width(6.dp))
        LazyRow(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(pinned, key = { it.component }) { app -> PinnedApp(app, actions) }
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
            .pointerInput(Unit) { detectTapGestures(onTap = { onClick() }) }
            .semantics { contentDescription = "Start" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(22.dp)) {
            val gap = size.width * 0.1f
            val s = (size.width - gap) / 2
            for (i in 0..1) for (j in 0..1) {
                drawRoundRect(Accent, Offset(i * (s + gap), j * (s + gap)), Size(s, s), CornerRadius(s * 0.2f))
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

@Composable
private fun PinnedApp(app: AppEntry, actions: AppActions) {
    var menuOpen by remember { mutableStateOf(false) }
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
            .pointerInput(app.component) {
                detectTapGestures(onTap = { actions.launch(app) }, onLongPress = { menuOpen = true })
            },
        contentAlignment = Alignment.Center,
    ) {
        Image(app.icon, contentDescription = app.label, modifier = Modifier.size(32.dp))
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(text = { Text("Open") }, onClick = { menuOpen = false; actions.launch(app) })
            DropdownMenuItem(text = { Text("Unpin from taskbar") }, onClick = { menuOpen = false; actions.unpin(app) })
            DropdownMenuItem(text = { Text("Add to desktop") }, onClick = { menuOpen = false; actions.addToDesktop(app) })
            DropdownMenuItem(text = { Text("App info") }, onClick = { menuOpen = false; actions.appInfo(app) })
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
    val now by produceState(Date()) {
        while (true) {
            value = Date()
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }
    Column(horizontalAlignment = Alignment.End) {
        Text(DateFormat.getTimeFormat(context).format(now), color = Color.White, fontSize = 13.sp, lineHeight = 15.sp)
        Text(DateFormat.getDateFormat(context).format(now), color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, lineHeight = 13.sp)
    }
}
