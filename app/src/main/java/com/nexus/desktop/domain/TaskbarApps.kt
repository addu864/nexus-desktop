package com.nexus.desktop.domain

/** Where a "running" hint for a real Android app comes from. Shown to the user as-is. */
enum class ActivitySource(val label: String) {
    /** UsageStatsManager events (needs Usage access). Means "used recently", not "still running". */
    RecentlyUsed("Used in the last hour (Usage access)"),
    /** Launched from Nexus Desktop since it started. Nexus can't tell if it has since closed. */
    LaunchedThisSession("Opened from Nexus this session"),
}

data class AppActivity(val packageName: String, val lastUsed: Long, val source: ActivitySource)

/** An entry in the taskbar app area. */
data class TaskbarApp(val component: String, val pinned: Boolean, val activity: AppActivity?)

object TaskbarApps {
    /**
     * Pinned apps keep their order and get an activity hint when known. Other active apps
     * follow, most recent first, up to [maxExtra]. Usage data wins over session data.
     * [launchable] maps package name -> launchable component.
     */
    fun build(
        pinned: List<String>,
        launchable: Map<String, String>,
        usage: List<AppActivity>,
        session: List<AppActivity>,
        maxExtra: Int = 6,
    ): List<TaskbarApp> {
        val merged = LinkedHashMap<String, AppActivity>()
        for (a in usage.sortedByDescending { it.lastUsed }) merged.putIfAbsent(a.packageName, a)
        for (a in session.sortedByDescending { it.lastUsed }) merged.putIfAbsent(a.packageName, a)
        val pinnedPkgs = pinned.map { it.substringBefore('/') }.toSet()
        val result = pinned.map { TaskbarApp(it, true, merged[it.substringBefore('/')]) }.toMutableList()
        merged.values.asSequence()
            .filter { it.packageName !in pinnedPkgs }
            .sortedByDescending { it.lastUsed }
            .mapNotNull { a -> launchable[a.packageName]?.let { TaskbarApp(it, false, a) } }
            .take(maxExtra)
            .forEach { result += it }
        return result
    }
}
