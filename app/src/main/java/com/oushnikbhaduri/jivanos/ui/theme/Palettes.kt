package com.oushnikbhaduri.jivanos.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** The colours a screen is built from. [mid] is the main colour in the shade used for text and icons. */
data class Shades(
    val dark: Boolean,
    val deep: Color,
    val main: Color,
    val mid: Color,
    val soft: Color,
    val tint: Color,
    val accent: Color,
    val accentSoft: Color,
    val background: Color,
    val surface: Color,
    val raised: Color,
    val ink: Color,
    val inkSoft: Color,
    val inkFaint: Color,
    val line: Color,
)

class Palette(val name: String, val mood: String, val light: Shades, val dark: Shades)

/** The themes of the owner's app Artha, with the same colours and mixing rules. */
object Palettes {
    const val AUTO = "Auto"

    val all = listOf(
        Palette(
            "Maroon", "Warm and traditional",
            shades(
                false, 0xFF5A0A10, 0xFF8B0A0F, 0xFFA9302A, 0xFFFBE0CA, 0xFFFFF1E2, 0xFFE67E00, 0xFFFCE6C6,
                0xFFFFF6EB, 0xFFFFFCF8, 0xFFFFFCF8, 0xFF2B1412, 0xFF6B4A44, 0xFFA08882, 0xFFF1E0CD,
            ),
            shades(
                true, 0xFF45080D, 0xFF7A1218, 0xFFE0745E, 0xFF3A1B1A, 0xFF1F100F, 0xFFF0942A, 0xFF3A2612,
                0xFF190D0C, 0xFF241413, 0xFF301B19, 0xFFFBEEE3, 0xFFD3B9AE, 0xFF9A817A, 0xFF3A2523,
            ),
        ),
        mixed("Forest", "Calm and grounded", 0xFF1F5C3F, 0xFFE0B23F),
        mixed("Marigold", "Bright and sunny", 0xFFB85C0F, 0xFF149E8F),
        mixed("Indigo", "Focused and serious", 0xFF3949AB, 0xFFFFB300),
        mixed("Rose", "Soft and friendly", 0xFFA8446F, 0xFF3DBE9A),
        mixed("Slate", "Neutral and professional", 0xFF455A64, 0xFFA6D820),
        mixed("Sandstone", "Earthy and quiet", 0xFF8A5A3B, 0xFF7FA37A),
        mixed("Mint", "Fresh and light", 0xFF14937A, 0xFFFF6F91),
        mixed("Plum", "Rich and premium", 0xFF5E2A6B, 0xFFFFA882),
        mixed("Charcoal", "True black at night", 0xFF30343B, 0xFF00BCD4).let {
            Palette(
                it.name, it.mood, it.light,
                it.dark.copy(background = Color.Black, surface = Color(0xFF0E0F11), raised = Color(0xFF17191C)),
            )
        },
    )

    val sky = shades(
        false, 0xFF174E80, 0xFF2672B5, 0xFF3F8BD0, 0xFFDCEBF9, 0xFFEAF3FB, 0xFFFFC145, 0xFFFFF0CC,
        0xFFF2F8FD, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF12263A, 0xFF4A5F75, 0xFF8497AB, 0xFFDDE8F3,
    )
    val ocean = shades(
        false, 0xFF0A545B, 0xFF0E7C86, 0xFF2A9AA5, 0xFFD5EEF0, 0xFFE6F4F5, 0xFFFF7A59, 0xFFFFE0D6,
        0xFFF0F8F9, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF0F2A2D, 0xFF436468, 0xFF86A2A5, 0xFFD8E9EB,
    )
    val dusk = shades(
        false, 0xFF3F2A73, 0xFF5B3FA0, 0xFF7A5CC4, 0xFFE7DFF6, 0xFFF0EAFA, 0xFFFF8FA3, 0xFFFFE1E7,
        0xFFF6F2FB, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF241A38, 0xFF5B4E75, 0xFF9488AA, 0xFFE5DDF0,
    )
    val midnight = shades(
        true, 0xFF0A1226, 0xFF1B2B4D, 0xFF9DB8F5, 0xFF1B2744, 0xFF0E1630, 0xFFF2C14E, 0xFF3A3012,
        0xFF0A1020, 0xFF131C33, 0xFF1A2542, 0xFFE8EDF7, 0xFFB4BFD6, 0xFF7A88A6, 0xFF25314F,
    )

