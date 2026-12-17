package fr.atable.menus.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZonedDateTime

/** What the home screen and the widgets have to show. */
sealed interface Display {
    data object NoMenu : Display

    /** There is a menu, but no planned meal is left in it. */
    data object Finished : Display

    data class Showing(val date: LocalDate, val slot: Slot, val meal: Meal) : Display
}

fun slotAt(time: LocalTime, times: SwitchTimes): Slot = when {
    time < times.lunch -> Slot.BREAKFAST
    time < times.dinner -> Slot.LUNCH
    else -> Slot.DINNER
}

/**
 * The meal of the moment: the meal of the current slot, or the next planned one when that slot is
 * empty. [now] is the local time of the phone. Past meals are never shown again.
 */
fun currentMeal(menu: Menu?, now: LocalDateTime, times: SwitchTimes): Display {
    if (menu == null) return Display.NoMenu
    val today = now.toLocalDate()
    val currentSlot = slotAt(now.toLocalTime(), times)
    for (day in menu.days) {
        if (day.date < today) continue
        for (slot in Slot.entries) {
            if (day.date == today && slot < currentSlot) continue
            val meal = day.meals[slot] ?: continue
            return Display.Showing(day.date, slot, meal)
        }
    }
    return Display.Finished
}

/** The first moment strictly after [now] at which the meal on display can change. */
fun nextSwitch(now: ZonedDateTime, times: SwitchTimes): ZonedDateTime {
    val today = now.toLocalDate()
    return sequenceOf(
        today.atTime(times.lunch),
        today.atTime(times.dinner),
        today.plusDays(1).atStartOfDay(),
    )
        // A local time that does not exist on a clock-change day is moved forward by java.time.
        .map { ZonedDateTime.of(it, now.zone) }
        .first { it.isAfter(now) }
}
