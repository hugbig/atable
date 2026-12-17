package fr.atable.menus.data

import fr.atable.menus.domain.Menu
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import java.time.Instant

/**
 * The active menu as the rest of the app sees it: an observable value backed by [MenuStore].
 * [onChanged] runs after every replacement or deletion, so that widgets can refresh.
 * Its methods touch the disk: call them off the main thread.
 */
class MenuRepository(
    private val store: MenuStore,
    private val clock: () -> Instant = Instant::now,
    private val onChanged: () -> Unit = {},
) {
    private val _menu = MutableStateFlow<StoredMenu?>(null)
    val menu: StateFlow<StoredMenu?> = _menu.asStateFlow()

    private val _loaded = MutableStateFlow(false)

    /** False until the first [load] has finished: lets screens show nothing instead of "no menu". */
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    @Synchronized
    fun load() {
        _menu.value = store.load()
        _loaded.value = true
    }

    /** Makes [menu] the active one. Throws, and changes nothing, when it cannot be saved. */
    @Synchronized
    @Throws(IOException::class)
    fun replace(menu: Menu) {
        val importedAt = clock()
        store.save(menu, importedAt)
        _menu.value = StoredMenu(menu, importedAt)
        _loaded.value = true
        onChanged()
    }

    @Synchronized
    fun delete() {
        store.delete()
        _menu.value = null
        _loaded.value = true
        onChanged()
    }
}
