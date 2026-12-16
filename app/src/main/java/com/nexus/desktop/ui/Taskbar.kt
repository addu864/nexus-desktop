package com.nexus.desktop.ui

import android.text.format.DateFormat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nexus.desktop.domain.ClockRules
import com.nexus.desktop.domain.NetworkGlyph
import com.nexus.desktop.domain.NexusWindow
import com.nexus.desktop.domain.PowerState
import com.nexus.desktop.domain.TaskbarAlignment
import com.nexus.desktop.domain.TaskbarItemKind
import com.nexus.desktop.domain.TaskbarPill
import com.nexus.desktop.domain.TaskbarRules
import com.nexus.desktop.domain.TrayRules
import com.nexus.desktop.domain.TrayState
import com.nexus.desktop.domain.VolumeGlyph
import com.nexus.desktop.domain.WindowKind
import com.nexus.desktop.domain.WindowState
import com.nexus.desktop.ui.theme.FluentIcons
import com.nexus.desktop.ui.theme.LocalNexusSettings
import com.nexus.desktop.ui.theme.Nx
import com.nexus.desktop.ui.theme.TaskbarColor
import com.nexus.desktop.ui.theme.nexusTween
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Taskbar bar height plus its floating margin. */
val TaskbarHeight = 56.dp

/** Callbacks for internal window entries in the taskbar. */
class TaskbarWindowActions(
    val click: (Int) -> Unit,
    val minimize: (Int) -> Unit,
    val toggleMaximize: (Int) -> Unit,
    val close: (Int) -> Unit,
)

/** Which taskbar flyouts are open (to highlight their buttons). */
data class TaskbarOpen(
    val start: Boolean = false,
    val search: Boolean = false,
    val taskView: Boolean = false,
    val quick: Boolean = false,
    val calendar: Boolean = false,
)

class TaskbarCallbacks(
    val start: () -> Unit,
    val search: () -> Unit,
    val taskView: () -> Unit,
    val tray: () -> Unit,
    val clock: () -> Unit,
)

/** Window icon for the current theme (falls back to the Fluent glyph). */
@Composable
fun themedWindowIcon(kind: WindowKind): androidx.compose.ui.graphics.vector.ImageVector =
    com.nexus.desktop.ui.themes.LocalThemeSpec.current.icons.window(kind) ?: windowIcon(kind)

fun windowIcon(kind: WindowKind) = when (kind) {
    WindowKind.Files -> FluentIcons.Folder
    WindowKind.Notes -> FluentIcons.Note
    WindowKind.SystemInfo -> FluentIcons.Info
    WindowKind.Settings -> FluentIcons.Settings
    WindowKind.Shortcuts -> FluentIcons.Keyboard
}

@Composable
fun Taskbar(
    open: TaskbarOpen,
    callbacks: TaskbarCallbacks,
    apps: List<TaskbarAppItem>,
    windows: List<NexusWindow>,
    focusedWindow: Int?,
    windowActions: TaskbarWindowActions,
    tray: TrayState,
    actions: AppActions,
    atTop: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val s = LocalNexusSettings.current
    Box(
        modifier.fillMaxWidth()
            .then(if (atTop) Modifier.statusBarsPadding() else Modifier.navigationBarsPadding())
            .height(TaskbarHeight)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        val spec = com.nexus.desktop.ui.themes.LocalThemeSpec.current
        AcrylicSurface(Modifier.fillMaxSize(), shape = spec.shapes.large, tint = TaskbarColor, elevation = 12.dp) {
            spec.chrome.taskbarAccent?.let { brush ->
                Box(Modifier.align(if (atTop) Alignment.BottomCenter else Alignment.TopCenter).fillMaxWidth(0.7f).height(1.5.dp).background(brush))
            }
            BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 6.dp)) {
                val compact = maxWidth < 520.dp
                val maxApps = TaskbarRules.maxAppButtons(maxWidth.value)
                val group: @Composable () -> Unit = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (kind in TaskbarRules.systemButtons(compact)) when (kind) {
                            TaskbarItemKind.Start -> TaskbarButton("Start", open.start, TaskbarPill.None, callbacks.start) { spec.icons.StartButton(Modifier, 22.dp) }
                            TaskbarItemKind.Search -> TaskbarButton("Search", open.search, TaskbarPill.None, callbacks.search) { FIcon(spec.icons.search() ?: FluentIcons.Search, null, size = 20.dp) }
                            TaskbarItemKind.TaskView -> TaskbarButton("Task View", open.taskView, TaskbarPill.None, callbacks.taskView) { FIcon(spec.icons.taskView() ?: FluentIcons.TaskView, null, size = 20.dp) }
                        }
                        apps.take(maxApps).forEach { TaskbarAppButton(it, actions) }
                        windows.take((maxApps - apps.size).coerceAtLeast(2)).forEach { w ->
                            TaskbarWindowButton(w, focusedWindow, windowActions)
                        }
                    }
                }
                Box(
                    Modifier.align(if (s.taskbarAlignment == TaskbarAlignment.Center && !compact) Alignment.Center else Alignment.CenterStart)
                        .padding(end = if (compact) 150.dp else 0.dp),
                ) { group() }
                Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
                    TrayButton(tray, open.quick, callbacks.tray)
                    ClockButton(open.calendar, compact, callbacks.clock)
                }
            }
        }
    }
}

