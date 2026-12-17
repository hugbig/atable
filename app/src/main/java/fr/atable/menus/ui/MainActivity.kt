package fr.atable.menus.ui

import android.content.ClipboardManager
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import fr.atable.menus.ATableApp
import androidx.compose.ui.Modifier
import fr.atable.menus.R
import fr.atable.menus.data.squareJpeg
import fr.atable.menus.domain.Menu
import fr.atable.menus.domain.Accent
import fr.atable.menus.domain.SwitchTimes
import fr.atable.menus.domain.WidgetFormat
import fr.atable.menus.domain.WidgetStyle
import fr.atable.menus.ui.importing.ImportViewModel
import fr.atable.menus.ui.photos.PhotosScreen
import fr.atable.menus.ui.settings.SettingsScreen
import fr.atable.menus.ui.settings.SettingsViewModel
import fr.atable.menus.ui.settings.previewContent
import fr.atable.menus.ui.theme.ATableTheme
import fr.atable.menus.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

/** File types offered by the file picker. Claude's menu.json may be announced under any of them. */
private val PICKABLE_TYPES = arrayOf("application/json", "text/*", "application/octet-stream")

class MainActivity : ComponentActivity() {
    private val app get() = application as ATableApp

    private val importViewModel: ImportViewModel by viewModels {
        viewModelFactory { initializer { ImportViewModel(app.repository) } }
    }

    private val settingsViewModel: SettingsViewModel by viewModels {
        viewModelFactory { initializer { SettingsViewModel(app.settings, onChanged = { WidgetUpdater.updateAll(app) }) } }
    }

    /** Where a tap on a widget asked to go; consumed by the navigation once the menu is loaded. */
    private var pendingTarget by mutableStateOf<LaunchTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Only for a fresh launch: after a rotation the same intent must not be imported again.
        if (savedInstanceState == null) handle(intent)
        setContent {
            val accent by app.settings.accent.collectAsStateWithLifecycle(Accent.RED)
            ATableTheme(accent) {
                val loaded by app.repository.loaded.collectAsStateWithLifecycle()
                val stored by app.repository.menu.collectAsStateWithLifecycle()
                val times by app.settings.switchTimes.collectAsStateWithLifecycle(SwitchTimes())
                val importState by importViewModel.state.collectAsStateWithLifecycle()
                val checked by app.settings.checkedShopping.collectAsStateWithLifecycle(emptySet())
                val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    if (uri != null) importFrom(uri)
                }
                // The dish waiting for the picture being picked; kept across the trip to the picker.
                var pickingFor by rememberSaveable { mutableStateOf<String?>(null) }
                val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                    val title = pickingFor
                    pickingFor = null
                    if (uri != null && title != null) savePhoto(title, uri)
                }
                val photoChanges by app.photos.changes.collectAsStateWithLifecycle()
                val photoCount = remember(photoChanges) { app.photos.count() }
                AppNav(
                    loaded = loaded,
                    stored = stored,
                    times = times,
                    importState = importState,
                    pendingTarget = pendingTarget,
                    onTargetOpened = { pendingTarget = null },
                    checkedShopping = checked,
                    onToggleShopping = { key, on -> app.scope.launch { app.settings.setChecked(key, on) } },
                    onConfirmImport = importViewModel::confirm,
                    onCancelImport = importViewModel::cancel,
                    onPaste = ::paste,
                    onPickFile = { picker.launch(PICKABLE_TYPES) },
                    onDeleteMenu = { app.scope.launch { app.repository.delete() } },
                    settingsScreen = { modifier -> Settings(stored?.menu, times, accent, modifier) },
                    photoCount = photoCount,
                    photosScreen = { modifier, onBack ->
                        PhotosScreen(
                            menu = stored?.menu,
                            photoCount = photoCount,
                            hasPhoto = { title -> photoChanges >= 0 && app.photos.photoFor(title) != null },
                            onPick = { title ->
                                pickingFor = title
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onRemove = { title -> changePhotos { app.photos.remove(title) } },
                            onRemoveAll = { changePhotos { app.photos.removeAll() } },
                            onBack = onBack,
                            modifier = modifier,
                        )
                    },
                )
            }
        }
    }

    @Composable
    private fun Settings(menu: Menu?, times: SwitchTimes, accent: Accent, modifier: Modifier) {
        val error by settingsViewModel.error.collectAsStateWithLifecycle()
        val styles = WidgetFormat.entries.associateWith { format ->
            app.settings.style(format).collectAsStateWithLifecycle(WidgetStyle.default(format, accent)).value
        }
        val now = rememberNow()
        SettingsScreen(
            times = times,
            error = error,
            accent = accent,
            onAccent = settingsViewModel::setAccent,
            styles = styles,
            preview = { format, style -> previewContent(this, menu, now, times, format, style) },
            onLunch = settingsViewModel::setLunch,
            onDinner = settingsViewModel::setDinner,
            onStyle = settingsViewModel::setStyle,
            modifier = modifier,
        )
    }

    /** Changes the photos off the main thread, then has the widgets redrawn. */
    private fun changePhotos(change: () -> Unit) {
        app.scope.launch {
            change()
            WidgetUpdater.updateAll(app)
        }
    }

    private fun savePhoto(title: String, uri: Uri) {
        app.scope.launch {
            val jpeg = if (uri.scheme == ContentResolver.SCHEME_CONTENT) squareJpeg(contentResolver, uri) else null
            val saved = jpeg != null && try {
                app.photos.save(title, jpeg)
                true
            } catch (_: IOException) {
                false
            }
            if (saved) {
                WidgetUpdater.updateAll(app)
            } else {
                withContext(Dispatchers.Main) { Toast.makeText(app, R.string.photo_failed, Toast.LENGTH_LONG).show() }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // The launcher may have delayed a refresh: opening the app always brings the widgets up to date.
        WidgetUpdater.updateAll(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    /** Starts an import when the app is opened from the share sheet or on a file, or follows a widget. */
    private fun handle(intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_SEND -> {
                val stream = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                if (stream != null) importFrom(stream) else importViewModel.receiveText(intent.getStringExtra(Intent.EXTRA_TEXT))
            }
            Intent.ACTION_VIEW -> intent.data?.let(::importFrom)
            ACTION_OPEN_TARGET -> pendingTarget = decodeTarget(intent.getStringExtra(EXTRA_TARGET))
        }
    }

    private fun importFrom(uri: Uri) {
        importViewModel.receiveStream {
            // Only content the sender handed over: a file:// link could point anywhere, including
            // into this app's own storage.
            if (uri.scheme == ContentResolver.SCHEME_CONTENT) contentResolver.openInputStream(uri) else null
        }
    }

    /**
     * Imports what was copied. Only the text itself is read here: a copied link to some content
     * goes through the same bounded, background reading as a shared file.
     */
    private fun paste() {
        val clip = getSystemService(ClipboardManager::class.java)?.primaryClip
        val item = if (clip != null && clip.itemCount > 0) clip.getItemAt(0) else null
        val uri = item?.uri
        if (item?.text == null && uri != null) importFrom(uri) else importViewModel.receiveText(item?.text?.toString())
    }

    companion object {
        const val ACTION_OPEN_TARGET = "fr.atable.menus.action.OPEN_TARGET"
        const val EXTRA_TARGET = "target"
    }
}
