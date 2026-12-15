package com.nexus.desktop.ui.files

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexus.desktop.domain.FileNode
import com.nexus.desktop.domain.FileRules
import com.nexus.desktop.ui.theme.Accent
import com.nexus.desktop.ui.hoverHighlight
import com.nexus.desktop.ui.onSecondaryClick
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

private val Dim = Color.White.copy(alpha = 0.6f)

/** Which name dialog is open. */
sealed interface NameDialog {
    data object NewFolder : NameDialog
    data class Rename(val node: FileNode) : NameDialog
}

/** File manager window content. */
@Composable
fun FilesApp(vm: FileManagerViewModel) {
    val s by vm.state.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) { vm.refreshHome(); onPauseOrDispose { } }
    LaunchedEffect(s.message) { if (s.message != null) { delay(2500); vm.dismissMessage() } }

    Column(Modifier.fillMaxSize()) {
        if (s.atHome) FilesHome(s, vm) else {
            Toolbar(s, vm, onNewFolder = vm::requestNewFolder, onDelete = vm::deleteSelection)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    s.loading -> Text("Loading…", color = Dim, modifier = Modifier.padding(16.dp))
                    s.visibleEntries.isEmpty() && s.error == null -> Text("This folder is empty", color = Dim, modifier = Modifier.padding(16.dp))
                    else -> LazyColumn(Modifier.fillMaxSize()) {
                        items(s.visibleEntries, key = { it.id }) { node ->
                            FileRow(node, selected = node.id in s.selection, selectionMode = s.selection.isNotEmpty(), vm = vm,
                                onRename = { vm.requestRename(node) }, onDelete = { vm.requestDelete(listOf(node)) })
                        }
                    }
                }
            }
        }
        StatusStrip(s, vm)
    }

    s.dialog?.let { d ->
        NameInputDialog(
            title = if (d is NameDialog.Rename) "Rename" else "New folder",
            initial = if (d is NameDialog.Rename) d.node.name else "New folder",
            validate = { vm.nameError(it, (d as? NameDialog.Rename)?.node) },
            onConfirm = { name -> vm.dismissDialogs(); if (d is NameDialog.Rename) vm.rename(d.node, name) else vm.createFolder(name) },
            onDismiss = vm::dismissDialogs,
        )
    }
    s.confirmDelete?.let { nodes ->
        AlertDialog(
            onDismissRequest = vm::dismissDialogs,
            title = { Text("Delete " + if (nodes.size == 1) "\"" + nodes[0].name + "\"?" else nodes.size.toString() + " items?") },
            text = { Text("This can't be undone. Folders are deleted with everything inside them.") },
            confirmButton = { TextButton(onClick = { vm.dismissDialogs(); vm.delete(nodes) }) { Text("Delete", color = Color(0xFFE57373)) } },
            dismissButton = { TextButton(onClick = vm::dismissDialogs) { Text("Cancel") } },
        )
    }
}

@Composable
private fun FilesHome(s: FilesUiState, vm: FileManagerViewModel) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri -> if (uri != null) vm.addRoot(uri) }
    val legacyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshHome() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("LOCATIONS", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
        s.roots.forEach { root ->
            var menu by remember { mutableStateOf(false) }
            Box {
                LocationRow(root.label, "Picked folder", onClick = { vm.openRoot(root) }, onLongClick = { menu = true })
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Open") }, onClick = { menu = false; vm.openRoot(root) })
                    DropdownMenuItem(text = { Text("Remove access") }, onClick = { menu = false; vm.removeRoot(root) })
                }
            }
        }
        if (s.allFilesGranted) LocationRow("Internal storage", "All files access", onClick = vm::openAllFiles)
        OutlinedButton(onClick = { picker.launch(null) }) { Text("Add a folder…") }
        Text("Pick any folder (Downloads, DCIM, an SD card…). Nexus only sees the folders you pick, and keeps access until you remove it.",
            color = Dim, fontSize = 12.sp, lineHeight = 16.sp)
        if (!s.allFilesGranted) {
            Spacer(Modifier.height(8.dp))
            Text("OPTIONAL: FULL ACCESS", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
            Text(
                if (s.allFilesUsesSettings) "\"All files access\" lets Nexus browse all of internal storage without picking folders. It's a special permission you turn on in system Settings, and you can turn it off there any time. Picked folders work without it."
                else "Storage permission lets Nexus browse all of internal storage without picking folders. Picked folders work without it.",
                color = Dim, fontSize = 12.sp, lineHeight = 16.sp,
            )
            OutlinedButton(onClick = {
                if (s.allFilesUsesSettings) vm.requestAllFilesAccess() else legacyPermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }) { Text(if (s.allFilesUsesSettings) "Open All files access settings" else "Allow storage access") }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LocationRow(title: String, subtitle: String, onClick: () -> Unit, onLongClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.05f))
            .hoverHighlight()
            .then(if (onLongClick != null) Modifier.onSecondaryClick { onLongClick() } else Modifier)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FileGlyph(isDir = true)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = Color.White, fontSize = 14.sp)
            Text(subtitle, color = Dim, fontSize = 11.sp)
        }
    }
}

