package com.screensec.app

import android.app.Application
import com.screensec.app.core.ProtectionCoordinator
import com.screensec.app.service.ScreenGuardService

class ScreenSecApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ScreenGuardService.ensureNotificationChannel(this)
        ProtectionCoordinator.init(this)
    }
}
