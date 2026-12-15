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
