package com.oushnikbhaduri.jivanos.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.oushnikbhaduri.jivanos.R
import java.time.LocalTime
import kotlinx.coroutines.delay

/** One of four colours that separate areas in every theme. [ink] is for text on [soft] or on a card. */
@Immutable
data class AreaColors(val main: Color, val soft: Color, val ink: Color, val onInk: Color)

enum class Area(private val light: AreaColors, private val dark: AreaColors) {
    PINK(area(0xFFEE5FA7, 0xFFFFE6F3, 0xFFA81F66, false), area(0xFFEE5FA7, 0xFF46223A, 0xFFFF9FCD, true)),
    VIOLET(area(0xFF8B5CF6, 0xFFEEE6FF, 0xFF6331D1, false), area(0xFF8B5CF6, 0xFF35265E, 0xFFC9B2FF, true)),
    ORANGE(area(0xFFFF8A3D, 0xFFFFEADC, 0xFFA34608, false), area(0xFFFF8A3D, 0xFF4A2C1C, 0xFFFFB88A, true)),
    BLUE(area(0xFF1A8CFF, 0xFFE3F1FF, 0xFF0B5CAD, false), area(0xFF1A8CFF, 0xFF19314F, 0xFF93C8FF, true)),
    ;

    fun colors(dark: Boolean): AreaColors = if (dark) this.dark else light

    companion object {
        /** The same name always gets the same colour. Nothing to name means pink, the colour of tasks. */
        fun of(name: String?): Area =
            if (name.isNullOrBlank()) PINK else entries[name.trim().lowercase().hashCode().mod(entries.size)]
    }
}

private fun area(main: Long, soft: Long, ink: Long, dark: Boolean) =
    AreaColors(Color(main), Color(soft), Color(ink), if (dark) Color(0xFF15110F) else Color.White)

/** What screens need beyond Material's own colours. */
@Immutable
data class Look(
    val dark: Boolean,
    /** Strong backgrounds, always with [onHero] text. */
    val heroStart: Color,
    val heroEnd: Color,
    val onHero: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val glow: Color,
    val line: Color,
) {
    fun area(area: Area): AreaColors = area.colors(dark)
}

fun Shades.toLook(): Look = Look(
    dark = dark,
    heroStart = main.readableOn(Color.White),
    heroEnd = deep.readableOn(Color.White),
    onHero = Color.White,
    accent = accent,
    onAccent = accent.bestText(),
    accentSoft = accentSoft,
    glow = soft,
    line = line,
)

fun Shades.toMaterial(): ColorScheme {
    val behind = listOf(background, surface, raised, soft, tint)
    val text = (if (dark) mid else main).readableOn(behind)
    val quiet = inkSoft.readableOn(behind)
    val strong = ink.readableOn(behind)
    val alert = (if (dark) Color(0xFFFF8A80) else Color(0xFFB3261E)).readableOn(behind)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = text,
        onPrimary = text.bestText(),
        primaryContainer = soft,
        onPrimaryContainer = text,
        inversePrimary = accent.readableOn(strong),
        secondary = text,
        onSecondary = text.bestText(),
        secondaryContainer = soft,
        onSecondaryContainer = text,
        tertiary = accent,
        onTertiary = accent.bestText(),
        tertiaryContainer = accentSoft,
        onTertiaryContainer = strong.readableOn(accentSoft),
        background = background,
        onBackground = strong,
        surface = surface,
        onSurface = strong,
        surfaceVariant = tint,
        onSurfaceVariant = quiet,
        surfaceTint = text,
        inverseSurface = strong,
        inverseOnSurface = surface.readableOn(strong),
        error = alert,
        onError = alert.bestText(),
        outline = inkFaint.readableOn(listOf(background, surface), minimum = 3f),
        outlineVariant = line,
        surfaceBright = surface,
        surfaceDim = background,
        surfaceContainerLowest = surface,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = raised,
        surfaceContainerHighest = tint,
    )
}

val LexendDeca = FontFamily(
    Font(R.font.lexend_deca_light, FontWeight.Light),
    Font(R.font.lexend_deca_regular, FontWeight.Normal),
    Font(R.font.lexend_deca_medium, FontWeight.Medium),
    Font(R.font.lexend_deca_semibold, FontWeight.SemiBold),
    Font(R.font.lexend_deca_bold, FontWeight.Bold),
)

private val JivanType = Typography().run {
    fun TextStyle.own(weight: FontWeight? = null) = copy(fontFamily = LexendDeca, fontWeight = weight ?: fontWeight)
    Typography(
        displayLarge.own(FontWeight.Light), displayMedium.own(FontWeight.SemiBold), displaySmall.own(FontWeight.SemiBold),
        headlineLarge.own(FontWeight.SemiBold), headlineMedium.own(FontWeight.SemiBold), headlineSmall.own(FontWeight.SemiBold),
        titleLarge.own(FontWeight.SemiBold), titleMedium.own(FontWeight.Medium), titleSmall.own(FontWeight.Medium),
        bodyLarge.own(), bodyMedium.own(), bodySmall.own(),
        labelLarge.own(), labelMedium.own(), labelSmall.own(),
    )
}

private val JivanShapes = Shapes(
    extraSmall = RoundedCornerShape(16.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

val LocalLook = staticCompositionLocalOf { Palettes.all.first().light.toLook() }
val LocalLookSettings = staticCompositionLocalOf { LookSettings() }

@Composable
fun JivanTheme(settings: LookSettings = LookSettings(), content: @Composable () -> Unit) {
    var hour by remember { mutableIntStateOf(LocalTime.now().hour) }
    LaunchedEffect(settings.theme) {
        while (settings.theme == Palettes.AUTO) {
            hour = LocalTime.now().hour
            delay(30_000)
        }
    }
    val dark = when (settings.mode) {
        ColorMode.PHONE -> isSystemInDarkTheme()
        ColorMode.LIGHT -> false
        ColorMode.DARK -> true
    }
    val shades = Palettes.choose(settings.theme, dark, hour)
    val look = remember(shades) { shades.toLook() }
    val colors = remember(shades) { shades.toMaterial() }
    val context = LocalContext.current
    val less = settings.lessMotion || remember { phoneStopsMotion(context) }
    CompositionLocalProvider(LocalLook provides look, LocalLookSettings provides settings, LocalLessMotion provides less) {
        MaterialTheme(colorScheme = colors, shapes = JivanShapes, typography = JivanType, content = content)
    }
}
