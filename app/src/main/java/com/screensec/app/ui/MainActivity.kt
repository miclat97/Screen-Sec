package com.screensec.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.screensec.app.core.ProtectionCoordinator
import com.screensec.app.ui.theme.ScreenSecTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ScreenSecTheme {
                MainScreen()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        ProtectionCoordinator.refreshPermissions()
    }
}
