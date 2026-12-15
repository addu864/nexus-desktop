package com.nexus.desktop.domain

/** Keys Nexus cares about, independent of Android key codes. */
enum class NKey { Tab, Escape, Enter, Delete, Backspace, F1, F2, F4, A, C, D, E, I, S, V, W, X, Up, Down, Left, Right, Slash, Search, Meta, Other }

data class KeyChord(
    val key: NKey,
    val ctrl: Boolean = false,
    val alt: Boolean = false,
    val shift: Boolean = false,
    val meta: Boolean = false,
)

enum class ShortcutAction {
    ToggleStart, QuickSettings, SwitchNext, SwitchPrevious, CloseWindow, MaximizeWindow, MinimizeWindow,
    ShowDesktop, OpenFiles, OpenSettings, ShowShortcuts, Escape, SnapLeft, SnapRight, OpenSearch, TaskView,
    // File manager (only when the Files window has focus)
    FilesCopy, FilesCut, FilesPaste, FilesSelectAll, FilesRename, FilesDelete, FilesUp, FilesOpen,
}

/** Where keyboard focus is, as far as shortcuts are concerned. */
data class ShortcutContext(val filesFocused: Boolean, val menuOpen: Boolean)

data class ShortcutHelp(val keys: String, val description: String)

/** Keyboard shortcut table. Pure, unit-tested; the UI maps Android key events to [KeyChord]. */
object Shortcuts {
    fun resolve(c: KeyChord, ctx: ShortcutContext): ShortcutAction? {
        val none = !c.ctrl && !c.alt && !c.shift && !c.meta
        // Global
        when {
            c.key == NKey.Search && none -> return ShortcutAction.ToggleStart
            c.key == NKey.Escape && c.ctrl -> return ShortcutAction.ToggleStart
            c.key == NKey.Escape && none -> return ShortcutAction.Escape
            c.key == NKey.Tab && c.alt -> return if (c.shift) ShortcutAction.SwitchPrevious else ShortcutAction.SwitchNext
            c.key == NKey.F4 && c.alt -> return ShortcutAction.CloseWindow
            c.key == NKey.W && c.ctrl && !c.alt -> return ShortcutAction.CloseWindow
            c.key == NKey.Up && c.meta -> return ShortcutAction.MaximizeWindow
            c.key == NKey.Down && c.meta -> return ShortcutAction.MinimizeWindow
            c.key == NKey.Left && c.meta -> return ShortcutAction.SnapLeft
            c.key == NKey.Right && c.meta -> return ShortcutAction.SnapRight
            c.key == NKey.S && c.meta -> return ShortcutAction.OpenSearch
            c.key == NKey.Tab && c.meta -> return ShortcutAction.TaskView
            c.key == NKey.D && c.meta -> return ShortcutAction.ShowDesktop
            c.key == NKey.E && c.meta -> return ShortcutAction.OpenFiles
            c.key == NKey.I && c.meta -> return ShortcutAction.OpenSettings
            c.key == NKey.A && c.meta -> return ShortcutAction.QuickSettings
            c.key == NKey.F1 && none -> return ShortcutAction.ShowShortcuts
            c.key == NKey.Slash && c.ctrl -> return ShortcutAction.ShowShortcuts
        }
        if (!ctx.filesFocused || ctx.menuOpen) return null
        return when {
            c.ctrl && !c.alt && c.key == NKey.C -> ShortcutAction.FilesCopy
            c.ctrl && !c.alt && c.key == NKey.X -> ShortcutAction.FilesCut
            c.ctrl && !c.alt && c.key == NKey.V -> ShortcutAction.FilesPaste
            c.ctrl && !c.alt && c.key == NKey.A -> ShortcutAction.FilesSelectAll
            none && c.key == NKey.F2 -> ShortcutAction.FilesRename
            none && c.key == NKey.Delete -> ShortcutAction.FilesDelete
            none && c.key == NKey.Backspace -> ShortcutAction.FilesUp
            c.alt && c.key == NKey.Up -> ShortcutAction.FilesUp
            none && c.key == NKey.Enter -> ShortcutAction.FilesOpen
            else -> null
        }
    }

    /** Shown in the Keyboard shortcuts window. Keep in sync with [resolve] (checked by a unit test). */
    val help: List<Pair<String, List<ShortcutHelp>>> = listOf(
        "Desktop" to listOf(
            ShortcutHelp("Meta (tap) · Search · Ctrl+Esc", "Open or close Start"),
            ShortcutHelp("↑ ↓ then Enter", "Move through Start results and open"),
            ShortcutHelp("Meta+S", "Search (Start with the search box focused)"),
            ShortcutHelp("Meta+A", "Quick settings"),
            ShortcutHelp("Meta+D", "Show desktop (minimize all windows)"),
            ShortcutHelp("Meta+E", "Open File Explorer"),
            ShortcutHelp("Meta+I", "Open Settings"),
            ShortcutHelp("F1 · Ctrl+/", "This list"),
            ShortcutHelp("Esc", "Close menus and the switcher"),
        ),
        "Windows" to listOf(
            ShortcutHelp("Alt+Tab · Alt+Shift+Tab", "Switch windows (release Alt to choose)"),
            ShortcutHelp("Alt+F4 · Ctrl+W", "Close the focused Nexus window"),
            ShortcutHelp("Meta+↑", "Maximize or restore"),
            ShortcutHelp("Meta+↓", "Minimize"),
            ShortcutHelp("Meta+← · Meta+→", "Snap to the left or right half"),
            ShortcutHelp("Meta+Tab", "Task View"),
            ShortcutHelp("Hover or long-press Maximize", "Snap layouts"),
            ShortcutHelp("Drag a title bar to an edge", "Snap (top edge maximizes)"),
        ),
        "Files" to listOf(
            ShortcutHelp("Ctrl+C · Ctrl+X · Ctrl+V", "Copy, cut, paste"),
            ShortcutHelp("Ctrl+A", "Select all"),
            ShortcutHelp("F2", "Rename the selected item"),
            ShortcutHelp("Delete", "Delete selected items (asks first)"),
            ShortcutHelp("Backspace · Alt+↑", "Up one folder"),
            ShortcutHelp("Enter", "Open the selected item"),
        ),
        "Mouse and touch" to listOf(
            ShortcutHelp("Right-click · long-press", "Context menu"),
            ShortcutHelp("Drag title bar · corner", "Move · resize a window"),
            ShortcutHelp("Double-click title bar", "Maximize or restore"),
            ShortcutHelp("Swipe up · down on the desktop", "Start · quick settings"),
        ),
    )
}
