package fr.atable.menus.domain

import java.time.DayOfWeek
import java.time.LocalDate

/*
 * The domain describes what to say; the UI turns it into words in the user's language.
 */

enum class RelativeDay { TODAY, TOMORROW, LATER }

/** "Tonight", "Tomorrow morning" or "Monday evening", before translation. */
data class RelativeLabel(val day: RelativeDay, val slot: Slot, val weekday: DayOfWeek)

fun relativeLabel(today: LocalDate, date: LocalDate, slot: Slot): RelativeLabel {
    val day = when (date) {
        today -> RelativeDay.TODAY
        today.plusDays(1) -> RelativeDay.TOMORROW
        else -> RelativeDay.LATER
    }
    return RelativeLabel(day, slot, date.dayOfWeek)
}

data class MealDuration(val hours: Int, val minutes: Int)

fun mealDuration(totalMinutes: Int) = MealDuration(totalMinutes / 60, totalMinutes % 60)

/** What is known about a recipe's time and servings. */
data class MealDetails(val duration: MealDuration?, val servings: Int?)

/** Null when the meal has no recipe or the recipe says nothing about time and servings. */
fun mealDetails(recipe: Recipe?): MealDetails? {
    if (recipe == null || (recipe.prepMinutes == null && recipe.servings == null)) return null
    return MealDetails(recipe.prepMinutes?.let(::mealDuration), recipe.servings)
}
