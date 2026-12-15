package com.nexus.desktop.ui.files

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nexus.desktop.NexusApp
import com.nexus.desktop.data.files.FileOperations
import com.nexus.desktop.data.files.FileSource
import com.nexus.desktop.data.files.LocalFileSource
import com.nexus.desktop.data.files.OpProgress
import com.nexus.desktop.data.files.SafFileSource
import com.nexus.desktop.data.files.StorageAccess
import com.nexus.desktop.domain.ClipMode
import com.nexus.desktop.domain.FileClipboard
import com.nexus.desktop.domain.FileNode
import com.nexus.desktop.domain.FileRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

data class Crumb(val id: String, val name: String)
data class RootEntry(val treeUri: String, val label: String)

data class FilesUiState(
    val atHome: Boolean = true,
    val roots: List<RootEntry> = emptyList(),
    val allFilesGranted: Boolean = false,
    val allFilesUsesSettings: Boolean = true,
    val sourceKey: String? = null,
    val crumbs: List<Crumb> = emptyList(),
    val entries: List<FileNode> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val selection: Set<String> = emptySet(),
    val clipboard: FileClipboard? = null,
    val progress: OpProgress? = null,
    val showHidden: Boolean = false,
    val message: String? = null,
    val dialog: NameDialog? = null,
    val confirmDelete: List<FileNode>? = null,
) {
    val currentDir: String? get() = crumbs.lastOrNull()?.id
    val visibleEntries: List<FileNode> get() = if (showHidden) entries else entries.filterNot(FileRules::hidden)
    val selectedNodes: List<FileNode> get() = entries.filter { it.id in selection }
}

