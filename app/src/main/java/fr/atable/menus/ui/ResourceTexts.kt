package fr.atable.menus.ui

import android.content.Context
import fr.atable.menus.R
import fr.atable.menus.data.ImportError
import fr.atable.menus.data.ImportWarning
import fr.atable.menus.domain.MealDetails
import fr.atable.menus.domain.RelativeDay
import fr.atable.menus.domain.RelativeLabel
import fr.atable.menus.domain.Slot
import fr.atable.menus.ui.importing.ImportFailure
import java.util.Locale

/*
 * Sentences built from translated resources. The domain says what to say; this file says it in
 * the language of the given context.
 */

val Context.locale: Locale get() = resources.configuration.locales[0]

/** "Tonight", "Tomorrow morning", "Monday evening". */
fun Context.labelText(label: RelativeLabel): String {
    val resource = when (label.day) {
        RelativeDay.TODAY -> when (label.slot) {
            Slot.BREAKFAST -> R.string.label_today_breakfast
            Slot.LUNCH -> R.string.label_today_lunch
            Slot.DINNER -> R.string.label_today_dinner
        }
        RelativeDay.TOMORROW -> when (label.slot) {
            Slot.BREAKFAST -> R.string.label_tomorrow_breakfast
            Slot.LUNCH -> R.string.label_tomorrow_lunch
            Slot.DINNER -> R.string.label_tomorrow_dinner
        }
        RelativeDay.LATER -> when (label.slot) {
            Slot.BREAKFAST -> R.string.label_later_breakfast
            Slot.LUNCH -> R.string.label_later_lunch
            Slot.DINNER -> R.string.label_later_dinner
        }
    }
    return getString(resource, weekdayText(label.weekday, locale))
}

fun Context.slotText(slot: Slot): String = getString(
    when (slot) {
        Slot.BREAKFAST -> R.string.slot_breakfast
        Slot.LUNCH -> R.string.slot_lunch
        Slot.DINNER -> R.string.slot_dinner
    },
)

/** "20 min, serves 3", or only the part that is known. */
fun Context.detailsText(details: MealDetails): String = listOfNotNull(
    details.duration?.let(::durationText),
    details.servings?.let { getString(R.string.details_servings, it) },
).joinToString(", ")

fun Context.failureText(failure: ImportFailure): String = when (failure) {
    ImportFailure.Empty -> getString(R.string.error_empty)
    ImportFailure.Unreadable -> getString(R.string.error_unreadable)
    ImportFailure.SaveFailed -> getString(R.string.error_save_failed)
    is ImportFailure.Invalid -> when (val error = failure.error) {
        ImportError.NotAMenu -> getString(R.string.error_not_a_menu)
        ImportError.TooLarge -> getString(R.string.error_too_large)
        is ImportError.UnsupportedVersion -> getString(R.string.error_unsupported_version)
        ImportError.MissingPeriod -> getString(R.string.error_missing_period)
        ImportError.ReversedPeriod -> getString(R.string.error_reversed_period)
        ImportError.PeriodTooLong -> getString(R.string.error_period_too_long)
        // The value comes from the file: cut it so that a hostile one cannot flood the screen.
        is ImportError.InvalidDate -> getString(R.string.error_invalid_date, error.value.take(40))
        is ImportError.DuplicateDay -> getString(R.string.error_duplicate_day, dateText(error.date, locale))
        is ImportError.DayOutsidePeriod -> getString(R.string.error_day_outside, dateText(error.date, locale))
        ImportError.NoDays -> getString(R.string.error_no_days)
    }
}

fun Context.warningText(warning: ImportWarning): String = when (warning) {
    is ImportWarning.MissingDay -> getString(R.string.warning_missing_day, dateText(warning.date, locale))
    is ImportWarning.MealWithoutTitle ->
        getString(R.string.warning_meal_without_title, dateText(warning.date, locale), slotText(warning.slot))
    is ImportWarning.UnknownRecipe ->
        getString(R.string.warning_unknown_recipe, dateText(warning.date, locale), slotText(warning.slot), warning.recipeId.take(40))
}
