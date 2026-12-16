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
import com.nexus.desktop.data.LocalProfile
import com.nexus.desktop.domain.History
import com.nexus.desktop.domain.RecentItem
import com.nexus.desktop.domain.RecentKind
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
    private val _refreshKey = MutableStateFlow(0)
    val refreshKey: StateFlow<Int> = _refreshKey.asStateFlow()

    /** Desktop › Refresh: re-reads the installed app list, the saved layout and access state. */
    fun refreshDesktop() {
        appRepo.refresh()
        refreshAccess()
        viewModelScope.launch { desktop.reload(gridColumns, gridRows) }
        _refreshKey.value += 1
    }

    fun sortDesktopByName() {
        val labels = appRepo.apps.value.associate { it.component to it.label }
        viewModelScope.launch { desktop.sortByName({ labels[it] ?: it }, gridColumns, gridRows) }
    }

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

    private val userData = nexus.userData

    /** Nexus's own history (Start > Recommended). */
    val recent: StateFlow<List<RecentItem>> = combine(userData.recent, appRepo.apps) { r, a ->
        if (a.isEmpty()) r else History.prune(r, a.map { it.component }.toSet())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val profile: StateFlow<LocalProfile> = userData.profile.stateIn(viewModelScope, SharingStarted.Eagerly, LocalProfile())

    fun recordNexusApp(kind: com.nexus.desktop.domain.WindowKind) = viewModelScope.launch { userData.record(RecentKind.NexusApp, kind.name, kind.title) }
    fun removeRecent(r: RecentItem) = viewModelScope.launch { userData.forget(r.kind, r.id) }
    fun clearHistory() = viewModelScope.launch { userData.clearHistory(); toast("Nexus history cleared") }
    fun setProfileName(name: String) = viewModelScope.launch { userData.setName(name) }
    fun setAvatar(uri: Uri) = viewModelScope.launch { if (!userData.setAvatar(uri)) toast("Couldn't read that image") }
    fun removeAvatar() = viewModelScope.launch { userData.removeAvatar() }

    /** Opens a recent app or file. Nexus windows are opened by the caller. */
    fun openRecent(r: RecentItem) {
        when (r.kind) {
            RecentKind.App -> apps.value.firstOrNull { it.component == r.id }?.let { launch(it) } ?: toast(r.title + " isn't installed")
            RecentKind.File -> {
                _startMenuOpen.value = false
                val ctx = getApplication<Application>()
                try {
                    val uri = Uri.parse(r.id)
                    val view = android.content.Intent(android.content.Intent.ACTION_VIEW)
                        .setDataAndType(uri, com.nexus.desktop.data.files.LocalFileSource.mimeFor(r.title))
                        .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    ctx.startActivity(android.content.Intent.createChooser(view, r.title)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION))
                    viewModelScope.launch { userData.record(RecentKind.File, r.id, r.title, r.detail) }
                } catch (e: Exception) {
                    toast(r.title + " is no longer available")
                    removeRecent(r)
                }
            }
            RecentKind.NexusApp -> Unit
        }
    }

    /** Power menu: restarts the Nexus process (no system power action is faked). */
    fun restartNexus() {
        val ctx = getApplication<Application>()
        val i = android.content.Intent(ctx, com.nexus.desktop.MainActivity::class.java)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
        ctx.startActivity(i)
        Runtime.getRuntime().exit(0)
    }

    fun chooseHomeApp() = openSystemSettings(listOf(Settings.ACTION_HOME_SETTINGS, Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
    fun powerSettings() = openSystemSettings(listOf(android.content.Intent.ACTION_POWER_USAGE_SUMMARY, Settings.ACTION_BATTERY_SAVER_SETTINGS, Settings.ACTION_SETTINGS))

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
        else viewModelScope.launch { userData.record(RecentKind.App, app.component, app.label) }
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

    val themeWallpapers: StateFlow<Map<String, WallpaperChoice>> =
        desktop.themeWallpapers.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    fun setThemeArt(themeId: String, index: Int) = viewModelScope.launch { desktop.setThemeArt(themeId, index) }

    fun setThemeImage(themeId: String, uri: Uri) = viewModelScope.launch {
        if (!desktop.setThemeImage(themeId, uri)) toast("Couldn't read that image")
    }

    fun setImageWallpaper(uri: Uri) = viewModelScope.launch {
        if (!desktop.setImageWallpaper(uri)) toast("Couldn't read that image")
    }

    private fun toast(msg: String) = Toast.makeText(getApplication(), msg, Toast.LENGTH_SHORT).show()
}
