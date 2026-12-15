package com.nexus.desktop.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.util.Log
import com.nexus.desktop.domain.QuickSetting

/**
 * Opens system settings panels for quick-settings tiles. Uses only public intents; no
 * permissions. Settings panels (Android 10+) show as a sheet over Nexus Desktop.
 */
class SystemPanels(private val context: Context) {

    /** Tiles that make sense on this device (NFC only if the hardware exists). */
    fun availableTiles(): List<QuickSetting> = QuickSetting.entries.filter {
        it != QuickSetting.Nfc || context.packageManager.hasSystemFeature(PackageManager.FEATURE_NFC)
    }

    /** Returns false if no activity could handle the request. [QuickSetting.Wallpaper] is handled by the UI. */
    fun open(tile: QuickSetting): Boolean {
        val candidates: List<String> = when (tile) {
            QuickSetting.Internet -> listOf(Settings.Panel.ACTION_INTERNET_CONNECTIVITY, Settings.ACTION_WIRELESS_SETTINGS)
            QuickSetting.Wifi -> listOf(Settings.Panel.ACTION_WIFI, Settings.ACTION_WIFI_SETTINGS)
            QuickSetting.Bluetooth -> listOf(Settings.ACTION_BLUETOOTH_SETTINGS)
            QuickSetting.Airplane -> listOf(Settings.ACTION_AIRPLANE_MODE_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)
            QuickSetting.BatterySaver -> listOf(Settings.ACTION_BATTERY_SAVER_SETTINGS, Intent.ACTION_POWER_USAGE_SUMMARY)
            QuickSetting.Volume -> listOf(Settings.Panel.ACTION_VOLUME, Settings.ACTION_SOUND_SETTINGS)
            QuickSetting.Display -> listOf(Settings.ACTION_DISPLAY_SETTINGS)
            QuickSetting.Battery -> listOf(Intent.ACTION_POWER_USAGE_SUMMARY, Settings.ACTION_BATTERY_SAVER_SETTINGS)
            QuickSetting.Nfc -> listOf(Settings.Panel.ACTION_NFC, Settings.ACTION_NFC_SETTINGS)
            QuickSetting.HomeApp -> listOf(Settings.ACTION_HOME_SETTINGS, Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
            QuickSetting.AllSettings -> listOf(Settings.ACTION_SETTINGS)
            QuickSetting.Wallpaper -> return false
        }
        return openFirst(candidates)
    }

    /**
     * Opens the first system settings screen that exists. [withPackage] adds this app's
     * "package:" URI (for per-app pages such as special access or App info).
     */
    fun openFirst(actions: List<String>, withPackage: Boolean = false): Boolean {
        for (action in actions) {
            try {
                val i = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (withPackage) i.data = android.net.Uri.parse("package:" + context.packageName)
                context.startActivity(i)
                return true
            } catch (e: ActivityNotFoundException) {
                Log.i(TAG, "No handler for $action")
            } catch (e: SecurityException) {
                Log.w(TAG, "Not allowed: $action", e)
            }
        }
        return false
    }

    private companion object { const val TAG = "SystemPanels" }
}
