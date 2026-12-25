package com.oushnikbhaduri.jivanos.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.ui.theme.AreaColors
import com.oushnikbhaduri.jivanos.ui.theme.LocalLessMotion
import com.oushnikbhaduri.jivanos.ui.theme.LocalLook
import com.oushnikbhaduri.jivanos.ui.theme.Motion
import com.oushnikbhaduri.jivanos.ui.theme.moving
import com.oushnikbhaduri.jivanos.ui.theme.rememberTick
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/** Space that the bottom bar covers at the end of a main page. */
val BarSpace = 128.dp

/** A soft shadow in light themes. Dark themes use a thin line instead. */
@Composable
fun Modifier.softShadow(shape: Shape): Modifier =
    if (LocalLook.current.dark) this else shadow(10.dp, shape, ambientColor = Color(0x22000000), spotColor = Color(0x33000000))

/** The one card every screen uses. A card that opens something gives way a little under the finger. */
@Composable
fun JivanCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = MaterialTheme.colorScheme.surface,
    shape: Shape = MaterialTheme.shapes.large,
    content: @Composable ColumnScope.() -> Unit,
) {
    val border = if (LocalLook.current.dark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
    if (onClick == null) {
        Surface(modifier.softShadow(shape), shape, color, MaterialTheme.colorScheme.onSurface, border = border) { Column(content = content) }
        return
    }
    val touches = remember { MutableInteractionSource() }
    val pressed by touches.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .97f else 1f, moving(Motion.lively()), label = "press")
    Surface(
        onClick = onClick,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }.softShadow(shape),
        shape = shape,
        color = color,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = border,
        interactionSource = touches,
    ) { Column(content = content) }
}

/** An icon on a small coloured tile. The colour groups things, and the text beside it says the same. */
@Composable
fun IconTile(icon: Int, colors: AreaColors, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    Box(modifier.size(size).background(colors.soft, RoundedCornerShape(size / 3)), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), contentDescription = null, tint = colors.ink, modifier = Modifier.size(size / 2))
    }
}

/** A round check. The tick draws itself, and a few dots celebrate. */
@Composable
fun RoundCheck(checked: Boolean, colors: AreaColors, description: String, modifier: Modifier = Modifier, onChange: (Boolean) -> Unit) {
    val tick = rememberTick()
    val fill by animateFloatAsState(if (checked) 1f else 0f, moving(Motion.lively()), label = "fill")
    val burst = remember { Animatable(1f) }
    val less = LocalLessMotion.current
    var before by remember { mutableStateOf(checked) }
    LaunchedEffect(checked) {
        if (checked && !before && !less) {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(Motion.SLOW))
        }
        before = checked
    }
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .toggleable(checked, role = Role.Checkbox) {
                if (it) tick()
                onChange(it)
            }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(26.dp)) {
            val r = size.minDimension / 2
            drawCircle(colors.ink, r - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
            if (fill > 0) drawCircle(colors.ink, r * fill.coerceAtMost(1f))
            if (fill > .3f) {
                val path = Path().apply {
                    moveTo(size.width * .28f, size.height * .52f)
                    lineTo(size.width * .44f, size.height * .68f)
                    lineTo(size.width * .73f, size.height * .36f)
                }
                val measure = PathMeasure().apply { setPath(path, false) }
                val part = Path()
                measure.getSegment(0f, measure.length * ((fill - .3f) / .7f).coerceIn(0f, 1f), part, true)
                drawPath(part, colors.onInk, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            val b = burst.value
            if (b < 1f) {
                repeat(8) {
                    val angle = it * PI.toFloat() / 4
                    val far = r * (1.1f + .75f * b)
                    drawCircle(
                        colors.main.copy(alpha = 1 - b), 2.4.dp.toPx() * (1 - b * .5f),
                        Offset(center.x + cos(angle) * far, center.y + sin(angle) * far),
                    )
                }
            }
        }
    }
}

/** A progress ring. The meaning is always written beside it, so the ring itself stays silent. */
@Composable
fun Ring(
    progress: Float,
    color: Color,
    track: Color,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    width: Dp = 6.dp,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val shown by animateFloatAsState(progress.coerceIn(0f, 1f), moving(tween(700)), label = "ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val line = width.toPx()
            val box = Size(this.size.width - line, this.size.height - line)
            val at = Offset(line / 2, line / 2)
            drawArc(track, 0f, 360f, false, at, box, style = Stroke(line))
            if (shown > 0) drawArc(color, -90f, 360 * shown, false, at, box, style = Stroke(line, cap = StrokeCap.Round))
        }
        content()
    }
}

/** A thin bar that grows to its length. */
@Composable
fun GrowBar(progress: Float, color: Color, track: Color, modifier: Modifier = Modifier) {
    val shown by animateFloatAsState(progress.coerceIn(0f, 1f), moving(tween(700)), label = "bar")
    Box(modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(track)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(shown).clip(CircleShape).background(color))
    }
}

/** Two to four choices in one row, with a marker that slides. Large text falls back to chips. */
@Composable
fun <T> Segments(options: List<T>, selected: T, label: (T) -> String, modifier: Modifier = Modifier, onSelect: (T) -> Unit) {
    if (LocalDensity.current.fontScale > 1.3f) {
        FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { ChoiceChip(label(it), it == selected) { onSelect(it) } }
        }
        return
    }
    val tick = rememberTick()
    BoxWithConstraints(
        modifier.fillMaxWidth().height(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer).selectableGroup(),
    ) {
        val width = maxWidth / options.size
        val place by animateFloatAsState(options.indexOf(selected).toFloat(), moving(Motion.lively()), label = "marker")
        Box(
            Modifier.offset(x = width * place).width(width).fillMaxHeight().padding(4.dp)
                .softShadow(CircleShape).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
        )
        Row(Modifier.fillMaxSize()) {
            options.forEach { option ->
                val on = option == selected
                val color by animateColorAsState(
                    if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                    moving(tween(Motion.QUICK)), label = "text",
                )
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(CircleShape).selectable(on, role = Role.Tab) {
                        if (!on) tick()
                        onSelect(option)
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label(option), color = color, style = MaterialTheme.typography.labelLarge, maxLines = 1, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** Placeholder shapes, shown only when something is still missing after a moment. */
@Composable
fun Waiting(rows: Int = 4, modifier: Modifier = Modifier) {
    var late by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(250)
        late = true
    }
    if (!late) return
    val from = MaterialTheme.colorScheme.outlineVariant
    val to = MaterialTheme.colorScheme.surface
    val place = if (LocalLessMotion.current) {
        .5f
    } else {
        rememberInfiniteTransition(label = "waiting").animateFloat(
            0f, 1f, infiniteRepeatable(tween(1_100), RepeatMode.Restart), label = "shine",
        ).value
    }
    Column(
        modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "Loading" },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(rows) {
            Row(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surface).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val shine = Brush.linearGradient(
                    listOf(from, to, from), Offset(place * 1_400 - 500, 0f), Offset(place * 1_400 - 100, 0f),
                )
                Box(Modifier.size(40.dp).background(shine, CircleShape))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth(.7f).height(14.dp).background(shine, CircleShape))
                    Box(Modifier.fillMaxWidth(.4f).height(10.dp).background(shine, CircleShape))
                }
            }
        }
    }
}

/** Text that must fit a fixed shape grows only up to [most]. Its meaning is always available elsewhere. */
@Composable
fun Capped(most: Float = 1f, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(most)), content)
}
