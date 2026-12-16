package com.nexus.desktop.ui.files

import com.nexus.desktop.ui.NxDropdownMenu
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexus.desktop.domain.ExplorerRules
import com.nexus.desktop.domain.FileNode
import com.nexus.desktop.domain.FileRules
import com.nexus.desktop.domain.FolderLocation
import com.nexus.desktop.domain.KnownFolder
import com.nexus.desktop.domain.SortKey
import com.nexus.desktop.domain.ViewMode
import com.nexus.desktop.ui.CommandButton
import com.nexus.desktop.ui.FIcon
import com.nexus.desktop.ui.FluentButton
import com.nexus.desktop.ui.FluentCorner
import com.nexus.desktop.ui.FluentCornerSmall
import com.nexus.desktop.ui.SubtleButton
import com.nexus.desktop.ui.hoverHighlight
import com.nexus.desktop.ui.onSecondaryClick
import com.nexus.desktop.ui.theme.FluentIcons
import com.nexus.desktop.ui.theme.Nx
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

/** Which name dialog is open. */
sealed interface NameDialog {
    data object NewFolder : NameDialog
    data object NewTextFile : NameDialog
    data class Rename(val node: FileNode) : NameDialog
}

fun knownIcon(k: KnownFolder): ImageVector = when (k) {
    KnownFolder.Desktop -> FluentIcons.Desktop
    KnownFolder.Downloads -> FluentIcons.Download
    KnownFolder.Documents -> FluentIcons.Document
    KnownFolder.Pictures -> FluentIcons.Image
}

fun fileIcon(n: FileNode): ImageVector = when {
    n.isDir -> FluentIcons.Folder
    ExplorerRules.extension(n) in setOf("png", "jpg", "jpeg", "gif", "webp", "heic", "bmp") -> FluentIcons.Image
    ExplorerRules.extension(n) in setOf("mp3", "m4a", "ogg", "flac", "wav", "opus") -> FluentIcons.Music
    else -> FluentIcons.Document
}

/** File Explorer window content: command bar, address bar, sidebar, folder view, status bar. */
@Composable
fun FilesApp(vm: FileManagerViewModel) {
    val s by vm.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) { vm.refreshHome(); onPauseOrDispose { } }
    LaunchedEffect(s.message) { if (s.message != null) { delay(2500); vm.dismissMessage() } }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri -> if (uri != null) vm.addRoot(uri) }

    BoxWithConstraints(Modifier.fillMaxSize().background(Nx.window)) {
        val narrow = maxWidth < 520.dp
        var sidebar by remember { mutableStateOf(true) }
        Column(Modifier.fillMaxSize()) {
            CommandBar(s, vm, narrow)
            HorizontalDivider(color = Nx.divider)
            AddressBar(s, vm, narrow, onToggleSidebar = { sidebar = !sidebar })
            Row(Modifier.weight(1f).fillMaxWidth()) {
                if (sidebar && !narrow) {
                    Sidebar(s, vm, onAddFolder = { picker.launch(null) }, modifier = Modifier.width(190.dp).fillMaxHeight())
                    VerticalDivider(color = Nx.divider)
                } else if (sidebar && narrow) {
                    Sidebar(s, vm, onAddFolder = { picker.launch(null) }, modifier = Modifier.width(170.dp).fillMaxHeight())
                    VerticalDivider(color = Nx.divider)
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    when {
                        s.notAvailable != null -> NotAvailablePanel(s.notAvailable!!, s, vm) { picker.launch(null) }
                        s.atHome -> FilesHome(s, vm) { picker.launch(null) }
                        s.loading -> Text("Loading…", color = Nx.textSecondary, modifier = Modifier.padding(16.dp))
                        s.visibleEntries.isEmpty() && s.error == null ->
                            Text(if (s.query.isNotBlank()) "No items match \"" + s.query + "\"" else "This folder is empty", color = Nx.textSecondary, modifier = Modifier.padding(16.dp))
                        s.view == ViewMode.Grid -> GridView(s, vm)
                        else -> DetailsView(s, vm, narrow)
                    }
                }
            }
            StatusBar(s, vm)
        }
    }

    s.dialog?.let { d ->
        NameInputDialog(
            title = when (d) { is NameDialog.Rename -> "Rename"; NameDialog.NewFolder -> "New folder"; NameDialog.NewTextFile -> "New text document" },
            initial = when (d) { is NameDialog.Rename -> d.node.name; NameDialog.NewFolder -> "New folder"; NameDialog.NewTextFile -> "New text document.txt" },
            validate = { vm.nameError(it, (d as? NameDialog.Rename)?.node) },
            onConfirm = { name ->
                vm.dismissDialogs()
                when (d) { is NameDialog.Rename -> vm.rename(d.node, name); NameDialog.NewFolder -> vm.createFolder(name); NameDialog.NewTextFile -> vm.createTextFile(name) }
            },
            onDismiss = vm::dismissDialogs,
        )
    }
    s.confirmDelete?.let { nodes ->
        AlertDialog(
            onDismissRequest = vm::dismissDialogs,
            title = { Text("Delete " + if (nodes.size == 1) "\"" + nodes[0].name + "\"?" else nodes.size.toString() + " items?") },
            text = { Text("Android has no Recycle Bin for these files, so this can't be undone. Folders are deleted with everything inside them.") },
            confirmButton = { TextButton(onClick = { vm.dismissDialogs(); vm.delete(nodes) }) { Text("Delete", color = Nx.danger) } },
            dismissButton = { TextButton(onClick = vm::dismissDialogs) { Text("Cancel") } },
        )
    }
}