    /** Every colour set a screen can have. */
    val everySet: Map<String, Shades> = buildMap {
        all.forEach {
            put("${it.name} light", it.light)
            put("${it.name} dark", it.dark)
        }
        put("Sky", sky)
        put("Ocean", ocean)
        put("Dusk", dusk)
        put("Midnight", midnight)
    }

    fun forHour(hour: Int): Shades = when (hour) {
        in 5..10 -> sky
        in 11..15 -> ocean
        in 16..19 -> dusk
        else -> midnight
    }

    /** An unknown name, for example from a newer version, falls back to the first theme. */
    fun choose(theme: String, dark: Boolean, hour: Int): Shades {
        if (theme == AUTO) return forHour(hour)
        val palette = all.find { it.name == theme } ?: all.first()
        return if (dark) palette.dark else palette.light
    }

    private fun shades(dark: Boolean, vararg argb: Long): Shades {
        val c = argb.map { Color(it) }
        return Shades(dark, c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7], c[8], c[9], c[10], c[11], c[12], c[13])
    }

    private fun mixed(name: String, mood: String, mainArgb: Long, accentArgb: Long): Palette {
        val main = Color(mainArgb)
        val accent = Color(accentArgb)
        val ink = mix(main, Color.Black, .85f)
        val light = Shades(
            dark = false,
            deep = mix(main, Color.Black, .35f), main = main, mid = mix(main, Color.White, .2f),
            soft = mix(main, Color.White, .86f), tint = mix(main, Color.White, .92f),
            accent = accent, accentSoft = mix(accent, Color.White, .8f),
            background = mix(main, Color.White, .95f), surface = Color.White, raised = Color.White,
            ink = ink, inkSoft = mix(ink, Color.White, .35f), inkFaint = mix(ink, Color.White, .6f),
            line = mix(main, Color.White, .88f),
        )
        val dark = Shades(
            dark = true,
            deep = mix(main, Color.Black, .75f), main = mix(main, Color.Black, .5f), mid = mix(main, Color.White, .55f),
            soft = mix(main, Color.Black, .7f), tint = mix(main, Color.Black, .84f),
            accent = accent, accentSoft = mix(accent, Color.Black, .75f),
            background = mix(main, Color.Black, .9f), surface = mix(main, Color.Black, .82f), raised = mix(main, Color.Black, .74f),
            ink = mix(main, Color.White, .92f), inkSoft = mix(main, Color.White, .72f), inkFaint = mix(main, Color.White, .5f),
            line = mix(main, Color.Black, .65f),
        )
        return Palette(name, mood, light, dark)
    }
}

/** A plain mix of the red, green and blue parts. Compose's own lerp makes dark shades almost black. */
private fun mix(from: Color, to: Color, part: Float) = Color(
    red = from.red + (to.red - from.red) * part,
    green = from.green + (to.green - from.green) * part,
    blue = from.blue + (to.blue - from.blue) * part,
)

const val TEXT_CONTRAST = 4.5f

/** The WCAG contrast between two solid colours, from 1 to 21. */
fun contrast(a: Color, b: Color): Float {
    val one = a.luminance() + .05f
    val two = b.luminance() + .05f
    return maxOf(one, two) / minOf(one, two)
}

/** The same colour, moved towards black or white only as far as needed to be read on every background. */
fun Color.readableOn(backgrounds: List<Color>, minimum: Float = TEXT_CONTRAST): Color {
    val end = if (backgrounds.sumOf { it.luminance().toDouble() } / backgrounds.size > .4) Color.Black else Color.White
    return (0..50).map { mix(this, end, it / 50f) }.first { shade ->
        shade == end || backgrounds.all { contrast(shade, it) >= minimum }
    }
}

fun Color.readableOn(background: Color): Color = readableOn(listOf(background))

/** Black or white, whichever is easier to read on this colour. */
fun Color.bestText(): Color = if (contrast(this, Color.White) >= contrast(this, NearBlack)) Color.White else NearBlack

private val NearBlack = Color(0xFF15110F)
