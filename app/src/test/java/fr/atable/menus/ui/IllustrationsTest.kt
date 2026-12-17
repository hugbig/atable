package fr.atable.menus.ui

import fr.atable.menus.R
import fr.atable.menus.domain.FAMILIES
import fr.atable.menus.domain.Slot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class IllustrationsTest {
    private val fallbacks = setOf(R.drawable.ill_morning, R.drawable.ill_noon, R.drawable.ill_evening)

    @Test
    fun `every family has its illustration, and only families have one`() {
        assertEquals(FAMILIES, ILLUSTRATED.keys)
    }

    @Test
    fun `no two families share an illustration, and none uses a fallback`() {
        assertEquals(ILLUSTRATED.size, ILLUSTRATED.values.toSet().size)
        assertTrue(ILLUSTRATED.values.none { it in fallbacks })
    }

    @Test
    fun `a known family shows its illustration whatever the slot`() {
        for (slot in Slot.entries) assertEquals(R.drawable.ill_fondue, illustrationFor("fondue", slot))
        assertEquals(R.drawable.ill_tacos_wraps, illustrationFor("tacos_wraps", Slot.LUNCH))
    }

    @Test
    fun `a meal without a family, or with an unknown one, shows the image of its slot`() {
        for (family in listOf(null, "inconnue", "", "FONDUE")) {
            assertEquals(R.drawable.ill_morning, illustrationFor(family, Slot.BREAKFAST))
            assertEquals(R.drawable.ill_noon, illustrationFor(family, Slot.LUNCH))
            assertEquals(R.drawable.ill_evening, illustrationFor(family, Slot.DINNER))
        }
    }

    @Test
    fun `every illustration has its source drawing, and the old placeholder is gone`() {
        val names = FAMILIES + listOf("morning", "noon", "evening")
        for (name in names) {
            assertTrue(name, File("../design/illustrations/$name.svg").isFile)
            assertTrue(name, File("src/main/res/drawable/ill_$name.xml").isFile)
        }
        assertEquals(names.size, File("../design/illustrations").listFiles { f -> f.extension == "svg" }!!.size)
        assertFalse(File("src/main/res/drawable/ill_placeholder.xml").exists())
    }
}