/** 40dp square taskbar button with hover fill, press scale and an optional running pill. */
@Composable
private fun TaskbarButton(
    description: String,
    selected: Boolean,
    pill: TaskbarPill,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier.semantics(mergeDescendants = true) { contentDescription = description }) {
        SubtleButton(onClick, Modifier.size(40.dp), selected = selected, contentPadding = PaddingValues(0.dp)) { content() }
        Pill(pill, Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp))
    }
}

@Composable
private fun Pill(pill: TaskbarPill, modifier: Modifier) {
    if (pill == TaskbarPill.None) return
    val w by animateDpAsState(if (pill == TaskbarPill.Focused) 16.dp else 6.dp, nexusTween(180), label = "pill")
    Box(modifier.size(width = w, height = 3.dp).clip(RoundedCornerShape(2.dp))
        .background(if (pill == TaskbarPill.Focused) Nx.accent else (com.nexus.desktop.ui.themes.LocalThemeSpec.current.chrome.runningPill?.copy(alpha = 0.75f) ?: Nx.textTertiary)))
}

/** Real app: pinned or recently active. The pill only shows when Nexus has an honest activity hint. */
@Composable
private fun TaskbarAppButton(item: TaskbarAppItem, actions: AppActions) {
    val app = item.app
    var menuOpen by remember { mutableStateOf(false) }
    Box(
        Modifier.onSecondaryClick { menuOpen = true }
            .pointerInput(app.component) { detectTapGestures(onLongPress = { menuOpen = true }, onTap = { actions.launch(app) }) },
    ) {
        TaskbarButton(
            app.label + (item.activity?.let { ", " + it.source.label } ?: ""),
            false,
            TaskbarRules.appPill(com.nexus.desktop.domain.TaskbarApp(app.component, item.pinned, item.activity)),
            { actions.launch(app) },
        ) { Image(app.icon, contentDescription = null, modifier = Modifier.size(26.dp)) }
        NxDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            MenuHeader(app.label, item.activity?.source?.label ?: if (item.pinned) "Pinned" else "")
            DropdownMenuItem(text = { Text("Open") }, leadingIcon = { FIcon(FluentIcons.Open, null, size = 16.dp) }, onClick = { menuOpen = false; actions.launch(app) })
            actions.openInWindow?.let { openW -> DropdownMenuItem(text = { Text("Open in window") }, leadingIcon = { FIcon(FluentIcons.Window, null, size = 16.dp) }, onClick = { menuOpen = false; openW(app) }) }
            DropdownMenuItem(
                text = { Text(if (item.pinned) "Unpin from taskbar" else "Pin to taskbar") },
                leadingIcon = { FIcon(FluentIcons.Pin, null, size = 16.dp) },
                onClick = { menuOpen = false; if (item.pinned) actions.unpin(app) else actions.pin(app) },
            )
            DropdownMenuItem(text = { Text("Add to desktop") }, leadingIcon = { FIcon(FluentIcons.Desktop, null, size = 16.dp) }, onClick = { menuOpen = false; actions.addToDesktop(app) })
            DropdownMenuItem(text = { Text("App info") }, leadingIcon = { FIcon(FluentIcons.Info, null, size = 16.dp) }, onClick = { menuOpen = false; actions.appInfo(app) })
        }
    }
}

