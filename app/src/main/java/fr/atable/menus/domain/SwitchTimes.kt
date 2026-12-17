package fr.atable.menus.domain

import java.time.LocalTime

/**
 * When the meal on display changes during the day. Breakfast always starts at midnight, so every
 * moment of a day belongs to a slot of that same day.
 */
data class SwitchTimes(
    val lunch: LocalTime = LocalTime.of(11, 0),
    val dinner: LocalTime = LocalTime.of(18, 0),
) {
    val isValid: Boolean get() = lunch > LocalTime.MIDNIGHT && lunch < dinner
}
