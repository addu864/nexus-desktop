package com.nexus.desktop.data.files

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * Optional full shared-storage access. Android 11+: "All files access" special permission
 * (MANAGE_EXTERNAL_STORAGE), granted in system Settings. Android 10: the legacy storage
 * runtime permission. Picked folders (Storage Access Framework) work without either.
 */
class StorageAccess(private val context: Context) {

    val usesSpecialAccess: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    fun hasAllFilesAccess(): Boolean =
        if (usesSpecialAccess) Environment.isExternalStorageManager()
        else ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED

    /** Android 11+ only: opens the All files access screen. */
    fun openAllFilesSettings(): Boolean {
        val intents = listOf(
            Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + context.packageName)),
            Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION),
        )
        for (i in intents) {
            try { context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return true } catch (_: Exception) { }
        }
        return false
    }

    @Suppress("DEPRECATION")
    fun storageRoot(): String = Environment.getExternalStorageDirectory().absolutePath
}