/** File manager state. All storage work runs on Dispatchers.IO. */
class FileManagerViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NexusApp
    private val settings = app.settingsRepository
    private val storage = StorageAccess(application)
    private val ops = FileOperations()
    private val local = LocalFileSource(application)
    private val sources = HashMap<String, FileSource>()
    private var opJob: Job? = null

    private val _state = MutableStateFlow(FilesUiState(allFilesUsesSettings = storage.usesSpecialAccess))
    val state: StateFlow<FilesUiState> = _state.asStateFlow()

    init { refreshHome() }

    fun refreshHome() = viewModelScope.launch {
        val uris = settings.fileRoots.first()
        val resolver = getApplication<Application>().contentResolver
        val held = resolver.persistedUriPermissions.map { it.uri.toString() }.toSet()
        // Drop folders whose permission was revoked (e.g. app data cleared or folder deleted).
        uris.filterNot { it in held }.forEach { settings.removeFileRoot(it) }
        val roots = withContext(Dispatchers.IO) { uris.filter { it in held }.map { RootEntry(it, labelFor(Uri.parse(it))) } }
        _state.update { it.copy(roots = roots, allFilesGranted = storage.hasAllFilesAccess()) }
    }

    private fun labelFor(tree: Uri): String = runCatching {
        val doc = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        getApplication<Application>().contentResolver.query(doc, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }.getOrNull() ?: DocumentsContract.getTreeDocumentId(tree).substringAfterLast(':').ifBlank { "Folder" }

    /** Result of the folder picker: keep read/write access across reboots. */
    fun addRoot(uri: Uri) = viewModelScope.launch {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        val ok = runCatching { getApplication<Application>().contentResolver.takePersistableUriPermission(uri, flags) }.isSuccess
        if (!ok) { _state.update { it.copy(error = "Couldn't keep access to that folder") }; return@launch }
        if (uri.toString() !in settings.fileRoots.first()) settings.addFileRoot(uri.toString())
        refreshHome()
        openRoot(RootEntry(uri.toString(), labelFor(uri)))
    }

    fun removeRoot(root: RootEntry) = viewModelScope.launch {
        runCatching {
            getApplication<Application>().contentResolver.releasePersistableUriPermission(
                Uri.parse(root.treeUri), Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }
        settings.removeFileRoot(root.treeUri)
        sources.remove("saf:" + root.treeUri)
        refreshHome()
    }

    fun openRoot(root: RootEntry) {
        val src = SafFileSource(getApplication(), Uri.parse(root.treeUri))
        sources[src.key] = src
        navigate(src.key, listOf(Crumb(src.rootId, root.label)))
    }

    fun openAllFiles() {
        if (!storage.hasAllFilesAccess()) { refreshHome(); return }
        sources[local.key] = local
        navigate(local.key, listOf(Crumb(storage.storageRoot(), "Internal storage")))
    }

    fun requestAllFilesAccess(): Boolean = storage.openAllFilesSettings()

    fun goHome() { _state.update { it.copy(atHome = true, sourceKey = null, crumbs = emptyList(), entries = emptyList(), selection = emptySet(), error = null) }; refreshHome() }

    fun openDir(node: FileNode) {
        val s = _state.value
        navigate(s.sourceKey ?: return, s.crumbs + Crumb(node.id, node.name))
    }

    fun up() {
        val s = _state.value
        if (s.crumbs.size <= 1) goHome() else navigate(s.sourceKey!!, s.crumbs.dropLast(1))
    }

    fun goToCrumb(index: Int) {
        val s = _state.value
        navigate(s.sourceKey ?: return, s.crumbs.take(index + 1))
    }

    fun toggleHidden() = _state.update { it.copy(showHidden = !it.showHidden) }

    fun reload() { val s = _state.value; if (!s.atHome && s.sourceKey != null) navigate(s.sourceKey, s.crumbs) }

    private fun navigate(key: String, crumbs: List<Crumb>) {
        _state.update { it.copy(atHome = false, sourceKey = key, crumbs = crumbs, loading = true, error = null, selection = emptySet()) }
        val src = sources[key] ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { src.list(crumbs.last().id) } }
            if (_state.value.crumbs != crumbs) return@launch
            _state.update {
                it.copy(loading = false, entries = result.getOrDefault(emptyList()),
                    error = result.exceptionOrNull()?.let { e -> e.message ?: "Couldn't open this folder" })
            }
        }
    }

    // --- selection & clipboard ---
    fun toggleSelect(node: FileNode) = _state.update {
        it.copy(selection = if (node.id in it.selection) it.selection - node.id else it.selection + node.id)
    }
    fun selectAll() = _state.update { s -> s.copy(selection = s.visibleEntries.map { it.id }.toSet()) }
    fun clearSelection() = _state.update { it.copy(selection = emptySet()) }

    fun copy(nodes: List<FileNode>) = clip(ClipMode.Copy, nodes)
    fun cut(nodes: List<FileNode>) = clip(ClipMode.Cut, nodes)
    private fun clip(mode: ClipMode, nodes: List<FileNode>) {
        val s = _state.value
        if (nodes.isEmpty() || s.sourceKey == null || s.currentDir == null) return
        _state.update { it.copy(clipboard = FileClipboard(mode, s.sourceKey, s.currentDir!!, nodes), selection = emptySet(),
            message = (if (mode == ClipMode.Copy) "Copied " else "Cut ") + plural(nodes.size)) }
    }

    fun paste() {
        val s = _state.value
        val clip = s.clipboard ?: return
        val from = sources[clip.sourceKey] ?: run { _state.update { it.copy(error = "The copied files' folder is no longer available") }; return }
        val to = sources[s.sourceKey ?: return] ?: return
        val dest = s.currentDir ?: return
        runOp {
            if (clip.mode == ClipMode.Copy) ops.copy(clip.items, from, to, dest, "Copying", ::onProgress)
            else {
                ops.move(clip.items, from, clip.fromDirId, to, dest, ::onProgress)
                _state.update { it.copy(clipboard = null) }
            }
        }
    }

    fun createFolder(name: String) {
        val s = _state.value
        val src = sources[s.sourceKey ?: return] ?: return
        val dir = s.currentDir ?: return
        runOp { src.createFolder(dir, name.trim()) }
    }

    fun rename(node: FileNode, name: String) {
        val src = sources[_state.value.sourceKey ?: return] ?: return
        runOp { src.rename(node, name.trim()) }
    }

    fun delete(nodes: List<FileNode>) {
        val src = sources[_state.value.sourceKey ?: return] ?: return
        runOp { ops.delete(nodes, src, ::onProgress) }
    }

    // --- dialogs (state lives here so keyboard shortcuts can open them) ---
    fun requestNewFolder() { if (!_state.value.atHome) _state.update { it.copy(dialog = NameDialog.NewFolder) } }
    fun requestRename(node: FileNode) = _state.update { it.copy(dialog = NameDialog.Rename(node)) }
    fun requestDelete(nodes: List<FileNode>) { if (nodes.isNotEmpty()) _state.update { it.copy(confirmDelete = nodes) } }
    fun dismissDialogs() = _state.update { it.copy(dialog = null, confirmDelete = null) }

    // --- keyboard shortcuts act on the selection ---
    fun copySelection() = copy(_state.value.selectedNodes)
    fun cutSelection() = cut(_state.value.selectedNodes)
    fun renameSelection() {
        val sel = _state.value.selectedNodes
        if (sel.size == 1) requestRename(sel[0]) else _state.update { it.copy(message = "Select one item to rename") }
    }
    fun deleteSelection() = requestDelete(_state.value.selectedNodes)
    fun openSelection() {
        val sel = _state.value.selectedNodes.singleOrNull() ?: return
        if (sel.isDir) openDir(sel) else open(sel)
    }
    fun upOrHome() { if (!_state.value.atHome) up() }

    fun cancelOp() { opJob?.cancel() }
    fun dismissError() = _state.update { it.copy(error = null) }
    fun dismissMessage() = _state.update { it.copy(message = null) }

    /** Validation for new names in the current folder. */
    fun nameError(name: String, except: FileNode? = null): String? =
        FileRules.validateName(name, _state.value.entries.filter { it != except }.map { it.name })

    /** Opens a file in another app via ACTION_VIEW with a temporary read grant. */
    fun open(node: FileNode) {
        val src = sources[_state.value.sourceKey ?: return] ?: return
        val ctx = getApplication<Application>()
        try {
            val uri = src.viewUri(node)
            val mime = node.mime ?: LocalFileSource.mimeFor(node.name)
            val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            ctx.startActivity(Intent.createChooser(view, node.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION))
            val where = _state.value.crumbs.joinToString(" › ") { it.name }
            viewModelScope.launch { app.userData.record(com.nexus.desktop.domain.RecentKind.File, uri.toString(), node.name, where) }
        } catch (e: ActivityNotFoundException) {
            _state.update { it.copy(error = "No app on this device can open " + node.name) }
        } catch (e: Exception) {
            _state.update { it.copy(error = "Couldn't open " + node.name + ": " + e.message) }
        }
    }

    private fun onProgress(p: OpProgress) = _state.update { it.copy(progress = p) }

    private fun runOp(block: suspend () -> Unit) {
        if (opJob?.isActive == true) { _state.update { it.copy(message = "Wait for the current operation to finish") }; return }
        opJob = viewModelScope.launch {
            _state.update { it.copy(progress = OpProgress("Working", 0, 0, ""), error = null) }
            try {
                withContext(Dispatchers.IO) { block() }
            } catch (e: CancellationException) {
                _state.update { it.copy(message = "Cancelled. Items already processed were kept.") }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "Operation failed") }
            } finally {
                _state.update { it.copy(progress = null, selection = emptySet()) }
                reload()
            }
        }
    }

    private fun plural(n: Int) = if (n == 1) "1 item" else "$n items"
}
