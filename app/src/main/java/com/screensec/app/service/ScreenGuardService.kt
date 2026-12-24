package com.screensec.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.screensec.app.R
import com.screensec.app.core.EffectiveStatus
import com.screensec.app.core.ProtectionCoordinator
import com.screensec.app.data.InstalledAppsLoader
import com.screensec.app.ui.MainActivity

class ScreenGuardService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel(this)
        isRunning = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_DISABLE) {
            ProtectionCoordinator.setProtectionEnabled(false)
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification(this)
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }

        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
        ProtectionCoordinator.reconcile(startServiceIfNeeded = false)
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_OR_UPDATE = "com.screensec.app.action.START_OR_UPDATE"
        const val ACTION_DISABLE = "com.screensec.app.action.DISABLE"

        private const val CHANNEL_ID = "screen_guard_channel"
        private const val NOTIFICATION_ID = 1001

        @Volatile
        private var isRunning: Boolean = false

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (manager.getNotificationChannel(CHANNEL_ID) != null) return
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_MIN
                ).apply {
                    description = context.getString(R.string.notification_channel_description)
                    setShowBadge(false)
                    enableVibration(false)
                    enableLights(false)
                    setSound(null, null)
                }
                manager.createNotificationChannel(channel)
            }
        }

        fun updateNotificationIfRunning(context: Context) {
            if (!isRunning) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            try {
                manager.notify(NOTIFICATION_ID, buildNotification(context))
            } catch (_: Exception) {
                // Ignore if notification permission is missing.
            }
        }

        private fun buildNotification(context: Context): Notification {
            val state = ProtectionCoordinator.state.value
            val contentText = if (state.effectiveStatus == EffectiveStatus.PAUSED_FOR_EXCLUDED_APP) {
                val pkg = state.currentForegroundPackage
                val appLabel = if (pkg != null) {
                    InstalledAppsLoader.resolveAppLabel(context, pkg)
                } else {
                    ""
                }
                context.getString(R.string.notification_text_paused, appLabel)
            } else {
                context.getString(R.string.notification_text_active)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val openPendingIntent = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val disableIntent = Intent(context, ScreenGuardService::class.java).apply {
                action = ACTION_DISABLE
            }
            val disablePendingIntent = PendingIntent.getService(
                context,
                1,
                disableIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            return NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_tile_shield)
                .setContentTitle(context.getString(R.string.notification_title))
                .setContentText(contentText)
                .setContentIntent(openPendingIntent)
                .setOngoing(true)
                .setSilent(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .addAction(
                    0,
                    context.getString(R.string.notification_action_disable),
                    disablePendingIntent
                )
                .build()
        }
    }
}
