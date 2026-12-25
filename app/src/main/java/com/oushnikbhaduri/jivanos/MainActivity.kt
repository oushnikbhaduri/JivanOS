package com.oushnikbhaduri.jivanos

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.oushnikbhaduri.jivanos.ui.JivanApp
import com.oushnikbhaduri.jivanos.ui.OpenRequest
import com.oushnikbhaduri.jivanos.ui.theme.JivanTheme
import com.oushnikbhaduri.jivanos.ui.theme.ThemeReveal
import com.oushnikbhaduri.jivanos.ui.theme.phoneStopsMotion
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val openRequest = MutableStateFlow<OpenRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        leaveSplash()
        val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        val container = (application as JivanApplication).container
        if (savedInstanceState == null) openRequest.value = intent.toOpenRequest()
        setContent {
            val look by container.look.settings.collectAsStateWithLifecycle()
            JivanTheme(look) { ThemeReveal { JivanApp(container, openRequest) } }
        }
    }

    /** The opening sun rises away. The app is already drawn and usable behind it. */
    private fun leaveSplash() = splashScreen.setOnExitAnimationListener { splash ->
        if (phoneStopsMotion(this) || (application as JivanApplication).container.look.settings.value.lessMotion) {
            splash.remove()
            return@setOnExitAnimationListener
        }
        splash.iconView?.animate()?.translationY(-splash.height * .12f)?.scaleX(1.25f)?.scaleY(1.25f)?.setDuration(OPENING)?.start()
        splash.animate().alpha(0f).setDuration(OPENING).withEndAction(splash::remove).start()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openRequest.value = intent.toOpenRequest()
    }

    private fun Intent.toOpenRequest(): OpenRequest? {
        val target = getStringExtra(EXTRA_TARGET) ?: return null
        return OpenRequest(target, getStringExtra(EXTRA_TARGET_ID).orEmpty())
    }

    companion object {
        private const val OPENING = 380L
        const val EXTRA_TARGET = "target"
        const val EXTRA_TARGET_ID = "targetId"
    }
}
