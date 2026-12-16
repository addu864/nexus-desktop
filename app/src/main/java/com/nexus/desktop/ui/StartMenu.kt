package com.nexus.desktop.ui

import androidx.compose.foundation.border
import android.content.res.Configuration
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nexus.desktop.data.AppEntry
import com.nexus.desktop.data.LocalProfile
import com.nexus.desktop.domain.AppSearch
import com.nexus.desktop.domain.History
import com.nexus.desktop.domain.Paging
import com.nexus.desktop.domain.RecentItem
import com.nexus.desktop.domain.RecentKind
import com.nexus.desktop.domain.SettingsHit
import com.nexus.desktop.domain.SettingsPage
import com.nexus.desktop.domain.SettingsSearch
import com.nexus.desktop.domain.WindowKind
import com.nexus.desktop.ui.theme.FluentIcons
import com.nexus.desktop.ui.theme.Nx
import com.nexus.desktop.ui.theme.PanelColor
import kotlinx.coroutines.launch
import java.io.File

/** Favourites-related callbacks for the start menu (favourites are Start's pinned apps). */
class FavouriteActions(
    val add: (AppEntry) -> Unit,
    val remove: (AppEntry) -> Unit,
    val move: (AppEntry, Int) -> Unit,
)

class StartCallbacks(
    val openNexusApp: (WindowKind) -> Unit,
    val openSettingsPage: (SettingsPage) -> Unit,
    val openRecent: (RecentItem) -> Unit,
    val removeRecent: (RecentItem) -> Unit,
    val restartNexus: () -> Unit,
    val chooseHomeApp: () -> Unit,
    val powerSettings: () -> Unit,
)

/** Built-in Nexus apps shown first in Start's pinned grid. */
val NexusPinned = listOf(WindowKind.Files, WindowKind.Settings, WindowKind.Notes, WindowKind.SystemInfo, WindowKind.Shortcuts)

fun nexusMatches(kind: WindowKind, q: String): Boolean =
    q.isBlank() || kind.title.contains(q.trim(), true) || kind.name.contains(q.trim(), true)

/** One flat search result (keyboard-selectable). */
private sealed interface Hit {
    val key: String
    data class App(val app: AppEntry) : Hit { override val key get() = "a_" + app.component }
    data class Nexus(val kind: WindowKind) : Hit { override val key get() = "n_" + kind.name }
    data class Setting(val hit: SettingsHit) : Hit { override val key get() = "s_" + hit.label }
    data class Recent(val item: RecentItem) : Hit { override val key get() = "r_" + item.id }
}