@Composable
private fun CommandBar(s: FilesUiState, vm: FileManagerViewModel, narrow: Boolean) {
    val inFolder = !s.atHome && s.sourceKey != null && s.notAvailable == null
    val sel = s.selectedNodes
    Row(
        Modifier.fillMaxWidth().background(Nx.windowAlt).horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        var newMenu by remember { mutableStateOf(false) }
        Box {
            CommandButton(FluentIcons.Add, "New", { newMenu = true }, enabled = inFolder)
            NxDropdownMenu(expanded = newMenu, onDismissRequest = { newMenu = false }) {
                DropdownMenuItem(text = { Text("Folder") }, leadingIcon = { FIcon(FluentIcons.Folder, null, size = 16.dp) }, onClick = { newMenu = false; vm.requestNewFolder() })
                DropdownMenuItem(text = { Text("Text document") }, leadingIcon = { FIcon(FluentIcons.Document, null, size = 16.dp) }, onClick = { newMenu = false; vm.requestNewTextFile() })
            }
        }
        Sep()
        CommandButton(FluentIcons.Cut, null, { vm.cut(sel) }, enabled = sel.isNotEmpty(), description = "Cut")
        CommandButton(FluentIcons.Copy, null, { vm.copy(sel) }, enabled = sel.isNotEmpty(), description = "Copy")
        CommandButton(FluentIcons.Paste, null, vm::paste, enabled = inFolder && s.clipboard != null, description = "Paste")
        CommandButton(FluentIcons.Rename, null, vm::renameSelection, enabled = sel.size == 1, description = "Rename")
        CommandButton(FluentIcons.Delete, null, vm::deleteSelection, enabled = sel.isNotEmpty(), description = "Delete")
        Sep()
        var sortMenu by remember { mutableStateOf(false) }
        Box {
            CommandButton(FluentIcons.Sort, if (narrow) null else "Sort", { sortMenu = true }, enabled = inFolder, description = "Sort")
            NxDropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                SortKey.entries.forEach { k ->
                    DropdownMenuItem(text = { Text(k.label) }, leadingIcon = { if (s.sort.key == k) FIcon(FluentIcons.Checkmark, null, size = 14.dp) else Spacer(Modifier.size(14.dp)) },
                        onClick = { sortMenu = false; if (s.sort.key != k) vm.setSort(k) })
                }
                HorizontalDivider(color = Nx.divider)
                DropdownMenuItem(text = { Text("Ascending") }, leadingIcon = { if (!s.sort.descending) FIcon(FluentIcons.Checkmark, null, size = 14.dp) else Spacer(Modifier.size(14.dp)) }, onClick = { sortMenu = false; vm.setDescending(false) })
                DropdownMenuItem(text = { Text("Descending") }, leadingIcon = { if (s.sort.descending) FIcon(FluentIcons.Checkmark, null, size = 14.dp) else Spacer(Modifier.size(14.dp)) }, onClick = { sortMenu = false; vm.setDescending(true) })
            }
        }
        var viewMenu by remember { mutableStateOf(false) }
        Box {
            CommandButton(if (s.view == ViewMode.Grid) FluentIcons.Grid else FluentIcons.List, if (narrow) null else "View", { viewMenu = true }, description = "View")
            NxDropdownMenu(expanded = viewMenu, onDismissRequest = { viewMenu = false }) {
                ViewMode.entries.forEach { m ->
                    DropdownMenuItem(text = { Text(m.label) }, leadingIcon = { FIcon(if (m == ViewMode.Grid) FluentIcons.Grid else FluentIcons.List, null, size = 16.dp) },
                        trailingIcon = { if (s.view == m) FIcon(FluentIcons.Checkmark, null, size = 14.dp) }, onClick = { viewMenu = false; vm.setView(m) })
                }
                HorizontalDivider(color = Nx.divider)
                DropdownMenuItem(text = { Text(if (s.showHidden) "Hide hidden items" else "Show hidden items") }, onClick = { viewMenu = false; vm.toggleHidden() })
            }
        }
        var more by remember { mutableStateOf(false) }
        Box {
            CommandButton(FluentIcons.More, null, { more = true }, description = "More")
            NxDropdownMenu(expanded = more, onDismissRequest = { more = false }) {
                DropdownMenuItem(text = { Text("Select all") }, enabled = inFolder, onClick = { more = false; vm.selectAll() })
                DropdownMenuItem(text = { Text("Select none") }, enabled = sel.isNotEmpty(), onClick = { more = false; vm.clearSelection() })
                DropdownMenuItem(text = { Text("Open") }, enabled = sel.size == 1, onClick = { more = false; vm.openSelection() })
            }
        }
    }
}

