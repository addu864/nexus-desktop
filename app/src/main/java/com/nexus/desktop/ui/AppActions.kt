package com.nexus.desktop.ui

import com.nexus.desktop.data.AppEntry

/** Actions available on an app wherever it appears (desktop, taskbar, start menu). */
class AppActions(
    val launch: (AppEntry) -> Unit,
    val addToDesktop: (AppEntry) -> Unit,
    val removeFromDesktop: (AppEntry) -> Unit,
    val pin: (AppEntry) -> Unit,
    val unpin: (AppEntry) -> Unit,
    val appInfo: (AppEntry) -> Unit,
    /** Non-null only when the device supports freeform windows. */
    val openInWindow: ((AppEntry) -> Unit)? = null,
)
