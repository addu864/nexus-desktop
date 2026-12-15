package com.nexus.desktop.ui

import android.app.Application
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import com.nexus.desktop.domain.WindowsCodec
import androidx.lifecycle.viewModelScope
import com.nexus.desktop.NexusApp
import com.nexus.desktop.data.AppEntry
import com.nexus.desktop.data.DeviceInfo
import com.nexus.desktop.data.SystemInfo
import com.nexus.desktop.domain.AppActivity
import com.nexus.desktop.domain.Area
import com.nexus.desktop.domain.NexusSettings
import com.nexus.desktop.domain.TaskbarApps
import com.nexus.desktop.domain.WindowKind
import com.nexus.desktop.domain.WindowRules
import com.nexus.desktop.domain.WindowsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A real Android app shown in the taskbar, with an honest activity hint (or none). */
data class TaskbarAppItem(val app: AppEntry, val pinned: Boolean, val activity: AppActivity?)

/** An entry in the window switcher: an internal Nexus window or a real app. */
sealed interface SwitchTarget {
    data class Window(val id: Int, val title: String) : SwitchTarget
    data class App(val item: TaskbarAppItem) : SwitchTarget
}

/** Internal Nexus windows, the switcher, taskbar activity hints, settings and Notes. */
class WorkspaceViewModel(application: Application, private val savedState: SavedStateHandle) : AndroidViewModel(application) {
    private val nexus = application as NexusApp
    private val settingsRepo = nexus.settingsRepository
    private val usageAccess = nexus.usageAccess
    private val windowSupport = nexus.windowSupport
    private val launcher = nexus.launchController

