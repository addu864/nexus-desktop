package com.nexus.desktop.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.desktop.data.DeviceInfo
import com.nexus.desktop.ui.theme.Accent
import kotlinx.coroutines.delay

private val Dim: Color @Composable get() = com.nexus.desktop.ui.theme.Nx.textSecondary

/** Notes: one plain-text scratchpad, saved on the device as you type. */
@Composable
fun NotesApp(saved: String?, onSave: (String) -> Unit) {
    if (saved == null) { Text("Loading…", color = Dim, modifier = Modifier.padding(12.dp)); return }
    var text by rememberSaveable { mutableStateOf(saved) }
    LaunchedEffect(text) {
        if (text != saved) { delay(400); onSave(text) }
    }
    BasicTextField(
        value = text,
        onValueChange = { text = it },
        textStyle = TextStyle(color = com.nexus.desktop.ui.theme.Nx.text, fontSize = 14.sp, lineHeight = 20.sp),
        cursorBrush = SolidColor(Accent),
        modifier = Modifier.fillMaxSize().padding(12.dp),
        decorationBox = { inner ->
            if (text.isEmpty()) Text("Type a note. It's saved on this device only.", color = com.nexus.desktop.ui.theme.Nx.textTertiary, fontSize = 14.sp)
            inner()
        },
    )
}

/** System info: read-only facts about this device. */
@Composable
fun SystemInfoApp(load: () -> DeviceInfo) {
    var refresh by remember { mutableIntStateOf(0) }
    val info = remember(refresh) { load() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        info.rows.forEach { (k, v) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Text(k, color = Dim, fontSize = 13.sp, modifier = Modifier.width(130.dp))
                Text(v, color = com.nexus.desktop.ui.theme.Nx.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { refresh++ }) { Text("Refresh") }
    }
}

/** Section header + card used by the Settings window. */
@Composable
fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Text(title, color = com.nexus.desktop.ui.theme.Nx.text, style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 6.dp))
    Column(
        Modifier.fillMaxWidth().background(com.nexus.desktop.ui.theme.Nx.card, RoundedCornerShape(8.dp)).border(1.dp, com.nexus.desktop.ui.theme.Nx.stroke, RoundedCornerShape(8.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { content() }
}

@Composable
fun SettingSwitch(title: String, detail: String?, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = if (enabled) com.nexus.desktop.ui.theme.Nx.text else Dim, fontSize = 14.sp)
            if (detail != null) Text(detail, color = Dim, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

/** Running apps and windows settings, with the Usage access explanation. */
@Composable
fun WorkspaceSettings(
    usageGranted: Boolean,
    showRecentApps: Boolean,
    onShowRecentApps: (Boolean) -> Unit,
    onRequestUsageAccess: () -> Unit,
    freeformSupported: Boolean,
    openAppsInWindow: Boolean,
    onOpenAppsInWindow: (Boolean) -> Unit,
) {
    SettingsSection("Running apps in the taskbar") {
        Text(
            "Android doesn't tell launchers which apps are running. Without extra access, the taskbar only marks apps you " +
                "opened from Nexus this session. With Usage access, it can also show apps you used in the last hour. " +
                "That data stays on this device and isn't saved.",
            color = Dim, fontSize = 12.sp, lineHeight = 16.sp,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (usageGranted) "Usage access: granted" else "Usage access: not granted",
                color = com.nexus.desktop.ui.theme.Nx.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            if (!com.nexus.desktop.Edition.lite) OutlinedButton(onClick = onRequestUsageAccess) { Text(if (usageGranted) "Manage" else "Grant") }
        }
        SettingSwitch("Show recently used apps", if (usageGranted) null else "Needs Usage access", showRecentApps && usageGranted,
            enabled = usageGranted, onChange = onShowRecentApps)
    }
    SettingsSection("Windows") {
        Text(
            "Nexus windows (Files, Notes, System info, Settings) are panels inside Nexus Desktop. Other apps can't be put " +
                "inside them. Android can open real apps in their own floating windows only when the device supports " +
                "freeform windows.",
            color = Dim, fontSize = 12.sp, lineHeight = 16.sp,
        )
        Text(if (freeformSupported) "Freeform windows: supported on this device" else "Freeform windows: not available. Apps open full screen.",
            color = com.nexus.desktop.ui.theme.Nx.text, fontSize = 14.sp)
        if (!freeformSupported) {
            Text("On some devices you can turn on Developer options → \"Enable freeform windows\" (or \"Force activities to be resizable\"), then reboot.",
                color = Dim, fontSize = 12.sp, lineHeight = 16.sp)
        }
        SettingSwitch("Open apps in a window by default", if (freeformSupported) "\"Open in window\" is always in app menus" else "Needs freeform window support",
            openAppsInWindow && freeformSupported, enabled = freeformSupported, onChange = onOpenAppsInWindow)
    }
}

/** Keyboard, mouse and touch shortcuts, from the same table the key handler uses. */
@Composable
fun ShortcutsApp() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 4.dp)) {
        com.nexus.desktop.domain.Shortcuts.help.forEach { (group, rows) ->
            SettingsSection(group) {
                rows.forEach { h ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(h.keys, color = Accent, fontSize = 12.sp, modifier = Modifier.width(150.dp))
                        Text(h.description, color = com.nexus.desktop.ui.theme.Nx.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        Text("Meta is the Windows / Command / Search key on most keyboards. Some devices reserve Meta shortcuts for the system.",
            color = Dim, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(vertical = 12.dp))
    }
}
