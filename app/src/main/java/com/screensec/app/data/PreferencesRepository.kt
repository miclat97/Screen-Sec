package com.screensec.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PreferencesRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _isProtectionEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_PROTECTION_ENABLED, false)
    )
    val isProtectionEnabled: StateFlow<Boolean> = _isProtectionEnabled.asStateFlow()

    private val _startOnBoot = MutableStateFlow(
        prefs.getBoolean(KEY_START_ON_BOOT, true)
    )
    val startOnBoot: StateFlow<Boolean> = _startOnBoot.asStateFlow()

    fun setProtectionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PROTECTION_ENABLED, enabled).apply()
        _isProtectionEnabled.value = enabled
    }

    fun toggleProtection(): Boolean {
        val next = !_isProtectionEnabled.value
        setProtectionEnabled(next)
        return next
    }

    fun setStartOnBoot(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_START_ON_BOOT, enabled).apply()
        _startOnBoot.value = enabled
    }

    companion object {
        private const val PREFS_NAME = "screen_sec_prefs"
        private const val KEY_PROTECTION_ENABLED = "protection_enabled"
        private const val KEY_START_ON_BOOT = "start_on_boot"
    }
}
