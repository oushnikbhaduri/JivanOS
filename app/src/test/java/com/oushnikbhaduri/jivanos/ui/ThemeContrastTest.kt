package com.oushnikbhaduri.jivanos.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.oushnikbhaduri.jivanos.ui.theme.Alert
import com.oushnikbhaduri.jivanos.ui.theme.Ink
import com.oushnikbhaduri.jivanos.ui.theme.Ivory
import com.oushnikbhaduri.jivanos.ui.theme.Maroon
import com.oushnikbhaduri.jivanos.ui.theme.MaroonAccent
import com.oushnikbhaduri.jivanos.ui.theme.Paper
import com.oushnikbhaduri.jivanos.ui.theme.Sand
import com.oushnikbhaduri.jivanos.ui.theme.WarmGrey
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastTest {
    private fun contrast(text: Color, background: Color): Float {
        val (dark, light) = listOf(text.luminance(), background.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    @Test
    fun `text colours are readable on every surface`() {
        for (background in listOf(Ivory, Paper, Sand)) {
            for (text in listOf(Ink, Maroon, MaroonAccent, WarmGrey, Alert)) {
                assertTrue("$text on $background", contrast(text, background) >= 4.5f)
            }
        }
    }
}
