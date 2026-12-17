package fr.atable.menus.domain

import fr.atable.menus.data.ParseResult
import fr.atable.menus.data.parseMenu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class CurrentMealTest {
    /** The example week: 17 to 23 December 2026, no breakfast on the 17th, no dinner on the 23rd. */
    private val menu = (parseMenu(javaClass.getResource("/menu-example.json")!!.readText()) as ParseResult.Success).menu
    private val default = SwitchTimes()
    private val paris = ZoneId.of("Europe/Paris")

    private fun at(day: Int, hour: Int, minute: Int, times: SwitchTimes = default) =
        currentMeal(menu, LocalDateTime.of(2026, 12, day, hour, minute), times)

    private fun assertShowing(display: Display, day: Int, slot: Slot, title: String) {
        val showing = display as Display.Showing
        assertEquals(LocalDate.of(2026, 12, day), showing.date)
        assertEquals(slot, showing.slot)
        assertEquals(title, showing.meal.title)
    }

    @Test
    fun `breakfast is shown from midnight`() {
        assertShowing(at(19, 0, 0), 19, Slot.BREAKFAST, "Tartines et fruits")
        assertShowing(at(19, 10, 59), 19, Slot.BREAKFAST, "Tartines et fruits")
    }

    @Test
    fun `lunch is shown from 11 o'clock`() {
        assertShowing(at(19, 11, 0), 19, Slot.LUNCH, "Steak haché + frites")
        assertShowing(at(19, 17, 59), 19, Slot.LUNCH, "Steak haché + frites")
    }

    @Test
    fun `dinner is shown from 18 o'clock until midnight`() {
        assertShowing(at(19, 18, 0), 19, Slot.DINNER, "Fondue savoyarde")
        assertShowing(at(19, 23, 59), 19, Slot.DINNER, "Fondue savoyarde")
        assertShowing(at(20, 0, 0), 20, Slot.BREAKFAST, "Tartines et fruits")
    }

    @Test
    fun `an empty slot is skipped for the next planned meal`() {
        assertShowing(at(17, 8, 0), 17, Slot.LUNCH, "Salade composée")
    }

    @Test
    fun `the last planned meal stays until its slot ends`() {
        assertShowing(at(23, 17, 59), 23, Slot.LUNCH, "Soupe de légumes")
    }

    @Test
    fun `the menu is finished once no planned meal is left`() {
        assertEquals(Display.Finished, at(23, 18, 0))
        assertEquals(Display.Finished, at(24, 9, 0))
        assertEquals(Display.Finished, currentMeal(menu, LocalDateTime.of(2027, 6, 1, 12, 0), default))
    }

    @Test
    fun `a menu that starts later shows its first meal`() {
        assertShowing(at(10, 9, 0), 17, Slot.LUNCH, "Salade composée")
    }

    @Test
    fun `a day missing from the menu is skipped`() {
        val withoutSunday = menu.copy(days = menu.days.filterNot { it.date == LocalDate.of(2026, 12, 20) })
        val display = currentMeal(withoutSunday, LocalDateTime.of(2026, 12, 20, 9, 0), default)
        assertShowing(display, 21, Slot.BREAKFAST, "Tartines et fruits")
    }

    @Test
    fun `without a menu there is nothing to show`() {
        assertEquals(Display.NoMenu, currentMeal(null, LocalDateTime.of(2026, 12, 19, 12, 0), default))
    }

    @Test
    fun `custom switch times move the changes`() {
        val times = SwitchTimes(LocalTime.of(12, 0), LocalTime.of(19, 30))
        assertShowing(at(19, 11, 59, times), 19, Slot.BREAKFAST, "Tartines et fruits")
        assertShowing(at(19, 12, 0, times), 19, Slot.LUNCH, "Steak haché + frites")
        assertShowing(at(19, 19, 29, times), 19, Slot.LUNCH, "Steak haché + frites")
        assertShowing(at(19, 19, 30, times), 19, Slot.DINNER, "Fondue savoyarde")
    }

    @Test
    fun `the same instant gives a different meal in another time zone`() {
        val instant = Instant.parse("2026-12-19T23:30:00Z")
        assertShowing(currentMeal(menu, instant.atZone(paris).toLocalDateTime(), default), 20, Slot.BREAKFAST, "Tartines et fruits")
        assertShowing(currentMeal(menu, instant.atZone(ZoneId.of("UTC")).toLocalDateTime(), default), 19, Slot.DINNER, "Fondue savoyarde")
    }

    @Test
    fun `switch times must be ordered after midnight`() {
        assertTrue(SwitchTimes().isValid)
        assertTrue(SwitchTimes(LocalTime.of(0, 1), LocalTime.of(23, 59)).isValid)
        assertFalse(SwitchTimes(LocalTime.MIDNIGHT, LocalTime.of(18, 0)).isValid)
        assertFalse(SwitchTimes(LocalTime.of(18, 0), LocalTime.of(18, 0)).isValid)
        assertFalse(SwitchTimes(LocalTime.of(19, 0), LocalTime.of(18, 0)).isValid)
    }

    private fun parisTime(month: Int, day: Int, hour: Int, minute: Int, year: Int = 2026) =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, paris)

    @Test
    fun `the next switch is the next of midnight, lunch and dinner`() {
        assertEquals(parisTime(12, 19, 11, 0), nextSwitch(parisTime(12, 19, 10, 0), default))
        assertEquals(parisTime(12, 19, 18, 0), nextSwitch(parisTime(12, 19, 11, 0), default))
        assertEquals(parisTime(12, 20, 0, 0), nextSwitch(parisTime(12, 19, 18, 0), default))
        assertEquals(parisTime(12, 20, 0, 0), nextSwitch(parisTime(12, 19, 23, 59), default))
        assertEquals(parisTime(1, 1, 0, 0, 2027), nextSwitch(parisTime(12, 31, 20, 0), default))
    }

    @Test
    fun `the next switch is a real instant on the day clocks go forward`() {
        // Europe/Paris, 28 March 2027: 02:00 becomes 03:00.
        assertEquals(parisTime(3, 28, 0, 0, 2027), nextSwitch(parisTime(3, 27, 18, 0, 2027), default))
        assertEquals(parisTime(3, 28, 11, 0, 2027), nextSwitch(parisTime(3, 28, 1, 30, 2027), default))
        // A lunch time that falls in the missing hour still gives an instant strictly in the future.
        val inTheGap = SwitchTimes(LocalTime.of(2, 30), LocalTime.of(18, 0))
        val now = parisTime(3, 28, 1, 30, 2027)
        val next = nextSwitch(now, inTheGap)
        assertTrue(next.isAfter(now))
        assertEquals(parisTime(3, 28, 3, 30, 2027), next)
    }

    @Test
    fun `the next switch is correct on the day clocks go back`() {
        // Europe/Paris, 31 October 2027: 03:00 becomes 02:00.
        assertEquals(parisTime(10, 31, 11, 0, 2027), nextSwitch(parisTime(10, 31, 1, 0, 2027), default))
    }
}
