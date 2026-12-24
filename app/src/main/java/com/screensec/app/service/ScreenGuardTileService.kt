package com.screensec.app.service

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.screensec.app.R
import com.screensec.app.core.EffectiveStatus
import com.screensec.app.core.ProtectionCoordinator
import com.screensec.app.ui.MainActivity

class ScreenGuardTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        ProtectionCoordinator.refreshPermissions()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        if (!Settings.canDrawOverlays(this)) {
            openMainActivity()
            return
        }
        ProtectionCoordinator.toggleProtection()
        updateTileState()
    }

    private fun updateTileState() {
        val tile = qsTile ?: return
        val state = ProtectionCoordinator.state.value

        tile.state = if (state.userEnabled && state.hasOverlayPermission) {
            Tile.STATE_ACTIVE
        } else {
            Tile.STATE_INACTIVE
        }
        tile.label = getString(R.string.tile_label)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when (state.effectiveStatus) {
                EffectiveStatus.ACTIVE -> "Aktywna"
                EffectiveStatus.PAUSED_FOR_EXCLUDED_APP -> "Wstrzymana"
                EffectiveStatus.DISABLED -> "Wyłączona"
                EffectiveStatus.MISSING_PERMISSION -> "Brak uprawnień"
            }
        }
        tile.updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    private fun openMainActivity() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            startActivityAndCollapse(intent)
        }
    }

    companion object {
        fun requestTileUpdate(context: Context) {
            try {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, ScreenGuardTileService::class.java)
                )
            } catch (_: Exception) {
                // Tile may not be added yet or system may restrict listening requests.
            }
        }
    }
}