@Composable
private fun Sep() = Box(Modifier.padding(horizontal = 4.dp).size(width = 1.dp, height = 20.dp).background(Nx.divider))

@Composable
private fun AddressBar(s: FilesUiState, vm: FileManagerViewModel, narrow: Boolean, onToggleSidebar: () -> Unit) {
    var editing by remember(s.crumbs) { mutableStateOf(false) }
    var text by remember(s.crumbs) { mutableStateOf(s.currentDir ?: "") }
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (narrow) SubtleButton(onToggleSidebar, contentPadding = PaddingValues(7.dp)) { FIcon(FluentIcons.List, "Toggle navigation pane", size = 16.dp) }
        SubtleButton(vm::up, enabled = !s.atHome, contentPadding = PaddingValues(7.dp)) { FIcon(FluentIcons.ArrowUp, "Up", size = 16.dp) }
        SubtleButton(vm::reload, contentPadding = PaddingValues(7.dp)) { FIcon(FluentIcons.Refresh, "Refresh", size = 16.dp) }
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier.weight(1f).height(32.dp).clip(FluentCornerSmall).background(Nx.controlFill).border(1.dp, if (editing) Nx.accent else Nx.stroke, FluentCornerSmall)
                .semantics { contentDescription = "Address bar" },
            contentAlignment = Alignment.CenterStart,
        ) {
            if (editing && s.addressEditable) {
                BasicTextField(
                    value = text, onValueChange = { text = it }, singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = Nx.text), cursorBrush = SolidColor(Nx.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { editing = false; vm.goToAddress(text) }),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                )
            } else {
                Row(
                    Modifier.fillMaxSize().horizontalScroll(rememberScrollState())
                        .pointerInput(s.addressEditable) { detectTapGestures { if (s.addressEditable) editing = true } }
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val parts: List<Pair<String, () -> Unit>> = when {
                        s.atHome -> listOf("Home" to vm::goHome)
                        s.notAvailable != null -> listOf("Home" to vm::goHome, (s.activeKnown?.title ?: "") to {})
                        else -> listOf<Pair<String, () -> Unit>>("Home" to vm::goHome) + s.crumbs.mapIndexed { i, c -> c.name to { vm.goToCrumb(i) } }
                    }
                    FIcon(s.activeKnown?.let { knownIcon(it) } ?: if (s.atHome) FluentIcons.Home else FluentIcons.Folder, null, size = 14.dp, tint = Nx.accent)
                    parts.forEachIndexed { i, (name, go) ->
                        FIcon(FluentIcons.ChevronRight, null, size = 10.dp, tint = Nx.textTertiary, modifier = Modifier.padding(horizontal = 4.dp))
                        Text(name, color = Nx.text, style = MaterialTheme.typography.bodySmall, maxLines = 1,
                            modifier = Modifier.clip(FluentCornerSmall).clickable(onClick = go).padding(horizontal = 4.dp, vertical = 3.dp))
                    }
                }
            }
        }
        if (!narrow) {
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier.width(200.dp).height(32.dp).clip(FluentCornerSmall).background(Nx.controlFill).border(1.dp, Nx.stroke, FluentCornerSmall).padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                val folderName = s.crumbs.lastOrNull()?.name ?: s.activeKnown?.title
                if (s.query.isEmpty()) Text(if (folderName != null) "Search " + folderName else "Search", color = Nx.textTertiary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                BasicTextField(
                    value = s.query, onValueChange = vm::setQuery, singleLine = true, enabled = !s.atHome && s.sourceKey != null,
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = Nx.text), cursorBrush = SolidColor(Nx.accent),
                    modifier = Modifier.fillMaxWidth().padding(end = 18.dp).semantics { contentDescription = "Search this folder" },
                )
                FIcon(FluentIcons.Search, null, size = 14.dp, tint = Nx.textSecondary, modifier = Modifier.align(Alignment.CenterEnd))
            }
        }
    }
}

