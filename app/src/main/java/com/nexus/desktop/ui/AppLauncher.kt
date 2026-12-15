package com.nexus.desktop.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexus.desktop.data.AppEntry
import com.nexus.desktop.ui.theme.PanelColor

/** Start menu: searchable alphabetical list of launchable apps. */
@Composable
fun AppLauncher(
    apps: List<AppEntry>,
    loaded: Boolean,
    pinned: List<String>,
    actions: AppActions,
    onWallpaper: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim()
        if (q.isEmpty()) apps else apps.filter { it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true) }
    }
    Surface(
        modifier.widthIn(max = 420.dp).fillMaxWidth().heightIn(max = 560.dp),
        shape = RoundedCornerShape(16.dp),
        color = PanelColor,
        shadowElevation = 12.dp,
    ) {
        Column(Modifier.padding(12.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search apps") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.size(8.dp))
            when {
                !loaded -> Hint("Loading apps…")
                filtered.isEmpty() -> Hint(if (apps.isEmpty()) "No launchable apps found" else "No apps match \"$query\"")
            }
            LazyColumn(Modifier.weight(1f, fill = false)) {
                items(filtered, key = { it.component }) { app ->
                    LauncherRow(app, isPinned = app.component in pinned, actions = actions)
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 6.dp), color = Color.White.copy(alpha = 0.12f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onWallpaper) { Text("Wallpaper…") }
                Spacer(Modifier.weight(1f))
                Text(apps.size.toString() + " apps", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
            }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(12.dp))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LauncherRow(app: AppEntry, isPinned: Boolean, actions: AppActions) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth()
                .combinedClickable(onClick = { actions.launch(app) }, onLongClick = { menuOpen = true })
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(app.icon, contentDescription = null, modifier = Modifier.size(36.dp))
            Spacer(Modifier.width(12.dp))
            Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color.White)
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(text = { Text("Add to desktop") }, onClick = { menuOpen = false; actions.addToDesktop(app) })
            DropdownMenuItem(
                text = { Text(if (isPinned) "Unpin from taskbar" else "Pin to taskbar") },
                onClick = { menuOpen = false; if (isPinned) actions.unpin(app) else actions.pin(app) },
            )
            DropdownMenuItem(text = { Text("App info") }, onClick = { menuOpen = false; actions.appInfo(app) })
        }
    }
}
