package com.oushnikbhaduri.jivanos.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalView
import androidx.core.view.drawToBitmap
import kotlin.math.hypot
import kotlinx.coroutines.launch

/** Runs a change of colours so that the new ones spread from the place that was touched. */
val LocalReveal = staticCompositionLocalOf<(from: Offset, change: () -> Unit) -> Unit> { { _, change -> change() } }

/** Keeps a picture of the old colours on top for a moment and opens a growing circle in it. */
@Composable
fun ThemeReveal(content: @Composable () -> Unit) {
    val view = LocalView.current
    val less = LocalLessMotion.current
    val scope = rememberCoroutineScope()
    var old by remember { mutableStateOf<ImageBitmap?>(null) }
    var center by remember { mutableStateOf(Offset.Zero) }
    val size = remember { Animatable(0f) }
    val reveal: (Offset, () -> Unit) -> Unit = { from, change ->
        val picture = if (less || old != null) null else runCatching { view.drawToBitmap().asImageBitmap() }.getOrNull()
        if (picture == null) {
            change()
        } else {
            scope.launch {
                size.snapTo(0f)
                center = from
                old = picture
                change()
                try {
                    size.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
                } finally {
                    old = null
                }
            }
        }
    }
    CompositionLocalProvider(LocalReveal provides reveal) {
        Box(Modifier.fillMaxSize()) {
            content()
            old?.let { picture ->
                Canvas(Modifier.fillMaxSize()) {
                    val radius = hypot(this.size.width, this.size.height) * size.value
                    val hole = Path().apply { addOval(Rect(center, radius)) }
                    clipPath(hole, ClipOp.Difference) { drawImage(picture) }
                }
            }
        }
    }
}
