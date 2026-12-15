package com.nexus.desktop.data

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.StatFs

/** Read-only device facts for the System info window. Nothing is stored or sent anywhere. */
data class DeviceInfo(val rows: List<Pair<String, String>>)

object SystemInfo {
    fun read(context: Context, freeform: Boolean, usageAccess: Boolean): DeviceInfo {
        val res = context.resources
        val dm = res.displayMetrics
        val cfg = res.configuration
        val am = context.getSystemService(ActivityManager::class.java)
        val mem = ActivityManager.MemoryInfo().also { am?.getMemoryInfo(it) }
        val stat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val pm = context.packageManager
        val version = runCatching { pm.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
        fun gb(b: Long) = String.format(java.util.Locale.US, "%.1f GB", b / 1_073_741_824.0)
        val rows = buildList {
            add("Device" to (Build.MANUFACTURER.replaceFirstChar { it.uppercase() } + " " + Build.MODEL))
            add("Android" to (Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")"))
            add("Screen" to (cfg.screenWidthDp.toString() + " × " + cfg.screenHeightDp + " dp, " + dm.densityDpi + " dpi"))
            add("Smallest width" to (cfg.smallestScreenWidthDp.toString() + " dp"))
            add("Memory" to (gb(mem.totalMem - mem.availMem) + " used of " + gb(mem.totalMem)))
            if (stat != null) add("Storage" to (gb(stat.totalBytes - stat.availableBytes) + " used of " + gb(stat.totalBytes)))
            add("Freeform windows" to if (freeform) "Supported" else "Not available")
            add("NFC" to if (pm.hasSystemFeature(PackageManager.FEATURE_NFC)) "Yes" else "No")
            add("Usage access" to if (usageAccess) "Granted" else "Not granted")
            add("Nexus Desktop" to version)
        }
        return DeviceInfo(rows)
    }
}
