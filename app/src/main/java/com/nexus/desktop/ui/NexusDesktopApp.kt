package com.nexus.desktop.ui

import kotlinx.coroutines.delay
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import com.nexus.desktop.ui.theme.isDarkTheme
import com.nexus.desktop.ui.theme.FluentIcons
import com.nexus.desktop.ui.theme.nexusTween
import com.nexus.desktop.ui.theme.flyoutExit
import com.nexus.desktop.ui.theme.flyoutEnter
import com.nexus.desktop.ui.apps.SettingsCallbacks
import com.nexus.desktop.ui.apps.SettingsApp
import com.nexus.desktop.domain.TaskbarPosition
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexus.desktop.domain.WindowKind
import com.nexus.desktop.domain.WallpaperChoice
import com.nexus.desktop.domain.WindowState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexus.desktop.ui.files.FileManagerViewModel
import com.nexus.desktop.ui.files.FilesApp
import com.nexus.desktop.ui.apps.NotesApp
import com.nexus.desktop.ui.apps.ShortcutsApp
import com.nexus.desktop.ui.apps.SettingsSection
import com.nexus.desktop.ui.apps.SystemInfoApp
import com.nexus.desktop.ui.apps.WorkspaceSettings

@Composable
fun NexusDesktopApp(vm: DesktopViewModel, ws: WorkspaceViewModel) {
    val wallpaper by vm.wallpaper.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val appsLoaded by vm.appsLoaded.collectAsStateWithLifecycle()
    val desktopItems by vm.desktopItems.collectAsStateWithLifecycle()
    val pinnedComponents by vm.pinnedComponents.collectAsStateWithLifecycle()
    val battery by vm.battery.collectAsStateWithLifecycle()
    val startOpen by vm.startMenuOpen.collectAsStateWithLifecycle()
    val pickerOpen by vm.wallpaperPickerOpen.collectAsStateWithLifecycle()
    val favouriteApps by vm.favouriteApps.collectAsStateWithLifecycle()
    val quickOpen by vm.quickSettingsOpen.collectAsStateWithLifecycle()
    val windows by ws.windows.collectAsStateWithLifecycle()
    val taskbarApps by ws.taskbarApps.collectAsStateWithLifecycle()
    val switcherOpen by ws.switcherOpen.collectAsStateWithLifecycle()
    val freeform by ws.freeformSupported.collectAsStateWithLifecycle()
    val settings by ws.settings.collectAsStateWithLifecycle()
    val usageGranted by ws.usageGranted.collectAsStateWithLifecycle()
    val notes by ws.notes.collectAsStateWithLifecycle()
    val switcherSelection by ws.switcherSelection.collectAsStateWithLifecycle()
    val tray by vm.tray.collectAsStateWithLifecycle()
    val media by vm.media.collectAsStateWithLifecycle()
    val writeSettings by vm.writeSettings.collectAsStateWithLifecycle()
    val systemBrightness by vm.systemBrightness.collectAsStateWithLifecycle()
    val windowBrightness by vm.windowBrightness.collectAsStateWithLifecycle()
    val calendarOpen by vm.calendarOpen.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val searchFocus by vm.searchFocus.collectAsStateWithLifecycle()
    val taskViewOpen by ws.taskViewOpen.collectAsStateWithLifecycle()
    val settingsPage by ws.settingsPage.collectAsStateWithLifecycle()
    val refreshKey by vm.refreshKey.collectAsStateWithLifecycle()
    val notificationAccess by vm.notificationAccess.collectAsStateWithLifecycle()
    val dark = isDarkTheme(settings)
    val backdrop = remember { Backdrop() }
    val themeWallpapers by vm.themeWallpapers.collectAsStateWithLifecycle()
    val themeId = settings.animeTheme
    val isAnime = themeId != com.nexus.desktop.domain.themes.ThemeIds.FLUENT
    // Each anime theme has its own wallpaper; the standard theme keeps the global one.
    val effectiveWallpaper: WallpaperChoice? = if (isAnime) (themeWallpapers[themeId] ?: WallpaperChoice.ThemeArt(themeId, 0)) else wallpaper
    val wallpaperContext = remember(profile.displayName) { com.nexus.desktop.ui.themes.WallpaperContext(profile.displayName, profile.initial, null) }
    backdrop.wallpaper = effectiveWallpaper
    val activity = LocalContext.current as? android.app.Activity
    LaunchedEffect(windowBrightness) {
        activity?.window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = if (windowBrightness < 0f) -1f else windowBrightness } }
    }

    val favouriteActions = remember(vm) {
        FavouriteActions(add = { vm.addFavourite(it) }, remove = { vm.removeFavourite(it) }, move = { app, d -> vm.moveFavourite(app, d) })
    }
    val actions = remember(vm, freeform) {
        AppActions(
            launch = vm::launch,
            addToDesktop = { vm.addToDesktop(it) },
            removeFromDesktop = { vm.removeFromDesktop(it) },
            pin = { vm.pin(it) },
            unpin = { vm.unpin(it) },
            appInfo = vm::openAppInfo,
            openInWindow = if (freeform) vm::launchInWindow else null,
        )
    }
    val windowCallbacks = remember(ws) {
        WindowCallbacks(ws::focus, ws::close, ws::minimize, ws::toggleMaximize, ws::move, ws::resizeEdges, ws::snap)
    }
    val taskbarWindowActions = remember(ws) { TaskbarWindowActions(ws::taskbarWindowClick, ws::minimize, ws::toggleMaximize, ws::close) }
    val openNexusApp: (WindowKind) -> Unit = { vm.closeStartMenu(); ws.openWindow(it); vm.recordNexusApp(it) }
    val startCallbacks = remember(vm, ws) {
        StartCallbacks(
            openNexusApp = { vm.closeStartMenu(); ws.openWindow(it); vm.recordNexusApp(it) },
            openSettingsPage = { vm.closeStartMenu(); ws.openSettings(it) },
            openRecent = { r ->
                if (r.kind == com.nexus.desktop.domain.RecentKind.NexusApp) {
                    runCatching { WindowKind.valueOf(r.id) }.getOrNull()?.let { vm.closeStartMenu(); ws.openWindow(it); vm.recordNexusApp(it) }
                } else vm.openRecent(r)
            },
            removeRecent = { vm.removeRecent(it) },
            restartNexus = vm::restartNexus,
            chooseHomeApp = { vm.chooseHomeApp() },
            powerSettings = { vm.powerSettings() },
        )
    }

    // A home screen has nothing to go back to: Back closes panels, then the focused window.
    BackHandler(enabled = true) {
        when {
            switcherOpen -> ws.closeSwitcher()
            taskViewOpen -> ws.closeTaskView()
            startOpen || quickOpen || pickerOpen || calendarOpen -> vm.onHomePressed()
            windows.focusedId != null -> ws.minimize(windows.focusedId!!)
        }
    }

    val atTop = settings.taskbarPosition == TaskbarPosition.Top
    var revealed by remember { mutableStateOf(false) }
    val anyFlyout = startOpen || quickOpen || switcherOpen || calendarOpen || taskViewOpen
    val taskbarShown = !settings.taskbarAutoHide || revealed || anyFlyout
    // Auto-hide: hide again a few seconds after the last flyout closed.
    LaunchedEffect(revealed, anyFlyout, settings.taskbarAutoHide) {
        if (settings.taskbarAutoHide && revealed && !anyFlyout) { delay(5_000); revealed = false }
    }
    val settingsCallbacks = remember(ws, vm) {
        SettingsCallbacks(
            update = { f -> ws.updateSettings(f) },
            chooseWallpaper = vm::openWallpaperPicker,
            export = { ws.exportSettings(it) },
            import = { ws.importSettings(it) },
            reset = { ws.resetSettings() },
            requestUsageAccess = ws::requestUsageAccess,
            openLink = { l -> vm.openSystemSettings(l.actions, l.withPackage) },
            appInfo = { a -> vm.openAppInfo(a) },
            setProfileName = { n -> vm.setProfileName(n) },
            setAvatar = { u -> vm.setAvatar(u) },
            removeAvatar = { vm.removeAvatar() },
            clearHistory = { vm.clearHistory() },
            requestAllFiles = { vm.openSystemSettings(com.nexus.desktop.domain.SystemLink.AllFilesAccess.actions, true) },
            openShortcuts = { ws.openWindow(WindowKind.Shortcuts) },
            deviceInfo = { ws.deviceInfo() },
            setThemeArt = { id, i -> vm.setThemeArt(id, i) },
            setThemeImage = { id, u -> vm.setThemeImage(id, u) },
        )
    }
    val taskbarCallbacks = remember(vm, ws) {
        TaskbarCallbacks(
            start = { ws.closeSwitcher(); ws.closeTaskView(); vm.toggleStartMenu() },
            search = { ws.closeSwitcher(); ws.closeTaskView(); vm.openSearch() },
            taskView = { vm.closeStartMenu(); ws.toggleTaskView() },
            tray = { ws.closeSwitcher(); vm.toggleQuickSettings() },
            clock = { ws.closeSwitcher(); vm.toggleCalendar() },
        )
    }
    val quickCallbacks = remember(vm, ws) {
        QuickSettingsCallbacks(
            openTile = vm::openQuickSetting,
            setVolume = { vm.setVolume(it) },
            setBrightness = vm::setBrightness,
            requestWriteSettings = { vm.requestWriteSettings() },
            toggleDarkTheme = { ws.updateSettings { s -> s.copy(themeMode = if (s.themeMode == com.nexus.desktop.domain.ThemeMode.Dark) com.nexus.desktop.domain.ThemeMode.Light else com.nexus.desktop.domain.ThemeMode.Dark) } },
            playPause = vm::mediaPlayPause,
            next = vm::mediaNext,
            previous = vm::mediaPrevious,
            openNexusSettings = { vm.closeStartMenu(); ws.openWindow(WindowKind.Settings) },
        )
    }
    val taskbarSlot: @Composable () -> Unit = {
        AnimatedVisibility(
            visible = taskbarShown,
            enter = if (settings.animations) expandVertically(nexusTween()) + fadeIn(nexusTween()) else EnterTransition.None,
            exit = if (settings.animations) shrinkVertically(nexusTween()) + fadeOut(nexusTween()) else ExitTransition.None,
        ) {
                Taskbar(
                    open = TaskbarOpen(start = startOpen, search = false, taskView = taskViewOpen, quick = quickOpen, calendar = calendarOpen),
                    callbacks = taskbarCallbacks,
                    apps = taskbarApps,
                    windows = windows.windows.sortedBy { it.id },
                    focusedWindow = windows.focusedId,
                    windowActions = taskbarWindowActions,
                    tray = tray,
                    actions = actions,
                    atTop = atTop,
                )
            }
        if (!taskbarShown) {
            // Reveal strip for the auto-hidden taskbar: tap or swipe it.
            Box(
                Modifier.fillMaxWidth()
                    .then(if (atTop) Modifier.statusBarsPadding() else Modifier.navigationBarsPadding())
                    .height(10.dp)
                    .background(Color.White.copy(alpha = 0.06f))
                    .pointerInput(Unit) { detectTapGestures { revealed = true } }
                    .pointerInput(Unit) { detectVerticalDragGestures { change, _ -> change.consume(); revealed = true } }
                    .semantics { contentDescription = "Show taskbar" },
            )
        }
    }
    val flyoutPad = if (atTop) Modifier.statusBarsPadding().padding(start = 8.dp, end = 8.dp, top = TaskbarHeight + 8.dp)
        else Modifier.navigationBarsPadding().padding(start = 8.dp, end = 8.dp, bottom = TaskbarHeight + 8.dp)

    val menuHost = remember { MenuHost() }
    CompositionLocalProvider(LocalBackdrop provides backdrop, LocalMenuHost provides menuHost, LocalWallpaperContext provides wallpaperContext) {
    Box(Modifier.fillMaxSize().onSizeChanged { backdrop.rootSize = it }) {
        WallpaperLayer(effectiveWallpaper)
        Column(Modifier.fillMaxSize()) {
            if (atTop) taskbarSlot()
            Box(
                Modifier.weight(1f).fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Horizontal + if (atTop) WindowInsetsSides.Bottom else WindowInsetsSides.Top)),
            ) {
                DesktopGrid(
                    items = desktopItems,
                    pinned = pinnedComponents,
                    actions = actions,
                    onMove = { item, c, r -> vm.moveShortcut(item.app, c, r) },
                    onGridSize = vm::onGridSize,
                    onEmptyTap = { vm.closeStartMenu(); ws.closeSwitcher(); revealed = false },
                    desktopMenu = listOf(
                        DesktopMenuEntry("Large icons", FluentIcons.Grid, checked = settings.iconSize == com.nexus.desktop.domain.IconSize.Large) { ws.updateSettings { it.copy(iconSize = com.nexus.desktop.domain.IconSize.Large) } },
                        DesktopMenuEntry("Medium icons", null, checked = settings.iconSize == com.nexus.desktop.domain.IconSize.Medium) { ws.updateSettings { it.copy(iconSize = com.nexus.desktop.domain.IconSize.Medium) } },
                        DesktopMenuEntry("Small icons", null, checked = settings.iconSize == com.nexus.desktop.domain.IconSize.Small) { ws.updateSettings { it.copy(iconSize = com.nexus.desktop.domain.IconSize.Small) } },
                        DesktopMenuEntry("Show icon labels", null, checked = settings.showIconLabels, dividerAfter = true) { ws.updateSettings { it.copy(showIconLabels = !it.showIconLabels) } },
                        DesktopMenuEntry("Sort by name", FluentIcons.Sort) { vm.sortDesktopByName() },
                        DesktopMenuEntry("Refresh", FluentIcons.Refresh, dividerAfter = true) { vm.refreshDesktop() },
                        DesktopMenuEntry("Open File Explorer", FluentIcons.Folder) { ws.openWindow(WindowKind.Files) },
                        DesktopMenuEntry("Show desktop", FluentIcons.Desktop) { ws.showDesktop() },
                        DesktopMenuEntry("Keyboard shortcuts", FluentIcons.Keyboard, dividerAfter = true) { ws.openWindow(WindowKind.Shortcuts) },
                        DesktopMenuEntry("Change wallpaper…", FluentIcons.Image) { vm.openWallpaperPicker() },
                        DesktopMenuEntry("Personalize", FluentIcons.PaintBrush) { ws.openSettings(com.nexus.desktop.domain.SettingsPage.Personalization) },
                        DesktopMenuEntry("Display settings", FluentIcons.Brightness) { vm.openSystemSettings(com.nexus.desktop.domain.SystemLink.Display.actions) },
                    ),
                    refreshKey = refreshKey,
                    onSwipeUp = { ws.closeSwitcher(); if (!startOpen) vm.toggleStartMenu() },
                    onSwipeDown = { ws.closeSwitcher(); if (!quickOpen) vm.toggleQuickSettings() },
                    modifier = Modifier.fillMaxSize().padding(top = 8.dp),
                )
                WindowLayer(windows, windowCallbacks, ws::onArea, Modifier.fillMaxSize()) { win ->
                    when (win.kind) {
                        WindowKind.Files -> FilesApp(viewModel<FileManagerViewModel>())
                        WindowKind.Notes -> NotesApp(notes, ws::saveNotes)
                        WindowKind.Shortcuts -> ShortcutsApp()
                        WindowKind.SystemInfo -> SystemInfoApp(ws::deviceInfo)
                        WindowKind.Settings -> SettingsApp(settings, settingsPage, ws::showSettingsPage,
                            com.nexus.desktop.ui.apps.SettingsEnv(tray, usageGranted, freeform, notificationAccess, writeSettings, profile, apps, themeWallpapers), settingsCallbacks)
                    }
                }
            }
            if (!atTop) taskbarSlot()
        }

        if (startOpen || quickOpen || switcherOpen || calendarOpen) {
            // Tap outside a flyout to close it (taskbar area excluded).
            Box(
                Modifier.fillMaxSize()
                    .then(if (atTop) Modifier.statusBarsPadding().padding(top = TaskbarHeight) else Modifier.navigationBarsPadding().padding(bottom = TaskbarHeight))
                    .background(Color.Black.copy(alpha = if (switcherOpen) 0.35f else 0.0f))
                    .pointerInput(Unit) { detectTapGestures { vm.closeStartMenu(); ws.closeSwitcher() } }
            )
        }
        AnimatedVisibility(
            visible = startOpen,
            enter = flyoutEnter(atTop),
            exit = flyoutExit(atTop),
            modifier = Modifier.align(
                if (settings.taskbarAlignment == com.nexus.desktop.domain.TaskbarAlignment.Center) (if (atTop) Alignment.TopCenter else Alignment.BottomCenter)
                else (if (atTop) Alignment.TopStart else Alignment.BottomStart),
            ).then(flyoutPad).imePadding(),
        ) {
            StartMenu(
                apps = apps,
                loaded = appsLoaded,
                pinned = pinnedComponents,
                favourites = favouriteApps,
                favouriteActions = favouriteActions,
                actions = actions,
                recent = recent,
                profile = profile,
                focusSearch = searchFocus,
                cb = startCallbacks,
            )
        }
        AnimatedVisibility(
            visible = quickOpen,
            enter = flyoutEnter(atTop),
            exit = flyoutExit(atTop),
            modifier = Modifier.align(if (atTop) Alignment.TopEnd else Alignment.BottomEnd).then(flyoutPad),
        ) {
            QuickSettingsPanel(
                tiles = vm.quickSettingTiles,
                tray = tray,
                dark = dark,
                brightness = if (writeSettings || windowBrightness < 0f) systemBrightness else windowBrightness,
                systemBrightness = writeSettings,
                media = media,
                cb = quickCallbacks,
            )
        }
        AnimatedVisibility(
            visible = calendarOpen,
            enter = flyoutEnter(atTop),
            exit = flyoutExit(atTop),
            modifier = Modifier.align(if (atTop) Alignment.TopEnd else Alignment.BottomEnd).then(flyoutPad),
        ) { CalendarFlyout() }
        AnimatedVisibility(
            visible = taskViewOpen,
            enter = if (settings.animations) fadeIn(nexusTween()) + scaleIn(nexusTween(), initialScale = 1.04f) else EnterTransition.None,
            exit = if (settings.animations) fadeOut(nexusTween(150)) + scaleOut(nexusTween(150), targetScale = 1.04f) else ExitTransition.None,
            modifier = Modifier.fillMaxSize().then(if (atTop) Modifier.statusBarsPadding().padding(top = TaskbarHeight) else Modifier.navigationBarsPadding().padding(bottom = TaskbarHeight)),
        ) {
            TaskView(
                windows = windows.mru,
                apps = taskbarApps.filter { it.activity != null },
                onSelect = ws::taskViewSelect,
                onClose = ws::close,
                onApp = { ws.closeTaskView(); vm.launch(it.app) },
                onShowDesktop = { ws.closeTaskView(); ws.showDesktop() },
                onDismiss = ws::closeTaskView,
            )
        }
        AnimatedVisibility(
            visible = switcherOpen,
            enter = if (settings.animations) fadeIn(nexusTween()) + scaleIn(nexusTween(), initialScale = 0.96f) else EnterTransition.None,
            exit = if (settings.animations) fadeOut(nexusTween(150)) + scaleOut(nexusTween(150), targetScale = 0.96f) else ExitTransition.None,
            modifier = Modifier.align(Alignment.Center).padding(16.dp),
        ) {
            Switcher(targets = remember(windows, taskbarApps) { ws.switchTargets() }, selected = switcherSelection, onSelect = ws::switchTo)
        }

        if (pickerOpen) {
            WallpaperPickerDialog(
                current = wallpaper,
                onPreset = { vm.setPresetWallpaper(it) },
                onImage = { vm.setImageWallpaper(it) },
                onDismiss = vm::closeWallpaperPicker,
                themeId = themeId,
                themeCurrent = themeWallpapers[themeId],
                onThemeArt = { vm.setThemeArt(themeId, it) },
                onThemeImage = { vm.setThemeImage(themeId, it) },
            )
        }
        MenuHostLayer(menuHost)
    }
}
}
