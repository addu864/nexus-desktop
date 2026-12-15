# Roadmap

- **Phase 1: Desktop shell** ✅ wallpaper, desktop shortcuts (grid, drag, persist), taskbar (start, pins, quick settings, clock, battery), start menu (search, refresh on package changes).
- **Phase 2: App launcher** ✅ favourites section with persisted ordering, ranked search, launch, App info.
- **Phase 3: Taskbar + window manager** ✅ internal Nexus windows (Notes, System info, Settings) with move/resize/minimize/maximize/close, taskbar window entries, switcher, honest running-app hints (session + optional Usage access), Open in window on freeform devices.
- **Phase 4: File manager** ✅ SAF folders with persisted access, optional All files access, browse, new folder, rename, copy/cut/paste across locations, delete with confirmation, multi-select, open with other apps, background ops with progress/cancel.
- **Phase 5: Input.** Hardware keyboard shortcuts (Meta key opens Start, Alt+Tab among Nexus windows), mouse support: right-click context menus, hover, scroll. External display and desktop mode via `DisplayManager` / Presentation when connected.
- **Phase 6: Customization and settings.** Grid size, icon size, taskbar position and auto-hide, theme and accent, immersive toggle, backup/restore of layout, optional notification listener and usage access (each opt-in, with an explanation).
- **Phase 7: Compatibility and optimization.** Adaptive layouts (phone, tablet, external display), process-death restore, R8 release build, APK size, UI tests, emulator run.
- Engineering: enable CI (docs/ci-build.yml), split into `:core:data`, `:core:ui`, `:feature:*` modules; instrumented UI tests; CI; release signing; dependency upgrades (AGP 9.x, newer Compose BOM).
