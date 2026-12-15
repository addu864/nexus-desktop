package com.nexus.desktop.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Process
import android.provider.Settings
import android.util.Log
import com.nexus.desktop.domain.ActivitySource
import com.nexus.desktop.domain.AppActivity

/**
 * Optional "Usage access" (PACKAGE_USAGE_STATS special access). The user grants it by hand in
 * system Settings. Used only to show recently used apps in the taskbar; data never leaves the
 * device and isn't stored.
 */
class UsageAccess(private val context: Context) {

    fun isGranted(): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Opens the system Usage access screen (for this app where supported). */
    fun openSettings(): Boolean {
        val withPackage = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.parse("package:" + context.packageName))
        val plain = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        for (i in listOf(withPackage, plain)) {
            try {
                context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return true
            } catch (e: Exception) { Log.i(TAG, "Usage access settings: " + e.message) }
        }
        return false
    }

    /** Packages brought to the foreground within [windowMs], newest first. Empty without access. */
    fun recentlyUsed(windowMs: Long = 60 * 60 * 1000L): List<AppActivity> {
        if (!isGranted()) return emptyList()
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return emptyList()
        val now = System.currentTimeMillis()
        val last = HashMap<String, Long>()
        runCatching {
            val events = usm.queryEvents(now - windowMs, now)
            val e = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(e)
                if (e.eventType == UsageEvents.Event.ACTIVITY_RESUMED) last[e.packageName] = e.timeStamp
            }
        }.onFailure { Log.w(TAG, "queryEvents failed", it) }
        last.remove(context.packageName)
        return last.entries.sortedByDescending { it.value }.map { AppActivity(it.key, it.value, ActivitySource.RecentlyUsed) }
    }

    private companion object { const val TAG = "UsageAccess" }
}
