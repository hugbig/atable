package fr.atable.menus.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.view.View
import android.widget.RemoteViews
import fr.atable.menus.R
import fr.atable.menus.domain.MealDetails
import fr.atable.menus.domain.RelativeLabel
import fr.atable.menus.domain.WidgetFormat
import fr.atable.menus.domain.WidgetStyle
import fr.atable.menus.ui.LaunchTarget
import fr.atable.menus.ui.MainActivity
import fr.atable.menus.ui.dateText
import fr.atable.menus.ui.detailsText
import fr.atable.menus.ui.encode
import fr.atable.menus.ui.labelText
import fr.atable.menus.ui.locale
import java.time.LocalDate

private const val OPAQUE = 255
private const val PERCENT = 100

/** Opacity of the secondary lines, so that the dish name stands out. */
private const val SECONDARY_TEXT_ALPHA = 0xB3

/** Opacity of the image when it lies under the text of the small widget. */
private const val SMALL_IMAGE_ALPHA = 89

/** The widget sentences, from the translated resources of [context]. */
class ResourceWidgetTexts(private val context: Context) : WidgetTexts {
    override fun label(label: RelativeLabel) = context.labelText(label)

    override fun date(date: LocalDate) = dateText(date, context.locale)

    override fun details(details: MealDetails) = context.detailsText(details)

    override val noMenu: String get() = context.getString(R.string.widget_no_menu)
    override val finished: String get() = context.getString(R.string.widget_finished)

    override fun importPrompt(format: WidgetFormat) = context.getString(
        when (format) {
            WidgetFormat.LARGE -> R.string.widget_import_large
            WidgetFormat.SMALL -> R.string.widget_import_small
        },
    )
}

/** Builds the views of one widget. */
fun renderWidget(context: Context, format: WidgetFormat, content: WidgetContent, style: WidgetStyle): RemoteViews {
    val layout = when (format) {
        WidgetFormat.LARGE -> R.layout.widget_large
        WidgetFormat.SMALL -> R.layout.widget_small
    }
    return RemoteViews(context.packageName, layout).apply {
        // The background is an image, not a view background: its opacity can then change without
        // fading the text or the picture.
        setInt(android.R.id.background, "setColorFilter", style.background)
        setInt(android.R.id.background, "setImageAlpha", style.backgroundAlpha.coerceIn(0, PERCENT) * OPAQUE / PERCENT)

        val secondary = (style.text and 0x00FFFFFF) or (SECONDARY_TEXT_ALPHA shl 24)
        setTextViewText(R.id.widget_label, content.label)
        setTextColor(R.id.widget_label, style.accent)
        setTextViewText(R.id.widget_title, content.title)
        setTextColor(R.id.widget_title, style.text)
        setOptionalText(R.id.widget_date, content.dateLine, secondary)
        if (format == WidgetFormat.LARGE) setOptionalText(R.id.widget_details, content.details, secondary)

        // A photo that cannot be read any more falls back on the illustration.
        val photo = content.photo?.let { BitmapFactory.decodeFile(it.path) }
        if (photo == null && content.imageRes == null) {
            setViewVisibility(R.id.widget_image, View.GONE)
        } else {
            setViewVisibility(R.id.widget_image, View.VISIBLE)
            if (photo != null) setImageViewBitmap(R.id.widget_image, photo) else setImageViewResource(R.id.widget_image, content.imageRes ?: 0)
            setInt(R.id.widget_image, "setImageAlpha", if (format == WidgetFormat.SMALL) SMALL_IMAGE_ALPHA else OPAQUE)
        }
        setOnClickPendingIntent(R.id.widget_root, openApp(context, format, content.target))
    }
}

private fun RemoteViews.setOptionalText(id: Int, text: String?, color: Int) {
    setViewVisibility(id, if (text == null) View.GONE else View.VISIBLE)
    setTextViewText(id, text.orEmpty())
    setTextColor(id, color)
}

private fun openApp(context: Context, format: WidgetFormat, target: LaunchTarget): PendingIntent {
    val intent = Intent(context, MainActivity::class.java)
        .setAction(MainActivity.ACTION_OPEN_TARGET)
        .putExtra(MainActivity.EXTRA_TARGET, target.encode())
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    // One request code per format: both widgets keep their own target.
    return PendingIntent.getActivity(
        context,
        format.ordinal,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}
