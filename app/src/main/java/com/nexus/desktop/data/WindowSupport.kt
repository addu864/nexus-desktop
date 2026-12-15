package com.nexus.desktop.data

import android.app.ActivityOptions
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Bundle
import android.provider.Settings

/** Whether the system can open real apps in freeform windows, and launch options for it. */
class WindowSupport(private val context: Context) {

    /**
     * True if the device declares freeform window management, or the developer option
     * "Enable freeform windows" is on. Reading the developer setting can fail on some builds;
     * that counts as off.
     */
    fun freeformSupported(): Boolean {
        if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)) return true
        return runCatching { Settings.Global.getInt(context.contentResolver, "enable_freeform_support", 0) != 0 }
            .getOrDefault(false)
    }

    /** Launch options asking for a centred window about 60% of the screen. Ignored if freeform is off. */
    fun windowedLaunchOptions(): Bundle {
        val dm = context.resources.displayMetrics
        val w = (dm.widthPixels * 0.6f).toInt()
        val h = (dm.heightPixels * 0.6f).toInt()
        val left = (dm.widthPixels - w) / 2
        val top = (dm.heightPixels - h) / 2
        return ActivityOptions.makeBasic().setLaunchBounds(Rect(left, top, left + w, top + h)).toBundle()
    }
}
