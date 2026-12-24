package com.screensec.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import com.screensec.app.core.ForegroundEventFilter
import com.screensec.app.core.ProtectionCoordinator

class AppTrackerAccessibilityService : AccessibilityService() {

    @Volatile
    private var imePackages: Set<String> = emptySet()

    override fun onServiceConnected() {
        super.onServiceConnected()
        imePackages = loadImePackages()
        ProtectionCoordinator.onAccessibilityConnectionChanged(true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }
        val resolvedPackage = ForegroundEventFilter.resolveForegroundPackage(
            packageName = event.packageName?.toString(),
            className = event.className?.toString(),
            imePackages = imePackages
        )
        if (resolvedPackage != null) {
            ProtectionCoordinator.onForegroundPackageChanged(resolvedPackage)
        }
    }

    override fun onInterrupt() {
        // No-op: service only reacts to window state change events.
    }

    override fun onUnbind(intent: Intent?): Boolean {
        ProtectionCoordinator.onAccessibilityConnectionChanged(false)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        ProtectionCoordinator.onAccessibilityConnectionChanged(false)
        super.onDestroy()
    }

    private fun loadImePackages(): Set<String> {
        return try {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.inputMethodList?.map { it.packageName }?.toSet().orEmpty()
        } catch (_: Exception) {
            emptySet()
        }
    }
}
