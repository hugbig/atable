package fr.atable.menus.ui.importing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.atable.menus.data.ImportError
import fr.atable.menus.data.ImportWarning
import fr.atable.menus.data.MenuRepository
import fr.atable.menus.data.ParseResult
import fr.atable.menus.data.parseMenu
import fr.atable.menus.data.readBounded
import fr.atable.menus.domain.Menu
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream

/** Why an import stopped. */
sealed interface ImportFailure {
    /** The content was read but is not an acceptable menu. */
    data class Invalid(val error: ImportError) : ImportFailure

    /** There was nothing to read: empty clipboard, empty share. */
    data object Empty : ImportFailure

    /** The shared or picked file could not be opened or read. */
    data object Unreadable : ImportFailure

    /** The menu was fine but could not be written to the phone. */
    data object SaveFailed : ImportFailure
}

sealed interface ImportState {
    data object Idle : ImportState

    /** A content is being read, or the confirmed menu is being saved: nothing to tap but Cancel. */
    data object Reading : ImportState

    /** A valid menu waiting for the user's go-ahead. The active menu is still the previous one. */
    data class Review(val menu: Menu, val warnings: List<ImportWarning>) : ImportState
    data class Error(val failure: ImportFailure) : ImportState
}

/**
 * Takes a menu from the share sheet, the clipboard or the file picker to the review screen, and
 * replaces the active menu only when the user confirms.
 */
class ImportViewModel(
    private val repository: MenuRepository,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _state = MutableStateFlow<ImportState>(ImportState.Idle)
    val state: StateFlow<ImportState> = _state.asStateFlow()

    fun receiveText(text: String?) {
        if (text.isNullOrBlank()) {
            _state.value = ImportState.Error(ImportFailure.Empty)
            return
        }
        read { text }
    }

    /** [open] is called off the main thread and may throw or return null: the source is untrusted. */
    fun receiveStream(open: () -> InputStream?) {
        read {
            val stream = open() ?: throw IOException("The content cannot be opened")
            stream.use { readBounded(it) }
        }
    }

    /**
     * Counts the imports started, confirmed and cancelled. A blocking read or write cannot be
     * interrupted, so it publishes its result only if no other import or Cancel happened meanwhile.
     */
    private var generation = 0

    /** [content] returns the text to parse, or null when it is over the size limit. */
    private fun read(content: () -> String?) {
        val mine = ++generation
        _state.value = ImportState.Reading
        viewModelScope.launch {
            val result = withContext(io) { parse(content) }
            if (mine == generation) _state.value = result
        }
    }

    private fun parse(content: () -> String?): ImportState {
        val text = try {
            content()
        } catch (_: IOException) {
            return ImportState.Error(ImportFailure.Unreadable)
        } catch (_: RuntimeException) {
            // The source is another app: whatever goes wrong on its side is an unreadable file here.
            return ImportState.Error(ImportFailure.Unreadable)
        } ?: return ImportState.Error(ImportFailure.Invalid(ImportError.TooLarge))
        return when (val result = parseMenu(text)) {
            is ParseResult.Success -> ImportState.Review(result.menu, result.warnings)
            is ParseResult.Failure -> ImportState.Error(ImportFailure.Invalid(result.error))
        }
    }

    /** Saves the menu of [shown], and only if it is still the one waiting: never a menu the user did not see. */
    fun confirm(shown: ImportState.Review) {
        val review = _state.value as? ImportState.Review ?: return
        if (review !== shown) return
        val mine = ++generation
        // Leaving the review first: a second tap finds nothing to confirm.
        _state.value = ImportState.Reading
        viewModelScope.launch {
            val result = withContext(io) {
                try {
                    repository.replace(review.menu)
                    ImportState.Idle
                } catch (_: IOException) {
                    ImportState.Error(ImportFailure.SaveFailed)
                }
            }
            if (mine == generation) _state.value = result
        }
    }

    fun cancel() {
        generation++
        _state.value = ImportState.Idle
    }
}
