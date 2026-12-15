package com.nexus.desktop.domain

/**
 * Internal Nexus windows. These are Compose panels for Nexus's own tools, drawn inside
 * Nexus Desktop. Other Android apps can never be put inside these windows.
 */
enum class WindowKind(val title: String, val singleInstance: Boolean, val defaultW: Float, val defaultH: Float) {
    Files("File Explorer", true, 560f, 480f),
    Notes("Notes", true, 360f, 320f),
    SystemInfo("System info", true, 360f, 420f),
    Settings("Settings", true, 680f, 500f),
    Shortcuts("Keyboard shortcuts", true, 420f, 460f),
}

enum class WindowState { Normal, Minimized, Maximized }

/** Position and size in dp, relative to the desktop area above the taskbar. */
data class WindowFrame(val x: Float, val y: Float, val w: Float, val h: Float)

data class NexusWindow(
    val id: Int,
    val kind: WindowKind,
    val frame: WindowFrame,
    val state: WindowState = WindowState.Normal,
    /** When minimized from maximized, restore to maximized. */
    val restoreMaximized: Boolean = false,
    /** Size before the window was snapped; dragging a snapped window restores it. Not persisted. */
    val restoreFrame: WindowFrame? = null,
    val snap: SnapZone? = null,
) {
    val title: String get() = kind.title
}

/** Area available for windows, in dp. */
data class Area(val w: Float, val h: Float)

/** Window list in z-order: the last element is on top. */
data class WindowsState(val windows: List<NexusWindow> = emptyList(), val nextId: Int = 1) {
    /** Topmost window that isn't minimized: the one with focus. */
    val focusedId: Int? get() = windows.lastOrNull { it.state != WindowState.Minimized }?.id

    /** Most recently used first, for the switcher and Alt+Tab. */
    val mru: List<NexusWindow> get() = windows.asReversed()
}

/** Pure window-manager rules. */
object WindowRules {
    const val MIN_W = 220f
    const val MIN_H = 160f
    /** Part of the title bar that always stays on screen so a window can be dragged back. */
    const val KEEP_VISIBLE = 56f
    const val TITLE_H = 36f

    fun open(s: WindowsState, kind: WindowKind, area: Area): WindowsState {
        if (kind.singleInstance) s.windows.firstOrNull { it.kind == kind }?.let { return focus(s, it.id) }
        val n = s.windows.size % 6
        val w = kind.defaultW.coerceAtMost(area.w - 16f).coerceAtLeast(MIN_W.coerceAtMost(area.w))
        val h = kind.defaultH.coerceAtMost(area.h - 16f).coerceAtLeast(MIN_H.coerceAtMost(area.h))
        val x = (24f + 28f * n).coerceAtMost((area.w - w).coerceAtLeast(0f))
        val y = (16f + 28f * n).coerceAtMost((area.h - h).coerceAtLeast(0f))
        val state = if (LayoutRules.openMaximized(area)) WindowState.Maximized else WindowState.Normal
        val win = NexusWindow(s.nextId, kind, WindowFrame(x, y, w, h), state)
        return s.copy(windows = s.windows + win, nextId = s.nextId + 1)
    }

    /** Brings a window to the top, restoring it if minimized. */
    fun focus(s: WindowsState, id: Int): WindowsState {
        val win = s.windows.firstOrNull { it.id == id } ?: return s
        val restored = if (win.state == WindowState.Minimized)
            win.copy(state = if (win.restoreMaximized) WindowState.Maximized else WindowState.Normal, restoreMaximized = false)
        else win
        if (restored == win && s.windows.last().id == id) return s
        return s.copy(windows = s.windows.filterNot { it.id == id } + restored)
    }

    /** Show desktop: minimize every window (z-order kept). */
    fun minimizeAll(s: WindowsState): WindowsState = s.copy(windows = s.windows.map {
        if (it.state == WindowState.Minimized) it else it.copy(state = WindowState.Minimized, restoreMaximized = it.state == WindowState.Maximized)
    })

    fun close(s: WindowsState, id: Int): WindowsState = s.copy(windows = s.windows.filterNot { it.id == id })

    /** Minimized windows sink to the bottom of the z-order. */
    fun minimize(s: WindowsState, id: Int): WindowsState {
        val win = s.windows.firstOrNull { it.id == id } ?: return s
        if (win.state == WindowState.Minimized) return s
        val m = win.copy(state = WindowState.Minimized, restoreMaximized = win.state == WindowState.Maximized)
        return s.copy(windows = listOf(m) + s.windows.filterNot { it.id == id })
    }

    fun toggleMaximize(s: WindowsState, id: Int): WindowsState {
        val f = focus(s, id)
        return f.copy(windows = f.windows.map {
            if (it.id != id) it else it.copy(state = if (it.state == WindowState.Maximized) WindowState.Normal else WindowState.Maximized)
        })
    }

