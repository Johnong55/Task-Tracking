package com.kinetic.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.kinetic.app.ui.navigation.FocusDeepLinkRequest
import com.kinetic.app.ui.navigation.KineticAppRoot
import com.kinetic.app.ui.theme.KineticTheme

class MainActivity : ComponentActivity() {

    private val pendingDeepLink = mutableStateOf<FocusDeepLinkRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        handleIncomingIntent(intent)

        val container = (application as KineticApplication).container

        setContent {
            KineticTheme {
                KineticAppRoot(
                    container = container,
                    deepLinkRequest = pendingDeepLink.value,
                    onDeepLinkConsumed = { pendingDeepLink.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == ACTION_LAUNCH_FOCUS) {
            val rawNodeId = intent.getLongExtra(EXTRA_NODE_ID, -1L)
            val rawMinutes = intent.getIntExtra(EXTRA_DURATION_MINUTES, -1)
            pendingDeepLink.value = FocusDeepLinkRequest(
                token = System.nanoTime(),
                nodeId = rawNodeId.takeIf { it > 0L },
                durationMinutes = rawMinutes.takeIf { it > 0 }
            )
        }
    }

    companion object {
        const val ACTION_LAUNCH_FOCUS = "com.kinetic.app.ACTION_LAUNCH_FOCUS"
        const val EXTRA_NODE_ID = "extra_node_id"
        const val EXTRA_DURATION_MINUTES = "extra_duration_minutes"
    }
}
