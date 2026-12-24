package com.screensec.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ForegroundEventFilterTest {

    private val imePackages = setOf(
        "com.google.android.inputmethod.latin",
        "com.samsung.android.honeyboard"
    )

    @Test
    fun ignoresNullAndBlankPackageNames() {
        assertNull(ForegroundEventFilter.resolveForegroundPackage(null, "MainActivity", imePackages))
        assertNull(ForegroundEventFilter.resolveForegroundPackage("", "MainActivity", imePackages))
        assertNull(ForegroundEventFilter.resolveForegroundPackage("   ", "MainActivity", imePackages))
    }

    @Test
    fun ignoresSystemUiAndAndroidPackage() {
        assertNull(ForegroundEventFilter.resolveForegroundPackage("com.android.systemui", "StatusBar", imePackages))
        assertNull(ForegroundEventFilter.resolveForegroundPackage("android", "ChooserActivity", imePackages))
    }

    @Test
    fun ignoresImePackages() {
        assertNull(
            ForegroundEventFilter.resolveForegroundPackage(
                "com.google.android.inputmethod.latin",
                "android.inputmethodservice.SoftInputWindow",
                imePackages
            )
        )
        assertNull(
            ForegroundEventFilter.resolveForegroundPackage(
                "com.samsung.android.honeyboard",
                "SomeKeyboardView",
                imePackages
            )
        )
    }

    @Test
    fun ignoresTransientWindowClasses() {
        assertNull(ForegroundEventFilter.resolveForegroundPackage("com.example.app", "android.widget.Toast", imePackages))
        assertNull(
            ForegroundEventFilter.resolveForegroundPackage(
                "com.example.app",
                "android.inputmethodservice.SoftInputWindow",
                imePackages
            )
        )
        assertNull(
            ForegroundEventFilter.resolveForegroundPackage(
                "com.example.app",
                "android.widget.PopupWindow\$PopupDecorView",
                imePackages
            )
        )
        assertNull(
            ForegroundEventFilter.resolveForegroundPackage(
                "com.example.app",
                "android.widget.PopupWindow\$PopupBackgroundView",
                imePackages
            )
        )
    }

    @Test
    fun allowsRegularAppAndLauncherTransitions() {
        assertEquals(
            "com.example.bank",
            ForegroundEventFilter.resolveForegroundPackage("com.example.bank", "com.example.bank.MainActivity", imePackages)
        )
        assertEquals(
            "com.google.android.apps.nexuslauncher",
            ForegroundEventFilter.resolveForegroundPackage("com.google.android.apps.nexuslauncher", null, imePackages)
        )
    }
}
