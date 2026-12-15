package com.nexus.desktop.ui

import com.nexus.desktop.domain.LayoutClass
import com.nexus.desktop.domain.LayoutRules
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.background
import android.content.res.Configuration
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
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
import com.nexus.desktop.domain.AppSearch
import com.nexus.desktop.domain.WindowKind
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import com.nexus.desktop.ui.theme.Accent
import com.nexus.desktop.ui.theme.PanelColor

/** Favourites-related callbacks for the start menu. */
class FavouriteActions(
    val add: (AppEntry) -> Unit,
    val remove: (AppEntry) -> Unit,
    val move: (AppEntry, Int) -> Unit,
)

/** Start menu: favourites (ordered, persisted) on top, then a searchable alphabetical list. */
@Composable
fun AppLauncher(
    apps: List<AppEntry>,
    loaded: Boolean,
    pinned: List<String>,
    favourites: List<AppEntry>,
    favouriteActions: FavouriteActions,
    actions: AppActions,
    onWallpaper: () -> Unit,
    onOpenNexusApp: (WindowKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(apps, query) {
        AppSearch.filter(apps, query, label = { it.label }, packageName = { it.packageName })
    }
    val favSet = remember(favourites) { favourites.map { it.component }.toSet() }
    val showFavourites = query.isBlank() && favourites.isNotEmpty()
    val nexusApps = remember(query) { WindowKind.entries.filter { query.isBlank() || it.title.contains(query.trim(), ignoreCase = true) } }
    // Flat row list (headers + entries) so keyboard selection can scroll to a row.
    val rows = remember(nexusApps, showFavourites, favourites, filtered) {
        buildList {
            if (nexusApps.isNotEmpty()) { add(StartRow.Header("Nexus apps · open in a Nexus window")); nexusApps.forEach { add(StartRow.Nexus(it)) } }
            if (showFavourites) {
                add(StartRow.Header("Favourites"))
                favourites.forEachIndexed { i, a -> add(StartRow.App(a, favouriteSection = true, first = i == 0, last = i == favourites.lastIndex)) }
                add(StartRow.Header("All apps"))
            }
            filtered.forEach { add(StartRow.App(it, favouriteSection = false, first = false, last = false)) }
        }
    }
    val selectable = remember(rows) { rows.indices.filter { rows[it] !is StartRow.Header } }
    var sel by remember { mutableIntStateOf(-1) }
    LaunchedEffect(query) { sel = if (query.isBlank()) -1 else 0 }
    val listState = rememberLazyListState()
    LaunchedEffect(sel, selectable) { selectable.getOrNull(sel)?.let { listState.animateScrollToItem((it - 1).coerceAtLeast(0)) } }
    fun activate(row: StartRow?) {
        when (row) {
            is StartRow.Nexus -> onOpenNexusApp(row.kind)
            is StartRow.App -> actions.launch(row.app)
            else -> {}
        }
    }
    val focus = remember { FocusRequester() }
    val hasKeyboard = LocalConfiguration.current.keyboard == Configuration.KEYBOARD_QWERTY
    LaunchedEffect(hasKeyboard) { if (hasKeyboard) runCatching { focus.requestFocus() } }
    Surface(
        modifier.widthIn(max = LayoutRules.startMenuMaxWidth(LayoutClass.of(LocalConfiguration.current.screenWidthDp)).dp).fillMaxWidth()
            .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.75f).dp.coerceAtMost(600.dp)),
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
                modifier = Modifier.fillMaxWidth().focusRequester(focus).onPreviewKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown || selectable.isEmpty()) return@onPreviewKeyEvent false
                    when (e.key) {
                        Key.DirectionDown -> { sel = (sel + 1).coerceAtMost(selectable.lastIndex); true }
                        Key.DirectionUp -> { sel = (sel - 1).coerceAtLeast(0); true }
                        Key.Enter, Key.NumPadEnter -> { activate(rows.getOrNull(selectable.getOrElse(sel.coerceAtLeast(0)) { -1 })); true }
                        else -> false
                    }
                },
            )
            Spacer(Modifier.size(8.dp))
            when {
                !loaded -> Hint("Loading apps…")
                filtered.isEmpty() && nexusApps.isEmpty() -> Hint(if (apps.isEmpty()) "No launchable apps found" else "No apps match \"$query\"")
            }
            val selectedRow = selectable.getOrNull(sel) ?: -1
            LazyColumn(Modifier.weight(1f, fill = false), state = listState) {
                itemsIndexed(rows, key = { _, r -> r.key }) { i, row ->
                    val highlighted = i == selectedRow
                    when (row) {
                        is StartRow.Header -> SectionHeader(row.text)
                        is StartRow.Nexus -> NexusAppRow(row.kind, highlighted) { onOpenNexusApp(row.kind) }
                        is StartRow.App -> LauncherRow(
                            row.app, isPinned = row.app.component in pinned, isFavourite = row.favouriteSection || row.app.component in favSet,
                            actions = actions, favouriteActions = favouriteActions, highlighted = highlighted,
                            canMoveUp = if (row.favouriteSection) !row.first else null,
                            canMoveDown = if (row.favouriteSection) !row.last else null,
                        )
                    }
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

private sealed interface StartRow {
    val key: String
    data class Header(val text: String) : StartRow { override val key get() = "h_" + text }
    data class Nexus(val kind: WindowKind) : StartRow { override val key get() = "nx_" + kind.name }
    data class App(val app: AppEntry, val favouriteSection: Boolean, val first: Boolean, val last: Boolean) : StartRow {
        override val key get() = (if (favouriteSection) "fav_" else "") + app.component
    }
}

@Composable
private fun NexusAppRow(kind: WindowKind, highlighted: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(if (highlighted) Accent.copy(alpha = 0.15f) else Color.Transparent, RoundedCornerShape(10.dp))
            .hoverHighlight().clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)).border(1.dp, Accent.copy(alpha = 0.7f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center) {
            Text(kind.title.take(1), color = Accent)
        }
        Spacer(Modifier.width(12.dp))
        Text(kind.title, color = Color.White)
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f),
        modifier = Modifier.padding(start = 8.dp, top = 10.dp, bottom = 4.dp))
}

