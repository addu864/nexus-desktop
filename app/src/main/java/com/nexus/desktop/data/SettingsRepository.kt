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

/**
 * Preferences DataStore for [NexusSettings] (stored as one JSON value, the same format as
 * export), the Notes text and the file manager's picked folders.
 */
class SettingsRepository(context: Context) {
    private val store = context.settingsStore

    val settings: Flow<NexusSettings> = store.data.map { it.toSettings() }.distinctUntilChanged()

    suspend fun update(f: (NexusSettings) -> NexusSettings) = store.edit { prefs ->
        prefs[KEY_SETTINGS] = SettingsJson.encode(f(prefs.toSettings()))
    }

    suspend fun replace(s: NexusSettings) = update { s }
    suspend fun reset() = update { NexusSettings() }

    /** Folder trees the user picked for the file manager (persisted SAF permissions). */
    val fileRoots: Flow<List<String>> = store.data.map { LayoutCodec.decodeList(it[KEY_FILE_ROOTS]) }.distinctUntilChanged()

    suspend fun addFileRoot(uri: String) = store.edit { it[KEY_FILE_ROOTS] = LayoutCodec.encodeList(LayoutCodec.decodeList(it[KEY_FILE_ROOTS]) + uri) }
    suspend fun removeFileRoot(uri: String) = store.edit { it[KEY_FILE_ROOTS] = LayoutCodec.encodeList(LayoutCodec.decodeList(it[KEY_FILE_ROOTS]) - uri) }

    val notes: Flow<String> = store.data.map { it[KEY_NOTES].orEmpty() }.distinctUntilChanged()

    suspend fun setNotes(text: String) = store.edit { it[KEY_NOTES] = text }

    private fun Preferences.toSettings(): NexusSettings {
        this[KEY_SETTINGS]?.let { raw -> runCatching { return SettingsJson.decode(raw) } }
        // Migration from v0.3-v0.5, which stored two booleans.
        val d = NexusSettings()
        return d.copy(
            showRecentApps = this[LEGACY_SHOW_RECENT] ?: d.showRecentApps,
            openAppsInWindow = this[LEGACY_OPEN_IN_WINDOW] ?: d.openAppsInWindow,
        )
    }

    private companion object {
        val KEY_SETTINGS = stringPreferencesKey("settings_json")
        val LEGACY_SHOW_RECENT = booleanPreferencesKey("show_recent_apps")
        val LEGACY_OPEN_IN_WINDOW = booleanPreferencesKey("open_apps_in_window")
        val KEY_NOTES = stringPreferencesKey("notes_text")
        val KEY_FILE_ROOTS = stringPreferencesKey("file_roots")
    }
}
