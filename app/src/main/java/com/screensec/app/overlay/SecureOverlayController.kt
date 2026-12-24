package com.screensec.app.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.hardware.input.InputManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager

class SecureOverlayController(
    context: Context,
    private val onAttachmentChanged: (Boolean) -> Unit
) {
    private val appContext = context.applicationContext
    private val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var overlayView: View? = null

    fun show() {
        runOnMain {
            if (overlayView != null) return@runOnMain
            if (!Settings.canDrawOverlays(appContext)) {
                onAttachmentChanged(false)
                return@runOnMain
            }

            val view = View(appContext).apply {
                // Nearly zero non-zero alpha keeps the FLAG_SECURE layer active in SurfaceFlinger
                // while remaining visually invisible to the user.
                setBackgroundColor(Color.argb(1, 0, 0, 0))
                isClickable = false
                isFocusable = false
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }

            val params = buildLayoutParams()
            try {
                windowManager.addView(view, params)
                overlayView = view
                onAttachmentChanged(true)
            } catch (e: Exception) {
                Log.w(TAG, "Unable to attach secure overlay", e)
                overlayView = null
                onAttachmentChanged(false)
            }
        }
    }

    fun hide() {
        runOnMain {
            val view = overlayView ?: run {
                onAttachmentChanged(false)
                return@runOnMain
            }
            overlayView = null
            try {
                windowManager.removeViewImmediate(view)
            } catch (_: Exception) {
                try {
                    windowManager.removeView(view)
                } catch (e: Exception) {
                    Log.w(TAG, "Unable to detach secure overlay", e)
                }
            } finally {
                onAttachmentChanged(false)
            }
        }
    }

    private fun buildLayoutParams(): WindowManager.LayoutParams {
        val flags = WindowManager.LayoutParams.FLAG_SECURE or
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            alpha = resolveSafeAlpha()
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            params.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            params.fitInsetsTypes = 0
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            params.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        return params
    }

    private fun resolveSafeAlpha(): Float {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val inputManager = appContext.getSystemService(Context.INPUT_SERVICE) as? InputManager
            val maxOpacity = inputManager?.maximumObscuringOpacityForTouch ?: DEFAULT_MAX_OPACITY
            if (maxOpacity > 0f) minOf(OVERLAY_ALPHA, maxOpacity) else 0f
        } else {
            OVERLAY_ALPHA
        }
    }

    private fun runOnMain(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }

    companion object {
        private const val TAG = "SecureOverlayController"
        private const val OVERLAY_ALPHA = 0.01f
        private const val DEFAULT_MAX_OPACITY = 0.8f
    }
}
