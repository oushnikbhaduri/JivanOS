package com.oushnikbhaduri.jivanos.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PalettesTest {
    private fun check(set: String, what: String, text: Color, behind: Color, minimum: Float = TEXT_CONTRAST) {
        val found = contrast(text, behind)
        assertTrue("$set: $what has only $found", found >= minimum)
    }

    @Test
    fun `text can be read in every colour set`() {
        assertEquals(24, Palettes.everySet.size)
        for ((name, shades) in Palettes.everySet) {
            val c = shades.toMaterial()
            val look = shades.toLook()
            val behind = listOf(c.background, c.surface, c.surfaceContainerHigh, c.surfaceVariant, c.primaryContainer)
            for (back in behind) {
                check(name, "text", c.onSurface, back)
                check(name, "quiet text", c.onSurfaceVariant, back)
                check(name, "coloured text", c.primary, back)
                check(name, "a warning", c.error, back)
            }
            check(name, "a button", c.onPrimary, c.primary)
            check(name, "an accent button", c.onTertiary, c.tertiary)
            check(name, "the accent note", c.onTertiaryContainer, c.tertiaryContainer)
            check(name, "the message bar", c.inverseOnSurface, c.inverseSurface)
            check(name, "undo", c.inversePrimary, c.inverseSurface)
            check(name, "an error button", c.onError, c.error)
            check(name, "a field line", c.outline, c.surface, 3f)
            check(name, "the main card", look.onHero, look.heroStart)
            check(name, "the main card's end", look.onHero, look.heroEnd)
            check(name, "the plus button", look.onAccent, look.accent)
            for (area in Area.entries) {
                val a = look.area(area)
                check(name, "$area on its tile", a.ink, a.soft)
                check(name, "$area on a card", a.ink, c.surface)
                check(name, "$area on the page", a.ink, c.background)
                check(name, "$area tick", a.onInk, a.ink)
            }
        }
    }

    @Test
    fun `Auto follows the time of day`() {
        val at = { hour: Int -> Palettes.choose(Palettes.AUTO, false, hour) }
        assertEquals(listOf(Palettes.midnight, Palettes.sky, Palettes.sky), listOf(4, 5, 10).map(at))
        assertEquals(listOf(Palettes.ocean, Palettes.ocean, Palettes.dusk), listOf(11, 15, 16).map(at))
        assertEquals(listOf(Palettes.dusk, Palettes.midnight, Palettes.midnight), listOf(19, 20, 23).map(at))
    }

    @Test
    fun `an unknown theme falls back to the first one`() {
        assertEquals(Palettes.all.first().dark, Palettes.choose("From the future", true, 9))
    }

    @Test
    fun `a name keeps its colour`() {
        assertEquals(Area.of("College"), Area.of(" college "))
        assertEquals(Area.PINK, Area.of(null))
    }
}
