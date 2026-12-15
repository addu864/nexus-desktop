package com.nexus.desktop

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.nexus.desktop.ui.DesktopViewModel
import com.nexus.desktop.ui.NexusDesktopApp
import com.nexus.desktop.ui.WorkspaceViewModel
import com.nexus.desktop.ui.theme.NexusTheme

class MainActivity : ComponentActivity() {
    private val viewModel: DesktopViewModel by viewModels()
    private val workspace: WorkspaceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        applyImmersive()
        setContent {
            NexusTheme {
                NexusDesktopApp(viewModel, workspace)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Pressing Home while already on the desktop closes open panels.
        if (Intent.ACTION_MAIN == intent.action) viewModel.onHomePressed()
    }

    override fun onResume() {
        super.onResume()
        workspace.refreshSystemState()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersive()
    }

    private fun applyImmersive() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