@Composable
fun StartMenu(
    apps: List<AppEntry>,
    loaded: Boolean,
    pinned: List<String>,
    favourites: List<AppEntry>,
    favouriteActions: FavouriteActions,
    actions: AppActions,
    recent: List<RecentItem>,
    profile: LocalProfile,
    focusSearch: Int,
    cb: StartCallbacks,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var allApps by rememberSaveable { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val config = LocalConfiguration.current
    val hasKeyboard = config.keyboard == Configuration.KEYBOARD_QWERTY
    LaunchedEffect(focusSearch, hasKeyboard) { if (focusSearch > 0 || hasKeyboard) runCatching { focus.requestFocus() } }
    val byComponent = remember(apps) { apps.associateBy { it.component } }
    val w = minOf(config.screenWidthDp - 24, 660).dp
    val h = minOf((config.screenHeightDp * 0.86f).toInt() - 40, 720).coerceAtLeast(320).dp

    val hits: List<Hit> = remember(query, apps, recent) {
        if (query.isBlank()) emptyList() else buildList {
            val q = query.trim()
            AppSearch.filter(apps, q, label = { it.label }, packageName = { it.packageName }).take(8).forEach { add(Hit.App(it)) }
            WindowKind.entries.filter { nexusMatches(it, q) }.forEach { add(Hit.Nexus(it)) }
            SettingsSearch.find(q).forEach { add(Hit.Setting(it)) }
            recent.filter { it.kind == RecentKind.File && it.title.contains(q, true) }.take(5).forEach { add(Hit.Recent(it)) }
        }
    }
    var sel by remember { mutableIntStateOf(0) }
    LaunchedEffect(query) { sel = 0 }
    fun activate(hit: Hit?) {
        when (hit) {
            is Hit.App -> actions.launch(hit.app)
            is Hit.Nexus -> cb.openNexusApp(hit.kind)
            is Hit.Setting -> cb.openSettingsPage(hit.hit.page)
            is Hit.Recent -> cb.openRecent(hit.item)
            null -> {}
        }
    }

    val spec = com.nexus.desktop.ui.themes.LocalThemeSpec.current
    AcrylicSurface(modifier.width(w).height(h), shape = spec.shapes.large, tint = PanelColor) {
        spec.chrome.startHeader?.let { Box(Modifier.fillMaxWidth().height(120.dp).background(it)) }
        spec.chrome.panelMotif?.let { motif ->
            val motifColor = Nx.accent.copy(alpha = 0.10f)
            androidx.compose.foundation.Canvas(Modifier.align(Alignment.TopEnd).size(150.dp)) { motif(motifColor) }
        }
        Column(Modifier.fillMaxSize()) {
            TextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search apps, settings and files", color = Nx.textSecondary) },
                leadingIcon = { FIcon(spec.icons.search() ?: FluentIcons.Search, null, size = 16.dp, tint = if (spec.chrome.searchBorder != null) Nx.accent else Nx.text) },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Nx.controlFill, unfocusedContainerColor = Nx.controlFill,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = Nx.text, unfocusedTextColor = Nx.text, cursorColor = Nx.accent,
                ),
                textStyle = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth().padding(start = 28.dp, end = 28.dp, top = 24.dp, bottom = 12.dp).height(48.dp)
                    .then(spec.chrome.searchBorder?.let { Modifier.border(1.dp, it, RoundedCornerShape(20.dp)) } ?: Modifier)
                    .focusRequester(focus)
                    .onPreviewKeyEvent { e ->
                        if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (e.key) {
                            Key.DirectionDown -> { if (hits.isNotEmpty()) sel = (sel + 1).coerceAtMost(hits.lastIndex); hits.isNotEmpty() }
                            Key.DirectionUp -> { if (hits.isNotEmpty()) sel = (sel - 1).coerceAtLeast(0); hits.isNotEmpty() }
                            Key.Enter, Key.NumPadEnter -> { activate(hits.getOrNull(sel)); true }
                            Key.Escape -> if (query.isNotEmpty()) { query = ""; true } else false
                            else -> false
                        }
                    },
            )
            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 28.dp)) {
                when {
                    query.isNotBlank() -> SearchResults(hits, sel, byComponent, actions, favouriteActions, pinned, favourites, ::activate)
                    allApps -> AllAppsList(apps, loaded, pinned, favourites, actions, favouriteActions) { allApps = false }
                    else -> Home(favourites, byComponent, recent, actions, favouriteActions, pinned, cb) { allApps = true }
                }
            }
            HorizontalDivider(color = Nx.divider)
            Row(
                Modifier.fillMaxWidth().background(Nx.subtlePressed).padding(horizontal = 40.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SubtleButton({ cb.openSettingsPage(SettingsPage.Accounts) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(profile, 32.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(profile.displayName, color = Nx.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.weight(1f))
                PowerButton(cb)
            }
        }
    }
}

@Composable
private fun PowerButton(cb: StartCallbacks) {
    var open by remember { mutableStateOf(false) }
    Box {
        SubtleButton({ open = true }, contentPadding = PaddingValues(10.dp)) { FIcon(FluentIcons.Power, "Power", size = 18.dp) }
        NxDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("Restart Nexus") }, leadingIcon = { FIcon(FluentIcons.Refresh, null, size = 16.dp) }, onClick = { open = false; cb.restartNexus() })
            DropdownMenuItem(text = { Text("Exit to home app chooser") }, leadingIcon = { FIcon(FluentIcons.ArrowExit, null, size = 16.dp) }, onClick = { open = false; cb.chooseHomeApp() })
            DropdownMenuItem(text = { Text("System power & battery settings") }, leadingIcon = { FIcon(FluentIcons.Power, null, size = 16.dp) }, onClick = { open = false; cb.powerSettings() })
        }
    }
}

