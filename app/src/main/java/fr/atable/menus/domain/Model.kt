package fr.atable.menus.domain

import java.time.LocalDate

/** The three meal slots of a day, in the order they are eaten. */
enum class Slot { BREAKFAST, LUNCH, DINNER }

data class Meal(val title: String, val family: String?, val recipeId: String?)

/** One day of the menu. A slot with nothing planned is absent from [meals]. */
data class DayMenu(val date: LocalDate, val meals: Map<Slot, Meal>)

/** A titled (or untitled) list of lines: an ingredient group, a step, a tip box. */
data class ItemGroup(val title: String?, val items: List<String>)

data class Recipe(
    val id: String,
    val title: String,
    val servings: Int?,
    val prepMinutes: Int?,
    val ingredients: List<ItemGroup>,
    val steps: List<ItemGroup>,
    val notes: List<ItemGroup>,
)

data class ShoppingCategory(val category: String, val items: List<String>)

data class Menu(
    val title: String?,
    val periodStart: LocalDate,
    val periodEnd: LocalDate,
    /** Sorted by date. Holds only the days present in the file. */
    val days: List<DayMenu>,
    val recipes: List<Recipe>,
    val shoppingList: List<ShoppingCategory>,
) {
    fun recipe(id: String?): Recipe? = recipes.firstOrNull { it.id == id }

    fun day(date: LocalDate): DayMenu? = days.firstOrNull { it.date == date }
}
