package com.nexus.desktop.ui.apps

import android.content.Context
import android.hardware.input.InputManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.view.InputDevice
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.nexus.desktop.data.AppEntry
import com.nexus.desktop.data.DeviceInfo
import com.nexus.desktop.data.LocalProfile
import com.nexus.desktop.data.files.StorageAccess
import com.nexus.desktop.domain.AccentColor
import com.nexus.desktop.domain.AppSearch
import com.nexus.desktop.domain.ClockFormat
import com.nexus.desktop.domain.GridDensity
import com.nexus.desktop.domain.IconSize
import com.nexus.desktop.domain.NexusSettings
import com.nexus.desktop.domain.OptionalAccess
import com.nexus.desktop.domain.SettingsMapping
import com.nexus.desktop.domain.SettingsPage
import com.nexus.desktop.domain.SettingsRules
import com.nexus.desktop.domain.SettingsSearch
import com.nexus.desktop.domain.SystemLink
import com.nexus.desktop.domain.TaskbarAlignment
import com.nexus.desktop.domain.TaskbarPosition
import com.nexus.desktop.domain.ThemeMode
import com.nexus.desktop.domain.TrayRules
import com.nexus.desktop.domain.TrayState
import com.nexus.desktop.domain.WallpaperFit
import com.nexus.desktop.ui.Avatar
import com.nexus.desktop.ui.FIcon
import com.nexus.desktop.ui.FluentButton
import com.nexus.desktop.ui.FluentCorner
import com.nexus.desktop.ui.FluentCornerSmall
import com.nexus.desktop.ui.hoverHighlight
import com.nexus.desktop.ui.theme.FluentIcons
import com.nexus.desktop.ui.theme.Nx
import kotlin.math.roundToInt

/** Live state the Settings window shows (all read from real APIs). */
data class SettingsEnv(
    val tray: TrayState,
    val usageGranted: Boolean,
    val freeformSupported: Boolean,
    val notificationAccess: Boolean,
    val writeSettings: Boolean,
    val profile: LocalProfile,
    val apps: List<AppEntry>,
    val themeWallpapers: Map<String, com.nexus.desktop.domain.WallpaperChoice> = emptyMap(),
)

/** Everything the Settings window needs. */
class SettingsCallbacks(
    val update: ((NexusSettings) -> NexusSettings) -> Unit,
    val chooseWallpaper: () -> Unit,
    val export: (Uri) -> Unit,
    val import: (Uri) -> Unit,
    val reset: () -> Unit,
    val requestUsageAccess: () -> Unit,
    val openLink: (SystemLink) -> Unit = {},
    val appInfo: (AppEntry) -> Unit = {},
    val setProfileName: (String) -> Unit = {},
    val setAvatar: (Uri) -> Unit = {},
    val removeAvatar: () -> Unit = {},
    val clearHistory: () -> Unit = {},
    val requestAllFiles: () -> Unit = {},
    val openShortcuts: () -> Unit = {},
    val deviceInfo: () -> DeviceInfo = { DeviceInfo(emptyList()) },
    val setThemeArt: (String, Int) -> Unit = { _, _ -> },
    val setThemeImage: (String, Uri) -> Unit = { _, _ -> },
)

fun pageIcon(p: SettingsPage): ImageVector = when (p) {
    SettingsPage.System -> FluentIcons.Desktop
    SettingsPage.BluetoothDevices -> FluentIcons.Bluetooth
    SettingsPage.NetworkInternet -> FluentIcons.Globe
    SettingsPage.Personalization -> FluentIcons.PaintBrush
    SettingsPage.AnimeThemes -> FluentIcons.Star
    SettingsPage.Apps -> FluentIcons.AppsList
    SettingsPage.Accounts -> FluentIcons.Person
    SettingsPage.Accessibility -> FluentIcons.Accessibility
    SettingsPage.PrivacySecurity -> FluentIcons.Shield
    SettingsPage.About -> FluentIcons.Info
}

