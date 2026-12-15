package com.nexus.desktop.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryTest {
    private fun item(id: String, t: Long, kind: RecentKind = RecentKind.App) = RecentItem(kind, id, "T$id", "", t)

    @Test fun addDedupesAndCaps() {
        var l = emptyList<RecentItem>()
        for (i in 1..20) l = History.add(l, item("a" + (i % 5), i.toLong()), max = 4)
        assertEquals(4, l.size)
        assertEquals("a0", l.first().id) // i = 20 -> a0, newest first
        assertEquals(l.map { it.id }.toSet().size, l.size)
    }

    @Test fun sameIdDifferentKindKeptSeparately() {
        val l = History.add(History.add(emptyList(), item("x", 1)), item("x", 2, RecentKind.File))
        assertEquals(2, l.size)
    }

    @Test fun encodeDecodeRoundTripAndSanitizes() {
        val l = listOf(RecentItem(RecentKind.File, "content://a/b", "My\tfile\n.txt", "Docs › x", 42), item("c/d", 7))
        val back = History.decode(History.encode(l))
        assertEquals(2, back.size)
        assertEquals("My file .txt", back[0].title)
        assertEquals("content://a/b", back[0].id)
        assertEquals(History.decode("garbage\nApp\t\tx\t\t1\nNope\ta\tb\tc\t1"), emptyList<RecentItem>())
    }

    @Test fun pruneRemovesUninstalledAppsOnly() {
        val l = listOf(item("a/b", 1), item("gone/x", 2), item("content://f", 3, RecentKind.File))
        assertEquals(listOf("a/b", "content://f"), History.prune(l, setOf("a/b")).map { it.id })
    }

    @Test fun relativeTime() {
        val now = 10L * 86_400_000
        assertEquals("Just now", History.relative(now, now - 5_000))
        assertEquals("5m ago", History.relative(now, now - 5 * 60_000))
        assertEquals("3h ago", History.relative(now, now - 3 * 3_600_000))
        assertEquals("Yesterday", History.relative(now, now - 30 * 3_600_000))
        assertEquals(null, History.relative(now, now - 9 * 86_400_000L))
    }

    @Test fun paging() {
        assertEquals(1, Paging.pageCount(0, 18))
        assertEquals(2, Paging.pageCount(19, 18))
        assertEquals(listOf(19), Paging.page((1..19).toList(), 1, 18))
        assertEquals(6, Paging.columns(800f))
        assertEquals(3, Paging.columns(100f))
    }
}

class SettingsSearchTest {
    @Test fun findsPagesAndKeywords() {
        assertEquals(SettingsPage.Personalization, SettingsSearch.find("wallpaper").first().page)
        assertEquals(SettingsPage.NetworkInternet, SettingsSearch.find("wi-fi").first().page)
        assertEquals(SettingsPage.PrivacySecurity, SettingsSearch.find("usage").first().page)
        assertTrue(SettingsSearch.find("about").any { it.page == SettingsPage.About })
        assertTrue(SettingsSearch.find("  ").isEmpty())
    }

    @Test fun pageForFallsBackToSystem() {
        assertEquals(SettingsPage.Apps, SettingsSearch.pageFor("Apps"))
        assertEquals(SettingsPage.System, SettingsSearch.pageFor("Nope"))
        assertEquals(SettingsPage.System, SettingsSearch.pageFor(null))
    }

    @Test fun everyPageHasKeywords() = SettingsPage.entries.forEach { assertTrue(it.name, it.keywords.isNotEmpty()) }
}
