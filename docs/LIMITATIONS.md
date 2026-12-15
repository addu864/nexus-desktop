# Android API limitations (no root)

| Desired feature | Status | Why |
|---|---|---|
| Real windows for other apps (move/resize/overlap) | Not possible in Phase 1 | Third-party apps can't host or draw other apps' activities. `ActivityOptions.setLaunchBounds()` only takes effect when the system is in freeform mode. That needs the developer option "Enable freeform windows" (and sometimes `adb shell settings put global enable_freeform_support 1`) or an OEM desktop mode (Samsung DeX, Android 15/16 desktop windowing on some devices). Phase 2 will use launch bounds where the system supports them and say so where it doesn't. |
| Running / recent apps in the taskbar | Not shown | `ActivityManager.getRecentTasks/getRunningTasks` only return your own tasks since Android 5. `UsageStatsManager` needs the special `PACKAGE_USAGE_STATS` access granted by hand in Settings, and even then it only gives usage history, not live windows you can switch to. Only the system launcher (Quickstep) can reach recents. The taskbar shows pinned apps only and never fakes a running state. |
| Switching to or closing other apps | Not possible | Same reason. `killBackgroundProcesses` doesn't close foreground apps and isn't meant for this. |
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
