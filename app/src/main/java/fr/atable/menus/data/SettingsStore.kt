package fr.atable.menus.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import fr.atable.menus.domain.Accent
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

    /** The accent colour of the app, which the widgets follow until they are given their own. */
    val accent: Flow<Accent> = store.data.map(::accentOf)

    suspend fun setAccent(accent: Accent) {
        store.edit { it[APP_ACCENT] = accent.name }
    }

    fun style(format: WidgetFormat): Flow<WidgetStyle> = store.data.map { preferences ->
        val default = WidgetStyle.default(format, accentOf(preferences))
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
            // A colour left at its default is not stored, so that it goes on following the default.
            val default = WidgetStyle.default(format, accentOf(it))
            it.setUnlessDefault(keys.accent, style.accent, default.accent)
            it.setUnlessDefault(keys.background, style.background, default.background)
            it.setUnlessDefault(keys.text, style.text, default.text)
            it[keys.alpha] = style.backgroundAlpha.coerceIn(0, 100)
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

    private fun MutablePreferences.setUnlessDefault(key: Preferences.Key<Int>, value: Int, default: Int) {
        if (value == default) remove(key) else this[key] = value
    }

    private fun accentOf(preferences: Preferences): Accent =
        Accent.entries.firstOrNull { it.name == preferences[APP_ACCENT] } ?: Accent.RED

    internal class StyleKeys(format: WidgetFormat) {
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
        val APP_ACCENT = stringPreferencesKey("app_accent")

        fun timeOfMinutes(minutes: Int): LocalTime = LocalTime.ofSecondOfDay(minutes.coerceIn(0, 1439) * 60L)
    }
}

private val STYLE_VERSION = intPreferencesKey("widget_style_version")
private const val MOCHA_STYLE_VERSION = 2

/** What the widgets looked like before the Mocha theme: black, red and white. */
private const val OLD_ACCENT = 0xFFFF4545.toInt()
private const val OLD_BACKGROUND = 0xFF000000.toInt()
private const val OLD_TEXT = 0xFFFFFFFF.toInt()

/** True for settings written before the Mocha theme, which stored the default colours too. */
internal fun needsOldDefaultsDropped(preferences: Preferences): Boolean = preferences[STYLE_VERSION] != MOCHA_STYLE_VERSION

/**
 * Forgets the widget colours that are only the defaults of before the Mocha theme, so that those
 * widgets take the new defaults. A colour the user chose himself is kept.
 */
internal fun dropOldDefaults(preferences: Preferences): Preferences {
    val changed = preferences.toMutablePreferences()
    WidgetFormat.entries.forEach { format ->
        val keys = SettingsStore.StyleKeys(format)
        if (changed[keys.accent] == OLD_ACCENT) changed.remove(keys.accent)
        if (changed[keys.background] == OLD_BACKGROUND) changed.remove(keys.background)
        if (changed[keys.text] == OLD_TEXT) changed.remove(keys.text)
    }
    changed[STYLE_VERSION] = MOCHA_STYLE_VERSION
    return changed
}

/** Run once by the settings file when it is opened. */
val SETTINGS_MIGRATIONS: List<DataMigration<Preferences>> = listOf(
    object : DataMigration<Preferences> {
        override suspend fun shouldMigrate(currentData: Preferences) = needsOldDefaultsDropped(currentData)
        override suspend fun migrate(currentData: Preferences) = dropOldDefaults(currentData)
        override suspend fun cleanUp() = Unit
    },
)
