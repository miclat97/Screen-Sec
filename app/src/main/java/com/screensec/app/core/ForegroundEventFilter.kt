package com.screensec.app.core

object ForegroundEventFilter {
    private val ignoredPackages = setOf(
        "com.android.systemui",
        "android"
    )

    private val ignoredClassNames = setOf(
        "android.widget.Toast",
        "android.inputmethodservice.SoftInputWindow",
        "android.widget.PopupWindow\$PopupDecorView",
        "android.widget.PopupWindow\$PopupBackgroundView"
    )

    fun resolveForegroundPackage(
        packageName: String?,
        className: String?,
        imePackages: Set<String>
    ): String? {
        if (packageName.isNullOrBlank()) return null
        if (packageName in ignoredPackages) return null
        if (packageName in imePackages) return null
        if (className != null && className in ignoredClassNames) return null
        return packageName
    }
}
