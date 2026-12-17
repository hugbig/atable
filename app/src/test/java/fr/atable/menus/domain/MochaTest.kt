package fr.atable.menus.domain

import fr.atable.menus.ui.settings.lowContrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MochaTest {
    @Test
    fun `every accent and the text are readable on the background and on a card`() {
        val foregrounds = Accent.entries.map { it.argb } + Mocha.TEXT + Mocha.SUBTEXT0
        foregrounds.forEach { colour ->
            listOf(Mocha.BASE, Mocha.SURFACE0).forEach { background ->
                assertTrue("%08X on %08X".format(colour, background), contrastRatio(colour, background) >= 4.5)
            }
        }
    }

    @Test
    fun `the default widget takes the Mocha colours and the accent it is given`() {
        Accent.entries.forEach { accent ->
            val style = WidgetStyle.default(WidgetFormat.LARGE, accent)
            assertEquals(WidgetStyle(accent.argb, Mocha.BASE, 100, Mocha.TEXT, showImage = true), style)
            assertFalse(lowContrast(style))
        }
    }

    @Test
    fun `red is the accent when none is given`() {
        assertEquals(Accent.RED.argb, WidgetStyle.default(WidgetFormat.SMALL).accent)
    }
}