@Composable
private fun Toolbar(s: FilesUiState, vm: FileManagerViewModel, onNewFolder: () -> Unit, onDelete: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.03f))) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = vm::up) { Text("↑ Up") }
            TextButton(onClick = vm::goHome) { Text("Locations") }
            if (s.selection.isEmpty()) {
                TextButton(onClick = onNewFolder) { Text("New folder") }
                if (s.clipboard != null) TextButton(onClick = vm::paste) { Text("Paste " + s.clipboard.items.size) }
                TextButton(onClick = vm::toggleHidden) { Text(if (s.showHidden) "Hide hidden" else "Show hidden") }
            } else {
                Text(s.selection.size.toString() + " selected", color = Accent, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 8.dp))
                TextButton(onClick = { vm.copy(s.selectedNodes) }) { Text("Copy") }
                TextButton(onClick = { vm.cut(s.selectedNodes) }) { Text("Cut") }
                TextButton(onClick = onDelete) { Text("Delete") }
                TextButton(onClick = vm::selectAll) { Text("All") }
                TextButton(onClick = vm::clearSelection) { Text("Done") }
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 2.dp)) {
            s.crumbs.forEachIndexed { i, c ->
                if (i > 0) Text("  ›  ", color = Dim, fontSize = 12.sp)
                Text(c.name, color = if (i == s.crumbs.lastIndex) Color.White else Dim, fontSize = 12.sp,
                    modifier = Modifier.clickable { vm.goToCrumb(i) })
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileRow(
    node: FileNode, selected: Boolean, selectionMode: Boolean, vm: FileManagerViewModel,
    onRename: () -> Unit, onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth()
                .background(if (selected) Accent.copy(alpha = 0.15f) else Color.Transparent)
                .hoverHighlight(androidx.compose.ui.graphics.RectangleShape)
                .onSecondaryClick { menu = true }
                .combinedClickable(
                    onClick = { if (selectionMode) vm.toggleSelect(node) else if (node.isDir) vm.openDir(node) else vm.open(node) },
                    onLongClick = { menu = true },
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FileGlyph(node.isDir)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(node.name, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val meta = buildList {
                    if (!node.isDir) add(FileRules.formatSize(node.size))
                    if (node.modified > 0) add(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(node.modified)))
                }.joinToString(" · ")
                if (meta.isNotEmpty()) Text(meta, color = Dim, fontSize = 11.sp)
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text("Open") }, onClick = { menu = false; if (node.isDir) vm.openDir(node) else vm.open(node) })
            DropdownMenuItem(text = { Text(if (selected) "Deselect" else "Select") }, onClick = { menu = false; vm.toggleSelect(node) })
            DropdownMenuItem(text = { Text("Copy") }, onClick = { menu = false; vm.copy(listOf(node)) })
            DropdownMenuItem(text = { Text("Cut") }, onClick = { menu = false; vm.cut(listOf(node)) })
            DropdownMenuItem(text = { Text("Rename") }, onClick = { menu = false; onRename() })
            DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; onDelete() })
        }
    }
}

@Composable
private fun StatusStrip(s: FilesUiState, vm: FileManagerViewModel) {
    val p = s.progress
    when {
        p != null -> Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(p.label + if (p.total > 0) " " + p.done + "/" + p.total else "…", color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = vm::cancelOp) { Text("Cancel") }
            }
            if (p.total > 0) LinearProgressIndicator(progress = { p.done.toFloat() / p.total }, modifier = Modifier.fillMaxWidth(), color = Accent)
            else LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Accent)
        }
        s.error != null -> Row(Modifier.fillMaxWidth().background(Color(0x33E57373)).padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(s.error, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = vm::dismissError) { Text("OK") }
        }
        s.message != null -> Text(s.message, color = Dim, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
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

@Composable
private fun FileGlyph(isDir: Boolean) {
    val accent = Accent
    Canvas(Modifier.size(22.dp)) {
        val c = if (isDir) accent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.7f)
        val st = Stroke(1.5.dp.toPx())
        if (isDir) {
            drawRoundRect(c, Offset(0f, size.height * 0.22f), Size(size.width, size.height * 0.68f), CornerRadius(3.dp.toPx()), style = st)
            drawRoundRect(c, Offset(0f, size.height * 0.1f), Size(size.width * 0.45f, size.height * 0.2f), CornerRadius(2.dp.toPx()), style = st)
        } else {
            drawRoundRect(c, Offset(size.width * 0.15f, 0f), Size(size.width * 0.7f, size.height), CornerRadius(3.dp.toPx()), style = st)
            for (i in 1..3) drawLine(c, Offset(size.width * 0.3f, size.height * (0.25f * i)), Offset(size.width * 0.7f, size.height * (0.25f * i)), 1.dp.toPx())
        }
    }
}
