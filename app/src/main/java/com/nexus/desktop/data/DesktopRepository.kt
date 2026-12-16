package com.nexus.desktop.data

import com.nexus.desktop.domain.Favourites
import com.nexus.desktop.domain.GridMath
import com.nexus.desktop.domain.Shortcut
import com.nexus.desktop.domain.WallpaperChoice
import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

private val Context.desktopStore by preferencesDataStore(name = "nexus_desktop")

/** Persists desktop shortcuts, taskbar pins and wallpaper choice (Preferences DataStore). */
class DesktopRepository(private val context: Context) {
    private val store = context.desktopStore

    val shortcuts: Flow<List<Shortcut>> =
        store.data.map { LayoutCodec.decodeShortcuts(it[KEY_SHORTCUTS]) }.distinctUntilChanged()
    val pinned: Flow<List<String>> =
        store.data.map { LayoutCodec.decodeList(it[KEY_PINNED]) }.distinctUntilChanged()
    val favourites: Flow<List<String>> =
        store.data.map { LayoutCodec.decodeList(it[KEY_FAVOURITES]) }.distinctUntilChanged()
    val wallpaper: Flow<WallpaperChoice> =
        store.data.map { WallpaperChoice.decode(it[KEY_WALLPAPER]) }.distinctUntilChanged()

    /** @return false if already present or the grid is full. */
    suspend fun addShortcut(component: String, columns: Int, rows: Int): AddResult {
        var result = AddResult.Full
        store.edit { prefs ->
            val list = LayoutCodec.decodeShortcuts(prefs[KEY_SHORTCUTS])
            if (list.any { it.component == component }) {
                result = AddResult.AlreadyPresent; return@edit
            }
            val shown = GridMath.resolveForDisplay(list, columns, rows)
            val cell = GridMath.firstFreeCell(shown.map { it.col to it.row }.toSet(), columns, rows)
                ?: return@edit
            prefs[KEY_SHORTCUTS] = LayoutCodec.encodeShortcuts(list + Shortcut(component, cell.first, cell.second))
            result = AddResult.Added
        }
        return result
    }

    /** Refresh: re-reads the saved layout and stores it as displayed on the current grid (resolving overlaps). */
    suspend fun reload(columns: Int, rows: Int) = store.edit { prefs ->
        val list = LayoutCodec.decodeShortcuts(prefs[KEY_SHORTCUTS])
        if (columns <= 0 || rows <= 0 || list.isEmpty()) return@edit
        val shown = GridMath.resolveForDisplay(list, columns, rows)
        val hidden = list.filter { h -> shown.none { it.component == h.component } }
        prefs[KEY_SHORTCUTS] = LayoutCodec.encodeShortcuts(shown + hidden)
    }

    suspend fun sortByName(label: (String) -> String, columns: Int, rows: Int) = store.edit { prefs ->
        val list = LayoutCodec.decodeShortcuts(prefs[KEY_SHORTCUTS])
        prefs[KEY_SHORTCUTS] = LayoutCodec.encodeShortcuts(GridMath.sortByName(list, label, columns, rows))
    }

    suspend fun removeShortcut(component: String) = store.edit { prefs ->
        val list = LayoutCodec.decodeShortcuts(prefs[KEY_SHORTCUTS])
        prefs[KEY_SHORTCUTS] = LayoutCodec.encodeShortcuts(list.filterNot { it.component == component })
    }

    /** Moves within the currently displayed layout so on-screen positions are what gets saved. */
    suspend fun moveShortcut(component: String, col: Int, row: Int, columns: Int, rows: Int) = store.edit { prefs ->
        val list = LayoutCodec.decodeShortcuts(prefs[KEY_SHORTCUTS])
        val shown = GridMath.resolveForDisplay(list, columns, rows)
        val hidden = list.filter { h -> shown.none { it.component == h.component } }
        prefs[KEY_SHORTCUTS] = LayoutCodec.encodeShortcuts(GridMath.move(shown, component, col, row) + hidden)
    }

    suspend fun pin(component: String) = store.edit { prefs ->
        val list = LayoutCodec.decodeList(prefs[KEY_PINNED])
        if (component !in list) prefs[KEY_PINNED] = LayoutCodec.encodeList(list + component)
    }

    suspend fun unpin(component: String) = store.edit { prefs ->
        prefs[KEY_PINNED] = LayoutCodec.encodeList(LayoutCodec.decodeList(prefs[KEY_PINNED]) - component)
    }

    suspend fun addFavourite(component: String) = editFavourites { Favourites.add(it, component) }
    suspend fun removeFavourite(component: String) = editFavourites { Favourites.remove(it, component) }
    suspend fun moveFavourite(component: String, delta: Int) = editFavourites { Favourites.move(it, component, delta) }

