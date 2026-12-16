# Android API limitations (no root)

| Desired feature | Status | Why |
|---|---|---|
| Real windows for other apps (move/resize/overlap) | Only via the system, when supported | Third-party apps can't host or draw other apps' activities, so Nexus windows only ever contain Nexus's own tools. `ActivityOptions.setLaunchBounds()` asks the system for a freeform window, and only takes effect when the device supports freeform (`FEATURE_FREEFORM_WINDOW_MANAGEMENT`, the developer option "Enable freeform windows", Samsung DeX, or Android desktop windowing). Nexus shows *Open in window* only then. Once open, the system (not Nexus) owns that window: Nexus can't move, resize, minimize or close it. |
| Running / recent apps in the taskbar | Hints only | `ActivityManager.getRunningTasks` only returns your own tasks since Android 5. Nexus marks apps opened from Nexus this session (it can't know if they were closed since), and, with the optional Usage access special permission, apps resumed in the last hour (`UsageStatsManager.queryEvents`). Neither means "still running"; the long-press menu says which source a dot comes from. |
| Switching to or closing other apps | Switch only | The switcher relaunches a real app, which brings its existing task forward if there is one. Closing other apps isn't possible (`killBackgroundProcesses` doesn't close foreground apps). |
| Taking over the system navigation / gesture bar | Not possible | Only the system launcher integrates with gesture navigation and the recents animation. A third-party home app gets Home presses through `onNewIntent`. |
| Showing the app over other apps (always-on taskbar) | Not done | Would need `SYSTEM_ALERT_WINDOW` (special access) plus an overlay service, and it can't sit on top of system UI. Not justified for Phase 1. |
| Notifications / system tray | Not done | Needs NotificationListenerService special access. Possible later as an opt-in. |
| Wi-Fi / Bluetooth toggles | Limited | Since Android 10, apps can't toggle Wi-Fi directly; only Settings panels (`Settings.Panel.*`) are allowed. |
| Battery indicator | Works | Sticky `ACTION_BATTERY_CHANGED` broadcast, no permission. Hidden on devices that report no battery. |
| Listing installed apps | Works, launchable only | Package visibility (Android 11+) is limited to MAIN/LAUNCHER activities through `<queries>` + `LauncherApps`. `QUERY_ALL_PACKAGES` isn't needed and would face Play policy review. |
| Work profile apps | Not shown | Only `Process.myUserHandle()` is listed for now. `LauncherApps` does support other profiles; possible later. |
| Uninstalling from the menu | Not offered | `ACTION_DELETE` needs `REQUEST_DELETE_PACKAGES`. "App info" opens the system page, where Uninstall is available. |
| Wallpaper behind other apps / system wallpaper | Not set | The wallpaper is drawn only inside Nexus Desktop. Setting the system wallpaper would need `SET_WALLPAPER`; not needed for Phase 1. |
| Hidden system bars | Transient | Immersive mode hides the bars, but a swipe from the edge always shows them again (system policy). |
| Photo-picker images | Copied | Photo-picker URI grants are temporary, so the chosen image is copied into private storage. On devices without the picker (no Play-system-updated picker backport), it falls back to the Storage Access Framework document picker. Neither path needs a permission. |
| File manager scope | Picked folders by default | Scoped storage (Android 10+) limits apps to their own files. Nexus uses the system folder picker (SAF) with persisted permissions by default. Android 11+ doesn't allow picking the root of internal storage, `Download` root, or `Android/data` / `Android/obb` with the picker. All files access (optional) allows broad browsing, but `Android/data` and `Android/obb` stay off limits on Android 11+. |
| SAF performance | Slower | Listing and copying through SAF goes through the documents provider, so big folders and copies are slower than direct file access. Some providers (e.g. cloud ones) don't support rename or move; Nexus then copies and deletes, or shows the provider's error. |
| Opening files | Needs a viewer app | Files open via `ACTION_VIEW`; if no installed app handles the type, Nexus says so. |
| Meta / Alt+Tab shortcuts | Device-dependent | Some devices and OEM skins (e.g. Samsung DeX, Pixel desktop mode, Chromebooks) handle Meta, Meta+key or Alt+Tab themselves before apps see them. Those shortcuts then do the system action instead. Every shortcut also has a touch or mouse route. |
| Mouse | Basic | Right-click, hover and wheel scrolling work in Compose. Horizontal wheel scrolling of the taskbar and drag-and-drop of files between windows aren't supported. In Files, select items with right-click → Select (Ctrl+click isn't detected). |
| Edge gestures | Not used | System gesture navigation owns the screen edges, so Nexus's swipe gestures only work on empty desktop space. |
| Blur | Android 12+ only | `Modifier.blur` uses RenderEffect, which exists from Android 12. On Android 10–11 the blur slider is disabled. Panels use transparency, not live background blur (real-time backdrop blur isn't available to Compose apps without heavy workarounds). |
| Settings export | Preferences only | The export file has no wallpaper picture (a private file), app lists, notes or folder permissions, since those don't move between devices. |
| Device testing | Not done by the developer | Builds were verified with unit tests, Robolectric UI tests and lint only. See docs/COMPATIBILITY.md for what to check on a real device. |
| Baseline profile | Library profiles only | A Nexus-specific baseline profile needs an emulator or device to record. |

## v1.1.0 additions

| Feature | Status | Why |
|---|---|---|
| Wi-Fi, mobile data, Bluetooth, airplane-mode toggles | State shown, toggling opens system panels | Since Android 10, apps can't switch radios themselves; Nexus reads state (ConnectivityManager, BluetoothAdapter, Settings.Global) and opens `Settings.Panel` or Settings screens. |
| Brightness slider | System brightness only with *Modify system settings* | `WRITE_SETTINGS` is a special access the user grants; without it the slider dims only the Nexus window. |
| Media card | Opt-in | Reading other apps' media sessions requires Notification access. Nexus reads no notification content. |
| Shut down / Restart / Sleep / Lock | Not offered | Apps can't power off, reboot or lock the device without root or a device-admin/accessibility service. The power menu holds only real actions. |
| Task View with other apps' windows | Hints only | Android doesn't give launchers other apps' tasks or thumbnails; Task View shows Nexus windows and recently opened apps. |
| Blur (acrylic) | Android 12+ | `RenderEffect` blur needs API 31; Android 10–11 get a nearly opaque tint so text stays readable. |
| File Explorer: Downloads root, Android/data | Limited | SAF won't grant the Downloads root or Android/data on Android 11+; All files access is optional and explained. |
| Pairing Bluetooth devices, changing accounts | Deep link only | These are system-only operations; the Settings app opens the matching system screens. |
| Desktop "New › Folder/Shortcut" | Not offered | Desktop icons are app shortcuts; Android has no desktop folder concept to create there. |

## v1.2.0 additions

| Feature | Status | Why |
|---|---|---|
| Anime theme on third-party app icons | Framed, not redrawn | Android gives launchers each app's own icon. The One Piece-inspired theme puts it on a gold-edged glass plate; only Nexus's own windows get nautical icons. |
| Theme sounds | Not shipped | `ThemeSpec` has a sound slot, but no original sound set is included yet. The themes are silent. |
| Custom wallpaper URI permission | Best effort plus a private copy | Some providers don't offer persistable grants, so Nexus also copies the picked image into its private storage. |
| Wallpaper dialogs show Android's navigation bar | Cosmetic | Dialog windows aren't covered by the activity's immersive mode on every Android version. |

## Play Protect

Google Play Protect sometimes warns about or blocks sideloaded launchers, especially ones that ask for **All files access** (`MANAGE_EXTERNAL_STORAGE`), **Usage access** (`PACKAGE_USAGE_STATS`), a **notification listener** or **Modify system settings** (`WRITE_SETTINGS`), and apps signed with a debug key. Nexus never requests these at install time; each one is optional and explained in Settings › Privacy & security. If Play Protect still gets in the way:

1. **Install the lite edition** (`NexusDesktop-v1.2.0-lite.apk`). It removes all four permissions from the manifest. In lite, the brightness slider dims only the Nexus window, File Explorer uses folders you pick (SAF) instead of All files access, the taskbar's usage hints and the media card are hidden, and Settings explains what's missing.
2. **Use a release-signed APK.** Since v1.2.0 the release APKs are signed with a dedicated Nexus release key, which installers trust more than a debug key. Updates must be signed with the same key, so don't mix debug and release builds without uninstalling.
3. If a warning still appears, tap **More details › Install anyway** (the wording varies by Android version and OEM). If a scan blocks the install, you can turn off *Scan apps with Play Protect* in Play Store › Profile › Play Protect › Settings, install, and then turn it back on.
4. You can send the APK to Google for review from the same Play Protect dialog. Nexus collects no data and has no network code beyond reading connection state.

The full and lite editions share the package name and signing key, so you can install one over the other without losing settings.
