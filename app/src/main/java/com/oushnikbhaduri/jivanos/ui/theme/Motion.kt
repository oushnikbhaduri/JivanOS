package com.oushnikbhaduri.jivanos.ui.theme

import android.content.Context
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp

/** True when the owner or Android asks for less animation. */
val LocalLessMotion = staticCompositionLocalOf { false }

fun phoneStopsMotion(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

object Motion {
    const val QUICK = 180
    const val NORMAL = 280
    const val SLOW = 450
    const val STAGGER = 35

    fun <T> soft(): FiniteAnimationSpec<T> = spring(dampingRatio = .85f, stiffness = 380f)
    fun <T> lively(): FiniteAnimationSpec<T> = spring(dampingRatio = .7f, stiffness = 500f)
}

/** The given movement, or a jump to its end when there should be less animation. */
@Composable
fun <T> moving(spec: FiniteAnimationSpec<T> = Motion.soft()): FiniteAnimationSpec<T> = if (LocalLessMotion.current) snap() else spec

/**
 * Lifts content into place once, when a page opens. The content can be read from the first frame,
 * so stored data never waits for the movement.
 */
@Composable
fun Modifier.rise(index: Int = 0): Modifier {
    if (LocalLessMotion.current || index > 9) return this
    var done by rememberSaveable { mutableStateOf(false) }
    if (done) return this
    val place = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        place.animateTo(1f, tween(Motion.SLOW, delayMillis = index * Motion.STAGGER))
        done = true
    }
    return graphicsLayer {
        translationY = (1 - place.value) * 26.dp.toPx()
        alpha = .4f + .6f * place.value
    }
}

/** A light tick under the finger. It needs no permission and follows the phone's own setting. */
@Composable
fun rememberTick(): () -> Unit {
    val view = LocalView.current
    val on = LocalLookSettings.current.vibrate
    return remember(view, on) { { if (on) view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) } }
}
