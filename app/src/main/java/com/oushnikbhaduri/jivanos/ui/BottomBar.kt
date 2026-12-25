package com.oushnikbhaduri.jivanos.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.R
import com.oushnikbhaduri.jivanos.ui.theme.LocalLook
import com.oushnikbhaduri.jivanos.ui.theme.Motion
import com.oushnikbhaduri.jivanos.ui.theme.moving
import com.oushnikbhaduri.jivanos.ui.theme.rememberTick

/** The four main pages. Everything else is in the left menu. */
enum class Tab(val route: String, val label: String, val icon: Int, val add: String, val slot: Int) {
    HOME("home", "Home", R.drawable.ic_home, "New task", 0),
    KARYA("karya", "Karya", R.drawable.ic_karya, "New task", 1),
    CALENDAR("calendar", "Calendar", R.drawable.ic_calendar, "New event", 3),
    HABITS("habits", "Habits", R.drawable.ic_habits, "New habit", 4),
}

private val BarHeight = 72.dp
private val PlusSize = 60.dp

/** A curved bar with the add button resting in its middle. */
@Composable
fun BottomBar(current: Tab, modifier: Modifier = Modifier, onSelect: (Tab) -> Unit, onAdd: () -> Unit) {
    val look = LocalLook.current
    val tick = rememberTick()
    val density = LocalDensity.current
    val shape = remember(density) { barShape(density) }
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier.padding(top = PlusSize / 2).fillMaxWidth()
                .shadow(16.dp, shape).background(MaterialTheme.colorScheme.surfaceContainerHigh, shape).navigationBarsPadding(),
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(BarHeight)) {
                val slot = maxWidth / 5
                val place by animateDpAsState(slot * current.slot, moving(Motion.lively()), label = "tab")
                Box(Modifier.offset(x = place + (slot - 52.dp) / 2, y = 10.dp).size(52.dp, 32.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape))
                Row(Modifier.fillMaxSize().selectableGroup()) {
                    Tab.entries.forEach { tab ->
                        if (tab == Tab.CALENDAR) Spacer(Modifier.weight(1f))
                        BarItem(tab, tab == current, Modifier.weight(1f)) {
                            if (tab != current) tick()
                            onSelect(tab)
                        }
                    }
                }
            }
        }
        Box(
            Modifier.size(PlusSize).shadow(10.dp, CircleShape).clip(CircleShape).background(look.accent)
                .clickable(role = Role.Button) {
                    tick()
                    onAdd()
                },
            contentAlignment = Alignment.Center,
        ) { Icon(painterResource(R.drawable.ic_add), current.add, tint = look.onAccent, modifier = Modifier.size(28.dp)) }
    }
}

@Composable
private fun BarItem(tab: Tab, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val color by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        moving(tween(Motion.QUICK)), label = "tab color",
    )
    Column(
        modifier.fillMaxHeight().selectable(selected, role = Role.Tab, onClick = onClick).padding(top = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(painterResource(tab.icon), contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
        // The names share one row, so they keep one size and every name stays whole.
        CompositionLocalProvider(LocalDensity provides LocalDensity.current.run { Density(density, fontScale.coerceAtMost(1f)) }) {
            Text(tab.label, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun barShape(density: Density) = GenericShape { size, _ ->
    with(density) {
        val corner = 28.dp.toPx()
        val radius = 40.dp.toPx()
        val middle = size.width / 2
        moveTo(0f, corner)
        quadraticTo(0f, 0f, corner, 0f)
        lineTo(middle - radius * 1.45f, 0f)
        cubicTo(middle - radius * .85f, 0f, middle - radius * .95f, radius * .92f, middle, radius * .92f)
        cubicTo(middle + radius * .95f, radius * .92f, middle + radius * .85f, 0f, middle + radius * 1.45f, 0f)
        lineTo(size.width - corner, 0f)
        quadraticTo(size.width, 0f, size.width, corner)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
}
