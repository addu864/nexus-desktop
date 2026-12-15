package com.nexus.desktop.domain

/** User preferences. Phase 6 adds appearance settings here. */
data class NexusSettings(
    /** Show recently used apps in the taskbar when Usage access is granted. */
    val showRecentApps: Boolean = true,
    /** Open real apps in a freeform window by default (only used when the device supports it). */
    val openAppsInWindow: Boolean = false,
)
