package fr.atable.menus.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import fr.atable.menus.domain.SwitchTimes
import fr.atable.menus.domain.WidgetFormat
import fr.atable.menus.domain.WidgetStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalTime

/** User settings: when meals change, how each widget format looks, which shopping items are ticked. */
class SettingsStore(private val store: DataStore<Preferences>) {

    val switchTimes: Flow<SwitchTimes> = store.data.map { preferences ->
        val stored = SwitchTimes(
            lunch = preferences[LUNCH_MINUTES]?.let(::timeOfMinutes) ?: SwitchTimes().lunch,
            dinner = preferences[DINNER_MINUTES]?.let(::timeOfMinutes) ?: SwitchTimes().dinner,
        )
        if (stored.isValid) stored else SwitchTimes()
    }

    /** Returns false, and changes nothing, when [times] are not in order. */
    suspend fun setSwitchTimes(times: SwitchTimes): Boolean {
        if (!times.isValid) return false
        store.edit {
            it[LUNCH_MINUTES] = times.lunch.toSecondOfDay() / 60
            it[DINNER_MINUTES] = times.dinner.toSecondOfDay() / 60
        }
        return true
    }

    fun style(format: WidgetFormat): Flow<WidgetStyle> = store.data.map { preferences ->
        val default = WidgetStyle.default(format)
        val keys = StyleKeys(format)
        WidgetStyle(
            accent = preferences[keys.accent] ?: default.accent,
            background = preferences[keys.background] ?: default.background,
            backgroundAlpha = (preferences[keys.alpha] ?: default.backgroundAlpha).coerceIn(0, 100),
            text = preferences[keys.text] ?: default.text,
            showImage = preferences[keys.showImage] ?: default.showImage,
        )
    }

    suspend fun setStyle(format: WidgetFormat, style: WidgetStyle) {
        val keys = StyleKeys(format)
        store.edit {
            it[keys.accent] = style.accent
            it[keys.background] = style.background
            it[keys.alpha] = style.backgroundAlpha.coerceIn(0, 100)
            it[keys.text] = style.text
            it[keys.showImage] = style.showImage
        }
    }

    val checkedShopping: Flow<Set<String>> = store.data.map { it[CHECKED_SHOPPING].orEmpty() }

    suspend fun setChecked(key: String, checked: Boolean) {
        store.edit {
            val current = it[CHECKED_SHOPPING].orEmpty()
            it[CHECKED_SHOPPING] = if (checked) current + key else current - key
        }
    }

    suspend fun clearChecked() {
        store.edit { it.remove(CHECKED_SHOPPING) }
    }

    private class StyleKeys(format: WidgetFormat) {
        private val prefix = "widget_${format.name.lowercase()}_"
        val accent = intPreferencesKey(prefix + "accent")
        val background = intPreferencesKey(prefix + "background")
        val alpha = intPreferencesKey(prefix + "background_alpha")
        val text = intPreferencesKey(prefix + "text")
        val showImage = booleanPreferencesKey(prefix + "show_image")
    }

    private companion object {
        val LUNCH_MINUTES = intPreferencesKey("switch_lunch_minutes")
        val DINNER_MINUTES = intPreferencesKey("switch_dinner_minutes")
        val CHECKED_SHOPPING = stringSetPreferencesKey("shopping_checked")

        fun timeOfMinutes(minutes: Int): LocalTime = LocalTime.ofSecondOfDay(minutes.coerceIn(0, 1439) * 60L)
    }
}