    /** Taskbar click: focus if hidden or behind, minimize if it already has focus. */
    fun taskbarClick(s: WindowsState, id: Int): WindowsState =
        if (s.focusedId == id) minimize(s, id) else focus(s, id)

    /**
     * Moves a window. Dragging a snapped window un-snaps it to its earlier size, keeping the point
     * under the pointer ([grabX], dp from the window's left edge) roughly under the pointer.
     */
    fun move(s: WindowsState, id: Int, dx: Float, dy: Float, area: Area, grabX: Float? = null): WindowsState = update(s, id) { win ->
        when {
            win.state == WindowState.Maximized -> win
            win.state != WindowState.Normal -> win
            win.restoreFrame != null -> {
                val r = win.restoreFrame
                val ratio = if (grabX != null && win.frame.w > 0f) (grabX / win.frame.w).coerceIn(0f, 1f) else 0.5f
                val px = win.frame.x + (grabX ?: win.frame.w / 2)
                win.copy(frame = clampPosition(WindowFrame(px - r.w * ratio + dx, win.frame.y + dy, r.w, r.h), area), restoreFrame = null, snap = null)
            }
            else -> win.copy(frame = clampPosition(win.frame.copy(x = win.frame.x + dx, y = win.frame.y + dy), area))
        }
    }

    fun resize(s: WindowsState, id: Int, dw: Float, dh: Float, area: Area): WindowsState = resizeEdges(s, id, 0f, 0f, dw, dh, area)

    /** Resize from any edge: deltas for the left, top, right and bottom edges (dp). */
    fun resizeEdges(s: WindowsState, id: Int, dl: Float, dt: Float, dr: Float, db: Float, area: Area): WindowsState = update(s, id) { win ->
        if (win.state != WindowState.Normal) win
        else {
            val f = win.frame
            var left = (f.x + dl).coerceAtLeast(0f)
            var top = (f.y + dt).coerceAtLeast(0f)
            var right = (f.x + f.w + dr).coerceAtMost(area.w.coerceAtLeast(f.x + MIN_W))
            var bottom = (f.y + f.h + db).coerceAtMost(area.h.coerceAtLeast(f.y + MIN_H))
            if (right - left < MIN_W) { if (dl != 0f) left = right - MIN_W else right = left + MIN_W }
            if (bottom - top < MIN_H) { if (dt != 0f) top = bottom - MIN_H else bottom = top + MIN_H }
            win.copy(frame = WindowFrame(left, top, right - left, bottom - top), restoreFrame = null, snap = null)
        }
    }

    /** Snap layouts and drag-to-edge. [SnapZone.Maximize] maximizes. */
    fun snap(s: WindowsState, id: Int, zone: SnapZone, area: Area, gap: Float = 0f): WindowsState {
        val f = focus(s, id)
        return f.copy(windows = f.windows.map { win ->
            if (win.id != id) win
            else if (zone == SnapZone.Maximize) win.copy(state = WindowState.Maximized)
            else win.copy(
                state = WindowState.Normal,
                frame = SnapLayouts.frame(zone, area, gap),
                restoreFrame = win.restoreFrame ?: win.frame,
                snap = zone,
            )
        })
    }

    /** After a rotation or resize of the desktop, shrink and pull windows back on screen. */
    fun fit(s: WindowsState, area: Area): WindowsState = s.copy(windows = s.windows.map { win ->
        if (win.snap != null) return@map win.copy(frame = SnapLayouts.frame(win.snap, area))
        val f = win.frame
        val w = f.w.coerceAtMost(area.w).coerceAtLeast(MIN_W.coerceAtMost(area.w))
        val h = f.h.coerceAtMost(area.h).coerceAtLeast(MIN_H.coerceAtMost(area.h))
        win.copy(frame = clampPosition(f.copy(w = w, h = h), area))
    })

    fun clampPosition(f: WindowFrame, area: Area): WindowFrame {
        val minX = -(f.w - KEEP_VISIBLE).coerceAtLeast(0f)
        val maxX = (area.w - KEEP_VISIBLE).coerceAtLeast(minX)
        val maxY = (area.h - TITLE_H).coerceAtLeast(0f)
        return f.copy(x = f.x.coerceIn(minX, maxX), y = f.y.coerceIn(0f, maxY))
    }

    /** Next window for an Alt+Tab-style switch: the second most recent, or the only one. */
    fun nextInSwitchOrder(s: WindowsState, steps: Int = 1): Int? {
        val mru = s.mru
        if (mru.isEmpty()) return null
        return mru[steps.mod(mru.size)].id
    }

    private fun update(s: WindowsState, id: Int, f: (NexusWindow) -> NexusWindow) =
        s.copy(windows = s.windows.map { if (it.id == id) f(it) else it })
}
