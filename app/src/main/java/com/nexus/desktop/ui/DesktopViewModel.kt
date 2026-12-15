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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DesktopItem(val shortcut: Shortcut, val app: AppEntry)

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

    fun toggleStartMenu() { _quickSettingsOpen.value = false; _startMenuOpen.value = !_startMenuOpen.value }
    fun toggleQuickSettings() { _startMenuOpen.value = false; _quickSettingsOpen.value = !_quickSettingsOpen.value }
    /** Closes the start menu and quick-settings flyouts. */
    fun closeStartMenu() { _startMenuOpen.value = false; _quickSettingsOpen.value = false }
    fun openWallpaperPicker() { closeStartMenu(); _wallpaperPickerOpen.value = true }

    fun openQuickSetting(tile: QuickSetting) {
        if (tile == QuickSetting.Wallpaper) { openWallpaperPicker(); return }
        _quickSettingsOpen.value = false
        if (!systemPanels.open(tile)) toast(tile.title + " settings aren't available on this device")
    }
    fun closeWallpaperPicker() { _wallpaperPickerOpen.value = false }

    fun onHomePressed() {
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
