package fr.atable.menus.ui.photos

import fr.atable.menus.data.ParseResult
import fr.atable.menus.data.parseMenu
import fr.atable.menus.data.sampleSize
import fr.atable.menus.domain.DayMenu
import fr.atable.menus.domain.Meal
import fr.atable.menus.domain.Slot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DishesTest {
    private val menu = (parseMenu(javaClass.getResource("/menu-example.json")!!.readText()) as ParseResult.Success).menu

    @Test
    fun `each dish of the week is listed once, in the order of the week`() {
        val titles = dishes(menu).map { it.meal.title }
        assertEquals("Salade composée", titles.first())
        assertEquals(1, titles.count { it == "Tartines et fruits" })
        assertEquals(titles.distinct(), titles)
        assertEquals(Slot.BREAKFAST, dishes(menu).first { it.meal.title == "Tartines et fruits" }.slot)
    }

    @Test
    fun `two spellings of a dish are one dish, and a dish without a name is left out`() {
        val day = menu.days.first().copy(
            meals = mapOf(
                Slot.BREAKFAST to Meal("🧀", null, null),
                Slot.LUNCH to Meal("Fondue savoyarde", null, null),
                Slot.DINNER to Meal("FONDUE  savoyarde !", null, null),
            ),
        )
        assertEquals(listOf("Fondue savoyarde"), dishes(menu.copy(days = listOf<DayMenu>(day))).map { it.meal.title })
    }

    @Test
    fun `no menu, no dish`() {
        assertTrue(dishes(null).isEmpty())
    }

    @Test
    fun `a large picture is decoded smaller, but never under the stored size`() {
        assertEquals(1, sampleSize(512, 512))
        assertEquals(1, sampleSize(1000, 800))
        assertEquals(2, sampleSize(1024, 2000))
        assertEquals(8, sampleSize(8000, 6000))
        assertEquals(1, sampleSize(40, 9000))
    }
}
