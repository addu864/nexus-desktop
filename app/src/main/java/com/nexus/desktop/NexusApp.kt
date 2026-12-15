package com.nexus.desktop

import android.app.Application
import com.nexus.desktop.data.AppRepository
import com.nexus.desktop.data.DesktopRepository
import com.nexus.desktop.data.LaunchController
import com.nexus.desktop.data.SettingsRepository
import com.nexus.desktop.data.LocalUserData
import com.nexus.desktop.data.SystemMonitor
import com.nexus.desktop.data.SystemPanels
import com.nexus.desktop.data.UsageAccess
import com.nexus.desktop.data.WindowSupport

/** Manual DI container: one instance of each repository per process. */
class NexusApp : Application() {
    lateinit var desktopRepository: DesktopRepository
        private set
    lateinit var appRepository: AppRepository
        private set
    lateinit var systemPanels: SystemPanels
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var usageAccess: UsageAccess
        private set
    lateinit var windowSupport: WindowSupport
        private set
    lateinit var launchController: LaunchController
        private set
    lateinit var systemMonitor: SystemMonitor
        private set
    lateinit var userData: LocalUserData
        private set

    override fun onCreate() {
        super.onCreate()
        desktopRepository = DesktopRepository(this)
        appRepository = AppRepository(this)
        systemPanels = SystemPanels(this)
        settingsRepository = SettingsRepository(this)
        usageAccess = UsageAccess(this)
        windowSupport = WindowSupport(this)
        launchController = LaunchController(appRepository, windowSupport, settingsRepository)
        systemMonitor = SystemMonitor(this)
        userData = LocalUserData(this)
    }
}