@Composable
fun Avatar(profile: LocalProfile, size: Dp) {
    Box(Modifier.size(size).clip(CircleShape).background(Nx.accent), contentAlignment = Alignment.Center) {
        if (profile.avatarPath != null) {
            AsyncImage(model = File(profile.avatarPath), contentDescription = "Profile picture", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else if (profile.name.isBlank()) {
            FIcon(FluentIcons.Person, null, size = size * 0.55f, tint = Nx.onAccent)
        } else {
            Text(profile.initial, color = Nx.onAccent, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun Header(text: String, action: String? = null, actionIcon: ImageVector? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = Nx.text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).padding(start = 4.dp))
        if (action != null && onAction != null) {
            Box(Modifier.clip(FluentCornerSmall).background(Nx.controlFill)) {
                SubtleButton(onAction, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(action, color = Nx.text, style = MaterialTheme.typography.labelMedium)
                        if (actionIcon != null) { Spacer(Modifier.width(6.dp)); FIcon(actionIcon, null, size = 12.dp) }
                    }
                }
            }
        }
    }
}

private sealed interface Tile {
    data class Nexus(val kind: WindowKind) : Tile
    data class App(val app: AppEntry, val index: Int, val count: Int) : Tile
}

@Composable
private fun Home(
    favourites: List<AppEntry>,
    byComponent: Map<String, AppEntry>,
    recent: List<RecentItem>,
    actions: AppActions,
    favouriteActions: FavouriteActions,
    pinned: List<String>,
    cb: StartCallbacks,
    onAllApps: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Header("Pinned", "All apps", FluentIcons.ChevronRight, onAllApps)
        val tiles = remember(favourites) {
            NexusPinned.map { Tile.Nexus(it) } + favourites.mapIndexed { i, a -> Tile.App(a, i, favourites.size) }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cols = Paging.columns(maxWidth.value, 96f)
            val rows = 3
            val per = cols * rows
            val pages = Paging.pageCount(tiles.size, per)
            val pager = rememberPagerState { pages }
            val scope = rememberCoroutineScope()
            Column {
                HorizontalPager(pager, Modifier.fillMaxWidth().height((rows * 84).dp), verticalAlignment = Alignment.Top) { p ->
                    Column {
                        Paging.page(tiles, p, per).chunked(cols).forEach { row ->
                            Row(Modifier.fillMaxWidth()) {
                                row.forEach { t ->
                                    Box(Modifier.weight(1f)) {
                                        when (t) {
                                            is Tile.Nexus -> PinnedTile(t.kind.title, { FIcon(themedWindowIcon(t.kind), null, size = 28.dp, tint = Nx.accent) }, { cb.openNexusApp(t.kind) }, null)
                                            is Tile.App -> PinnedTile(t.app.label, { Image(t.app.icon, null, Modifier.size(32.dp)) }, { actions.launch(t.app) }) { close ->
                                                AppMenuItems(t.app, actions, favouriteActions, isPinned = t.app.component in pinned, isFavourite = true,
                                                    canMoveUp = t.index > 0, canMoveDown = t.index < t.count - 1, close = close, horizontal = true)
                                            }
                                        }
                                    }
                                }
                                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
                if (pages > 1) {
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.Center) {
                        repeat(pages) { i ->
                            Box(Modifier.padding(4.dp).size(if (pager.currentPage == i) 8.dp else 6.dp).clip(CircleShape)
                                .background(if (pager.currentPage == i) Nx.text else Nx.textTertiary)
                                .clickable { scope.launch { pager.animateScrollToPage(i) } }
                                .semantics { contentDescription = "Page " + (i + 1) })
                        }
                    }
                }
            }
        }
        if (favourites.isEmpty()) {
            Text("Tip: open All apps, right-click (or long-press) an app and choose \"Pin to Start\".",
                color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(4.dp))
        }
        Spacer(Modifier.height(8.dp))
        Header("Recommended")
        val rec = remember(recent) { History.recommended(recent) }
        if (rec.isEmpty()) {
            Text("Apps and files you open through Nexus show up here. This list stays on this device; clear it in Settings › Privacy & security.",
                color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 4.dp))
        } else {
            val now = System.currentTimeMillis()
            rec.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth()) {
                    pair.forEach { r -> Box(Modifier.weight(1f)) { RecentRow(r, byComponent, now, cb) } }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PinnedTile(label: String, icon: @Composable () -> Unit, onClick: () -> Unit, menu: (@Composable (close: () -> Unit) -> Unit)?) {
    var open by remember { mutableStateOf(false) }
    Box {
        Column(
            Modifier.fillMaxWidth().height(80.dp).clip(FluentCornerSmall).hoverHighlight(FluentCornerSmall)
                .then(if (menu != null) Modifier.onSecondaryClick { open = true } else Modifier)
                .combinedClickable(onClick = onClick, onLongClick = if (menu != null) ({ open = true }) else null)
                .padding(top = 12.dp, start = 4.dp, end = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IconPlate(32.dp) { icon() }
            Spacer(Modifier.height(8.dp))
            Text(label, color = Nx.text, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
        if (menu != null) NxDropdownMenu(expanded = open, onDismissRequest = { open = false }) { menu { open = false } }
    }
}

@Composable
private fun AppMenuItems(
    app: AppEntry,
    actions: AppActions,
    favouriteActions: FavouriteActions,
    isPinned: Boolean,
    isFavourite: Boolean,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    close: () -> Unit,
    horizontal: Boolean = false,
) {
    MenuHeader(app.label, null)
    DropdownMenuItem(text = { Text("Open") }, leadingIcon = { FIcon(FluentIcons.Open, null, size = 16.dp) }, onClick = { close(); actions.launch(app) })
    actions.openInWindow?.let { o -> DropdownMenuItem(text = { Text("Open in window") }, leadingIcon = { FIcon(FluentIcons.Window, null, size = 16.dp) }, onClick = { close(); o(app) }) }
    DropdownMenuItem(
        text = { Text(if (isFavourite) "Unpin from Start" else "Pin to Start") },
        leadingIcon = { FIcon(FluentIcons.Star, null, size = 16.dp) },
        onClick = { close(); if (isFavourite) favouriteActions.remove(app) else favouriteActions.add(app) },
    )
    if (canMoveUp) DropdownMenuItem(text = { Text(if (horizontal) "Move to front" else "Move up") }, onClick = { close(); favouriteActions.move(app, -1) })
    if (canMoveDown) DropdownMenuItem(text = { Text(if (horizontal) "Move back" else "Move down") }, onClick = { close(); favouriteActions.move(app, 1) })
    DropdownMenuItem(
        text = { Text(if (isPinned) "Unpin from taskbar" else "Pin to taskbar") },
        leadingIcon = { FIcon(FluentIcons.Pin, null, size = 16.dp) },
        onClick = { close(); if (isPinned) actions.unpin(app) else actions.pin(app) },
    )
    DropdownMenuItem(text = { Text("Add to desktop") }, leadingIcon = { FIcon(FluentIcons.Desktop, null, size = 16.dp) }, onClick = { close(); actions.addToDesktop(app) })
    DropdownMenuItem(text = { Text("App info") }, leadingIcon = { FIcon(FluentIcons.Info, null, size = 16.dp) }, onClick = { close(); actions.appInfo(app) })
}

@Composable
fun recentIcon(r: RecentItem): ImageVector = when (r.kind) {
    RecentKind.NexusApp -> WindowKind.entries.firstOrNull { it.name == r.id }?.let { themedWindowIcon(it) } ?: FluentIcons.Window
    RecentKind.File -> when (r.title.substringAfterLast('.', "").lowercase()) {
        "png", "jpg", "jpeg", "gif", "webp", "heic", "bmp" -> FluentIcons.Image
        "mp3", "m4a", "ogg", "flac", "wav", "opus" -> FluentIcons.Music
        else -> FluentIcons.Document
    }
    RecentKind.App -> FluentIcons.Apps
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentRow(r: RecentItem, byComponent: Map<String, AppEntry>, now: Long, cb: StartCallbacks) {
    var open by remember { mutableStateOf(false) }
    val app = if (r.kind == RecentKind.App) byComponent[r.id] else null
    val time = History.relative(now, r.time) ?: java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(r.time))
    Box {
        Row(
            Modifier.fillMaxWidth().clip(FluentCornerSmall).hoverHighlight(FluentCornerSmall)
                .onSecondaryClick { open = true }
                .combinedClickable(onClick = { cb.openRecent(r) }, onLongClick = { open = true })
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (app != null) Image(app.icon, null, Modifier.size(28.dp)) else FIcon(recentIcon(r), null, size = 26.dp, tint = Nx.accent)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(r.title, color = Nx.text, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(time, color = Nx.textSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
        NxDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("Open") }, onClick = { open = false; cb.openRecent(r) })
            DropdownMenuItem(text = { Text("Remove from list") }, leadingIcon = { FIcon(FluentIcons.Dismiss, null, size = 16.dp) }, onClick = { open = false; cb.removeRecent(r) })
        }
    }
}

@Composable
private fun AllAppsList(
    apps: List<AppEntry>,
    loaded: Boolean,
    pinned: List<String>,
    favourites: List<AppEntry>,
    actions: AppActions,
    favouriteActions: FavouriteActions,
    onBack: () -> Unit,
) {
    val favSet = remember(favourites) { favourites.map { it.component }.toSet() }
    val rows = remember(apps) {
        buildList<Any> {
            var last: Char? = null
            apps.sortedBy { it.label.lowercase() }.forEach { a ->
                val c = a.label.firstOrNull()?.uppercaseChar()?.let { if (it.isLetter()) it else '#' } ?: '#'
                if (c != last) { add(c); last = c }
                add(a)
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("All apps", color = Nx.text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).padding(start = 4.dp))
            Box(Modifier.clip(FluentCornerSmall).background(Nx.controlFill)) {
                SubtleButton(onBack, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FIcon(FluentIcons.ArrowLeft, null, size = 12.dp); Spacer(Modifier.width(6.dp))
                        Text("Back", color = Nx.text, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        if (!loaded) Text("Loading apps…", color = Nx.textSecondary, modifier = Modifier.padding(8.dp))
        else if (apps.isEmpty()) Text("No launchable apps found", color = Nx.textSecondary, modifier = Modifier.padding(8.dp))
        LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
            itemsIndexed(rows, key = { _, r -> if (r is AppEntry) r.component else "h_$r" }) { _, r ->
                if (r is Char) Text(r.toString(), color = Nx.accent, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 2.dp))
                else if (r is AppEntry) AppRow(r, false, actions, favouriteActions, r.component in pinned, r.component in favSet)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppRow(app: AppEntry, highlighted: Boolean, actions: AppActions, favouriteActions: FavouriteActions, isPinned: Boolean, isFavourite: Boolean, subtitle: String? = null) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth().clip(FluentCornerSmall)
                .background(if (highlighted) Nx.subtle else Color.Transparent)
                .hoverHighlight(FluentCornerSmall)
                .onSecondaryClick { open = true }
                .combinedClickable(onClick = { actions.launch(app) }, onLongClick = { open = true })
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(app.icon, null, Modifier.size(26.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(app.label, color = Nx.text, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) Text(subtitle, color = Nx.textSecondary, style = MaterialTheme.typography.labelSmall)
            }
            if (isFavourite) FIcon(FluentIcons.Star, "Pinned to Start", size = 12.dp, tint = Nx.textTertiary)
        }
        NxDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            AppMenuItems(app, actions, favouriteActions, isPinned, isFavourite, close = { open = false })
        }
    }
}

@Composable
private fun SearchResults(
    hits: List<Hit>,
    sel: Int,
    byComponent: Map<String, AppEntry>,
    actions: AppActions,
    favouriteActions: FavouriteActions,
    pinned: List<String>,
    favourites: List<AppEntry>,
    activate: (Hit?) -> Unit,
) {
    val favSet = remember(favourites) { favourites.map { it.component }.toSet() }
    if (hits.isEmpty()) {
        Text("No results. Nexus searches installed apps, Nexus apps, settings and files you opened through Nexus.",
            color = Nx.textSecondary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(8.dp))
        return
    }
    val listState = rememberLazyListState()
    LaunchedEffect(sel) { if (sel > 2) listState.animateScrollToItem(sel - 2) }
    LazyColumn(Modifier.fillMaxSize(), state = listState) {
        itemsIndexed(hits, key = { _, h -> h.key }) { i, h ->
            val prev = hits.getOrNull(i - 1)
            if (prev == null || prev::class != h::class) {
                val title = when (h) { is Hit.App -> "Apps"; is Hit.Nexus -> "Nexus apps"; is Hit.Setting -> "Nexus settings"; is Hit.Recent -> "Recent files" }
                Text(title, color = Nx.textSecondary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 4.dp))
            }
            val highlighted = i == sel
            when (h) {
                is Hit.App -> AppRow(h.app, highlighted, actions, favouriteActions, h.app.component in pinned, h.app.component in favSet, if (i == 0) "App · best match" else null)
                is Hit.Nexus -> IconRow(themedWindowIcon(h.kind), h.kind.title, "Opens in a Nexus window", highlighted) { activate(h) }
                is Hit.Setting -> IconRow(FluentIcons.Settings, h.hit.label, null, highlighted) { activate(h) }
                is Hit.Recent -> IconRow(recentIcon(h.item), h.item.title, h.item.detail.ifBlank { null }, highlighted) { activate(h) }
            }
        }
    }
}

@Composable
private fun IconRow(icon: ImageVector, title: String, subtitle: String?, highlighted: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(FluentCornerSmall).background(if (highlighted) Nx.subtle else Color.Transparent)
            .hoverHighlight(FluentCornerSmall).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FIcon(icon, null, size = 22.dp, tint = Nx.accent, modifier = Modifier.padding(2.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Nx.text, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, color = Nx.textSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
