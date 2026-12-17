package fr.atable.menus.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import fr.atable.menus.R
import fr.atable.menus.domain.Display
import fr.atable.menus.domain.Meal
import fr.atable.menus.domain.Menu
import fr.atable.menus.domain.Slot
import fr.atable.menus.domain.SwitchTimes
import fr.atable.menus.domain.WidgetFormat
import fr.atable.menus.domain.currentMeal
import fr.atable.menus.widget.ResourceWidgetTexts
import fr.atable.menus.widget.widgetContent
import java.time.LocalDateTime
import fr.atable.menus.domain.WidgetStyle
import fr.atable.menus.widget.WidgetContent

private const val PERCENT = 100f
private const val SECONDARY_ALPHA = 0.7f
private const val SMALL_IMAGE_ALPHA = 0.35f

/** Stands in for a wallpaper, so that the opacity of the background can be judged. */
private val Wallpaper = Brush.linearGradient(listOf(Color(0xFF2B5876), Color(0xFF4E4376), Color(0xFFB06AB3)))

/** What the widget will look like with [style]. Drawn by the app; the real widget follows the same layout. */
@Composable
fun WidgetPreview(format: WidgetFormat, content: WidgetContent, style: WidgetStyle, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Wallpaper)
            .padding(16.dp)
            // Decoration: what it shows is said by the controls below.
            .clearAndSetSemantics {},
    ) {
        val background = Color(style.background).copy(alpha = style.backgroundAlpha / PERCENT)
        val text = Color(style.text)
        val frame = when (format) {
            WidgetFormat.LARGE -> Modifier.fillMaxWidth().height(132.dp)
            WidgetFormat.SMALL -> Modifier.width(148.dp).aspectRatio(1f)
        }
        Box(frame.clip(RoundedCornerShape(22.dp)).background(background)) {
            if (format == WidgetFormat.SMALL && content.imageRes != null) {
                Image(
                    painterResource(content.imageRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = SMALL_IMAGE_ALPHA,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Row(Modifier.fillMaxSize().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    Text(content.label, color = Color(style.accent), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        Text(
                            content.title,
                            color = text,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (format == WidgetFormat.LARGE) 20.sp else 17.sp,
                            lineHeight = if (format == WidgetFormat.LARGE) 24.sp else 20.sp,
                            maxLines = if (format == WidgetFormat.LARGE) 3 else 4,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    content.dateLine?.let { Text(it, color = text.copy(alpha = SECONDARY_ALPHA), fontSize = 12.sp, maxLines = 1) }
                    content.details?.let { Text(it, color = text.copy(alpha = SECONDARY_ALPHA), fontSize = 12.sp, maxLines = 1) }
                }
                if (format == WidgetFormat.LARGE && content.imageRes != null) {
                    Image(
                        painterResource(content.imageRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.width(104.dp).fillMaxHeight().clip(RoundedCornerShape(14.dp)),
                    )
                }
            }
        }
    }
}

/**
 * What the preview shows: the meal of the moment when there is one, otherwise a sample dish, so
 * that colours can be chosen before the first menu is imported.
 */
fun previewContent(
    context: Context,
    menu: Menu?,
    now: LocalDateTime,
    times: SwitchTimes,
    format: WidgetFormat,
    style: WidgetStyle,
): WidgetContent {
    val display = currentMeal(menu, now, times).takeIf { it is Display.Showing }
        ?: Display.Showing(now.toLocalDate(), Slot.DINNER, Meal(context.getString(R.string.preview_sample_title), null, null))
    return widgetContent(display, menu, now.toLocalDate(), format, style, ResourceWidgetTexts(context))
}
