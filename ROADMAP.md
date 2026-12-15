# Roadmap

- **Phase 1: Desktop shell** ✅ wallpaper, desktop shortcuts (grid, drag, persist), taskbar (start, pins, quick settings, clock, battery), start menu (search, refresh on package changes).
- **Phase 2: App launcher** ✅ favourites section with persisted ordering, ranked search, launch, App info.
- **Phase 3: Taskbar + window manager.** Detect freeform support (`PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT`, the dev setting, OEM desktop modes). Open apps with `ActivityOptions.setLaunchBounds` and `FLAG_ACTIVITY_LAUNCH_ADJACENT` (split screen) where supported. Built-in "windowed" panels for Nexus's own tools (file manager, settings) drawn in Compose. Snap layouts for internal windows. Honest fallback to full-screen launch.
- **Phase 3: File manager.** Storage Access Framework (`ACTION_OPEN_DOCUMENT_TREE`) with persisted tree grants, list/grid views, copy/move/rename/delete, open with intents. MANAGE_EXTERNAL_STORAGE only if ever strictly required, and opt-in.
- **Phase 4: Input.** Hardware keyboard shortcuts (Meta key opens Start, Alt+Tab among Nexus windows), mouse support: right-click context menus, hover, scroll. External display and desktop mode via `DisplayManager` / Presentation when connected.
- **Phase 5: Settings.** Grid size, icon size, taskbar position and auto-hide, theme and accent, immersive toggle, backup/restore of layout, optional notification listener and usage access (each opt-in, with an explanation).
- Engineering: enable CI (docs/ci-build.yml), split into `:core:data`, `:core:ui`, `:feature:*` modules; instrumented UI tests; CI; release signing; dependency upgrades (AGP 9.x, newer Compose BOM).
