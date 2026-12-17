package fr.atable.menus.ui.week

import fr.atable.menus.data.ParseResult
import fr.atable.menus.data.parseMenu
import fr.atable.menus.domain.Slot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WeekModelTest {
    private val menu = (parseMenu(javaClass.getResource("/menu-example.json")!!.readText()) as ParseResult.Success).menu

    private fun day(d: Int) = LocalDate.of(2026, 12, d)

    @Test
    fun `the week lists every day of the period`() {
        assertEquals((17..23).map(::day), weekDays(menu))
    }

    @Test
    fun `a day missing from the file is still listed, with nothing planned`() {
        val holed = menu.copy(days = menu.days.filter { it.date != day(20) })
        assertEquals(7, weekDays(holed).size)
        val rows = dayRows(holed, day(20))
        assertEquals(Slot.entries, rows.map { it.slot })
        assertTrue(rows.all { it.meal == null && !it.hasRecipe })
    }

    @Test
    fun `a day always has three rows, in the order of the meals`() {
        val rows = dayRows(menu, day(17))
        assertEquals(Slot.entries, rows.map { it.slot })
        assertNull(rows[0].meal)
        assertEquals("Salade composée", rows[1].meal?.title)
        assertFalse(rows[0].hasRecipe)
    }

    @Test
    fun `a row says whether its meal has a recipe`() {
        val saturday = dayRows(menu, day(19))
        assertFalse(saturday[1].hasRecipe)
        assertTrue(saturday[2].hasRecipe)
    }

    @Test
    fun `the week opens on today, or on its first day outside the period`() {
        assertEquals(day(19), defaultDay(menu, day(19)))
        assertEquals(day(17), defaultDay(menu, day(17)))
        assertEquals(day(23), defaultDay(menu, day(23)))
        assertEquals(day(17), defaultDay(menu, day(10)))
        assertEquals(day(17), defaultDay(menu, day(28)))
    }

    @Test
    fun `the same item in two categories has two keys`() {
        assertNotEquals(shoppingKey("Crèmerie", "Beurre"), shoppingKey("Épicerie", "Beurre"))
        assertNotEquals(shoppingKey("a", "bc"), shoppingKey("ab", "c"))
        assertNotEquals(shoppingKey("a:b", "c"), shoppingKey("a", "b:c"))
        assertEquals(shoppingKey("Crèmerie", "Beurre"), shoppingKey("Crèmerie", "Beurre"))
    }
}
