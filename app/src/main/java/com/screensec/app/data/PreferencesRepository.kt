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

    private val _excludedPackages = MutableStateFlow(
        readExcludedPackages()
    )
    val excludedPackages: StateFlow<Set<String>> = _excludedPackages.asStateFlow()

    private val _startOnBoot = MutableStateFlow(
        prefs.getBoolean(KEY_START_ON_BOOT, true)
    )
    val startOnBoot: StateFlow<Boolean> = _startOnBoot.asStateFlow()

    private fun readExcludedPackages(): Set<String> {
        val stored = prefs.getStringSet(KEY_EXCLUDED_PACKAGES, null)
        return if (stored == null) emptySet() else HashSet(stored)
    }

    fun setProtectionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PROTECTION_ENABLED, enabled).apply()
        _isProtectionEnabled.value = enabled
    }

    fun toggleProtection(): Boolean {
        val next = !_isProtectionEnabled.value
        setProtectionEnabled(next)
        return next
    }

    fun setPackageExcluded(packageName: String, excluded: Boolean) {
        val updated = HashSet(_excludedPackages.value)
        val changed = if (excluded) updated.add(packageName) else updated.remove(packageName)
        if (!changed) return
        prefs.edit().putStringSet(KEY_EXCLUDED_PACKAGES, HashSet(updated)).apply()
        _excludedPackages.value = updated
    }

    fun clearExcludedPackages() {
        if (_excludedPackages.value.isEmpty()) return
        prefs.edit().putStringSet(KEY_EXCLUDED_PACKAGES, emptySet()).apply()
        _excludedPackages.value = emptySet()
    }

    fun setStartOnBoot(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_START_ON_BOOT, enabled).apply()
        _startOnBoot.value = enabled
    }

    companion object {
        private const val PREFS_NAME = "screen_sec_prefs"
        private const val KEY_PROTECTION_ENABLED = "protection_enabled"
        private const val KEY_EXCLUDED_PACKAGES = "excluded_packages"
        private const val KEY_START_ON_BOOT = "start_on_boot"
    }
}