@Composable
private fun Sidebar(s: FilesUiState, vm: FileManagerViewModel, onAddFolder: () -> Unit, modifier: Modifier) {
    Column(modifier.background(Nx.windowAlt.copy(alpha = 0.6f)).verticalScroll(rememberScrollState()).padding(6.dp)) {
        NavItem(FluentIcons.Home, "Home", s.atHome && s.notAvailable == null, null, vm::goHome)
        HorizontalDivider(Modifier.padding(vertical = 6.dp), color = Nx.divider)
        KnownFolder.entries.forEach { k ->
            val loc = s.known[k]
            val hint = when (loc) { is FolderLocation.NotAvailable, null -> "No access yet"; is FolderLocation.Local -> if (loc.exists) null else "Not created"; else -> null }
            NavItem(knownIcon(k), k.title, s.activeKnown == k, hint, { vm.openKnown(k) })
        }
        HorizontalDivider(Modifier.padding(vertical = 6.dp), color = Nx.divider)
        if (s.allFilesGranted) NavItem(FluentIcons.Storage, "This device", s.sourceKey == "local" && s.activeKnown == null, null, vm::openAllFiles)
        s.roots.forEach { root ->
            var menu by remember { mutableStateOf(false) }
            Box {
                Box(Modifier.onSecondaryClick { menu = true }) {
                    NavItem(FluentIcons.FolderOpen, root.label, s.sourceKey == "saf:" + root.treeUri && s.activeKnown == null, null, onClick = { vm.openRoot(root) }, onLongPress = { menu = true })
                }
                NxDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Open") }, onClick = { menu = false; vm.openRoot(root) })
                    DropdownMenuItem(text = { Text("Remove access") }, onClick = { menu = false; vm.removeRoot(root) })
                }
            }
        }
        NavItem(FluentIcons.Add, "Add a folder…", false, null, onAddFolder)
    }
}