/** Nexus Settings window with a left navigation pane. Changes apply live and are saved immediately. */
@Composable
fun SettingsApp(
    s: NexusSettings,
    page: SettingsPage,
    onPage: (SettingsPage) -> Unit,
    env: SettingsEnv,
    cb: SettingsCallbacks,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Nx.window)) {
        val narrow = maxWidth < 560.dp
        Row(Modifier.fillMaxSize()) {
            Column(Modifier.width(if (narrow) 60.dp else 220.dp).fillMaxHeight().background(Nx.windowAlt.copy(alpha = 0.6f)).verticalScroll(rememberScrollState()).padding(6.dp)) {
                if (!narrow) {
                    Row(Modifier.fillMaxWidth().clip(FluentCornerSmall).clickable { onPage(SettingsPage.Accounts) }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(env.profile, 40.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(env.profile.displayName, color = Nx.text, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                            Text("Local profile", color = Nx.textSecondary, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    SettingsSearchBox(onPage)
                    Spacer(Modifier.height(6.dp))
                }
                SettingsPage.entries.forEach { p ->
                    val sel = p == page
                    Row(
                        Modifier.fillMaxWidth().clip(FluentCornerSmall).background(if (sel) Nx.subtle else Color.Transparent).hoverHighlight(FluentCornerSmall)
                            .clickable { onPage(p) }.padding(horizontal = 8.dp, vertical = 9.dp).semantics(mergeDescendants = true) { contentDescription = p.title },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(width = 3.dp, height = 16.dp).clip(FluentCornerSmall).background(if (sel) Nx.accent else Color.Transparent))
                        Spacer(Modifier.width(8.dp))
                        FIcon(pageIcon(p), null, size = 16.dp, tint = if (sel) Nx.accent else Nx.text)
                        if (!narrow) { Spacer(Modifier.width(12.dp)); Text(p.title, color = Nx.text, style = MaterialTheme.typography.bodySmall, maxLines = 1) }
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text(page.title, color = Nx.text, style = MaterialTheme.typography.headlineSmall)
                val sub = SettingsMapping.pageSubtitle(page, env.tray)
                if (sub.isNotEmpty()) Text(sub, color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                when (page) {
                    SettingsPage.System -> SystemPage(env, cb)
                    SettingsPage.BluetoothDevices -> DevicesPage(env, cb)
                    SettingsPage.NetworkInternet -> NetworkPage(env)
                    SettingsPage.Personalization -> PersonalizationPage(s, cb)
                    SettingsPage.AnimeThemes -> AnimeThemesPage(s, env, cb)
                    SettingsPage.Apps -> AppsPage(s, env, cb)
                    SettingsPage.Accounts -> AccountsPage(env.profile, cb)
                    SettingsPage.Accessibility -> AccessibilityPage(s, cb)
                    SettingsPage.PrivacySecurity -> PrivacyPage(env, cb)
                    SettingsPage.About -> AboutPage(cb)
                }
                val links = SettingsMapping.links(page)
                SettingsSection("Related system settings") {
                    links.forEach { l -> LinkRow(l.label, "Opens Android Settings") { cb.openLink(l) } }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SettingsSearchBox(onPage: (SettingsPage) -> Unit) {
    var q by remember { mutableStateOf("") }
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(32.dp).clip(FluentCornerSmall).background(Nx.controlFill).border(1.dp, Nx.stroke, FluentCornerSmall).padding(horizontal = 10.dp), contentAlignment = Alignment.CenterStart) {
        if (q.isEmpty()) Text("Find a setting", color = Nx.textTertiary, style = MaterialTheme.typography.bodySmall)
        BasicTextField(q, { q = it }, singleLine = true, textStyle = MaterialTheme.typography.bodySmall.copy(color = Nx.text), cursorBrush = SolidColor(Nx.accent),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Find a setting" })
    }
    SettingsSearch.find(q, 5).forEach { h ->
        Text(h.label, color = Nx.accent, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().clip(FluentCornerSmall).clickable { q = ""; onPage(h.page) }.padding(6.dp))
    }
}

@Composable
private fun InfoRow(k: String, v: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(k, color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(150.dp))
        Text(v, color = Nx.text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun LinkRow(title: String, detail: String?, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(FluentCornerSmall).hoverHighlight(FluentCornerSmall).clickable(onClick = onClick).padding(vertical = 6.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Nx.text, style = MaterialTheme.typography.bodyMedium)
            if (detail != null) Text(detail, color = Nx.textSecondary, style = MaterialTheme.typography.labelSmall)
        }
        FIcon(FluentIcons.Open, null, size = 14.dp, tint = Nx.textSecondary)
    }
}

private fun storage(): Pair<Long, Long> = runCatching { StatFs(Environment.getDataDirectory().path).let { it.totalBytes - it.availableBytes to it.totalBytes } }.getOrDefault(0L to 0L)

@Composable
private fun SystemPage(env: SettingsEnv, cb: SettingsCallbacks) {
    val ctx = LocalContext.current
    val cfg = ctx.resources.configuration
    val dm = ctx.resources.displayMetrics
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { tick++; onPauseOrDispose { } }
    val (used, total) = remember(tick) { storage() }
    SettingsSection("Display") {
        InfoRow("Resolution", dm.widthPixels.toString() + " × " + dm.heightPixels + " px")
        InfoRow("Size", cfg.screenWidthDp.toString() + " × " + cfg.screenHeightDp + " dp · " + dm.densityDpi + " dpi")
        InfoRow("Orientation", if (cfg.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) "Landscape" else "Portrait")
        InfoRow("Brightness control", if (env.writeSettings) "System brightness (Modify system settings granted)" else "Nexus window only")
    }
    SettingsSection("Sound") {
        InfoRow("Media volume", TrayRules.volumePercent(env.tray.volume).toString() + "%")
    }
    SettingsSection("Power & battery") {
        InfoRow("Battery", TrayRules.batteryLabel(env.tray.power))
        InfoRow("Battery saver", if (env.tray.power.powerSave) "On" else "Off")
    }
    SettingsSection("Storage") {
        InfoRow("Internal storage", SettingsMapping.storageLabel(used, total))
        if (total > 0) Box(Modifier.fillMaxWidth().height(6.dp).clip(FluentCornerSmall).background(Nx.subtle)) {
            Box(Modifier.fillMaxWidth(used.toFloat() / total).fillMaxHeight().background(Nx.accent))
        }
    }
}

private fun inputDevices(ctx: Context): List<Pair<String, String>> = runCatching {
    val im = ctx.getSystemService(InputManager::class.java)
    im.inputDeviceIds.toList().mapNotNull { id -> im.getInputDevice(id) }
        .filter { !it.isVirtual && (Build.VERSION.SDK_INT < 29 || it.isExternal) }
        .map { d ->
            val kind = when {
                d.supportsSource(InputDevice.SOURCE_MOUSE) -> "Mouse"
                d.supportsSource(InputDevice.SOURCE_TOUCHPAD) -> "Touchpad"
                d.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC -> "Keyboard"
                d.supportsSource(InputDevice.SOURCE_GAMEPAD) -> "Game controller"
                else -> "Input device"
            }
            d.name to kind
        }.distinctBy { it.first }
}.getOrDefault(emptyList())

@Composable
private fun DevicesPage(env: SettingsEnv, cb: SettingsCallbacks) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { tick++; onPauseOrDispose { } }
    val devices = remember(tick) { inputDevices(ctx) }
    SettingsSection("Bluetooth") {
        InfoRow("State", TrayRules.bluetoothLabel(env.tray.bluetooth))
        Text("Android doesn't let apps turn Bluetooth on or off or pair devices directly; use Android's Bluetooth settings.",
            color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall)
        FluentButton({ cb.openLink(SystemLink.Bluetooth) }, accent = true) { Text("Open Bluetooth settings", style = MaterialTheme.typography.bodySmall) }
    }
    SettingsSection("Connected input devices") {
        if (devices.isEmpty()) Text("No external keyboard, mouse or controller connected.", color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall)
        devices.forEach { (name, kind) -> InfoRow(kind, name) }
        LinkRow("Keyboard shortcuts", "Nexus window") { cb.openShortcuts() }
    }
}

@Composable
private fun NetworkPage(env: SettingsEnv) {
    val n = env.tray.network
    SettingsSection("Status") {
        InfoRow("Connection", TrayRules.networkLabel(n, env.tray.airplane))
        InfoRow("Metered", if (n.kind == com.nexus.desktop.domain.NetworkKind.None) "—" else if (n.metered) "Yes" else "No")
        InfoRow("Airplane mode", if (env.tray.airplane) "On" else "Off")
        Text("Since Android 10 apps can't switch Wi-Fi, mobile data or airplane mode themselves. The links below open Android's panels.",
            color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun PersonalizationPage(s: NexusSettings, cb: SettingsCallbacks) {
    var confirmReset by remember { mutableStateOf(false) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> if (uri != null) cb.export(uri) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) cb.import(uri) }
    SettingsSection("Colors") {
        Choice("Mode", ThemeMode.entries, s.themeMode, { it.label }) { v -> cb.update { it.copy(themeMode = v) } }
        Text("Accent color", color = Nx.text, style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AccentColor.entries.forEach { a ->
                val selected = a == s.accent
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(FluentCornerSmall).clickable { cb.update { it.copy(accent = a) } }.padding(4.dp)) {
                    Box(Modifier.size(30.dp).clip(FluentCornerSmall).background(Color(a.argb)).border(2.dp, if (selected) Nx.text else Color.Transparent, FluentCornerSmall))
                    Text(a.label, color = if (selected) Nx.text else Nx.textSecondary, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        LabeledSlider("Transparency effects", s.transparency, SettingsRules.transparencyRange, percent(s.transparency / SettingsRules.transparencyRange.endInclusive)) { v -> cb.update { it.copy(transparency = v) } }
        Text(if (Build.VERSION.SDK_INT >= 31) "Panels blur the wallpaper behind them (Android 12+)." else "Blur needs Android 12; panels use a translucent tint instead.",
            color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall)
    }
    SettingsSection("Background") {
        FluentButton(cb.chooseWallpaper) { FIcon(FluentIcons.Image, null, size = 14.dp); Spacer(Modifier.width(8.dp)); Text("Choose wallpaper…", style = MaterialTheme.typography.bodySmall) }
        Choice("Picture fit", WallpaperFit.entries, s.wallpaperFit, { it.label }) { v -> cb.update { it.copy(wallpaperFit = v) } }
        LabeledSlider("Dim", s.wallpaperDim, SettingsRules.dimRange, percent(s.wallpaperDim)) { v -> cb.update { it.copy(wallpaperDim = v) } }
        val blurOk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        LabeledSlider("Blur (pictures)", s.wallpaperBlur, SettingsRules.blurRange, if (blurOk) s.wallpaperBlur.roundToInt().toString() + " dp" else "Needs Android 12", enabled = blurOk) { v -> cb.update { it.copy(wallpaperBlur = v) } }
    }
    SettingsSection("Taskbar") {
        Choice("Alignment", TaskbarAlignment.entries, s.taskbarAlignment, { it.label }) { v -> cb.update { it.copy(taskbarAlignment = v) } }
        Choice("Position", TaskbarPosition.entries, s.taskbarPosition, { it.label }) { v -> cb.update { it.copy(taskbarPosition = v) } }
        SettingSwitch("Automatically hide the taskbar", "Tap or swipe the thin strip at the screen edge to show it", s.taskbarAutoHide) { v -> cb.update { it.copy(taskbarAutoHide = v) } }
        Choice("Clock", ClockFormat.entries, s.clockFormat, { it.label }) { v -> cb.update { it.copy(clockFormat = v) } }
        SettingSwitch("Show seconds", null, s.showSeconds) { v -> cb.update { it.copy(showSeconds = v) } }
    }
    SettingsSection("Desktop") {
        Choice("Icon size", IconSize.entries, s.iconSize, { it.label }) { v -> cb.update { it.copy(iconSize = v) } }
        Choice("Grid", GridDensity.entries, s.gridDensity, { it.label }) { v -> cb.update { it.copy(gridDensity = v) } }
        SettingSwitch("Show icon labels", null, s.showIconLabels) { v -> cb.update { it.copy(showIconLabels = v) } }
    }
    SettingsSection("Animation effects") {
        SettingSwitch("Animations", null, s.animations) { v -> cb.update { it.copy(animations = v) } }
        LabeledSlider("Speed", s.animationSpeed, SettingsRules.speedRange, String.format(java.util.Locale.US, "%.1f×", s.animationSpeed), enabled = s.animations) { v -> cb.update { it.copy(animationSpeed = v) } }
    }
    SettingsSection("Backup") {
        Text("Export saves these settings as a small JSON file (no app lists, notes, files or profile). Import applies a file exported from Nexus Desktop.",
            color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FluentButton({ exporter.launch("nexus-desktop-settings.json") }) { Text("Export…", style = MaterialTheme.typography.bodySmall) }
            FluentButton({ importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) { Text("Import…", style = MaterialTheme.typography.bodySmall) }
        }
        TextButton(onClick = { confirmReset = true }) { Text("Reset settings to defaults", color = Nx.danger) }
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset settings?") },
            text = { Text("Appearance, desktop, taskbar and motion settings go back to defaults. Desktop icons, pinned apps, favourites, wallpaper picture, notes, profile and folders stay.") },
            confirmButton = { TextButton(onClick = { confirmReset = false; cb.reset() }) { Text("Reset") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun AppsPage(s: NexusSettings, env: SettingsEnv, cb: SettingsCallbacks) {
    var q by remember { mutableStateOf("") }
    WorkspaceSettings(
        usageGranted = env.usageGranted, showRecentApps = s.showRecentApps, onShowRecentApps = { v -> cb.update { it.copy(showRecentApps = v) } },
        onRequestUsageAccess = cb.requestUsageAccess, freeformSupported = env.freeformSupported, openAppsInWindow = s.openAppsInWindow,
        onOpenAppsInWindow = { v -> cb.update { it.copy(openAppsInWindow = v) } },
    )
    SettingsSection("Installed apps (" + env.apps.size + ")") {
        Box(Modifier.fillMaxWidth().height(32.dp).clip(FluentCornerSmall).background(Nx.controlFill).border(1.dp, Nx.stroke, FluentCornerSmall).padding(horizontal = 10.dp), contentAlignment = Alignment.CenterStart) {
            if (q.isEmpty()) Text("Search apps", color = Nx.textTertiary, style = MaterialTheme.typography.bodySmall)
            BasicTextField(q, { q = it }, singleLine = true, textStyle = MaterialTheme.typography.bodySmall.copy(color = Nx.text), cursorBrush = SolidColor(Nx.accent), modifier = Modifier.fillMaxWidth())
        }
        val list = remember(env.apps, q) { AppSearch.filter(env.apps, q, label = { it.label }, packageName = { it.packageName }) }
        list.take(200).forEach { a ->
            Row(Modifier.fillMaxWidth().clip(FluentCornerSmall).hoverHighlight(FluentCornerSmall).clickable { cb.appInfo(a) }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(a.icon, null, Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(a.label, color = Nx.text, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                    Text(a.packageName, color = Nx.textTertiary, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("App info", color = Nx.accent, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun AccountsPage(p: LocalProfile, cb: SettingsCallbacks) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) cb.setAvatar(uri) }
    var name by remember(p.name) { mutableStateOf(p.name) }
    SettingsSection("Your info") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(p, 72.dp)
            Spacer(Modifier.width(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FluentButton({ picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Choose a picture", style = MaterialTheme.typography.bodySmall) }
                if (p.avatarPath != null) TextButton(onClick = cb.removeAvatar) { Text("Remove picture") }
            }
        }
        Text("Name", color = Nx.text, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(32.dp).clip(FluentCornerSmall).background(Nx.controlFill).border(1.dp, Nx.stroke, FluentCornerSmall).padding(horizontal = 10.dp), contentAlignment = Alignment.CenterStart) {
                if (name.isEmpty()) Text("Nexus user", color = Nx.textTertiary, style = MaterialTheme.typography.bodySmall)
                BasicTextField(name, { name = it.take(40) }, singleLine = true, textStyle = MaterialTheme.typography.bodySmall.copy(color = Nx.text), cursorBrush = SolidColor(Nx.accent),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Profile name" })
            }
            Spacer(Modifier.width(8.dp))
            FluentButton({ cb.setProfileName(name) }, accent = true, enabled = name != p.name) { Text("Save", style = MaterialTheme.typography.bodySmall) }
        }
        Text("This is a local Nexus profile shown in Start. It isn't a Microsoft, Google or device account and never leaves this device.",
            color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun AccessibilityPage(s: NexusSettings, cb: SettingsCallbacks) {
    SettingsSection("Nexus") {
        SettingSwitch("Animation effects", "Turn off to remove motion in Nexus (Start, windows, taskbar)", s.animations) { v -> cb.update { it.copy(animations = v) } }
        SettingSwitch("Show icon labels", null, s.showIconLabels) { v -> cb.update { it.copy(showIconLabels = v) } }
        Choice("Icon size", IconSize.entries, s.iconSize, { it.label }) { v -> cb.update { it.copy(iconSize = v) } }
        Choice("Theme", ThemeMode.entries, s.themeMode, { it.label }) { v -> cb.update { it.copy(themeMode = v) } }
        LinkRow("Keyboard shortcuts", "Nexus window") { cb.openShortcuts() }
    }
    SettingsSection("System") {
        Text("Text size, TalkBack, magnification and contrast are Android settings; Nexus follows them.", color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun PrivacyPage(env: SettingsEnv, cb: SettingsCallbacks) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { tick++; onPauseOrDispose { } }
    val allFiles = remember(tick) { runCatching { StorageAccess(ctx).hasAllFilesAccess() }.getOrDefault(false) }
    var confirmClear by remember { mutableStateOf(false) }
    SettingsSection("App permissions (all optional)") {
        OptionalAccess.entries.forEach { a ->
            val granted = when (a) {
                OptionalAccess.Usage -> env.usageGranted
                OptionalAccess.AllFiles -> allFiles
                OptionalAccess.Notifications -> env.notificationAccess
                OptionalAccess.WriteSettings -> env.writeSettings
            }
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(a.title, color = Nx.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(if (granted) "Allowed" else "Not allowed", color = if (granted) Nx.accent else Nx.textSecondary, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.width(8.dp))
                    if (!com.nexus.desktop.Edition.lite) FluentButton({
                        when (a) {
                            OptionalAccess.Usage -> cb.requestUsageAccess()
                            OptionalAccess.AllFiles -> cb.requestAllFiles()
                            else -> cb.openLink(a.link)
                        }
                    }) { Text(if (granted) "Manage" else "Allow…", style = MaterialTheme.typography.labelMedium) }
                }
                Text(a.why, color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall)
                Text("Without it: " + a.without, color = Nx.textTertiary, style = MaterialTheme.typography.labelSmall)
                if (com.nexus.desktop.Edition.lite) Text(com.nexus.desktop.Edition.LITE_NOTE, color = Nx.textTertiary, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
    SettingsSection("Nexus history") {
        Text("Start › Recommended lists apps, Nexus windows and files you opened through Nexus. It's stored only on this device; no system history is read.",
            color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall)
        FluentButton({ confirmClear = true }) { Text("Clear history", style = MaterialTheme.typography.bodySmall) }
    }
    if (confirmClear) AlertDialog(
        onDismissRequest = { confirmClear = false },
        title = { Text("Clear Nexus history?") },
        text = { Text("Recommended in Start will be empty until you open something again.") },
        confirmButton = { TextButton(onClick = { confirmClear = false; cb.clearHistory() }) { Text("Clear") } },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } },
    )
}

@Composable
private fun AnimeThemesPage(s: NexusSettings, env: SettingsEnv, cb: SettingsCallbacks) {
    val current = s.animeTheme
    val isAnime = current != com.nexus.desktop.domain.themes.ThemeIds.FLUENT
    Text("Nexus Anime Worlds: complete looks for the whole desktop (wallpapers, glass panels, taskbar, Start, icons and motion). Switching is instant and remembered.",
        color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall)
    SettingsSection("Themes") {
        com.nexus.desktop.domain.themes.ThemeRegistry.all.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { slot -> ThemeCard(slot, slot.id == current, Modifier.weight(1f)) { cb.update { it.copy(animeTheme = slot.id) } } }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    if (isAnime) {
        SettingsSection("Wallpaper") {
            ThemeWallpaperGridHost(current, env.themeWallpapers[current], { cb.setThemeArt(current, it) }, { cb.setThemeImage(current, it) })
        }
        FluentButton({ cb.update { it.copy(animeTheme = com.nexus.desktop.domain.themes.ThemeIds.FLUENT) } }) {
            Text("Switch back to standard Nexus", style = MaterialTheme.typography.bodySmall)
        }
    }
    SettingsSection("About anime themes") {
        Text(com.nexus.desktop.domain.themes.ThemeRegistry.FAN_MADE_NOTE, color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall)
        Text("Your standard wallpaper, accent colour and light/dark choice are kept and come back when you switch to standard Nexus.",
            color = Nx.textTertiary, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ThemeWallpaperGridHost(themeId: String, current: com.nexus.desktop.domain.WallpaperChoice?, onArt: (Int) -> Unit, onImage: (Uri) -> Unit) =
    com.nexus.desktop.ui.ThemeWallpaperGrid(themeId, current, onArt, onImage)

@Composable
private fun ThemeCard(slot: com.nexus.desktop.domain.themes.ThemeSlot, selected: Boolean, modifier: Modifier, onUse: () -> Unit) {
    val available = slot.availability == com.nexus.desktop.domain.themes.ThemeAvailability.Available
    val shape = FluentCorner
    Column(
        modifier.clip(shape).background(Nx.card).border(if (selected) 2.dp else 1.dp, if (selected) Nx.accent else Nx.stroke, shape)
            .then(if (available && !selected) Modifier.clickable(onClick = onUse) else Modifier)
            .semantics(mergeDescendants = true) { contentDescription = slot.title + if (!available) ", coming soon" else if (selected) ", in use" else "" },
    ) {
        Box(Modifier.fillMaxWidth().height(92.dp)) {
            when {
                slot.id == com.nexus.desktop.domain.themes.ThemeIds.FLUENT -> com.nexus.desktop.ui.PresetArt(com.nexus.desktop.domain.WallpaperPresets.FIRST_ART, Modifier.fillMaxSize())
                available -> com.nexus.desktop.ui.ThemeArtLayer(slot.id, 1, Modifier.fillMaxSize())
                else -> Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF15171C), Color(0xFF23262E)))), contentAlignment = Alignment.Center) {
                    FIcon(FluentIcons.LockClosed, null, size = 22.dp, tint = Color.White.copy(alpha = 0.55f))
                }
            }
            if (!available) Text("COMING SOON", color = Color.White, style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).clip(FluentCornerSmall).background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 6.dp, vertical = 2.dp))
            if (selected) Box(Modifier.align(Alignment.TopStart).padding(6.dp).size(22.dp).clip(CircleShape).background(Nx.accent), contentAlignment = Alignment.Center) {
                FIcon(FluentIcons.Checkmark, null, size = 14.dp, tint = Nx.onAccent)
            }
        }
        Column(Modifier.padding(10.dp)) {
            Text(slot.title, color = if (available) Nx.text else Nx.textSecondary, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(slot.tagline, color = Nx.textTertiary, style = MaterialTheme.typography.labelSmall, maxLines = 2)
            Spacer(Modifier.height(6.dp))
            when {
                selected -> Text("In use", color = Nx.accent, style = MaterialTheme.typography.labelMedium)
                available -> Text("Use theme", color = Nx.accent, style = MaterialTheme.typography.labelMedium)
                else -> Text("Not available yet", color = Nx.textTertiary, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun AboutPage(cb: SettingsCallbacks) {
    var tick by remember { mutableIntStateOf(0) }
    val info = remember(tick) { cb.deviceInfo() }
    SettingsSection("Device specifications") {
        info.rows.forEach { (k, v) -> InfoRow(k, v) }
        TextButton(onClick = { tick++ }) { Text("Refresh") }
    }
    SettingsSection("Nexus Desktop") {
        Text("An original, Windows 11-inspired launcher for Android. Not affiliated with Microsoft. Uses the Selawik font (SIL OFL 1.1) and Fluent UI System Icons (MIT); the Start glyph and wallpapers are original.",
            color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall)
        Text(com.nexus.desktop.domain.themes.ThemeRegistry.FAN_MADE_NOTE, color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall)
        Text("Edition: " + com.nexus.desktop.Edition.name + " · version " + com.nexus.desktop.BuildConfig.VERSION_NAME, color = Nx.textTertiary, style = MaterialTheme.typography.labelSmall)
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
            Text(title, color = if (enabled) Nx.text else Nx.textTertiary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(valueLabel, color = Nx.textSecondary, style = MaterialTheme.typography.labelMedium)
        }
        Slider(value = value.coerceIn(range), onValueChange = onChange, valueRange = range, enabled = enabled,
            colors = SliderDefaults.colors(thumbColor = Nx.accent, activeTrackColor = Nx.accent))
    }
}

/** Segmented single choice. */
@Composable
private fun <T> Choice(title: String, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Column {
        Text(title, color = Nx.text, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()).clip(FluentCornerSmall).background(Nx.controlFill).border(1.dp, Nx.stroke, FluentCornerSmall).padding(3.dp)) {
            options.forEach { o ->
                val sel = o == selected
                Text(label(o), color = if (sel) Nx.onAccent else Nx.text, style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.clip(FluentCornerSmall).background(if (sel) Nx.accent else Color.Transparent)
                        .clickable { onSelect(o) }.padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }
    }
}
