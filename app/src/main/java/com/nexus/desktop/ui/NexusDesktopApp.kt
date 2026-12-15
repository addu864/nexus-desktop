package com.nexus.desktop.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun NexusDesktopApp(vm: DesktopViewModel) {
    val wallpaper by vm.wallpaper.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val appsLoaded by vm.appsLoaded.collectAsStateWithLifecycle()
    val desktopItems by vm.desktopItems.collectAsStateWithLifecycle()
    val pinnedComponents by vm.pinnedComponents.collectAsStateWithLifecycle()
    val pinnedApps by vm.pinnedApps.collectAsStateWithLifecycle()
    val battery by vm.battery.collectAsStateWithLifecycle()
    val startOpen by vm.startMenuOpen.collectAsStateWithLifecycle()
    val pickerOpen by vm.wallpaperPickerOpen.collectAsStateWithLifecycle()
    val favouriteApps by vm.favouriteApps.collectAsStateWithLifecycle()
    val favouriteActions = remember(vm) { FavouriteActions(add = { vm.addFavourite(it) }, remove = { vm.removeFavourite(it) }, move = { app, d -> vm.moveFavourite(app, d) }) }
    val quickOpen by vm.quickSettingsOpen.collectAsStateWithLifecycle()

    val actions = remember(vm) {
        AppActions(
            launch = vm::launch,
            addToDesktop = { vm.addToDesktop(it) },
            removeFromDesktop = { vm.removeFromDesktop(it) },
            pin = { vm.pin(it) },
            unpin = { vm.unpin(it) },
            appInfo = vm::openAppInfo,
        )
    }

    // A home screen has nothing to go back to: Back only closes panels.
    BackHandler(enabled = true) { vm.onHomePressed() }

    Box(Modifier.fillMaxSize()) {
        WallpaperLayer(wallpaper)
        Column(Modifier.fillMaxSize()) {
            DesktopGrid(
                items = desktopItems,
                pinned = pinnedComponents,
                actions = actions,
                onMove = { item, c, r -> vm.moveShortcut(item.app, c, r) },
                onGridSize = vm::onGridSize,
                onEmptyTap = vm::closeStartMenu,
                onEmptyLongPress = vm::openWallpaperPicker,
                modifier = Modifier.weight(1f).fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(top = 8.dp),
            )
            Taskbar(
                startMenuOpen = startOpen,
                pinned = pinnedApps,
                battery = battery,
                actions = actions,
                onStartClick = vm::toggleStartMenu,
                quickSettingsOpen = quickOpen,
                onQuickSettingsClick = vm::toggleQuickSettings,
            )
        }

        if (startOpen || quickOpen) {
            // Tap outside the menu to close it (taskbar area excluded).
            Box(
                Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = TaskbarHeight)
                    .background(Color.Black.copy(alpha = 0.15f))
                    .pointerInput(Unit) { detectTapGestures { vm.closeStartMenu() } }
            )
        }
        AnimatedVisibility(
            visible = startOpen,
            enter = fadeIn() + slideInVertically { it / 6 },
            exit = fadeOut() + slideOutVertically { it / 6 },
            modifier = Modifier.align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 8.dp, end = 8.dp, bottom = TaskbarHeight + 8.dp)
                .imePadding(),
        ) {
            AppLauncher(
                apps = apps,
                loaded = appsLoaded,
                pinned = pinnedComponents,
                favourites = favouriteApps,
                favouriteActions = favouriteActions,
                actions = actions,
                onWallpaper = vm::openWallpaperPicker,
            )
        }

        AnimatedVisibility(
            visible = quickOpen,
            enter = fadeIn() + slideInVertically { it / 6 },
            exit = fadeOut() + slideOutVertically { it / 6 },
            modifier = Modifier.align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(start = 8.dp, end = 8.dp, bottom = TaskbarHeight + 8.dp),
        ) {
            QuickSettingsPanel(
                tiles = vm.quickSettingTiles,
                battery = battery,
                onTile = vm::openQuickSetting,
            )
        }

        if (pickerOpen) {
            WallpaperPickerDialog(
                current = wallpaper,
                onPreset = { vm.setPresetWallpaper(it) },
                onImage = { vm.setImageWallpaper(it) },
                onDismiss = vm::closeWallpaperPicker,
            )
        }
    }
}
