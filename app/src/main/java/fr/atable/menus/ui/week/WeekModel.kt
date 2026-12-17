package fr.atable.menus.ui.week

import fr.atable.menus.domain.Meal
import fr.atable.menus.domain.Menu
import fr.atable.menus.domain.Slot
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** One meal slot of a day. [meal] is null when nothing is planned. */
data class SlotRow(val slot: Slot, val meal: Meal?, val hasRecipe: Boolean)

/** Every day from the start to the end of the menu, including those the file says nothing about. */
fun weekDays(menu: Menu): List<LocalDate> =
    (0..ChronoUnit.DAYS.between(menu.periodStart, menu.periodEnd)).map { menu.periodStart.plusDays(it) }

/** Always three rows: morning, noon and evening. */
fun dayRows(menu: Menu, date: LocalDate): List<SlotRow> {
    val meals = menu.day(date)?.meals.orEmpty()
    return Slot.entries.map { slot ->
        val meal = meals[slot]
        SlotRow(slot, meal, hasRecipe = menu.recipe(meal?.recipeId) != null)
    }
}

/** The day the week opens on: today when the menu covers it, otherwise its first day. */
fun defaultDay(menu: Menu, today: LocalDate): LocalDate =
    if (today in menu.periodStart..menu.periodEnd) today else menu.periodStart

/** Identifies a ticked shopping item. The length prefix keeps two categories from ever colliding. */
fun shoppingKey(category: String, item: String): String = "${category.length}:$category:$item"