@Composable
private fun Hint(text: String) {
    Text(text, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(12.dp))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LauncherRow(
    app: AppEntry,
    isPinned: Boolean,
    isFavourite: Boolean,
    actions: AppActions,
    favouriteActions: FavouriteActions,
    highlighted: Boolean = false,
    canMoveUp: Boolean? = null,
    canMoveDown: Boolean? = null,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth()
                .background(if (highlighted) Accent.copy(alpha = 0.15f) else Color.Transparent, RoundedCornerShape(10.dp))
                .hoverHighlight()
                .onSecondaryClick { menuOpen = true }
                .combinedClickable(onClick = { actions.launch(app) }, onLongClick = { menuOpen = true })
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(app.icon, contentDescription = null, modifier = Modifier.size(36.dp))
            Spacer(Modifier.width(12.dp))
            Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color.White, modifier = Modifier.weight(1f))
            if (isFavourite && canMoveUp == null) {
                Icon(Icons.Filled.Star, contentDescription = "Favourite", tint = Accent.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
            }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            actions.openInWindow?.let { open -> DropdownMenuItem(text = { Text("Open in window") }, onClick = { menuOpen = false; open(app) }) }
            if (canMoveUp == true) DropdownMenuItem(text = { Text("Move up") }, onClick = { menuOpen = false; favouriteActions.move(app, -1) })
            if (canMoveDown == true) DropdownMenuItem(text = { Text("Move down") }, onClick = { menuOpen = false; favouriteActions.move(app, 1) })
            DropdownMenuItem(
                text = { Text(if (isFavourite) "Remove from favourites" else "Add to favourites") },
                onClick = { menuOpen = false; if (isFavourite) favouriteActions.remove(app) else favouriteActions.add(app) },
            )
            DropdownMenuItem(text = { Text("Add to desktop") }, onClick = { menuOpen = false; actions.addToDesktop(app) })
            DropdownMenuItem(
                text = { Text(if (isPinned) "Unpin from taskbar" else "Pin to taskbar") },
                onClick = { menuOpen = false; if (isPinned) actions.unpin(app) else actions.pin(app) },
            )
            DropdownMenuItem(text = { Text("App info") }, onClick = { menuOpen = false; actions.appInfo(app) })
        }
    }
}
