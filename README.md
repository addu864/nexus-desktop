# Nexus Desktop

A native Kotlin + Jetpack Compose home-screen app that gives Android phones a desktop-style shell.
**Phase 1 (this release): desktop shell**: wallpaper, desktop shortcuts, taskbar, start menu. No root needed, no special permissions.

## Features (Phase 1)
- **Home launcher**: `MAIN + HOME + DEFAULT` intent filter. It also has a `LAUNCHER` entry so you can open it from your current launcher to try it out. Edge-to-edge, with system bars hidden (immersive; swipe from an edge to show them). Works in portrait and landscape.
- **Wallpaper**: 6 built-in gradients, or any image from the system photo picker. The picked image is copied into private app storage, so it needs no storage permission and keeps working after the picker's temporary access ends. Your choice is saved. Long-press an empty spot on the desktop, or use Start → Wallpaper…
- **Desktop shortcuts**: a grid that fits the screen. To add an app, long-press it in the Start menu or taskbar and pick "Add to desktop". Tap a shortcut to open the app. Long-press it for Remove / Pin / App info. Drag it to move it; it snaps to the grid and swaps places if the cell is taken. Positions are saved. If the grid gets smaller (for example when you rotate), shortcuts that don't fit are moved to free cells on screen and their saved positions stay unchanged.
- **Taskbar**: Start button, pinned apps (tap to open, long-press to unpin), battery level and charging state (from the sticky `ACTION_BATTERY_CHANGED` broadcast, no permission), and a clock and date that follow the system 12/24 h setting.
- **Start menu**: every launchable app for the current user, in alphabetical order with icons and a search box (matches name or package). Tap to open; long-press to add to desktop, pin, or open App info. The list refreshes by itself when an app is installed, removed or updated (`LauncherApps.Callback`). Uninstalled apps are also removed from the desktop and taskbar.
- Back and Home close open panels.

## Architecture
A single `:app` module. It is split into layers by package, so ADDU's existing files (`MainActivity.kt`, `ui/theme/Theme.kt`, `ui/DesktopViewModel.kt`, `ui/NexusDesktopApp.kt`, `ui/Taskbar.kt`, `ui/AppLauncher.kt`) can be merged in file by file. Phase 2 should split it into Gradle modules (`:core:data`, `:core:ui`, `:feature:*`) once the window manager gives those modules something real to separate.

```
com.nexus.desktop
├── NexusApp.kt            Application; manual DI (one DesktopRepository + AppRepository)
├── MainActivity.kt        edge-to-edge + immersive, Home re-press handling
├── data/
│   ├── AppRepository.kt   LauncherApps: app list, icons, launch, App info, change callback
│   ├── DesktopRepository.kt  Preferences DataStore: shortcuts, pins, wallpaper; image copy
│   ├── DesktopLayout.kt   pure grid logic + codecs (unit-tested)
│   ├── Wallpapers.kt      WallpaperChoice model + gradient presets
│   └── SystemStatus.kt    battery Flow
└── ui/
    ├── theme/Theme.kt     Material 3 dark theme
    ├── DesktopViewModel.kt  state + actions (StateFlow)
    ├── NexusDesktopApp.kt root composable: wallpaper, desktop, taskbar, start menu, dialogs
    ├── Desktop.kt         shortcut grid, drag-to-snap, context menus
    ├── Taskbar.kt         start button, pinned apps, battery, clock
    ├── AppLauncher.kt     start menu
    ├── Wallpaper.kt       wallpaper layer (Coil) + picker dialog
    ├── AppIcon.kt, AppActions.kt
```
Permissions: **none**. Package visibility uses `<queries>` for MAIN/LAUNCHER (no `QUERY_ALL_PACKAGES`). The app does not read media itself; the photo picker returns one image.

## Build
Requirements: JDK 17+ (built here with JDK 21) and the Android SDK (platform 35, build-tools 35). Put `sdk.dir` in `local.properties` or set `ANDROID_HOME`.
```
./gradlew assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest lintDebug
```
Versions: AGP 8.7.3, Gradle 8.11.1 (wrapper), Kotlin 2.0.21 with the Compose compiler plugin, Compose BOM 2024.12.01, DataStore 1.1.1, Coil 2.7.0. minSdk 26, target/compileSdk 35. The project also opens directly in Android Studio.

## Set as the default launcher
1. Install: `adb install -r app/build/outputs/apk/debug/app-debug.apk`, or open the APK on the phone.
2. Press Home and pick **Nexus Desktop** → *Always*. Or go to Settings → Apps → Default apps → Home app → Nexus Desktop. On OnePlus/OxygenOS: Settings → Apps → Default apps → Home screen.
3. To switch back, choose your old launcher in the same setting.

See [docs/LIMITATIONS.md](docs/LIMITATIONS.md) for Android API limits and [ROADMAP.md](ROADMAP.md) for later phases.
