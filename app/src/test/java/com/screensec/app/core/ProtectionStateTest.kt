package com.screensec.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtectionStateTest {

    @Test
    fun missingPermissionTakesPrecedence() {
        val state = ProtectionState(
            userEnabled = true,
            hasOverlayPermission = false,
            excludedPackages = emptySet(),
            currentForegroundPackage = "com.example.app"
        )
        assertEquals(EffectiveStatus.MISSING_PERMISSION, state.effectiveStatus)
        assertFalse(state.shouldShowOverlay)
    }

    @Test
    fun disabledStateHidesOverlay() {
        val state = ProtectionState(
            userEnabled = false,
            hasOverlayPermission = true,
            excludedPackages = emptySet(),
            currentForegroundPackage = "com.example.app"
        )
        assertEquals(EffectiveStatus.DISABLED, state.effectiveStatus)
        assertFalse(state.shouldShowOverlay)
        assertFalse(state.isCurrentAppExcluded)
    }

    @Test
    fun activeStateShowsOverlayWhenAppNotExcluded() {
        val state = ProtectionState(
            userEnabled = true,
            hasOverlayPermission = true,
            excludedPackages = setOf("com.example.bank"),
            currentForegroundPackage = "com.example.chat"
        )
        assertEquals(EffectiveStatus.ACTIVE, state.effectiveStatus)
        assertTrue(state.shouldShowOverlay)
        assertFalse(state.isCurrentAppExcluded)
    }

    @Test
    fun activeStateShowsOverlayWhenForegroundPackageUnknown() {
        val state = ProtectionState(
            userEnabled = true,
            hasOverlayPermission = true,
            excludedPackages = setOf("com.example.bank"),
            currentForegroundPackage = null
        )
        assertEquals(EffectiveStatus.ACTIVE, state.effectiveStatus)
        assertTrue(state.shouldShowOverlay)
        assertFalse(state.isCurrentAppExcluded)
    }

    @Test
    fun pausedForExcludedAppHidesOverlay() {
        val state = ProtectionState(
            userEnabled = true,
            hasOverlayPermission = true,
            excludedPackages = setOf("com.example.bank"),
            currentForegroundPackage = "com.example.bank"
        )
        assertEquals(EffectiveStatus.PAUSED_FOR_EXCLUDED_APP, state.effectiveStatus)
        assertFalse(state.shouldShowOverlay)
        assertTrue(state.isCurrentAppExcluded)
    }

    @Test
    fun excludedAppWhileDisabledStillReportsDisabled() {
        val state = ProtectionState(
            userEnabled = false,
            hasOverlayPermission = true,
            excludedPackages = setOf("com.example.bank"),
            currentForegroundPackage = "com.example.bank"
        )
        assertEquals(EffectiveStatus.DISABLED, state.effectiveStatus)
        assertFalse(state.shouldShowOverlay)
        assertTrue(state.isCurrentAppExcluded)
    }
}
