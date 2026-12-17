package fr.atable.menus

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import fr.atable.menus.data.MenuRepository
import fr.atable.menus.data.MenuStore
import fr.atable.menus.data.PhotoStore
import fr.atable.menus.data.SETTINGS_MIGRATIONS
import fr.atable.menus.data.SettingsStore
import fr.atable.menus.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    produceMigrations = { SETTINGS_MIGRATIONS },
)

/** Holds the few objects shared by the screens and the widgets. */
class ATableApp : Application() {
    /** For work that must outlive a screen, such as loading the menu at startup. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val settings: SettingsStore by lazy { SettingsStore(settingsDataStore) }

    val repository: MenuRepository by lazy {
        MenuRepository(MenuStore(filesDir), onChanged = ::onMenuChanged)
    }

    /** The user's own photos of dishes. They outlive the menus. */
    val photos: PhotoStore by lazy { PhotoStore(File(filesDir, "photos")) }

    private fun onMenuChanged() {
        // The ticks belonged to the shopping list of the previous menu.
        scope.launch { settings.clearChecked() }
        WidgetUpdater.updateAll(this)
    }

    override fun onCreate() {
        super.onCreate()
        scope.launch { repository.load() }
    }
}
