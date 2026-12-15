package com.nexus.desktop.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class AppEntry(
    val component: String,
    val packageName: String,
    val label: String,
    val icon: ImageBitmap,
)

/**
 * Launchable apps of the current user via LauncherApps (the launcher API), refreshed
 * automatically on install/uninstall/update through LauncherApps.Callback.
 */
class AppRepository(private val context: Context) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val loadMutex = Mutex()

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val _removedPackages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val removedPackages: SharedFlow<String> = _removedPackages

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            if (user == Process.myUserHandle()) _removedPackages.tryEmit(packageName)
            refresh()
        }
        override fun onPackageAdded(packageName: String, user: UserHandle) = refresh()
        override fun onPackageChanged(packageName: String, user: UserHandle) = refresh()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = refresh()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = refresh()
    }

    init {
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        refresh()
    }

    fun refresh() {
        scope.launch {
            loadMutex.withLock {
                _apps.value = runCatching { load() }.onFailure { Log.e(TAG, "App list load failed", it) }
                    .getOrDefault(_apps.value)
                _loaded.value = true
            }
        }
    }

    private fun load(): List<AppEntry> {
        val iconPx = (48 * context.resources.displayMetrics.density).toInt()
        return launcherApps.getActivityList(null, Process.myUserHandle())
            .filter { it.componentName.packageName != context.packageName }
            .map { info ->
                AppEntry(
                    component = info.componentName.flattenToString(),
                    packageName = info.componentName.packageName,
                    label = info.label?.toString().orEmpty().ifBlank { info.componentName.packageName },
                    icon = info.getBadgedIcon(0).toBitmap(iconPx, iconPx).asImageBitmap(),
                )
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

    /** [options] are ActivityOptions as a Bundle, e.g. launch bounds for a freeform window. */
    fun launch(component: String, options: android.os.Bundle? = null): Boolean = runCatching {
        launcherApps.startMainActivity(ComponentName.unflattenFromString(component), Process.myUserHandle(), null, options)
    }.onFailure { Log.w(TAG, "Launch failed: $component", it) }.isSuccess

    fun openAppInfo(component: String): Boolean = runCatching {
        launcherApps.startAppDetailsActivity(ComponentName.unflattenFromString(component), Process.myUserHandle(), null, null)
    }.isSuccess

    private companion object { const val TAG = "AppRepository" }
}
