package com.nexus.desktop.domain

import com.nexus.desktop.domain.themes.Bounty
import com.nexus.desktop.domain.themes.ThemeAvailability
import com.nexus.desktop.domain.themes.ThemeIds
import com.nexus.desktop.domain.themes.ThemeRegistry
import com.nexus.desktop.ui.themes.ThemeSpecs
import com.nexus.desktop.ui.themes.onepiece.OnePieceWallpapers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeRegistryTest {
    @Test fun phaseOneSlots() {
        assertEquals(listOf(ThemeIds.FLUENT, ThemeIds.ONE_PIECE), ThemeRegistry.available.map { it.id })
        assertEquals(setOf(ThemeIds.JUJUTSU_KAISEN, ThemeIds.MY_HERO_ACADEMIA, ThemeIds.SOLO_LEVELING), ThemeRegistry.comingSoon.map { it.id }.toSet())
        assertEquals(ThemeRegistry.all.size, ThemeRegistry.all.map { it.id }.toSet().size)
    }

    @Test fun resolveFallsBackToStandard() {
        assertEquals(ThemeIds.ONE_PIECE, ThemeRegistry.resolve(ThemeIds.ONE_PIECE))
        assertEquals(ThemeIds.FLUENT, ThemeRegistry.resolve(ThemeIds.SOLO_LEVELING)) // coming soon isn't selectable
        assertEquals(ThemeIds.FLUENT, ThemeRegistry.resolve("nope"))
        assertEquals(ThemeIds.FLUENT, ThemeRegistry.resolve(null))
        assertFalse(ThemeRegistry.isSelectable(ThemeIds.JUJUTSU_KAISEN))
    }

    @Test fun everyAvailableSlotHasASpecAndOnlyThose() {
        ThemeRegistry.all.forEach { slot ->
            assertEquals(slot.id, slot.availability == ThemeAvailability.Available, ThemeSpecs.has(slot.id))
        }
        assertEquals(ThemeIds.FLUENT, ThemeSpecs.forId("unknown").id)
    }

    @Test fun fanMadeThemesAreLabelledInspired() = ThemeRegistry.all.filter { it.fanMade }.forEach {
        assertTrue(it.title, it.title.endsWith("-inspired"))
    }

    @Test fun fanMadeNoteNamesRightsHolders() {
        listOf("Eiichiro Oda", "Shueisha", "Toei Animation", "not affiliated").forEach { assertTrue(it, ThemeRegistry.FAN_MADE_NOTE.contains(it)) }
    }

    @Test fun onePieceWallpaperSet() {
        val names = OnePieceWallpapers.all.map { it.name }
        assertTrue(names.size >= 6)
        assertEquals("Wanted", names[OnePieceWallpapers.WANTED_INDEX])
        assertEquals(names.size, ThemeSpecs.forId(ThemeIds.ONE_PIECE).wallpapers.size)
    }

    @Test fun bountyIsStableAndFormatted() {
        assertEquals(Bounty.forName("ADDU"), Bounty.forName(" addu "))
        val v = Bounty.forName("ADDU")
        assertTrue(v in 30_000_000L..3_029_000_000L && v % 1_000_000L == 0L)
        assertEquals("1,500,000,000 -", Bounty.format(1_500_000_000L))
    }

    @Test fun themeWallpaperChoiceRoundTrip() {
        val c = WallpaperChoice.ThemeArt(ThemeIds.ONE_PIECE, 4)
        assertEquals(c, WallpaperChoice.decode(WallpaperChoice.encode(c)))
        assertEquals(WallpaperChoice.Default, WallpaperChoice.decode("theme:broken"))
    }

    @Test fun settingsSanitizeDropsUnavailableTheme() {
        assertEquals(ThemeIds.FLUENT, SettingsRules.sanitize(NexusSettings(animeTheme = ThemeIds.MY_HERO_ACADEMIA)).animeTheme)
    }
}
