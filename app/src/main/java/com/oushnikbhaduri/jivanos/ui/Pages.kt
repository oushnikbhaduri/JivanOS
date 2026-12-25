package com.oushnikbhaduri.jivanos.ui

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.oushnikbhaduri.jivanos.ui.theme.LocalLessMotion
import com.oushnikbhaduri.jivanos.ui.theme.LocalLook

/** Set around all pages, so that a card can grow into the page it opens. */
val LocalSharing = staticCompositionLocalOf<SharedTransitionScope?> { null }
val LocalPageScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

/** Put the same [key] on a card and on its page, and one turns into the other. */
@Composable
fun Modifier.opensPage(key: String): Modifier {
    val sharing = LocalSharing.current ?: return this
    val page = LocalPageScope.current ?: return this
    if (LocalLessMotion.current) return this
    return with(sharing) {
        this@opensPage.sharedBounds(rememberSharedContentState(key), animatedVisibilityScope = page)
    }
}

/** The soft coloured background behind every page. */
@Composable
fun Backdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val look = LocalLook.current
    val base = MaterialTheme.colorScheme.background
    Box(modifier.fillMaxSize().background(base).drawBehind { glow(look.glow, look.accentSoft, look.dark) }, content = content)
}

private fun DrawScope.glow(main: Color, accent: Color, dark: Boolean) {
    val strength = if (dark) .55f else .8f
    fun spot(color: Color, at: Offset, radius: Float) = drawCircle(
        Brush.radialGradient(listOf(color.copy(alpha = strength), color.copy(alpha = 0f)), at, radius), radius, at,
    )
    spot(accent, Offset(size.width * 1.02f, size.height * .02f), size.width * .8f)
    spot(main, Offset(-size.width * .05f, size.height * .42f), size.width * .8f)
    spot(accent, Offset(size.width * .95f, size.height * .95f), size.width * .6f)
}