    val settings: StateFlow<NexusSettings> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, NexusSettings())

    // Restored after process death; saved on every change below.
    private val _windows = MutableStateFlow(WindowsCodec.decode(savedState.get<String>(KEY_WINDOWS)))
    val windows: StateFlow<WindowsState> = _windows.asStateFlow()
    private var area = Area(360f, 600f)

    private val _switcherOpen = MutableStateFlow(false)
    val switcherOpen: StateFlow<Boolean> = _switcherOpen.asStateFlow()

    private val _usageGranted = MutableStateFlow(false)
    val usageGranted: StateFlow<Boolean> = _usageGranted.asStateFlow()

    private val _freeform = MutableStateFlow(false)
    val freeformSupported: StateFlow<Boolean> = _freeform.asStateFlow()

    private val recentUsage = MutableStateFlow<List<AppActivity>>(emptyList())

    val taskbarApps: StateFlow<List<TaskbarAppItem>> = combine(
        nexus.desktopRepository.pinned, nexus.appRepository.apps, recentUsage, launcher.session, settings,
    ) { pinned, apps, usage, session, s ->
        val byComponent = apps.associateBy { it.component }
        val launchable = apps.groupBy { it.packageName }.mapValues { it.value.first().component }
        TaskbarApps.build(pinned, launchable, if (s.showRecentApps) usage else emptyList(), session)
            .mapNotNull { t -> byComponent[t.component]?.let { TaskbarAppItem(it, t.pinned, t.activity) } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val notes: StateFlow<String?> = settingsRepo.notes.map<String, String?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch { _windows.collect { savedState[KEY_WINDOWS] = WindowsCodec.encode(it) } }
        refreshSystemState()
        viewModelScope.launch {
            while (true) { delay(30_000); refreshUsage() }
        }
    }

    /** Called from Activity.onResume: the user may have changed Usage access or developer options. */
    fun refreshSystemState() {
        _freeform.value = windowSupport.freeformSupported()
        viewModelScope.launch { refreshUsage() }
    }

    private suspend fun refreshUsage() {
        val granted = usageAccess.isGranted()
        _usageGranted.value = granted
        recentUsage.value = if (granted && settings.value.showRecentApps)
            withContext(Dispatchers.IO) { usageAccess.recentlyUsed() } else emptyList()
    }

    // --- internal windows ---
    fun onArea(wDp: Float, hDp: Float) {
        val a = Area(wDp, hDp)
        if (a == area) return
        area = a
        _windows.value = WindowRules.fit(_windows.value, a)
    }
    private val _settingsPage = MutableStateFlow(com.nexus.desktop.domain.SettingsPage.System)
    /** Page shown by the Settings window (left navigation). */
    val settingsPage: StateFlow<com.nexus.desktop.domain.SettingsPage> = _settingsPage.asStateFlow()
    fun showSettingsPage(page: com.nexus.desktop.domain.SettingsPage) { _settingsPage.value = page }
    fun openSettings(page: com.nexus.desktop.domain.SettingsPage) { _settingsPage.value = page; openWindow(WindowKind.Settings) }

    fun openWindow(kind: WindowKind) { _switcherOpen.value = false; _taskViewOpen.value = false; _windows.value = WindowRules.open(_windows.value, kind, area) }
    fun focus(id: Int) { _windows.value = WindowRules.focus(_windows.value, id) }
    fun close(id: Int) { _windows.value = WindowRules.close(_windows.value, id) }
    fun minimize(id: Int) { _windows.value = WindowRules.minimize(_windows.value, id) }
    fun toggleMaximize(id: Int) { _windows.value = WindowRules.toggleMaximize(_windows.value, id) }
    fun move(id: Int, dx: Float, dy: Float, grabX: Float? = null) { _windows.value = WindowRules.move(_windows.value, id, dx, dy, area, grabX) }
    fun resize(id: Int, dw: Float, dh: Float) { _windows.value = WindowRules.resize(_windows.value, id, dw, dh, area) }
    fun resizeEdges(id: Int, dl: Float, dt: Float, dr: Float, db: Float) { _windows.value = WindowRules.resizeEdges(_windows.value, id, dl, dt, dr, db, area) }
    fun snap(id: Int, zone: com.nexus.desktop.domain.SnapZone) { _windows.value = WindowRules.snap(_windows.value, id, zone, area) }
    /** Keyboard (Meta+arrows): snap the focused window. */
    fun snapFocused(zone: com.nexus.desktop.domain.SnapZone) { _windows.value.focusedId?.let { snap(it, zone) } }

    // --- Task View ---
    private val _taskViewOpen = MutableStateFlow(false)
    val taskViewOpen: StateFlow<Boolean> = _taskViewOpen.asStateFlow()
    fun toggleTaskView() { _switcherOpen.value = false; _taskViewOpen.value = !_taskViewOpen.value }
    fun closeTaskView() { _taskViewOpen.value = false }
    fun taskViewSelect(id: Int) { _taskViewOpen.value = false; focus(id) }
    fun taskbarWindowClick(id: Int) { _windows.value = WindowRules.taskbarClick(_windows.value, id) }

    // --- switcher ---
    fun switchTargets(): List<SwitchTarget> =
        _windows.value.mru.map { SwitchTarget.Window(it.id, it.title) } +
            taskbarApps.value.filter { it.activity != null }.map { SwitchTarget.App(it) }
    private val _switcherSelection = MutableStateFlow(-1)
    /** Keyboard-highlighted switcher entry (Alt+Tab), or -1. */
    val switcherSelection: StateFlow<Int> = _switcherSelection.asStateFlow()

    fun openSwitcher() { _switcherSelection.value = -1; _switcherOpen.value = true }
    fun closeSwitcher() { _switcherOpen.value = false; _switcherSelection.value = -1 }

    /** Alt+Tab: open the switcher on the next entry, or move the highlight. */
    fun switchStep(delta: Int) {
        val n = switchTargets().size
        if (n == 0) { _switcherOpen.value = true; return }
        if (!_switcherOpen.value || _switcherSelection.value < 0) {
            _switcherOpen.value = true
            _switcherSelection.value = (if (delta > 0) 1 else -1).mod(n)
        } else {
            _switcherSelection.value = (_switcherSelection.value + delta).mod(n)
        }
    }

    /** Alt released: switch to the highlighted entry. */
    fun commitSwitch() {
        val i = _switcherSelection.value
        val targets = switchTargets()
        if (_switcherOpen.value && i in targets.indices) switchTo(targets[i]) else if (i >= 0) closeSwitcher()
    }

    fun showDesktop() { _windows.value = WindowRules.minimizeAll(_windows.value) }
    fun closeFocused(): Boolean { val id = _windows.value.focusedId ?: return false; close(id); return true }
    fun maximizeFocused() { _windows.value.focusedId?.let { toggleMaximize(it) } }
    fun minimizeFocused() { _windows.value.focusedId?.let { minimize(it) } }
    fun focusedKind(): WindowKind? = _windows.value.let { s -> s.windows.firstOrNull { it.id == s.focusedId }?.kind }

    fun switchTo(t: SwitchTarget) {
        _switcherOpen.value = false
        _switcherSelection.value = -1
        when (t) {
            is SwitchTarget.Window -> focus(t.id)
            is SwitchTarget.App -> launchApp(t.item.app)
        }
    }

    fun launchApp(app: AppEntry, inWindow: Boolean? = null) {
        if (!launcher.launch(app, inWindow)) toast("Couldn't open " + app.label)
    }

    // --- settings / permissions ---
    fun requestUsageAccess() { if (!usageAccess.openSettings()) toast("Usage access settings aren't available on this device") }
    fun setShowRecentApps(on: Boolean) = viewModelScope.launch {
        settingsRepo.update { it.copy(showRecentApps = on) }; refreshUsage()
    }
    fun setOpenAppsInWindow(on: Boolean) = viewModelScope.launch { settingsRepo.update { it.copy(openAppsInWindow = on) } }

    fun updateSettings(f: (NexusSettings) -> NexusSettings) = viewModelScope.launch {
        settingsRepo.update(f); refreshUsage()
    }
    fun resetSettings() = viewModelScope.launch { settingsRepo.reset(); toast("Settings reset") }

    /** Writes the settings JSON to a document the user created with the system picker. */
    fun exportSettings(uri: android.net.Uri) = viewModelScope.launch {
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use {
                    it.write(com.nexus.desktop.data.SettingsJson.encode(settings.value).toByteArray())
                }
            }.isSuccess
        }
        toast(if (ok) "Settings exported" else "Couldn't write that file")
    }

    fun importSettings(uri: android.net.Uri) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val text = getApplication<Application>().contentResolver.openInputStream(uri)!!.use { input ->
                    // Settings files are tiny; refuse anything large.
                    val bytes = input.readBytes()
                    require(bytes.size < 64 * 1024) { "That file is too large to be a settings file" }
                    String(bytes)
                }
                com.nexus.desktop.data.SettingsJson.decode(text)
            }
        }
        result.onSuccess { settingsRepo.replace(it); toast("Settings imported") }
            .onFailure { toast(it.message ?: "Couldn't import that file") }
    }

    fun saveNotes(text: String) = viewModelScope.launch { settingsRepo.setNotes(text) }

    fun deviceInfo(): DeviceInfo = SystemInfo.read(getApplication(), _freeform.value, _usageGranted.value)

    private fun toast(msg: String) = Toast.makeText(getApplication(), msg, Toast.LENGTH_SHORT).show()

    private companion object { const val KEY_WINDOWS = "open_windows" }
}
