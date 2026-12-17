package fr.atable.menus.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {
    private val black = 0xFF000000.toInt()
    private val white = 0xFFFFFFFF.toInt()

    @Test
    fun `white on black has the highest contrast`() {
        assertEquals(21.0, contrastRatio(white, black), 0.001)
        assertEquals(21.0, contrastRatio(black, white), 0.001)
        assertEquals(1.0, contrastRatio(black, black), 0.001)
    }

    @Test
    fun `the secondary text colour is readable on black, a surface colour is not`() {
        assertTrue(contrastRatio(0xFFB7B7BD.toInt(), black) > 4.5)
        assertTrue(contrastRatio(0xFF202024.toInt(), black) < 4.5)
    }

    @Test
    fun `a hexadecimal colour is read with or without the hash sign`() {
        assertEquals(0xFFFF4545.toInt(), parseHexColor("#FF4545"))
        assertEquals(0xFFFF4545.toInt(), parseHexColor(" ff4545 "))
    }

    @Test
    fun `anything else is not a colour`() {
        listOf("", "#12", "zz", "#GG0000", "#FF45451", "FF 45 45", "#FFFF4545").forEach {
            assertNull("for <$it>", parseHexColor(it))
        }
    }
}
