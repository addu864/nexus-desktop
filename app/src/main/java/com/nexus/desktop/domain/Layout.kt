package com.nexus.desktop.domain

/** Screen class from the window width, following Material window size classes. */
enum class LayoutClass { Compact, Medium, Expanded;
    companion object {
        fun of(widthDp: Int): LayoutClass = when {
            widthDp < 600 -> Compact
            widthDp < 840 -> Medium
            else -> Expanded
        }
    }
}

/** Layout decisions that depend on screen size. */
object LayoutRules {
    /** Phone-sized desktops open Nexus windows maximized; there's no room for floating ones. */
    fun openMaximized(area: Area): Boolean = area.w < 480f || area.h < 420f

    /** Show the date under the clock only when the taskbar has room. */
    fun showDate(layout: LayoutClass): Boolean = layout != LayoutClass.Compact

    /** Max start-menu width in dp. */
    fun startMenuMaxWidth(layout: LayoutClass): Int = when (layout) {
        LayoutClass.Compact -> 420
        LayoutClass.Medium -> 440
        LayoutClass.Expanded -> 480
    }
}

/**
 * Compact text form of the open windows, for SavedStateHandle so windows survive the
 * process being killed in the background. One window per line: id,kind,state,x,y,w,h,restoreMax.
 */
object WindowsCodec {
    fun encode(s: WindowsState): String = buildString {
        append("v1;").append(s.nextId)
        for (w in s.windows) {
            append('\n').append(w.id).append(',').append(w.kind.name).append(',').append(w.state.name)
                .append(',').append(w.frame.x).append(',').append(w.frame.y).append(',').append(w.frame.w)
                .append(',').append(w.frame.h).append(',').append(w.restoreMaximized)
        }
    }

    fun decode(raw: String?): WindowsState {
        if (raw.isNullOrBlank()) return WindowsState()
        val lines = raw.lines()
        val header = lines.first()
        if (!header.startsWith("v1;")) return WindowsState()
        val windows = lines.drop(1).mapNotNull { line ->
            val p = line.split(',')
            if (p.size != 8) return@mapNotNull null
            val kind = WindowKind.entries.firstOrNull { it.name == p[1] } ?: return@mapNotNull null
            val state = WindowState.entries.firstOrNull { it.name == p[2] } ?: return@mapNotNull null
            val nums = p.subList(3, 7).map { it.toFloatOrNull() ?: return@mapNotNull null }
            NexusWindow(p[0].toIntOrNull() ?: return@mapNotNull null, kind, WindowFrame(nums[0], nums[1], nums[2], nums[3]), state, p[7] == "true")
        }.distinctBy { it.id }
        val nextId = maxOf(header.removePrefix("v1;").toIntOrNull() ?: 1, (windows.maxOfOrNull { it.id } ?: 0) + 1)
        return WindowsState(windows, nextId)
    }
}
