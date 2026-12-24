package com.oushnikbhaduri.jivanos.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val Ivory = Color(0xFFF6F0E7)
val Paper = Color(0xFFFFFCF7)
val Sand = Color(0xFFF0E5DB)
val Maroon = Color(0xFF632B36)
val MaroonAccent = Color(0xFF854451)

/** For icons, bars and accents only: it is too light for small text on ivory. */
val Saffron = Color(0xFFC58A45)
val Ink = Color(0xFF2B2224)

/** Darker than the concept's warm grey, which was hard to read as small text. */
val WarmGrey = Color(0xFF6A605D)
val Divider = Color(0xFFE5D9CE)
val Alert = Color(0xFF93301F)

private val JivanColors = lightColorScheme(
    primary = Maroon,
    onPrimary = Paper,
    primaryContainer = Sand,
    onPrimaryContainer = Maroon,
    secondary = MaroonAccent,
    onSecondary = Paper,
    secondaryContainer = Sand,
    onSecondaryContainer = Maroon,
    tertiary = Saffron,
    onTertiary = Ink,
    background = Ivory,
    onBackground = Ink,
    surface = Ivory,
    onSurface = Ink,
    surfaceVariant = Sand,
    onSurfaceVariant = WarmGrey,
    surfaceContainerLowest = Paper,
    surfaceContainerLow = Paper,
    surfaceContainer = Paper,
    surfaceContainerHigh = Paper,
    surfaceContainerHighest = Sand,
    outline = WarmGrey,
    outlineVariant = Divider,
    // The message bar at the bottom.
    inverseSurface = Ink,
    inverseOnSurface = Paper,
    inversePrimary = Color(0xFFE9BE85),
    error = Alert,
    onError = Paper,
)

private val JivanShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun JivanTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = JivanColors, shapes = JivanShapes, content = content)
}
