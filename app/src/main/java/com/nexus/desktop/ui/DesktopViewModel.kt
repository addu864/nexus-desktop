package com.nexus.desktop.ui

import android.app.Application
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nexus.desktop.NexusApp
import com.nexus.desktop.data.AppEntry
import com.nexus.desktop.data.BatteryState
import com.nexus.desktop.data.DesktopRepository
import com.nexus.desktop.domain.Shortcut
import com.nexus.desktop.domain.Favourites
import com.nexus.desktop.domain.QuickSetting
import com.nexus.desktop.domain.WallpaperChoice
import com.nexus.desktop.data.batteryFlow
import android.provider.Settings
import com.nexus.desktop.data.MediaInfo
import com.nexus.desktop.domain.TrayState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DesktopItem(val shortcut: Shortcut, val app: AppEntry)

@OptIn(ExperimentalCoroutinesApi::class)
class DesktopViewModel(application: Application) : AndroidViewModel(application) {
    private val nexus = application as NexusApp
    private val desktop = nexus.desktopRepository
    private val appRepo = nexus.appRepository
    private val systemPanels = nexus.systemPanels

    /** Quick-settings tiles supported on this device. */
    val quickSettingTiles: List<QuickSetting> = systemPanels.availableTiles()

    val apps: StateFlow<List<AppEntry>> = appRepo.apps
    val appsLoaded: StateFlow<Boolean> = appRepo.loaded

