package com.screensec.app.core

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.text.TextUtils
import android.util.Log
import androidx.core.content.ContextCompat
import com.screensec.app.data.PreferencesRepository
import com.screensec.app.overlay.SecureOverlayController
import com.screensec.app.service.AppTrackerAccessibilityService
import com.screensec.app.service.ScreenGuardService
import com.screensec.app.service.ScreenGuardTileService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object ProtectionCoordinator {
    private const val TAG = "ProtectionCoordinator"

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var repository: PreferencesRepository? = null

    @Volatile
    private var overlayController: SecureOverlayController? = null

    @Volatile
    private var isAccessibilityConnected: Boolean = false

    @Volatile
    private var currentForegroundPackage: String? = null

    @Volatile
    private var isOverlayAttached: Boolean = false

    private val _state = MutableStateFlow(ProtectionState())
    val state: StateFlow<ProtectionState> = _state.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (appContext != null) return
        val app = context.applicationContext
        appContext = app
        repository = PreferencesRepository(app)
        overlayController = SecureOverlayController(app) { attached ->
            if (isOverlayAttached != attached) {
                isOverlayAttached = attached
                _state.value = _state.value.copy(isOverlayAttached = attached)
            }
        }
        reconcile(startServiceIfNeeded = false)
    }

    fun setProtectionEnabled(enabled: Boolean) {
        val repo = repository ?: return
        repo.setProtectionEnabled(enabled)
        reconcile(startServiceIfNeeded = true)
    }

    fun toggleProtection(): Boolean {
        val repo = repository ?: return false
        val next = repo.toggleProtection()
        reconcile(startServiceIfNeeded = true)
        return next
    }

    fun setPackageExcluded(packageName: String, excluded: Boolean) {
        val repo = repository ?: return
        repo.setPackageExcluded(packageName, excluded)
        reconcile(startServiceIfNeeded = true)
    }

    fun clearExcludedPackages() {
        val repo = repository ?: return
        repo.clearExcludedPackages()
        reconcile(startServiceIfNeeded = true)
    }

    fun setStartOnBoot(enabled: Boolean) {
        val repo = repository ?: return
        repo.setStartOnBoot(enabled)
        reconcile(startServiceIfNeeded = false)
    }

    fun onForegroundPackageChanged(packageName: String?) {
        if (currentForegroundPackage == packageName) return
        currentForegroundPackage = packageName
        reconcile(startServiceIfNeeded = false)
    }

    fun onAccessibilityConnectionChanged(connected: Boolean) {
        isAccessibilityConnected = connected
        if (!connected) {
            currentForegroundPackage = null
        }
        reconcile(startServiceIfNeeded = false)
    }

    fun refreshPermissions() {
        reconcile(startServiceIfNeeded = true)
    }

    fun reconcile(startServiceIfNeeded: Boolean = true) {
        val context = appContext ?: return
        val repo = repository ?: return
        val controller = overlayController ?: return

        val hasOverlayPermission = Settings.canDrawOverlays(context)
        val accessibilityEnabled = isAccessibilityConnected || isAccessibilityEnabledInSettings(context)

        val nextState = ProtectionState(
            userEnabled = repo.isProtectionEnabled.value,
            hasOverlayPermission = hasOverlayPermission,
            isAccessibilityEnabled = accessibilityEnabled,
            startOnBoot = repo.startOnBoot.value,
            excludedPackages = repo.excludedPackages.value,
            currentForegroundPackage = currentForegroundPackage,
            isOverlayAttached = isOverlayAttached
        )
        _state.value = nextState

        if (nextState.shouldShowOverlay) {
            controller.show()
        } else {
            controller.hide()
        }

        if (nextState.userEnabled && nextState.hasOverlayPermission) {
            if (startServiceIfNeeded) {
                startGuardService(context)
            } else {
                ScreenGuardService.updateNotificationIfRunning(context)
            }
        } else {
            stopGuardService(context)
        }

        ScreenGuardTileService.requestTileUpdate(context)
    }

    private fun startGuardService(context: Context) {
        val intent = Intent(context, ScreenGuardService::class.java).apply {
            action = ScreenGuardService.ACTION_START_OR_UPDATE
        }
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (e: Exception) {
            // Android 12+ may throw ForegroundServiceStartNotAllowedException when started from background.
            Log.w(TAG, "Could not start ScreenGuardService", e)
        }
    }

    private fun stopGuardService(context: Context) {
        try {
            context.stopService(Intent(context, ScreenGuardService::class.java))
        } catch (e: Exception) {
            Log.w(TAG, "Could not stop ScreenGuardService", e)
        }
    }

    private fun isAccessibilityEnabledInSettings(context: Context): Boolean {
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val expectedComponent = ComponentName(
            context,
            AppTrackerAccessibilityService::class.java
        )
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            val componentNameString = splitter.next()
            val enabledComponent = ComponentName.unflattenFromString(componentNameString)
            if (enabledComponent != null && enabledComponent == expectedComponent) {
                return true
            }
        }
        return false
    }
}
