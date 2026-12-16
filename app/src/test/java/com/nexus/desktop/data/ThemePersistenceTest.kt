package com.nexus.desktop.data

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nexus.desktop.domain.NexusSettings
import com.nexus.desktop.domain.WallpaperChoice
import com.nexus.desktop.domain.themes.ThemeIds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The selected theme and each theme's wallpaper persist in DataStore (survive an app restart). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ThemePersistenceTest {
    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test fun jsonKeepsTheme() {
        val s = NexusSettings(animeTheme = ThemeIds.ONE_PIECE)
        assertEquals(ThemeIds.ONE_PIECE, SettingsJson.decode(SettingsJson.encode(s)).animeTheme)
        // Older exports without the key load the standard theme.
        assertEquals(ThemeIds.FLUENT, SettingsJson.decode("""{"format":"nexus-desktop-settings","version":1,"settings":{}}""").animeTheme)
    }

    @Test fun themeAndWallpaperSurviveNewRepositoryInstances() = runBlocking {
        SettingsRepository(context).update { it.copy(animeTheme = ThemeIds.ONE_PIECE) }
        DesktopRepository(context).setThemeArt(ThemeIds.ONE_PIECE, 3)
        // Fresh repository objects read the same DataStore files, as after a restart.
        assertEquals(ThemeIds.ONE_PIECE, SettingsRepository(context).settings.first().animeTheme)
        assertEquals(WallpaperChoice.ThemeArt(ThemeIds.ONE_PIECE, 3), DesktopRepository(context).themeWallpapers.first()[ThemeIds.ONE_PIECE])
        SettingsRepository(context).update { it.copy(animeTheme = ThemeIds.FLUENT) }
        assertEquals(ThemeIds.FLUENT, SettingsRepository(context).settings.first().animeTheme)
    }
}