@Composable
fun MenuHeader(title: String, subtitle: String?) {
    Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp).widthIn(min = 160.dp)) {
        Text(title, color = Nx.text, style = MaterialTheme.typography.titleSmall)
        if (!subtitle.isNullOrBlank()) Text(subtitle, color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall)
    }
}

/** Internal Nexus window entry. Click focuses, or minimizes the focused window. */
@Composable
private fun TaskbarWindowButton(w: NexusWindow, focusedId: Int?, a: TaskbarWindowActions) {
    var menuOpen by remember { mutableStateOf(false) }
    val minimized = w.state == WindowState.Minimized
    Box(Modifier.onSecondaryClick { menuOpen = true }.pointerInput(w.id) { detectTapGestures(onLongPress = { menuOpen = true }, onTap = { a.click(w.id) }) }) {
        TaskbarButton(w.title + " window" + if (minimized) ", minimized" else "", false, TaskbarRules.windowPill(w, focusedId), { a.click(w.id) }) {
            FIcon(themedWindowIcon(w.kind), null, size = 20.dp, tint = Nx.accent)
        }
        NxDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            MenuHeader(w.title, "Nexus window")
            if (minimized) DropdownMenuItem(text = { Text("Restore") }, onClick = { menuOpen = false; a.click(w.id) })
            else DropdownMenuItem(text = { Text("Minimize") }, leadingIcon = { FIcon(FluentIcons.Minimize, null, size = 16.dp) }, onClick = { menuOpen = false; a.minimize(w.id) })
            DropdownMenuItem(text = { Text(if (w.state == WindowState.Maximized) "Restore size" else "Maximize") }, leadingIcon = { FIcon(FluentIcons.Maximize, null, size = 16.dp) }, onClick = { menuOpen = false; a.toggleMaximize(w.id) })
            DropdownMenuItem(text = { Text("Close window") }, leadingIcon = { FIcon(FluentIcons.Dismiss, null, size = 16.dp) }, onClick = { menuOpen = false; a.close(w.id) })
        }
    }
}

/** Network, volume and battery icons in one button that opens Quick Settings. */
@Composable
private fun TrayButton(tray: TrayState, selected: Boolean, onClick: () -> Unit) {
    Box(Modifier.semantics(mergeDescendants = true) { contentDescription = "Quick settings, " + TrayRules.trayDescription(tray) }) {
        SubtleButton(onClick, Modifier.height(40.dp), selected = selected, contentPadding = PaddingValues(horizontal = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FIcon(networkIcon(TrayRules.networkGlyph(tray)), null, size = 17.dp)
                FIcon(if (TrayRules.volumeGlyph(tray.volume) == VolumeGlyph.Mute) FluentIcons.SpeakerMute else FluentIcons.Speaker, null, size = 17.dp)
                if (tray.power.percent != null) BatteryGlyph(tray.power)
            }
        }
    }
}

fun networkIcon(g: NetworkGlyph) = when (g) {
    NetworkGlyph.Wifi -> FluentIcons.Wifi
    NetworkGlyph.WifiOff, NetworkGlyph.Offline -> FluentIcons.WifiOff
    NetworkGlyph.Cellular -> FluentIcons.Cellular
    NetworkGlyph.Ethernet -> FluentIcons.Globe
    NetworkGlyph.Airplane -> FluentIcons.Airplane
}

/** Battery outline with a fill proportional to the real level. */
@Composable
fun BatteryGlyph(p: PowerState, modifier: Modifier = Modifier) {
    val text = Nx.text
    val fill = when {
        p.charging -> Color(0xFF3FB950)
        (p.percent ?: 100) <= 15 -> Nx.danger
        p.powerSave -> Color(0xFFE3A21A)
        else -> text
    }
    Canvas(modifier.size(width = 20.dp, height = 11.dp)) {
        val stroke = 1.2.dp.toPx()
        val bodyW = size.width - 2.dp.toPx()
        drawRoundRect(text, size = Size(bodyW, size.height), cornerRadius = CornerRadius(2.5.dp.toPx()), style = Stroke(stroke))
        drawRoundRect(text, Offset(bodyW + 0.5.dp.toPx(), size.height * 0.32f), Size(1.5.dp.toPx(), size.height * 0.36f), CornerRadius(1f))
        val inset = stroke * 1.8f
        val pct = (p.percent ?: 0).coerceIn(0, 100) / 100f
        drawRoundRect(fill, Offset(inset, inset), Size((bodyW - inset * 2) * pct, size.height - inset * 2), CornerRadius(1.dp.toPx()))
    }
}

