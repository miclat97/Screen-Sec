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
            hasOverlayPermission = false
        )
        assertEquals(EffectiveStatus.MISSING_PERMISSION, state.effectiveStatus)
        assertFalse(state.shouldShowOverlay)
    }

    @Test
    fun missingPermissionWhileDisabledStillReportsMissingPermission() {
        val state = ProtectionState(
            userEnabled = false,
            hasOverlayPermission = false
        )
        assertEquals(EffectiveStatus.MISSING_PERMISSION, state.effectiveStatus)
        assertFalse(state.shouldShowOverlay)
    }

    @Test
    fun disabledStateHidesOverlay() {
        val state = ProtectionState(
            userEnabled = false,
            hasOverlayPermission = true
        )
        assertEquals(EffectiveStatus.DISABLED, state.effectiveStatus)
        assertFalse(state.shouldShowOverlay)
    }

    @Test
    fun activeStateShowsOverlay() {
        val state = ProtectionState(
            userEnabled = true,
            hasOverlayPermission = true
        )
        assertEquals(EffectiveStatus.ACTIVE, state.effectiveStatus)
        assertTrue(state.shouldShowOverlay)
    }
}