    /** null until DataStore has been read, to avoid flashing the default wallpaper. */
    val wallpaper: StateFlow<WallpaperChoice?> =
        desktop.wallpaper.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Shortcuts whose app is still installed. */
    val desktopItems: StateFlow<List<DesktopItem>> = combine(desktop.shortcuts, appRepo.apps) { s, a ->
        val byComponent = a.associateBy { it.component }
        s.mapNotNull { sc -> byComponent[sc.component]?.let { DesktopItem(sc, it) } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val pinnedComponents: StateFlow<List<String>> =
        desktop.pinned.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val pinnedApps: StateFlow<List<AppEntry>> = combine(desktop.pinned, appRepo.apps) { p, a ->
        val byComponent = a.associateBy { it.component }
        p.mapNotNull { byComponent[it] }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favouriteComponents: StateFlow<List<String>> =
        desktop.favourites.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favouriteApps: StateFlow<List<AppEntry>> = combine(desktop.favourites, appRepo.apps) { f, a ->
        Favourites.resolve(f, a) { it.component }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun addFavourite(app: AppEntry) = viewModelScope.launch { desktop.addFavourite(app.component) }
    fun removeFavourite(app: AppEntry) = viewModelScope.launch { desktop.removeFavourite(app.component) }
    fun moveFavourite(app: AppEntry, delta: Int) = viewModelScope.launch { desktop.moveFavourite(app.component, delta) }

    val battery: StateFlow<BatteryState?> =
        batteryFlow(application).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val monitor = nexus.systemMonitor

    /** Real tray state; listeners are registered only while the UI collects (WhileSubscribed). */
    val tray: StateFlow<TrayState> = monitor.tray().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrayState())

    private val _notificationAccess = MutableStateFlow(monitor.notificationAccessGranted())
    val notificationAccess: StateFlow<Boolean> = _notificationAccess.asStateFlow()
    private val _writeSettings = MutableStateFlow(monitor.canWriteSystemSettings())
    /** "Modify system settings" granted: the brightness slider controls system brightness. */
    val writeSettings: StateFlow<Boolean> = _writeSettings.asStateFlow()

    /** Re-reads special-access grants (called on resume, after the user returns from Settings). */
    fun refreshAccess() {
        _notificationAccess.value = monitor.notificationAccessGranted()
        _writeSettings.value = monitor.canWriteSystemSettings()
    }

    val media: StateFlow<MediaInfo?> = _notificationAccess
        .flatMapLatest { if (it) monitor.media() else flowOf(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val systemBrightness: StateFlow<Float> = monitor.brightness().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.5f)

    private val _windowBrightness = MutableStateFlow(-1f)
    /** Brightness override for the Nexus window only (-1 = follow system). */
    val windowBrightness: StateFlow<Float> = _windowBrightness.asStateFlow()

    fun setVolume(fraction: Float) = monitor.setVolumeFraction(fraction)

    fun setBrightness(fraction: Float) {
        if (_writeSettings.value && monitor.setSystemBrightness(fraction)) _windowBrightness.value = -1f
        else _windowBrightness.value = fraction.coerceIn(0.05f, 1f)
    }

    fun mediaPlayPause() = monitor.mediaPlayPause()
    fun mediaNext() = monitor.mediaNext()
    fun mediaPrevious() = monitor.mediaPrevious()

    /** Opens a system settings page; false if none of [actions] exists on this device. */
    fun openSystemSettings(actions: List<String>, withPackage: Boolean = false): Boolean {
        closeStartMenu()
        val ok = systemPanels.openFirst(actions, withPackage)
        if (!ok) toast("That settings page isn't available on this device")
        return ok
    }

    fun requestWriteSettings() = openSystemSettings(listOf(Settings.ACTION_MANAGE_WRITE_SETTINGS), withPackage = true)
    fun requestNotificationAccess() = openSystemSettings(listOf(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))

    private val _calendarOpen = MutableStateFlow(false)
    val calendarOpen: StateFlow<Boolean> = _calendarOpen.asStateFlow()
    fun toggleCalendar() { val v = !_calendarOpen.value; closeStartMenu(); _calendarOpen.value = v }

    private val _startMenuOpen = MutableStateFlow(false)
    val startMenuOpen: StateFlow<Boolean> = _startMenuOpen.asStateFlow()

    private val _wallpaperPickerOpen = MutableStateFlow(false)
    val wallpaperPickerOpen: StateFlow<Boolean> = _wallpaperPickerOpen.asStateFlow()

    private var gridColumns = 4
    private var gridRows = 5

    init {
        viewModelScope.launch { appRepo.removedPackages.collect { desktop.removePackage(it); nexus.launchController.forget(it) } }
    }

    fun onGridSize(columns: Int, rows: Int) { gridColumns = columns; gridRows = rows }

    private val _quickSettingsOpen = MutableStateFlow(false)
    val quickSettingsOpen: StateFlow<Boolean> = _quickSettingsOpen.asStateFlow()

    private val _searchFocus = MutableStateFlow(0)
    /** Incremented when Start should open with the search box focused. */
    val searchFocus: StateFlow<Int> = _searchFocus.asStateFlow()

    fun toggleStartMenu() { _quickSettingsOpen.value = false; _calendarOpen.value = false; _startMenuOpen.value = !_startMenuOpen.value }
    /** Taskbar Search: opens Start with its search box focused. */
    fun openSearch() { _quickSettingsOpen.value = false; _calendarOpen.value = false; _startMenuOpen.value = true; _searchFocus.value++ }
    fun toggleQuickSettings() { _startMenuOpen.value = false; _calendarOpen.value = false; _quickSettingsOpen.value = !_quickSettingsOpen.value }
    /** Closes the start menu, quick-settings and calendar flyouts. */
    fun closeStartMenu() { _startMenuOpen.value = false; _quickSettingsOpen.value = false; _calendarOpen.value = false }
    fun openWallpaperPicker() { closeStartMenu(); _wallpaperPickerOpen.value = true }

    fun openQuickSetting(tile: QuickSetting) {
        if (tile == QuickSetting.Wallpaper) { openWallpaperPicker(); return }
        _quickSettingsOpen.value = false
        if (!systemPanels.open(tile)) toast(tile.title + " settings aren't available on this device")
    }
    fun closeWallpaperPicker() { _wallpaperPickerOpen.value = false }

    fun onHomePressed() {
        _calendarOpen.value = false
        _startMenuOpen.value = false
        _quickSettingsOpen.value = false
        _wallpaperPickerOpen.value = false
    }

    fun launch(app: AppEntry) {
        _startMenuOpen.value = false
        if (!nexus.launchController.launch(app)) toast("Couldn't open " + app.label)
    }

    /** Opens a real app in a freeform window (only offered when the device supports it). */
    fun launchInWindow(app: AppEntry) {
        _startMenuOpen.value = false
        if (!nexus.launchController.launch(app, inWindow = true)) toast("Couldn't open " + app.label)
    }

    fun openAppInfo(app: AppEntry) {
        _startMenuOpen.value = false
        if (!appRepo.openAppInfo(app.component)) toast("App info unavailable")
    }

    fun addToDesktop(app: AppEntry) = viewModelScope.launch {
        when (desktop.addShortcut(app.component, gridColumns, gridRows)) {
            DesktopRepository.AddResult.Added -> toast(app.label + " added to desktop")
            DesktopRepository.AddResult.AlreadyPresent -> toast(app.label + " is already on the desktop")
            DesktopRepository.AddResult.Full -> toast("Desktop is full")
        }
    }

    fun removeFromDesktop(app: AppEntry) = viewModelScope.launch { desktop.removeShortcut(app.component) }

    fun moveShortcut(app: AppEntry, col: Int, row: Int) = viewModelScope.launch {
        desktop.moveShortcut(app.component, col, row, gridColumns, gridRows)
    }

    fun pin(app: AppEntry) = viewModelScope.launch { desktop.pin(app.component) }
    fun unpin(app: AppEntry) = viewModelScope.launch { desktop.unpin(app.component) }

    fun setPresetWallpaper(index: Int) = viewModelScope.launch { desktop.setPresetWallpaper(index) }

    fun setImageWallpaper(uri: Uri) = viewModelScope.launch {
        if (!desktop.setImageWallpaper(uri)) toast("Couldn't read that image")
    }

    private fun toast(msg: String) = Toast.makeText(getApplication(), msg, Toast.LENGTH_SHORT).show()
}