/** Two-line time and date; opens the calendar flyout. */
@Composable
private fun ClockButton(selected: Boolean, compact: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    val s = LocalNexusSettings.current
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(s.showSeconds) {
        while (true) {
            now = Date()
            delay(ClockRules.delayToNextTick(System.currentTimeMillis(), s.showSeconds))
        }
    }
    val pattern = ClockRules.timePattern(s.clockFormat, DateFormat.is24HourFormat(context), s.showSeconds)
    val timeFormat = remember(pattern) { java.text.SimpleDateFormat(pattern, Locale.getDefault()) }
    val dateFormat = remember { DateFormat.getDateFormat(context) }
    val time = timeFormat.format(now)
    val date = dateFormat.format(now)
    Box(Modifier.semantics(mergeDescendants = true) { contentDescription = "Clock, $time, $date" }) {
        SubtleButton(onClick, Modifier.height(40.dp), selected = selected, contentPadding = PaddingValues(horizontal = 8.dp)) {
            Column(horizontalAlignment = Alignment.End) {
                Text(time, color = com.nexus.desktop.ui.themes.LocalThemeSpec.current.chrome.clockTime ?: Nx.text, style = MaterialTheme.typography.bodySmall)
                if (!compact) Text(date, color = Nx.text, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Month calendar flyout from the clock (local, no account access). */
@Composable
fun CalendarFlyout(modifier: Modifier = Modifier) {
    var offset by remember { mutableIntStateOf(0) }
    val today = remember { Calendar.getInstance() }
    val cal = remember(offset) { (today.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, offset) } }
    val title = remember(offset) { java.text.SimpleDateFormat("LLLL yyyy", Locale.getDefault()).format(cal.time) }
    val firstDow = cal.firstDayOfWeek
    val lead = ((cal.get(Calendar.DAY_OF_WEEK) - firstDow) + 7) % 7
    val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val isThisMonth = offset == 0
    val longDate = remember { java.text.SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(today.time) }
    AcrylicSurface(modifier.width(320.dp), tint = com.nexus.desktop.ui.theme.PanelColor) {
        Column(Modifier.padding(16.dp)) {
            Text(longDate, color = Nx.text, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = Nx.text, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                SubtleButton({ offset-- }, contentPadding = PaddingValues(6.dp)) { FIcon(FluentIcons.ArrowUp, "Previous month", size = 14.dp) }
                SubtleButton({ offset++ }, contentPadding = PaddingValues(6.dp)) { FIcon(FluentIcons.ArrowUp, "Next month", size = 14.dp, modifier = Modifier.rotate(180f)) }
            }
            Spacer(Modifier.height(8.dp))
            val names = remember { java.text.DateFormatSymbols.getInstance(Locale.getDefault()).shortWeekdays }
            Row(Modifier.fillMaxWidth()) {
                for (i in 0 until 7) {
                    val dow = ((firstDow - 1 + i) % 7) + 1
                    Text(names[dow].take(2), color = Nx.textSecondary, style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            val cells = lead + days
            for (week in 0 until (cells + 6) / 7) {
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    for (d in 0 until 7) {
                        val day = week * 7 + d - lead + 1
                        Box(Modifier.weight(1f).height(34.dp), contentAlignment = Alignment.Center) {
                            if (day in 1..days) {
                                val isToday = isThisMonth && day == today.get(Calendar.DAY_OF_MONTH)
                                Box(
                                    Modifier.size(32.dp).clip(CircleShape).background(if (isToday) Nx.accent else Color.Transparent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(day.toString(), color = if (isToday) Nx.onAccent else Nx.text, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
