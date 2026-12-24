package com.screensec.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.screensec.app.core.ProtectionCoordinator

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val state = ProtectionCoordinator.state.value
        if (state.startOnBoot && state.userEnabled && Settings.canDrawOverlays(context)) {
            ProtectionCoordinator.reconcile(startServiceIfNeeded = true)
        }
    }
}
