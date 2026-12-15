package com.nexus.desktop.data

import com.nexus.desktop.domain.ActivitySource
import com.nexus.desktop.domain.AppActivity
import com.nexus.desktop.domain.NexusSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * Launches real Android apps (full screen, or in a freeform window when the device supports
 * it) and remembers which apps were opened from Nexus during this process, in memory only.
 */
class LaunchController(
    private val apps: AppRepository,
    private val windows: WindowSupport,
    settingsRepository: SettingsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val settings: StateFlow<NexusSettings> =
        settingsRepository.settings.stateIn(scope, SharingStarted.Eagerly, NexusSettings())

    private val _session = MutableStateFlow<List<AppActivity>>(emptyList())
    val session: StateFlow<List<AppActivity>> = _session.asStateFlow()

    /** @param inWindow true = ask for a window, false = full screen, null = follow the setting. */
    fun launch(app: AppEntry, inWindow: Boolean? = null): Boolean {
        val wantWindow = inWindow ?: settings.value.openAppsInWindow
        val options = if (wantWindow && windows.freeformSupported()) windows.windowedLaunchOptions() else null
        val ok = apps.launch(app.component, options)
        if (ok) {
            val entry = AppActivity(app.packageName, System.currentTimeMillis(), ActivitySource.LaunchedThisSession)
            _session.value = listOf(entry) + _session.value.filterNot { it.packageName == app.packageName }.take(19)
        }
        return ok
    }

    fun forget(packageName: String) {
        _session.value = _session.value.filterNot { it.packageName == packageName }
    }
}
