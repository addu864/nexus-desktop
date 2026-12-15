# Roadmap

- **Phase 1: Desktop shell** ✅ wallpaper, desktop shortcuts (grid, drag, persist), taskbar (start, pins, quick settings, clock, battery), start menu (search, refresh on package changes).
- **Phase 2: App launcher** ✅ favourites section with persisted ordering, ranked search, launch, App info.
- **Phase 3: Taskbar + window manager** ✅ internal Nexus windows (Notes, System info, Settings) with move/resize/minimize/maximize/close, taskbar window entries, switcher, honest running-app hints (session + optional Usage access), Open in window on freeform devices.
- **Phase 4: File manager** ✅ SAF folders with persisted access, optional All files access, browse, new folder, rename, copy/cut/paste across locations, delete with confirmation, multi-select, open with other apps, background ops with progress/cancel.
- **Phase 5: Input** ✅ keyboard shortcuts (Start, Alt+Tab switcher, close/max/min, Files clipboard/rename/delete), arrow-key Start navigation, shortcut help window, right-click menus, hover, crosshair resize cursor, desktop swipe gestures.
- **Phase 6: Customization and settings** ✅ Settings window: accent, transparency, wallpaper fit/dim/blur, icon size, grid density, labels, taskbar position/auto-hide, clock format/seconds, animations and speed, export/import JSON, reset; all live and persisted.
- **Phase 7: Compatibility and optimization** ✅ (v1.0.0) adaptive layouts, window restore after process death, graceful missing-feature handling, R8 optimized/release builds (~3 MB), profileinstaller, Robolectric Compose UI tests, compatibility notes.
- **Later ideas:** a Nexus-specific baseline profile and instrumented tests on real devices; split into `:core:data`, `:core:ui`, `:feature:*` modules; enable CI (docs/ci-build.yml); notification listener (opt-in) for a notification centre; work-profile apps; file manager grid view, search and restore of the last folder; drag-and-drop between windows; release signing by the owner.
