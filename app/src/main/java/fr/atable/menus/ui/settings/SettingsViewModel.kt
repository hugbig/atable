package fr.atable.menus.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.atable.menus.data.SettingsStore
import fr.atable.menus.domain.Accent
import fr.atable.menus.domain.SwitchTimes
import fr.atable.menus.domain.WidgetFormat
import fr.atable.menus.domain.WidgetStyle
import fr.atable.menus.domain.contrastRatio
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalTime

enum class SettingsError { LUNCH_NOT_BEFORE_DINNER }

/** WCAG's minimum for normal text. */
private const val MIN_CONTRAST = 4.5

/** Below this opacity the wallpaper shows through, and the background colour says little. */
private const val MIN_JUDGED_ALPHA = 50

/** True when the dish name or the label would be hard to read on the widget's own background. */
fun lowContrast(style: WidgetStyle): Boolean =
    style.backgroundAlpha >= MIN_JUDGED_ALPHA &&
        (contrastRatio(style.text, style.background) < MIN_CONTRAST || contrastRatio(style.accent, style.background) < MIN_CONTRAST)

/** Changes the settings and has the widgets redrawn ([onChanged]) after every accepted change. */
class SettingsViewModel(
    private val settings: SettingsStore,
    private val onChanged: () -> Unit,
) : ViewModel() {
    private val _error = MutableStateFlow<SettingsError?>(null)
    val error: StateFlow<SettingsError?> = _error.asStateFlow()

    fun setLunch(time: LocalTime) = setTimes { it.copy(lunch = time) }

    fun setDinner(time: LocalTime) = setTimes { it.copy(dinner = time) }

    private fun setTimes(change: (SwitchTimes) -> SwitchTimes) {
        viewModelScope.launch {
            if (settings.setSwitchTimes(change(settings.switchTimes.first()))) {
                _error.value = null
                onChanged()
            } else {
                _error.value = SettingsError.LUNCH_NOT_BEFORE_DINNER
            }
        }
    }

    fun setAccent(accent: Accent) {
        viewModelScope.launch {
            settings.setAccent(accent)
            onChanged()
        }
    }

    fun setStyle(format: WidgetFormat, style: WidgetStyle) {
        viewModelScope.launch {
            settings.setStyle(format, style)
            onChanged()
        }
    }
}
