package fr.atable.menus.ui

import fr.atable.menus.domain.Menu
import fr.atable.menus.domain.Slot
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** Where a tap on a widget leads. */
sealed interface LaunchTarget {
    data object Home : LaunchTarget

    data object Menus : LaunchTarget

    data class MealDetail(val date: LocalDate, val slot: Slot) : LaunchTarget
}

/**
 * A meal has a screen of its own only for its recipe. A widget may also be tapped long after it
 * was drawn, when the menu has been replaced or deleted. A meal that is gone or has no recipe
 * leads to Home instead.
 */
fun resolveTarget(target: LaunchTarget, menu: Menu?): LaunchTarget = when (target) {
    is LaunchTarget.MealDetail -> {
        val meal = menu?.day(target.date)?.meals?.get(target.slot)
        if (menu?.recipe(meal?.recipeId) != null) target else LaunchTarget.Home
    }
    else -> target
}

private const val HOME = "home"
private const val MENUS = "menus"
private const val MEAL = "meal"
private const val ISO_DATE_LENGTH = 10

/** The target as one string, to travel in an intent. */
fun LaunchTarget.encode(): String = when (this) {
    LaunchTarget.Home -> HOME
    LaunchTarget.Menus -> MENUS
    is LaunchTarget.MealDetail -> "$MEAL:$date:${slot.name}"
}

/** Null for anything that [encode] would not have produced. */
fun decodeTarget(text: String?): LaunchTarget? {
    if (text == HOME) return LaunchTarget.Home
    if (text == MENUS) return LaunchTarget.Menus
    val parts = text?.split(':') ?: return null
    if (parts.size != 3 || parts[0] != MEAL || parts[1].length != ISO_DATE_LENGTH) return null
    val date = try {
        LocalDate.parse(parts[1])
    } catch (_: DateTimeParseException) {
        return null
    }
    val slot = Slot.entries.firstOrNull { it.name == parts[2] } ?: return null
    return LaunchTarget.MealDetail(date, slot)
}