@Composable
private fun NavItem(icon: ImageVector, title: String, selected: Boolean, hint: String?, onClick: () -> Unit, onLongPress: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().clip(FluentCornerSmall).background(if (selected) Nx.subtle else Color.Transparent).hoverHighlight(FluentCornerSmall)
            .pointerInput(onLongPress) { detectTapGestures(onLongPress = onLongPress?.let { { _ -> it() } }, onTap = { onClick() }) }
            .padding(horizontal = 8.dp, vertical = 7.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(width = 3.dp, height = 16.dp).clip(FluentCornerSmall).background(if (selected) Nx.accent else Color.Transparent))
        Spacer(Modifier.width(6.dp))
        FIcon(icon, null, size = 16.dp, tint = Nx.accent)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Nx.text, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (hint != null) Text(hint, color = Nx.textTertiary, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
private fun FilesHome(s: FilesUiState, vm: FileManagerViewModel, onAddFolder: () -> Unit) {
    val legacyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshHome() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Quick access", color = Nx.text, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(10.dp))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cols = (maxWidth / 170.dp).toInt().coerceIn(1, 4)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KnownFolder.entries.chunked(cols).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { k ->
                            val loc = s.known[k]
                            val sub = when (loc) {
                                is FolderLocation.Local -> if (loc.exists) "This device" else "Not created yet"
                                is FolderLocation.Saf -> "Picked folder"
                                else -> "Not available — pick a folder"
                            }
                            Row(
                                Modifier.weight(1f).clip(FluentCorner).background(Nx.card).border(1.dp, Nx.stroke, FluentCorner)
                                    .hoverHighlight(FluentCorner).clickable { vm.openKnown(k) }.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FIcon(knownIcon(k), null, size = 28.dp, tint = Nx.accent)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(k.title, color = Nx.text, style = MaterialTheme.typography.bodyMedium)
                                    Text(sub, color = Nx.textSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 2)
                                }
                            }
                        }
                        repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("Folders you picked", color = Nx.text, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(6.dp))
        if (s.roots.isEmpty()) Text("None yet.", color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall)
        s.roots.forEach { r ->
            Row(
                Modifier.fillMaxWidth().clip(FluentCornerSmall).hoverHighlight(FluentCornerSmall).clickable { vm.openRoot(r) }.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FIcon(FluentIcons.FolderOpen, null, size = 18.dp, tint = Nx.accent); Spacer(Modifier.width(10.dp))
                Text(r.label, color = Nx.text, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(8.dp))
        FluentButton(onAddFolder) { FIcon(FluentIcons.Add, null, size = 14.dp); Spacer(Modifier.width(8.dp)); Text("Add a folder…", style = MaterialTheme.typography.bodySmall) }
        Text("Pick any folder (Download, DCIM, an SD card…). Nexus only sees folders you pick and keeps access until you remove it.",
            color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
        if (!s.allFilesGranted && !(com.nexus.desktop.Edition.lite && s.allFilesUsesSettings)) {
            Spacer(Modifier.height(18.dp))
            Text("Optional: full access", color = Nx.text, style = MaterialTheme.typography.titleSmall)
            Text(
                if (s.allFilesUsesSettings) "\"All files access\" lets Nexus show Desktop, Downloads, Documents and Pictures directly and browse all of internal storage. It's a special permission you turn on in system Settings and can turn off any time. Picked folders work without it."
                else "Storage permission lets Nexus browse all of internal storage without picking folders. Picked folders work without it.",
                color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 6.dp),
            )
            FluentButton({ if (s.allFilesUsesSettings) vm.requestAllFilesAccess() else legacyPermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) }) {
                Text(if (s.allFilesUsesSettings) "Open All files access settings" else "Allow storage access", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun NotAvailablePanel(loc: FolderLocation, s: FilesUiState, vm: FileManagerViewModel, onPick: () -> Unit) {
    val folder = (loc as? FolderLocation.NotAvailable)?.folder ?: s.activeKnown ?: return
    Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        FIcon(knownIcon(folder), null, size = 44.dp, tint = Nx.textTertiary)
        Spacer(Modifier.height(12.dp))
        if (loc is FolderLocation.Local) {
            Text(folder.title + " doesn't exist on this device yet", color = Nx.text, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
            Text("Android phones usually have no Desktop folder. Nexus can create \"" + folder.relPath + "\" in internal storage.",
                color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 380.dp).padding(vertical = 8.dp))
            FluentButton({ vm.createKnownFolder(folder) }, accent = true) { Text("Create folder", style = MaterialTheme.typography.bodySmall) }
        } else {
            Text(folder.title + " is not available — pick a folder", color = Nx.text, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
            Text(
                "Nexus can only open folders you give it access to. Pick the \"" + folder.relPath + "\" folder in the system picker" +
                    (if (folder == KnownFolder.Downloads) " (Android 11+ doesn't allow picking Download itself; pick a folder inside it, or use All files access)" else "") +
                    ", or turn on All files access.",
                color = Nx.textSecondary, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 420.dp).padding(vertical = 8.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FluentButton(onPick, accent = true) { Text("Pick a folder", style = MaterialTheme.typography.bodySmall) }
                if (s.allFilesUsesSettings && !s.allFilesGranted && !com.nexus.desktop.Edition.lite) FluentButton({ vm.requestAllFilesAccess() }) { Text("All files access", style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}

/** Mouse: click selects (Ctrl+click toggles), double-click opens. Touch: tap opens (or toggles in selection mode). */
private fun Modifier.fileClicks(node: FileNode, s: FilesUiState, vm: FileManagerViewModel, onMenu: () -> Unit): Modifier = composed {
    var mouse by remember { mutableStateOf(false) }
    var ctrl by remember { mutableStateOf(false) }
    val state by rememberUpdatedState(s)
    this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    mouse = e.changes.firstOrNull()?.type == PointerType.Mouse
                    ctrl = e.keyboardModifiers.isCtrlPressed
                }
            }
        }
        .onSecondaryClick { onMenu() }
        .pointerInput(node.id) {
            detectTapGestures(
                onTap = {
                    val selMode = state.selection.isNotEmpty() && !mouse
                    when {
                        mouse && ctrl -> vm.toggleSelect(node)
                        mouse -> vm.selectOnly(node)
                        selMode -> vm.toggleSelect(node)
                        node.isDir -> vm.openDir(node)
                        else -> vm.open(node)
                    }
                },
                onDoubleTap = { if (node.isDir) vm.openDir(node) else vm.open(node) },
                onLongPress = { onMenu() },
            )
        }
}

@Composable
private fun FileMenu(node: FileNode, selected: Boolean, vm: FileManagerViewModel, expanded: Boolean, onDismiss: () -> Unit) {
    NxDropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(text = { Text("Open") }, leadingIcon = { FIcon(FluentIcons.Open, null, size = 16.dp) }, onClick = { onDismiss(); if (node.isDir) vm.openDir(node) else vm.open(node) })
        DropdownMenuItem(text = { Text(if (selected) "Deselect" else "Select") }, leadingIcon = { FIcon(FluentIcons.Checkmark, null, size = 16.dp) }, onClick = { onDismiss(); vm.toggleSelect(node) })
        HorizontalDivider(color = Nx.divider)
        DropdownMenuItem(text = { Text("Cut") }, leadingIcon = { FIcon(FluentIcons.Cut, null, size = 16.dp) }, onClick = { onDismiss(); vm.cut(listOf(node)) })
        DropdownMenuItem(text = { Text("Copy") }, leadingIcon = { FIcon(FluentIcons.Copy, null, size = 16.dp) }, onClick = { onDismiss(); vm.copy(listOf(node)) })
        DropdownMenuItem(text = { Text("Rename") }, leadingIcon = { FIcon(FluentIcons.Rename, null, size = 16.dp) }, onClick = { onDismiss(); vm.requestRename(node) })
        DropdownMenuItem(text = { Text("Delete") }, leadingIcon = { FIcon(FluentIcons.Delete, null, size = 16.dp) }, onClick = { onDismiss(); vm.requestDelete(listOf(node)) })
    }
}

@Composable
private fun DetailsView(s: FilesUiState, vm: FileManagerViewModel, narrow: Boolean) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Header("Name", SortKey.Name, s, vm, Modifier.weight(1f))
            if (!narrow) Header("Date modified", SortKey.Modified, s, vm, Modifier.width(150.dp))
            if (!narrow) Header("Type", SortKey.Type, s, vm, Modifier.width(100.dp))
            Header("Size", SortKey.Size, s, vm, Modifier.width(80.dp))
        }
        HorizontalDivider(color = Nx.divider)
        LazyColumn(Modifier.fillMaxSize()) {
            items(s.visibleEntries, key = { it.id }) { node ->
                val selected = node.id in s.selection
                var menu by remember { mutableStateOf(false) }
                Box {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 4.dp).clip(FluentCornerSmall)
                            .background(if (selected) Nx.accent.copy(alpha = 0.18f) else Color.Transparent)
                            .hoverHighlight(FluentCornerSmall)
                            .fileClicks(node, s, vm) { menu = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            FIcon(fileIcon(node), null, size = 18.dp, tint = if (node.isDir) Color(0xFFE8B931) else Nx.accent)
                            Spacer(Modifier.width(10.dp))
                            Text(node.name, color = Nx.text, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (!narrow) Text(if (node.modified > 0) DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(node.modified)) else "",
                            color = Nx.textSecondary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(150.dp), maxLines = 1)
                        if (!narrow) Text(ExplorerRules.typeLabel(node), color = Nx.textSecondary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(100.dp), maxLines = 1)
                        Text(if (node.isDir) "" else FileRules.formatSize(node.size), color = Nx.textSecondary, style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.width(80.dp), maxLines = 1, textAlign = TextAlign.End)
                    }
                    FileMenu(node, selected, vm, menu) { menu = false }
                }
            }
        }
    }
}

@Composable
private fun Header(title: String, key: SortKey, s: FilesUiState, vm: FileManagerViewModel, modifier: Modifier) {
    Row(modifier.clip(FluentCornerSmall).clickable { vm.setSort(key) }.padding(vertical = 4.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Nx.textSecondary, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        if (s.sort.key == key) Text(if (s.sort.descending) " ▾" else " ▴", color = Nx.textSecondary, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun GridView(s: FilesUiState, vm: FileManagerViewModel) {
    LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.fillMaxSize().padding(8.dp)) {
        items(s.visibleEntries, key = { it.id }) { node ->
            val selected = node.id in s.selection
            var menu by remember { mutableStateOf(false) }
            Box(Modifier.padding(3.dp)) {
                Column(
                    Modifier.fillMaxWidth().clip(FluentCornerSmall).background(if (selected) Nx.accent.copy(alpha = 0.18f) else Color.Transparent)
                        .hoverHighlight(FluentCornerSmall).fileClicks(node, s, vm) { menu = true }.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    FIcon(fileIcon(node), null, size = 44.dp, tint = if (node.isDir) Color(0xFFE8B931) else Nx.accent)
                    Spacer(Modifier.height(6.dp))
                    Text(node.name, color = Nx.text, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
                FileMenu(node, selected, vm, menu) { menu = false }
            }
        }
    }
}

@Composable
private fun StatusBar(s: FilesUiState, vm: FileManagerViewModel) {
    val p = s.progress
    Column(Modifier.fillMaxWidth().background(Nx.windowAlt)) {
        when {
            p != null -> Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(p.label + if (p.total > 0) " " + p.done + "/" + p.total else "…", color = Nx.text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = vm::cancelOp) { Text("Cancel") }
                }
                if (p.total > 0) LinearProgressIndicator(progress = { p.done.toFloat() / p.total }, modifier = Modifier.fillMaxWidth(), color = Nx.accent)
                else LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Nx.accent)
            }
            s.error != null -> Row(Modifier.fillMaxWidth().background(Nx.danger.copy(alpha = 0.18f)).padding(horizontal = 12.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(s.error, color = Nx.text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = vm::dismissError) { Text("OK") }
            }
            s.message != null -> Text(s.message, color = Nx.textSecondary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            else -> {
                val text = when {
                    s.atHome -> "Home"
                    s.notAvailable != null -> "No access"
                    else -> s.visibleEntries.size.toString() + (if (s.visibleEntries.size == 1) " item" else " items") +
                        (if (s.selection.isNotEmpty()) "   |   " + s.selection.size + " selected" else "") +
                        (if (s.clipboard != null) "   |   " + s.clipboard.items.size + " on clipboard" else "")
                }
                Text(text, color = Nx.textSecondary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }
    }
}

@Composable
fun NameInputDialog(title: String, initial: String, validate: (String) -> String?, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(initial) }
    val error = validate(text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, isError = error != null && text != initial,
                supportingText = { if (error != null && text != initial) Text(error) })
        },
        confirmButton = { TextButton(onClick = { onConfirm(text) }, enabled = error == null) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
