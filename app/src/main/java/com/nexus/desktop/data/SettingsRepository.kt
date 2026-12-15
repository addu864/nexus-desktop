package com.nexus.desktop.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nexus.desktop.domain.NexusSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "nexus_settings")

/** Preferences DataStore for [NexusSettings] and the Notes window text. */
class SettingsRepository(context: Context) {
    private val store = context.settingsStore

    val settings: Flow<NexusSettings> = store.data.map { it.toSettings() }.distinctUntilChanged()

    /** Folder trees the user picked for the file manager (persisted SAF permissions). */
    val fileRoots: Flow<List<String>> = store.data.map { LayoutCodec.decodeList(it[KEY_FILE_ROOTS]) }.distinctUntilChanged()

    suspend fun addFileRoot(uri: String) = store.edit { it[KEY_FILE_ROOTS] = LayoutCodec.encodeList(LayoutCodec.decodeList(it[KEY_FILE_ROOTS]) + uri) }
    suspend fun removeFileRoot(uri: String) = store.edit { it[KEY_FILE_ROOTS] = LayoutCodec.encodeList(LayoutCodec.decodeList(it[KEY_FILE_ROOTS]) - uri) }

    val notes: Flow<String> = store.data.map { it[KEY_NOTES].orEmpty() }.distinctUntilChanged()

    suspend fun update(f: (NexusSettings) -> NexusSettings) = store.edit { prefs ->
        val s = f(prefs.toSettings())
        prefs[KEY_SHOW_RECENT] = s.showRecentApps
        prefs[KEY_OPEN_IN_WINDOW] = s.openAppsInWindow
    }

    suspend fun setNotes(text: String) = store.edit { it[KEY_NOTES] = text }

    private fun Preferences.toSettings(): NexusSettings {
        val d = NexusSettings()
        return NexusSettings(
            showRecentApps = this[KEY_SHOW_RECENT] ?: d.showRecentApps,
            openAppsInWindow = this[KEY_OPEN_IN_WINDOW] ?: d.openAppsInWindow,
        )
    }

    private companion object {
        val KEY_SHOW_RECENT = booleanPreferencesKey("show_recent_apps")
        val KEY_OPEN_IN_WINDOW = booleanPreferencesKey("open_apps_in_window")
        val KEY_NOTES = stringPreferencesKey("notes_text")
        val KEY_FILE_ROOTS = stringPreferencesKey("file_roots")
    }
}
