package com.screensec.app.core

enum class EffectiveStatus {
    DISABLED,
    MISSING_PERMISSION,
    ACTIVE,
    PAUSED_FOR_EXCLUDED_APP
}

data class ProtectionState(
    val userEnabled: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val startOnBoot: Boolean = true,
    val excludedPackages: Set<String> = emptySet(),
    val currentForegroundPackage: String? = null,
    val isOverlayAttached: Boolean = false
) {
    val isCurrentAppExcluded: Boolean
        get() = currentForegroundPackage != null && excludedPackages.contains(currentForegroundPackage)

    val shouldShowOverlay: Boolean
        get() = userEnabled && hasOverlayPermission && !isCurrentAppExcluded

    val effectiveStatus: EffectiveStatus
        get() = when {
            !hasOverlayPermission -> EffectiveStatus.MISSING_PERMISSION
            !userEnabled -> EffectiveStatus.DISABLED
            isCurrentAppExcluded -> EffectiveStatus.PAUSED_FOR_EXCLUDED_APP
            else -> EffectiveStatus.ACTIVE
        }
}
