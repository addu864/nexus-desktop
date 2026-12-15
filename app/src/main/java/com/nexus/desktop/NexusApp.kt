package com.nexus.desktop

import android.app.Application
import com.nexus.desktop.data.AppRepository
import com.nexus.desktop.data.DesktopRepository
import com.nexus.desktop.data.SystemPanels

/** Manual DI container: one instance of each repository per process. */
class NexusApp : Application() {
    lateinit var desktopRepository: DesktopRepository
        private set
    lateinit var appRepository: AppRepository
        private set
    lateinit var systemPanels: SystemPanels
        private set

    override fun onCreate() {
        super.onCreate()
        desktopRepository = DesktopRepository(this)
        appRepository = AppRepository(this)
        systemPanels = SystemPanels(this)
    }
}
