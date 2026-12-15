package com.nexus.desktop.domain

/** Taskbar clock pattern for java.text.SimpleDateFormat. */
object ClockRules {
    fun timePattern(format: ClockFormat, system24h: Boolean, seconds: Boolean): String {
        val h24 = when (format) { ClockFormat.System -> system24h; ClockFormat.H12 -> false; ClockFormat.H24 -> true }
        return if (h24) (if (seconds) "HH:mm:ss" else "HH:mm") else (if (seconds) "h:mm:ss a" else "h:mm a")
    }

    /** Milliseconds until the next visible change of the clock. */
    fun delayToNextTick(nowMs: Long, seconds: Boolean): Long {
        val unit = if (seconds) 1_000L else 60_000L
        return unit - nowMs % unit
    }
}
