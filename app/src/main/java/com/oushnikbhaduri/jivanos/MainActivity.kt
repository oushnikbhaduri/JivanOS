package com.oushnikbhaduri.jivanos

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.oushnikbhaduri.jivanos.ui.JivanApp
import com.oushnikbhaduri.jivanos.ui.theme.JivanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app has one light, ivory look, so system bar icons stay dark even in dark mode.
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        val container = (application as JivanApplication).container
        setContent {
            JivanTheme { JivanApp(container) }
        }
    }
}
