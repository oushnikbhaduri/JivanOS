package com.oushnikbhaduri.jivanos.usage

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.oushnikbhaduri.jivanos.JivanApplication
import com.oushnikbhaduri.jivanos.domain.BlockReason
import com.oushnikbhaduri.jivanos.domain.isFocusing
import com.oushnikbhaduri.jivanos.ui.theme.JivanTheme
import com.oushnikbhaduri.jivanos.ui.usage.BlockScreen
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** The calm screen over a blocked app. Android's own home and back always leave it. */
class BlockActivity : ComponentActivity() {
    private var waitingForEnd: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        show(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        show(intent)
    }

    private fun show(intent: Intent) {
        val app = intent.getStringExtra(EXTRA_APP)
        val reason = BlockReason.entries.find { it.name == intent.getStringExtra(EXTRA_REASON) }
        if (app == null || reason == null) {
            finish()
            return
        }
        val container = (application as JivanApplication).container
        waitingForEnd?.cancel()
        waitingForEnd = lifecycleScope.launch {
            // Closes by itself when focus ends or blocking is turned off somewhere else.
            combine(container.blocker.enabled, container.focus.observeSessions()) { on, sessions ->
                on && (reason == BlockReason.LIMIT || sessions.isFocusing(System.currentTimeMillis()))
            }.first { applies -> !applies }
            finish()
        }
        setContent {
            val look by container.look.settings.collectAsStateWithLifecycle()
            JivanTheme(look) {
                BackHandler { goHome() }
                BlockScreen(
                    name = container.usage.nameOf(app),
                    reason = reason,
                    onLeave = ::goHome,
                    onOpenAnyway = {
                        container.scope.launch {
                            container.blocker.allowForNow(app, reason)
                            runOnUiThread { finish() }
                        }
                    },
                    onTurnOff = {
                        container.blocker.setEnabled(false)
                        finish()
                    },
                )
            }
        }
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    companion object {
        private const val EXTRA_APP = "app"
        private const val EXTRA_REASON = "reason"

        fun intent(context: Context, app: String, reason: BlockReason): Intent = Intent(context, BlockActivity::class.java)
            .putExtra(EXTRA_APP, app)
            .putExtra(EXTRA_REASON, reason.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
    }
}
