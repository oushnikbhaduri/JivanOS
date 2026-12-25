package com.oushnikbhaduri.jivanos.ui.you

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.center
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.ui.EditorHeader
import com.oushnikbhaduri.jivanos.ui.SectionLabel
import com.oushnikbhaduri.jivanos.ui.Segments
import com.oushnikbhaduri.jivanos.ui.softShadow
import com.oushnikbhaduri.jivanos.ui.theme.ColorMode
import com.oushnikbhaduri.jivanos.ui.theme.LocalLookSettings
import com.oushnikbhaduri.jivanos.ui.theme.LocalReveal
import com.oushnikbhaduri.jivanos.ui.theme.LookSettings
import com.oushnikbhaduri.jivanos.ui.theme.Motion
import com.oushnikbhaduri.jivanos.ui.theme.Palettes
import com.oushnikbhaduri.jivanos.ui.theme.Shades
import com.oushnikbhaduri.jivanos.ui.theme.moving
import com.oushnikbhaduri.jivanos.ui.theme.rememberTick
import com.oushnikbhaduri.jivanos.ui.theme.rise
import com.oushnikbhaduri.jivanos.ui.theme.toLook
import com.oushnikbhaduri.jivanos.ui.theme.toMaterial

/** Colours for the whole app. Every card shows its theme in its own colours. */
@Composable
fun AppearanceScreen(onChange: (LookSettings) -> Unit, onClose: () -> Unit) {
    val settings = LocalLookSettings.current
    val reveal = LocalReveal.current
    val dark = when (settings.mode) {
        ColorMode.PHONE -> isSystemInDarkTheme()
        ColorMode.LIGHT -> false
        ColorMode.DARK -> true
    }
    Column {
        EditorHeader("Appearance", onClose)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            var middle by remember { mutableStateOf(Offset.Zero) }
            Segments(
                ColorMode.entries, settings.mode, { it.label },
                Modifier.onGloballyPositioned { middle = it.positionInRoot() + it.size.center.toOffset() },
            ) { mode -> reveal(middle) { onChange(settings.copy(mode = mode)) } }
            AutoCard(settings.theme == Palettes.AUTO) { from -> reveal(from) { onChange(settings.copy(theme = Palettes.AUTO)) } }
            SectionLabel("Themes")
            val columns = if (LocalDensity.current.fontScale > 1.3f) 1 else 2
            Palettes.all.chunked(columns).forEachIndexed { row, palettes ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    palettes.forEach { palette ->
                        ThemeCard(
                            palette.name, palette.mood, if (dark) palette.dark else palette.light,
                            settings.theme == palette.name, Modifier.weight(1f).rise(row + 2),
                        ) { from -> reveal(from) { onChange(settings.copy(theme = palette.name)) } }
                    }
                }
            }
            Text(
                "Areas such as College or Home keep their own colours in every theme.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AutoCard(chosen: Boolean, onChoose: (Offset) -> Unit) {
    Choice(chosen, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.primary, Modifier.fillMaxWidth(), onChoose) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
                listOf(Palettes.sky, Palettes.ocean, Palettes.dusk, Palettes.midnight).forEach {
                    Box(Modifier.size(30.dp).background(MaterialTheme.colorScheme.surface, CircleShape).padding(2.dp).background(it.main, CircleShape))
                }
            }
            Column(Modifier.weight(1f).padding(start = 14.dp, end = 24.dp)) {
                Text("Auto", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Sky, Ocean, Dusk and Midnight through the day",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ThemeCard(name: String, mood: String, shades: Shades, chosen: Boolean, modifier: Modifier, onChoose: (Offset) -> Unit) {
    val colors = remember(shades) { shades.toMaterial() }
    val look = remember(shades) { shades.toLook() }
    Choice(chosen, colors.background, colors.onBackground, colors.primary, modifier, onChoose) {
        Column {
            Row(Modifier.fillMaxWidth().height(46.dp).background(Brush.linearGradient(listOf(look.heroStart, look.heroEnd)))) {
                Box(Modifier.fillMaxHeight().width(46.dp).padding(13.dp).background(look.accent, CircleShape))
            }
            Column(Modifier.padding(12.dp)) {
                Text(name, style = MaterialTheme.typography.titleMedium, color = colors.onBackground)
                Text(mood, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
    }
}

/** A card that can be chosen. The chosen one has a frame and a tick, not only another colour. */
@Composable
private fun Choice(
    chosen: Boolean,
    back: Color,
    front: Color,
    mark: Color,
    modifier: Modifier,
    onChoose: (Offset) -> Unit,
    content: @Composable () -> Unit,
) {
    val tick = rememberTick()
    var middle by remember { mutableStateOf(Offset.Zero) }
    val scale by animateFloatAsState(if (chosen) 1f else .97f, moving(Motion.lively()), label = "chosen")
    Surface(
        selected = chosen,
        onClick = {
            tick()
            onChoose(middle)
        },
        modifier = modifier.onGloballyPositioned { middle = it.positionInRoot() + it.size.center.toOffset() }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }.softShadow(MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        color = back,
        contentColor = front,
        border = if (chosen) BorderStroke(2.dp, mark) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box {
            content()
            AnimatedVisibility(
                chosen, Modifier.align(Alignment.TopEnd).padding(10.dp),
                enter = fadeIn(moving()) + scaleIn(moving(Motion.lively())),
            ) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(back), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = mark, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
