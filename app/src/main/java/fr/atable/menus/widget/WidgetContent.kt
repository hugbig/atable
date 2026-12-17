package fr.atable.menus.widget

import androidx.annotation.DrawableRes
import fr.atable.menus.domain.Display
import fr.atable.menus.domain.MealDetails
import fr.atable.menus.domain.Menu
import fr.atable.menus.domain.RelativeLabel
import fr.atable.menus.domain.WidgetFormat
import fr.atable.menus.domain.WidgetStyle
import fr.atable.menus.domain.mealDetails
import fr.atable.menus.domain.relativeLabel
import fr.atable.menus.ui.LaunchTarget
import fr.atable.menus.ui.illustrationFor
import java.io.File
import java.time.LocalDate

/** The sentences a widget needs, in the user's language. */
interface WidgetTexts {
    fun label(label: RelativeLabel): String

    fun date(date: LocalDate): String

    fun details(details: MealDetails): String

    val noMenu: String
    val finished: String

    /** What to do when there is nothing to show; shorter on the small widget. */
    fun importPrompt(format: WidgetFormat): String
}

/** Everything one widget shows, and where a tap on it leads. */
data class WidgetContent(
    val label: String,
    val title: String,
    val dateLine: String?,
    val details: String?,
    @DrawableRes val imageRes: Int?,
    /** The user's own photo of the dish, shown instead of [imageRes] when it can be read. */
    val photo: File?,
    val target: LaunchTarget,
)

fun widgetContent(
    display: Display,
    menu: Menu?,
    today: LocalDate,
    format: WidgetFormat,
    style: WidgetStyle,
    texts: WidgetTexts,
    photoFor: (title: String) -> File? = { null },
): WidgetContent = when (display) {
    Display.NoMenu -> prompt(texts.noMenu, format, texts)
    Display.Finished -> prompt(texts.finished, format, texts)
    is Display.Showing -> WidgetContent(
        label = texts.label(relativeLabel(today, display.date, display.slot)),
        // Never cut here: the layout shrinks the text, then ends it with an ellipsis.
        title = display.meal.title,
        dateLine = texts.date(display.date),
        details = mealDetails(menu?.recipe(display.meal.recipeId))
            ?.takeIf { format == WidgetFormat.LARGE }
            ?.let(texts::details),
        imageRes = if (style.showImage) illustrationFor(display.meal.family, display.slot) else null,
        photo = if (style.showImage) photoFor(display.meal.title) else null,
        target = LaunchTarget.MealDetail(display.date, display.slot),
    )
}

private fun prompt(label: String, format: WidgetFormat, texts: WidgetTexts) = WidgetContent(
    label = label,
    title = texts.importPrompt(format),
    dateLine = null,
    details = null,
    imageRes = null,
    photo = null,
    target = LaunchTarget.Menus,
)
