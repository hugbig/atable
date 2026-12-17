package fr.atable.menus.ui

import fr.atable.menus.domain.MealDuration
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/*
 * Text that depends on the language only through its locale. Sentences that need translated
 * resources are in ResourceTexts.kt.
 */

private fun String.capitalised(locale: Locale) = replaceFirstChar { it.titlecase(locale) }

/** "Samedi 19 déc." or "Saturday 19 Dec". */
fun dateText(date: LocalDate, locale: Locale): String =
    DateTimeFormatter.ofPattern("EEEE d MMM", locale).format(date).capitalised(locale)

/** "Sam. 19" or "Sat 19", for the day picker of the week. */
fun shortDayText(date: LocalDate, locale: Locale): String =
    DateTimeFormatter.ofPattern("EEE d", locale).format(date).capitalised(locale)

/** "17 – 23 déc. 2026", repeating the month and the year only when they differ. */
fun periodText(start: LocalDate, end: LocalDate, locale: Locale): String {
    val full = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
    val first = when {
        start.year != end.year -> full.format(start)
        start.month != end.month -> DateTimeFormatter.ofPattern("d MMM", locale).format(start)
        else -> start.dayOfMonth.toString()
    }
    return "$first – ${full.format(end)}"
}

fun weekdayText(day: DayOfWeek, locale: Locale): String =
    day.getDisplayName(TextStyle.FULL, locale).capitalised(locale)

/** "20 min", "1 h", "1 h 30": short enough for a widget and read the same in French and English. */
fun durationText(duration: MealDuration): String = when {
    duration.hours == 0 -> "${duration.minutes} min"
    duration.minutes == 0 -> "${duration.hours} h"
    else -> "%d h %02d".format(Locale.ROOT, duration.hours, duration.minutes)
}
