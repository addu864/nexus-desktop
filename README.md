# Nexus Desktop

A Windows 11-inspired desktop shell for Android: a native Kotlin + Jetpack Compose (Material 3) home-screen app. No root needed; every extra permission is optional and explained in the app.

> Nexus Desktop is an independent project. It isn't affiliated with or endorsed by Microsoft. It uses no Microsoft logos, wallpapers or Segoe UI: the font is **Selawik** (SIL OFL 1.1), the icons are **Fluent UI System Icons** (MIT), and the Start glyph and wallpapers are original. See [NOTICE.md](NOTICE.md).

## What's new in v1.2.0 (One Piece Edition)
- **Nexus Anime Worlds**: a theme system that restyles the whole desktop at once (palette, type, corner shapes, wallpapers, icon set, taskbar, Start, tray and clock, running pills and motion). Pick a theme under **Settings › Anime Themes**. It switches live with no restart and is remembered (DataStore). **Switch back to standard Nexus** returns to the Fluent look.
- **One Piece-inspired theme** (phase 1): deep ocean blues with straw-hat gold and red, gold-edged glass panels, a straw-hat Start button, a spyglass search, a log-pose Task View, and nautical window icons (treasure map, logbook, compass, helm, anchor). App icons sit on glass plates, Start has a compass-rose motif, and panels move with a slower "swell" easing.
- **Six original wallpapers**, all drawn procedurally at the screen's real size so they fit any resolution or aspect ratio: *Grand Line Dusk*, *Golden Caravel* (an original caravel with a sun-maned lion figurehead), *Straw Hat*, *Sun God* (a white and gold radiant burst), *Wanted* (a generic "WANTED / DEAD OR ALIVE" poster with your profile name, your initial under a straw-hat silhouette and a bounty worked out from your name; no portrait) and *Log Pose Chart*.
- **Custom wallpaper in any theme**: under *Settings › Anime Themes › Wallpaper* (or *Change wallpaper…* on the desktop menu), use **Choose photo** (system photo picker) or **Browse files** (Storage Access Framework). Nexus keeps the URI permission when the provider allows it and also keeps a private copy, so the wallpaper survives reboots. The image is centre-cropped for any aspect ratio, and the theme's glass UI stays on top. Each theme remembers its own wallpaper.
- **Coming soon**: Jujutsu Kaisen-inspired, My Hero Academia-inspired and Solo Leveling-inspired slots are shown but locked. Phase 2 will fill them in.
- **Lite edition**: `NexusDesktop-v1.2.0-lite.apk` leaves out All files access, Usage access, the notification listener and *Modify system settings*. The features that need them are hidden or explained, so Play Protect and other installers are less likely to flag it. See [docs/LIMITATIONS.md](docs/LIMITATIONS.md#play-protect).
- **Release signing**: release APKs are signed with a dedicated Nexus release key (RSA 4096), not a debug key.
- **Fix**: the v1.1 freeze (ANR) when the desktop right-click menu or Settings was open. Compose's `Popup` polled its window position on every frame while it was open. Menus are now drawn inside the main window, so an open menu costs nothing while idle.

> **Fan-made.** The anime themes are fan-made and not affiliated with or endorsed by Eiichiro Oda, Shueisha or Toei Animation (or the creators and publishers of any other series named here). Nexus Desktop contains no official artwork, character likenesses, logos, Jolly Rogers or series fonts. Every image is original and drawn in code.

### Adding a theme
1. Add a slot in `domain/themes/ThemeRegistry.kt` (`ThemeIds` plus `ThemeRegistry.all`), or flip an existing *Coming soon* slot to `Available`.
2. Create a package `ui/themes/<name>/` with a palette, icons and procedural wallpapers, plus an object that implements `ThemeSpec` (`palette`, `typography`, `shapes`, `wallpapers`, `icons`, `chrome`, `motion` and optional `sounds`).
3. Register it in `ThemeSpecs` (`ui/themes/ThemeSpec.kt`). `ThemeRegistryTest` checks that every available slot has a spec and that every title ends in "-inspired".

## What's new in v1.1.0 (Fluent redesign)
- **Look**: light and dark themes (follow the system, or pick one under Settings › Personalization › Colors), 7 accent colours (Azure by default), acrylic panels (real background blur on Android 12+, translucent tint on Android 10–11), Selawik type, 4/8/12 dp rounded corners, and Fluent icons.
- **Desktop**: labelled, draggable icons. The right-click / long-press menu offers icon size, labels, **Sort by name**, **Refresh** (re-reads the installed apps, the saved layout and permission state, with a short fade), File Explorer, Show desktop, wallpaper, Personalize and Display settings. There are 6 new original wallpapers ("Flow" is the default).
- **Taskbar**: centred or left-aligned. It has Start, Search, Task View, pinned apps and Nexus windows with running/focused pills, real tray state (network type and validation, Bluetooth, volume, battery and charging), and a two-line clock that opens a calendar flyout.
- **Start**: search, a pinned grid, *All apps*, **Recommended** (only what you opened through Nexus, stored on the device and clearable), your local profile (name and picture), and a power menu with only real actions: Restart Nexus, Choose home app, and Power settings.
- **Quick Settings**: tiles show real state and open Android's panels; Android doesn't let apps toggle radios. The volume slider is real. The brightness slider changes system brightness with *Modify system settings*, otherwise only the Nexus window. A media card appears when you grant Notification access. There are also a dark-mode toggle and a link to Nexus Settings.
- **Windows**: Fluent title bars with a red close button on hover, drag, resize from any edge or corner, a snap-layout chooser on the maximize button, edge snapping (left/right half, top for maximize), Meta+←/→ snapping, Alt+Tab cards, and **Task View** (Meta+Tab).
- **File Explorer**: Home with known folders (Desktop, Documents, Downloads, Pictures, Music, Videos) mapped honestly to Android storage. Paths are shown as Android paths and C:\ paths are never invented. There are also a picked-folders tree, address bar, search, sort, grid/list views, cut/copy/paste/rename/delete and new folder/text file.
- **Settings app** with a left nav: System (display, sound, battery, storage), Bluetooth & devices (Bluetooth state, connected keyboards, mice and controllers), Network & internet (live ConnectivityManager state), Personalization (theme, accent, transparency, wallpaper, taskbar, desktop, animations, export/import/reset), Apps (installed apps open App info, plus running-app and window options), Accounts (local profile, system accounts), Accessibility, Privacy & security (each optional permission with its status, why it's needed and what happens without it; Clear Nexus history) and About. Each page links to the matching Android Settings screens for things an app can't change.
- **Animations** follow Settings › Personalization › Animation effects (off means no motion).

Everything from v1.0.0 is still here. The original feature list follows.

## Features (v1.0.0 baseline)
- **Home launcher**: `MAIN + HOME + DEFAULT` intent filter. It also has a `LAUNCHER` entry so you can open it from your current launcher to try it out. Edge-to-edge, with system bars hidden (immersive; swipe from an edge to show them). Works in portrait and landscape.
- **Wallpaper**: 6 built-in dark gradients (Obsidian is the default), or any image from the system photo picker. The picked image is copied into private app storage, so it needs no storage permission and keeps working after the picker's temporary access ends. Your choice is saved. Long-press an empty spot on the desktop, or use Start → Wallpaper…
- **Desktop shortcuts**: a grid that fits the screen. To add an app, long-press it in the Start menu or taskbar and pick "Add to desktop". Tap a shortcut to open the app. Long-press it for Remove / Pin / App info. Drag it to move it; it snaps to the grid and swaps places if the cell is taken. Positions are saved. If the grid gets smaller (for example when you rotate), shortcuts that don't fit are moved to free cells on screen and their saved positions stay unchanged.
- **Taskbar**: Start button, pinned apps (tap to open, long-press to unpin), a quick-settings button, battery level and charging state (from the sticky `ACTION_BATTERY_CHANGED` broadcast, no permission), and a clock and date that follow the system 12/24 h setting.
- **Start menu**: every launchable app for the current user, in alphabetical order with icons and a search box (matches name or package). Tap to open; long-press to add to desktop, pin, or open App info. The list refreshes by itself when an app is installed, removed or updated (`LauncherApps.Callback`). Uninstalled apps are also removed from the desktop and taskbar.
- **Favourites (Phase 2)**: long-press any app in the Start menu → *Add to favourites*. Favourites appear in their own section at the top of the Start menu (hidden while searching), in the order you choose (*Move up* / *Move down*). They're saved, and dropped automatically when an app is uninstalled. Search ranks name-prefix matches first, then other name matches, then package-name matches.
- **Nexus windows (Phase 3)**: Notes (one scratchpad saved on the device), System info (device, Android version, screen, memory, storage, freeform and NFC support) and Settings open from the *Nexus apps* section of the Start menu as windows inside Nexus Desktop. Drag the title bar to move, drag the bottom-right corner to resize, double-tap the title bar or use the buttons to maximize, minimize and close. Several windows can be open at once; touching one brings it to the front. Windows are kept on screen when you rotate. These are Nexus's own panels: **other Android apps can't be placed inside them** (see limitations).
- **Taskbar entries and switching (Phase 3)**: open Nexus windows appear in the taskbar (tap to focus, tap again to minimize, long-press for Minimize / Maximize / Close). The switch-windows button (two frames, next to Start) shows all Nexus windows plus active real apps; tap one to switch to it. Back minimizes the focused window.
- **Running-app hints (Phase 3)**: Android doesn't tell launchers which apps are running, so the taskbar is honest about what it knows. Apps you opened from Nexus this session get a small dot. If you grant **Usage access** (Settings window → Running apps → Grant), apps used in the last hour get a dot too. Long-press shows which of the two a dot comes from. Usage data is read on the device and not stored. Without Usage access everything else still works.
- **Real apps in windows (Phase 3)**: if the device supports freeform windows (`FEATURE_FREEFORM_WINDOW_MANAGEMENT` or the developer option "Enable freeform windows"), app menus get **Open in window**, which launches the app with `ActivityOptions.setLaunchBounds`, and Settings has "Open apps in a window by default". Otherwise apps open full screen, and the option isn't shown.
- **Files (Phase 4)**: a file manager in a Nexus window (Start → Nexus apps → Files). By default it uses folders you pick with the system folder picker (Storage Access Framework); access is kept across reboots until you choose *Remove access*. Optionally, turn on **All files access** (Android 11+, in system Settings) or the storage permission (Android 10) to browse all of internal storage. Browse with breadcrumbs, create folders, rename, copy / cut / paste (also between locations), delete with confirmation, select several items, show or hide hidden files, and open files in other apps (`ACTION_VIEW`, through `FileProvider` for All-files paths). Copying and moving run in the background with progress and a Cancel button; name clashes become "name (1).ext"; copying a folder into itself is refused.
- **Keyboard, mouse and touch (Phase 5)**: with a hardware keyboard, tap Meta (or Search, or Ctrl+Esc) for Start, use ↑ ↓ Enter in Start results, Alt+Tab / Alt+Shift+Tab to switch windows (release Alt to choose), Alt+F4 or Ctrl+W to close a Nexus window, Meta+↑ / Meta+↓ to maximize / minimize, Meta+D to show the desktop, Meta+E for Files, Meta+I for Settings, Meta+A for quick settings, Esc to close menus. In Files: Ctrl+C / X / V, Ctrl+A, F2 rename, Delete, Backspace or Alt+↑ for up, Enter to open. F1 or Ctrl+/ opens the **Keyboard shortcuts** window. With a mouse: right-click opens context menus on desktop icons, the desktop itself (wallpaper, Files, Settings, Show desktop, shortcuts), taskbar items, Start rows and files; hover highlights; the scroll wheel scrolls lists; the window resize corner shows a crosshair. Touch: long-press is the context menu everywhere, drag windows by the title bar, swipe up on an empty part of the desktop for Start and down for quick settings.
- **Settings (Phase 6)**: the Settings window (Start → Nexus apps, Meta+I, or the desktop menu) changes everything live and saves it with DataStore: accent colour (six muted tones), panel transparency, wallpaper picture fit / fill, dim and blur (blur needs Android 12+), icon size, grid density, icon labels, taskbar at the bottom or top, taskbar auto-hide (a thin strip at the edge brings it back; it hides again 5 s after you're done), 12 / 24-hour or system clock, seconds, animations on/off and speed, plus the running-apps and window options. **Export** writes a small JSON file of these preferences only (no app lists, notes or files) with the system file picker; **Import** reads one back (unknown or out-of-range values fall back to defaults); **Reset** restores defaults without touching your icons, pins, favourites, wallpaper, notes or folders.
- **Compatibility (Phase 7)**: adapts to phone portrait, landscape, tablets and large/external displays (windows open maximized on small screens, the date hides on narrow taskbars, Start scales), keeps open windows across process death, and hides or explains features the device lacks. See [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md).
- **Quick settings**: the slider button on the taskbar opens a flyout with tiles for Internet, Wi-Fi, Volume and NFC (Android 10+ Settings panels that slide up over Nexus), plus Bluetooth, Display, Battery, Home app, Wallpaper and All settings. NFC only appears on devices that have it. Android doesn't let third-party apps flip these toggles themselves, so each tile opens the real system panel.
- Back and Home close open panels.

## Architecture
A single `:app` module, split into `ui` / `domain` / `data` packages. UI is Compose only and talks to a `ViewModel`; the `domain` package holds pure Kotlin rules (grid layout, search, models) with no Android dependencies; `data` wraps Android APIs and DataStore. Phase 2 can split these into Gradle modules (`:core:data`, `:core:ui`, `:feature:*`) once the window manager gives them something real to separate.

```
com.nexus.desktop
├── NexusApp.kt            Application; manual DI (one DesktopRepository + AppRepository)
├── MainActivity.kt        edge-to-edge + immersive, Home re-press handling
├── data/
│   ├── AppRepository.kt   LauncherApps: app list, icons, launch, App info, change callback
│   ├── DesktopRepository.kt  Preferences DataStore: shortcuts, pins, wallpaper; image copy
│   ├── LayoutCodec.kt     DataStore string codecs (unit-tested)
│   ├── SystemPanels.kt    opens Settings panels for quick-settings tiles
│   └── SystemStatus.kt    battery Flow
├── domain/
│   ├── DesktopLayout.kt   Shortcut model + pure grid logic (unit-tested)
│   ├── AppSearch.kt       start-menu search ranking (unit-tested)
│   ├── QuickSetting.kt    quick-settings tiles
│   └── Wallpapers.kt      WallpaperChoice model + gradient presets
└── ui/
    ├── theme/Theme.kt     Material 3 dark theme
    ├── DesktopViewModel.kt  state + actions (StateFlow)
    ├── NexusDesktopApp.kt root composable: wallpaper, desktop, taskbar, start menu, dialogs
    ├── Desktop.kt         shortcut grid, drag-to-snap, context menus
    ├── Taskbar.kt         start button, pinned apps, battery, clock
    ├── AppLauncher.kt     start menu
    ├── QuickSettingsPanel.kt quick-settings flyout
    ├── WorkspaceViewModel.kt  Nexus windows, switcher, taskbar hints, settings
    ├── WindowLayer.kt     window frames (move/resize/min/max/close)
    ├── Switcher.kt        window switcher
    ├── apps/              Notes, System info, Settings window content
    ├── files/             File manager ViewModel + UI
    ├── Wallpaper.kt       wallpaper layer (Coil) + picker dialog
    ├── AppIcon.kt, AppActions.kt
```
Permissions: nothing is requested at install. Optional, each explained in the app and each with a fallback: Usage access (`PACKAGE_USAGE_STATS`, taskbar hints) and All files access (`MANAGE_EXTERNAL_STORAGE` on Android 11+, `READ/WRITE_EXTERNAL_STORAGE` on Android 10; Files only). Both are granted by the user in system Settings. Note: Google Play restricts All files access; this app is sideloaded. Package visibility uses `<queries>` for MAIN/LAUNCHER (no `QUERY_ALL_PACKAGES`). The app does not read media itself; the photo picker returns one image.

## Build
Requirements: JDK 17+ (built here with JDK 21; the code targets Java 17) and the Android SDK (platform 35, build-tools 35). Put `sdk.dir` in `local.properties` or set `ANDROID_HOME`.
```
./gradlew assembleFullDebug       # app/build/outputs/apk/full/debug/app-full-debug.apk (~30 MB, unshrunk)
./gradlew assembleFullRelease     # full edition, R8, signed with keystore.properties if present
./gradlew assembleLiteRelease     # lite edition (no All files / Usage access / notification listener / WRITE_SETTINGS)
./gradlew assembleFullOptimized   # R8, debug-signed
./gradlew testFullDebugUnitTest lintFullDebug   # JVM unit tests + Robolectric Compose UI tests, lint
```
Versions: AGP 8.7.3, Gradle 8.11.1 (wrapper), Kotlin 2.0.21 with the Compose compiler plugin, Compose BOM 2024.12.01, DataStore 1.1.1, Coil 2.7.0, Robolectric 4.14.1 (tests). minSdk 29 (Android 10), target/compileSdk 35. The project also opens directly in Android Studio.

### Signing a release
No signing keys are included or generated. To sign `assembleFullRelease` / `assembleLiteRelease`, create a keystore once and keep it (and its passwords) safe; you need the same key for every future update:
```
keytool -genkeypair -v -keystore nexus-release.jks -alias nexus -keyalg RSA -keysize 4096 -validity 10000
```
Then create `keystore.properties` next to `settings.gradle.kts` (it's git-ignored):
```
storeFile=/absolute/path/nexus-release.jks
storePassword=…
keyAlias=nexus
keyPassword=…
```
or set `NEXUS_KEYSTORE`, `NEXUS_KEYSTORE_PASSWORD`, `NEXUS_KEY_ALIAS`, `NEXUS_KEY_PASSWORD`. A release-signed app can't be installed over the debug or optimized builds (different signature): uninstall those first. The full and lite editions share the package name and key, so either one installs over the other.

### Tests
`testFullDebugUnitTest` (121 tests) runs the pure logic tests (grid, favourites, window manager, taskbar hints, file rules and operations, shortcuts, settings JSON, clock, layout) and Robolectric UI tests that start the real `MainActivity` and drive Start, Nexus windows (open / minimize / restore / close), the switcher, Settings and quick settings, the desktop menu, and live anime-theme switching. Theme registry and persistence tests check the slots, fallbacks and DataStore round trips.

## Install without building
Download an APK from the [v1.2.0 release](https://github.com/addu864/nexus-desktop/releases/tag/v1.2.0) and open it on the phone, allowing "Install unknown apps" for your browser or file manager when asked:
- `NexusDesktop-v1.2.0.apk`: full edition, release-signed, R8.
- `NexusDesktop-v1.2.0-lite.apk`: lite edition, release-signed, without the four sensitive permissions. Use it if Play Protect blocks the full one.
- `NexusDesktop-v1.2.0-debug.apk`: unshrunk debug build, signed with a debug key.

Builds signed with different keys can't update each other. Uninstall first when you switch between debug and release.

## Set as the default launcher
1. Install: `adb install -r app/build/outputs/apk/debug/app-debug.apk`, or open the APK on the phone.
2. Press Home and pick **Nexus Desktop** → *Always*. Or go to Settings → Apps → Default apps → Home app → Nexus Desktop. On OnePlus/OxygenOS: Settings → Apps → Default apps → Home screen.
3. To switch back, choose your old launcher in the same setting.

## CI (optional)
[docs/ci-build.yml](docs/ci-build.yml) is a GitHub Actions workflow that builds the debug APK, runs unit tests and lint, and uploads the APK as an artifact on every push. It isn't enabled yet. To turn it on, copy it to `.github/workflows/build.yml` and commit it (from the GitHub web UI, or with a token that has the `workflow` scope).

See [docs/LIMITATIONS.md](docs/LIMITATIONS.md) for Android API limits and [ROADMAP.md](ROADMAP.md) for later phases.
