package com.oushnikbhaduri.jivanos

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.oushnikbhaduri.jivanos.domain.ReminderOwner
import com.oushnikbhaduri.jivanos.ui.JivanApp
import com.oushnikbhaduri.jivanos.ui.OpenRequest
import com.oushnikbhaduri.jivanos.ui.theme.JivanTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val openRequest = MutableStateFlow<OpenRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app has one light, ivory look, so system bar icons stay dark even in dark mode.
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        val container = (application as JivanApplication).container
        if (savedInstanceState == null) openRequest.value = intent.toOpenRequest()
        setContent {
            JivanTheme { JivanApp(container, openRequest) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openRequest.value = intent.toOpenRequest()
    }

    private fun Intent.toOpenRequest(): OpenRequest? {
        val owner = ReminderOwner.entries.find { it.name == getStringExtra(EXTRA_OWNER) } ?: return null
        return getStringExtra(EXTRA_OWNER_ID)?.let { OpenRequest(owner, it) }
    }

    companion object {
        const val EXTRA_OWNER = "owner"
        const val EXTRA_OWNER_ID = "ownerId"
    }
}
