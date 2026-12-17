package fr.atable.menus.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class LabelsTest {
    private val saturday = LocalDate.of(2026, 12, 19)

    @Test
    fun `a meal of the same day is today`() {
        assertEquals(RelativeLabel(RelativeDay.TODAY, Slot.DINNER, DayOfWeek.SATURDAY), relativeLabel(saturday, saturday, Slot.DINNER))
    }

    @Test
    fun `a meal of the next day is tomorrow, across a year change too`() {
        assertEquals(RelativeDay.TOMORROW, relativeLabel(saturday, saturday.plusDays(1), Slot.BREAKFAST).day)
        assertEquals(RelativeDay.TOMORROW, relativeLabel(LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 1), Slot.LUNCH).day)
    }

    @Test
    fun `a later meal carries its weekday`() {
        assertEquals(RelativeLabel(RelativeDay.LATER, Slot.DINNER, DayOfWeek.MONDAY), relativeLabel(saturday, saturday.plusDays(2), Slot.DINNER))
    }

    @Test
    fun `a duration is split into hours and minutes`() {
        assertEquals(MealDuration(0, 20), mealDuration(20))
        assertEquals(MealDuration(1, 0), mealDuration(60))
        assertEquals(MealDuration(1, 30), mealDuration(90))
    }

    @Test
    fun `a recipe gives its duration and servings when known`() {
        fun recipe(servings: Int?, prepMinutes: Int?) = Recipe("r", "R", servings, prepMinutes, emptyList(), emptyList(), emptyList())
        assertEquals(MealDetails(MealDuration(0, 20), 3), mealDetails(recipe(3, 20)))
        assertEquals(MealDetails(MealDuration(1, 0), null), mealDetails(recipe(null, 60)))
        assertEquals(MealDetails(null, 4), mealDetails(recipe(4, null)))
        assertNull(mealDetails(recipe(null, null)))
        assertNull(mealDetails(null))
    }
}
