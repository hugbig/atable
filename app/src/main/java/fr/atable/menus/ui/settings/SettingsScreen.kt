package fr.atable.menus.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.atable.menus.R
import fr.atable.menus.domain.SwitchTimes
import fr.atable.menus.domain.WidgetFormat
import fr.atable.menus.domain.WidgetStyle
import fr.atable.menus.domain.Accent
import fr.atable.menus.domain.Mocha
import fr.atable.menus.domain.parseHexColor
import fr.atable.menus.ui.locale
import fr.atable.menus.widget.WidgetContent
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.roundToInt

private const val BLACK = 0xFF000000.toInt()
private const val WHITE = 0xFFFFFFFF.toInt()

/**
 * The Mocha colours that work on a phone's home screen, with pure black for AMOLED screens.
 * No green: the owner does not want any.
 */
private val PALETTE = listOf(
    Mocha.RED, Mocha.PEACH, Mocha.YELLOW, Mocha.BLUE, Mocha.MAUVE, Mocha.TEXT, WHITE, Mocha.SURFACE0, Mocha.BASE, Mocha.CRUST, BLACK,
)

private const val OPACITY_STEPS = 19
private const val RGB_MASK = 0xFFFFFF

private fun hexText(color: Int) = "#%06X".format(Locale.ROOT, color and RGB_MASK)

@Composable
fun SettingsScreen(
    times: SwitchTimes,
    error: SettingsError?,
    accent: Accent,
    onAccent: (Accent) -> Unit,
    styles: Map<WidgetFormat, WidgetStyle>,
    /** What each widget shows right now, or a sample when there is no menu. */
    preview: (WidgetFormat, WidgetStyle) -> WidgetContent,
    onLunch: (LocalTime) -> Unit,
    onDinner: (LocalTime) -> Unit,
    onStyle: (WidgetFormat, WidgetStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(R.string.tab_settings),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        Section(stringResource(R.string.settings_times_title)) {
            Text(stringResource(R.string.settings_times_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
            TimeRow(R.string.settings_lunch, times.lunch, onLunch)
            TimeRow(R.string.settings_dinner, times.dinner, onDinner)
            if (error == SettingsError.LUNCH_NOT_BEFORE_DINNER) {
                Text(stringResource(R.string.settings_error_order), color = MaterialTheme.colorScheme.error)
            }
        }
        Section(stringResource(R.string.settings_appearance_title)) {
            AccentRow(accent, onAccent)
        }
        Section(stringResource(R.string.settings_widgets_title)) {
            var format by rememberSaveable { mutableStateOf(WidgetFormat.LARGE) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WidgetFormat.entries.forEach { entry ->
                    FilterChip(
                        selected = format == entry,
                        onClick = { format = entry },
                        label = { Text(stringResource(if (entry == WidgetFormat.LARGE) R.string.format_large else R.string.format_small)) },
                    )
                }
            }
            val style = styles[format] ?: WidgetStyle.default(format, accent)
            StyleEditor(format, style, preview) { onStyle(format, it) }
        }
    }
}

@Composable
private fun StyleEditor(
    format: WidgetFormat,
    style: WidgetStyle,
    preview: (WidgetFormat, WidgetStyle) -> WidgetContent,
    onStyle: (WidgetStyle) -> Unit,
) {
    // The slider moves the preview at once and saves when the finger is lifted.
    var alpha by remember(format, style.backgroundAlpha) { mutableFloatStateOf(style.backgroundAlpha.toFloat()) }
    val shown = style.copy(backgroundAlpha = alpha.roundToInt())
    WidgetPreview(format, preview(format, shown), shown)
    if (lowContrast(shown)) Text(stringResource(R.string.settings_low_contrast), color = MaterialTheme.colorScheme.error)

    ColorRow(R.string.color_accent, format, style.accent) { onStyle(style.copy(accent = it)) }
    ColorRow(R.string.color_background, format, style.background) { onStyle(style.copy(background = it)) }
    ColorRow(R.string.color_text, format, style.text) { onStyle(style.copy(text = it)) }

    val opacity = stringResource(R.string.settings_opacity, alpha.roundToInt())
    Text(opacity)
    Slider(
        value = alpha,
        onValueChange = { alpha = it },
        onValueChangeFinished = { onStyle(style.copy(backgroundAlpha = alpha.roundToInt())) },
        valueRange = 0f..100f,
        steps = OPACITY_STEPS,
        modifier = Modifier.semantics { contentDescription = opacity },
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = style.showImage, role = Role.Switch) { onStyle(style.copy(showImage = it)) },
    ) {
        Text(stringResource(R.string.settings_show_image), modifier = Modifier.weight(1f))
        Switch(checked = style.showImage, onCheckedChange = null)
    }
}

private fun accentName(accent: Accent) = when (accent) {
    Accent.RED -> R.string.accent_red
    Accent.MAUVE -> R.string.accent_mauve
    Accent.PEACH -> R.string.accent_peach
}

/** The accent of the whole app. A widget follows it until it is given a colour of its own. */
@Composable
private fun AccentRow(accent: Accent, onAccent: (Accent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.color_accent), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.settings_accent_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Accent.entries.forEach { entry ->
                FilterChip(
                    selected = entry == accent,
                    onClick = { onAccent(entry) },
                    label = { Text(stringResource(accentName(entry))) },
                    leadingIcon = { Box(Modifier.size(16.dp).clip(CircleShape).background(Color(entry.argb))) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorRow(label: Int, format: WidgetFormat, color: Int, onColor: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(label), style = MaterialTheme.typography.titleSmall)
        FlowRow(modifier = Modifier.fillMaxWidth()) {
            PALETTE.forEach { swatch ->
                val selected = swatch == color
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .selectable(selected = selected, role = Role.RadioButton) { onColor(swatch) }
                        .semantics { contentDescription = hexText(swatch) },
                ) {
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(swatch))
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                shape = CircleShape,
                            ),
                    )
                }
            }
        }
        // Typed freely; applied as soon as it reads as a colour, left alone otherwise.
        var typed by remember(format, color) { mutableStateOf(hexText(color)) }
        OutlinedTextField(
            value = typed,
            onValueChange = { text ->
                typed = text.take(HEX_FIELD_LENGTH)
                parseHexColor(typed)?.let { if (it != color) onColor(it) }
            },
            label = { Text(stringResource(R.string.settings_hex_label)) },
            isError = parseHexColor(typed) == null,
            supportingText = { if (parseHexColor(typed) == null) Text(stringResource(R.string.settings_hex_error)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private const val HEX_FIELD_LENGTH = 9

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeRow(label: Int, time: LocalTime, onTime: (LocalTime) -> Unit) {
    val context = LocalContext.current
    var picking by rememberSaveable { mutableStateOf(false) }
    val text = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(context.locale).format(time)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(label, text), modifier = Modifier.weight(1f))
        TextButton(onClick = { picking = true }) { Text(stringResource(R.string.action_change)) }
    }
    if (picking) {
        val state = rememberTimePickerState(initialHour = time.hour, initialMinute = time.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { picking = false },
            text = { TimePicker(state) },
            confirmButton = {
                TextButton(onClick = { picking = false; onTime(LocalTime.of(state.hour, state.minute)) }) {
                    Text(stringResource(R.string.action_ok))
                }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            content()
        }
    }
}
