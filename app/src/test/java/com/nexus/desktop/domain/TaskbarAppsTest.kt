package com.nexus.desktop.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TaskbarAppsTest {
    private val launchable = mapOf("a" to "a/.A", "b" to "b/.B", "c" to "c/.C")

    @Test fun pinnedKeepOrderAndGetHints() {
        val r = TaskbarApps.build(listOf("b/.B", "a/.A"), launchable,
            usage = listOf(AppActivity("a", 5, ActivitySource.RecentlyUsed)), session = emptyList())
        assertEquals(listOf("b/.B", "a/.A"), r.map { it.component })
        assertEquals(null, r[0].activity)
        assertEquals(ActivitySource.RecentlyUsed, r[1].activity?.source)
    }
    @Test fun extrasSortedByRecencyUsageWins() {
        val r = TaskbarApps.build(emptyList(), launchable,
            usage = listOf(AppActivity("c", 10, ActivitySource.RecentlyUsed)),
            session = listOf(AppActivity("c", 99, ActivitySource.LaunchedThisSession), AppActivity("b", 20, ActivitySource.LaunchedThisSession)))
        assertEquals(listOf("b/.B", "c/.C"), r.map { it.component })
        assertEquals(ActivitySource.RecentlyUsed, r[1].activity?.source)
    }
    @Test fun unknownPackagesDroppedAndCapped() {
        val r = TaskbarApps.build(emptyList(), launchable,
            usage = listOf(AppActivity("zzz", 10, ActivitySource.RecentlyUsed), AppActivity("a", 1, ActivitySource.RecentlyUsed), AppActivity("b", 2, ActivitySource.RecentlyUsed)),
            session = emptyList(), maxExtra = 1)
        assertEquals(listOf("b/.B"), r.map { it.component })
    }
}
