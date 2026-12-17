package fr.atable.menus.ui

import android.content.ClipboardManager
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import fr.atable.menus.ATableApp
import fr.atable.menus.domain.SwitchTimes
import fr.atable.menus.ui.importing.ImportViewModel
import fr.atable.menus.ui.theme.ATableTheme
import kotlinx.coroutines.launch

/** File types offered by the file picker. Claude's menu.json may be announced under any of them. */
private val PICKABLE_TYPES = arrayOf("application/json", "text/*", "application/octet-stream")

class MainActivity : ComponentActivity() {
    private val app get() = application as ATableApp

    private val importViewModel: ImportViewModel by viewModels {
        viewModelFactory { initializer { ImportViewModel(app.repository) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Only for a fresh launch: after a rotation the same intent must not be imported again.
        if (savedInstanceState == null) handle(intent)
        setContent {
            ATableTheme {
                val loaded by app.repository.loaded.collectAsStateWithLifecycle()
                val stored by app.repository.menu.collectAsStateWithLifecycle()
                val times by app.settings.switchTimes.collectAsStateWithLifecycle(SwitchTimes())
                val importState by importViewModel.state.collectAsStateWithLifecycle()
                val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    if (uri != null) importFrom(uri)
                }
                AppNav(
                    loaded = loaded,
                    stored = stored,
                    times = times,
                    importState = importState,
                    onConfirmImport = importViewModel::confirm,
                    onCancelImport = importViewModel::cancel,
                    onPaste = ::paste,
                    onPickFile = { picker.launch(PICKABLE_TYPES) },
                    onDeleteMenu = { app.scope.launch { app.repository.delete() } },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    /** Starts an import when the app is opened from the share sheet or on a file. */
    private fun handle(intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_SEND -> {
                val stream = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                if (stream != null) importFrom(stream) else importViewModel.receiveText(intent.getStringExtra(Intent.EXTRA_TEXT))
            }
            Intent.ACTION_VIEW -> intent.data?.let(::importFrom)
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
}
