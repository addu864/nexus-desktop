package com.nexus.desktop.data

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nexus.desktop.domain.History
import com.nexus.desktop.domain.RecentItem
import com.nexus.desktop.domain.RecentKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

private val Context.userStore by preferencesDataStore(name = "nexus_user")

/** Local profile shown in Start and Settings > Accounts. Never leaves the device. */
data class LocalProfile(val name: String = "", val avatarPath: String? = null) {
    val displayName: String get() = name.ifBlank { "Nexus user" }
    val initial: String get() = displayName.trim().take(1).uppercase()
}

/**
 * Nexus's own history (apps, Nexus windows and files opened through Nexus) and the local profile.
 * Stored in a private DataStore; cleared from Settings > Privacy & security. No system history is read.
 */
class LocalUserData(private val context: Context) {
    private val store = context.userStore

    val recent: Flow<List<RecentItem>> = store.data.map { History.decode(it[KEY_RECENT]) }.distinctUntilChanged()

    suspend fun record(kind: RecentKind, id: String, title: String, detail: String = "") = store.edit {
        it[KEY_RECENT] = History.encode(History.add(History.decode(it[KEY_RECENT]), RecentItem(kind, id, title, detail, System.currentTimeMillis())))
    }

    suspend fun forget(kind: RecentKind, id: String) = store.edit {
        it[KEY_RECENT] = History.encode(History.remove(History.decode(it[KEY_RECENT]), kind, id))
    }

    suspend fun clearHistory() = store.edit { it.remove(KEY_RECENT) }

    val profile: Flow<LocalProfile> = store.data.map {
        LocalProfile(it[KEY_NAME].orEmpty(), it[KEY_AVATAR]?.takeIf { p -> File(p).exists() })
    }.distinctUntilChanged()

    suspend fun setName(name: String) = store.edit { it[KEY_NAME] = name.trim().take(40) }

    /** Copies the picked image into private storage; false if it can't be read. */
    suspend fun setAvatar(uri: Uri): Boolean {
        val file = withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, "profile").apply { mkdirs() }
                val f = File(dir, "avatar_" + System.currentTimeMillis())
                context.contentResolver.openInputStream(uri)!!.use { input -> f.outputStream().use { input.copyTo(it) } }
                dir.listFiles()?.forEach { if (it != f) it.delete() }
                f
            }.getOrNull()
        } ?: return false
        store.edit { it[KEY_AVATAR] = file.absolutePath }
        return true
    }

    suspend fun removeAvatar() {
        withContext(Dispatchers.IO) { File(context.filesDir, "profile").listFiles()?.forEach { it.delete() } }
        store.edit { it.remove(KEY_AVATAR) }
    }

    private companion object {
        val KEY_RECENT = stringPreferencesKey("recent")
        val KEY_NAME = stringPreferencesKey("profile_name")
        val KEY_AVATAR = stringPreferencesKey("profile_avatar")
    }
}
