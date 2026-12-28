package com.screensec.app.core

enum class EffectiveStatus {
    DISABLED,
    MISSING_PERMISSION,
    ACTIVE
}

data class ProtectionState(
    val userEnabled: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val startOnBoot: Boolean = true,
    val isOverlayAttached: Boolean = false
) {
    val shouldShowOverlay: Boolean
        get() = userEnabled && hasOverlayPermission

    val effectiveStatus: EffectiveStatus
        get() = when {
            !hasOverlayPermission -> EffectiveStatus.MISSING_PERMISSION
            !userEnabled -> EffectiveStatus.DISABLED
            else -> EffectiveStatus.ACTIVE
        }
}