    private suspend fun editFavourites(f: (List<String>) -> List<String>) = store.edit { prefs ->
        prefs[KEY_FAVOURITES] = LayoutCodec.encodeList(f(LayoutCodec.decodeList(prefs[KEY_FAVOURITES])))
    }

    /** Drops shortcuts and pins belonging to an uninstalled package. */
    suspend fun removePackage(packageName: String) = store.edit { prefs ->
        val prefix = "$packageName/"
        prefs[KEY_SHORTCUTS] = LayoutCodec.encodeShortcuts(
            LayoutCodec.decodeShortcuts(prefs[KEY_SHORTCUTS]).filterNot { it.component.startsWith(prefix) })
        prefs[KEY_PINNED] = LayoutCodec.encodeList(
            LayoutCodec.decodeList(prefs[KEY_PINNED]).filterNot { it.startsWith(prefix) })
        prefs[KEY_FAVOURITES] = LayoutCodec.encodeList(
            LayoutCodec.decodeList(prefs[KEY_FAVOURITES]).filterNot { it.startsWith(prefix) })
    }

    suspend fun setPresetWallpaper(index: Int) {
        store.edit { it[KEY_WALLPAPER] = WallpaperChoice.encode(WallpaperChoice.Preset(index)) }
        deleteImagesExcept(null)
    }

    /**
     * Copies a photo-picker image into private storage, so the wallpaper survives the
     * temporary URI grant expiring and needs no storage permission.
     */
    suspend fun setImageWallpaper(uri: Uri): Boolean {
        val target = withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
                val file = File(dir, "wallpaper_" + System.currentTimeMillis())
                context.contentResolver.openInputStream(uri)!!.use { input ->
                    file.outputStream().use { input.copyTo(it) }
                }
                file
            }.getOrNull()
        } ?: return false
        store.edit { it[KEY_WALLPAPER] = WallpaperChoice.encode(WallpaperChoice.Image(target.absolutePath)) }
        deleteImagesExcept(target)
        return true
    }

    /** Each anime theme remembers its own wallpaper (one of its artworks or a custom picture). */
    val themeWallpapers: Flow<Map<String, WallpaperChoice>> = store.data.map { prefs ->
        prefs.asMap().mapNotNull { (k, v) ->
            if (k.name.startsWith(THEME_WP_PREFIX) && v is String) k.name.removePrefix(THEME_WP_PREFIX) to WallpaperChoice.decode(v) else null
        }.toMap()
    }.distinctUntilChanged()

    suspend fun setThemeArt(themeId: String, index: Int) {
        store.edit { it[stringPreferencesKey(THEME_WP_PREFIX + themeId)] = WallpaperChoice.encode(WallpaperChoice.ThemeArt(themeId, index)) }
        themeImageDir(themeId).listFiles()?.forEach { it.delete() }
    }

    /**
     * Custom wallpaper for a theme, from the photo picker or the system file picker (SAF).
     * A persistable read grant is kept when the source offers one, and the image is also copied
     * into private storage so it keeps working even if the original is moved or the grant is lost.
     */
    suspend fun setThemeImage(themeId: String, uri: Uri): Boolean {
        runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        val dir = themeImageDir(themeId)
        val target = withContext(Dispatchers.IO) {
            runCatching {
                dir.mkdirs()
                val file = File(dir, "custom_" + System.currentTimeMillis())
                context.contentResolver.openInputStream(uri)!!.use { input -> file.outputStream().use { input.copyTo(it) } }
                file
            }.getOrNull()
        } ?: return false
        store.edit { it[stringPreferencesKey(THEME_WP_PREFIX + themeId)] = WallpaperChoice.encode(WallpaperChoice.Image(target.absolutePath)) }
        withContext(Dispatchers.IO) { dir.listFiles()?.forEach { if (it != target) it.delete() } }
        return true
    }

    private fun themeImageDir(themeId: String) = File(File(context.filesDir, "theme_wallpapers"), themeId.filter { it.isLetterOrDigit() || it == '_' })

    private suspend fun deleteImagesExcept(keep: File?) = withContext(Dispatchers.IO) {
        File(context.filesDir, "wallpapers").listFiles()?.forEach { if (it != keep) it.delete() }
    }

    enum class AddResult { Added, AlreadyPresent, Full }

    private companion object {
        val KEY_SHORTCUTS = stringPreferencesKey("desktop_shortcuts")
        val KEY_PINNED = stringPreferencesKey("taskbar_pinned")
        val KEY_WALLPAPER = stringPreferencesKey("wallpaper")
        val KEY_FAVOURITES = stringPreferencesKey("start_favourites")
        const val THEME_WP_PREFIX = "theme_wallpaper_"
    }
}
