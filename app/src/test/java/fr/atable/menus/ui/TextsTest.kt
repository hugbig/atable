package fr.atable.menus.ui

import fr.atable.menus.domain.MealDuration
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale

class TextsTest {
    private val saturday = LocalDate.of(2026, 12, 19)

    @Test
    fun `a date reads naturally in French`() {
        assertEquals("Samedi 19 déc.", dateText(saturday, Locale.FRENCH))
        assertEquals("Lundi 1 mars", dateText(LocalDate.of(2027, 3, 1), Locale.FRANCE))
    }

    @Test
    fun `a date reads naturally in English`() {
        assertEquals("Saturday 19 Dec", dateText(saturday, Locale.ENGLISH))
        assertEquals("Monday 1 Mar", dateText(LocalDate.of(2027, 3, 1), Locale.UK))
    }

    @Test
    fun `a period joins two short dates`() {
        assertEquals("17 – 23 déc. 2026", periodText(LocalDate.of(2026, 12, 17), LocalDate.of(2026, 12, 23), Locale.FRENCH))
        assertEquals("17 – 23 Dec 2026", periodText(LocalDate.of(2026, 12, 17), LocalDate.of(2026, 12, 23), Locale.ENGLISH))
        assertEquals("28 déc. 2026 – 3 janv. 2027", periodText(LocalDate.of(2026, 12, 28), LocalDate.of(2027, 1, 3), Locale.FRENCH))
        assertEquals("28 Nov – 4 Dec 2026", periodText(LocalDate.of(2026, 11, 28), LocalDate.of(2026, 12, 4), Locale.ENGLISH))
    }

    @Test
    fun `a weekday name starts with a capital`() {
        assertEquals("Lundi", weekdayText(DayOfWeek.MONDAY, Locale.FRENCH))
        assertEquals("Monday", weekdayText(DayOfWeek.MONDAY, Locale.ENGLISH))
    }

    @Test
    fun `a duration is short and the same in every language`() {
        assertEquals("20 min", durationText(MealDuration(0, 20)))
        assertEquals("1 h", durationText(MealDuration(1, 0)))
        assertEquals("1 h 30", durationText(MealDuration(1, 30)))
        assertEquals("2 h 05", durationText(MealDuration(2, 5)))
    }

    @Test
    fun `a day of the week picker is short in both languages`() {
        assertEquals("Sam. 19", shortDayText(saturday, Locale.FRENCH))
        assertEquals("Sat 19", shortDayText(saturday, Locale.ENGLISH))
    }
}
