package fr.atable.menus.ui.menus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.atable.menus.R
import fr.atable.menus.data.StoredMenu
import fr.atable.menus.ui.locale
import fr.atable.menus.ui.periodText
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun MenusScreen(
    stored: StoredMenu?,
    onPaste: () -> Unit,
    onPickFile: () -> Unit,
    onDelete: () -> Unit,
    /** Null when the active menu has no shopping list. */
    onOpenShopping: (() -> Unit)?,
    photoCount: Int,
    onOpenPhotos: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Section(stringResource(R.string.menus_active_title)) {
            if (stored == null) {
                Text(stringResource(R.string.menus_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                stored.menu.title?.let { Text(it, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
                Text(periodText(stored.menu.periodStart, stored.menu.periodEnd, context.locale))
                val importedOn = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
                    .withLocale(context.locale)
                    .format(stored.importedAt.atZone(ZoneId.systemDefault()))
                Text(stringResource(R.string.menus_imported_on, importedOn), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (onOpenShopping != null) {
                    OutlinedButton(onClick = onOpenShopping, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.shopping_title))
                    }
                }
                TextButton(onClick = { confirmDelete = true }) { Text(stringResource(R.string.action_delete_menu)) }
            }
        }
        // Photos outlive the menus: reachable with a menu to add some, or without one to remove them.
        if (stored != null || photoCount > 0) {
            Section(stringResource(R.string.photos_title)) {
                Text(pluralStringResource(R.plurals.photos_count, photoCount, photoCount), color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = onOpenPhotos, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_manage_photos)) }
            }
        }
        Section(stringResource(R.string.menus_import_title)) {
            Text(stringResource(R.string.menus_share_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onPaste, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_paste)) }
            OutlinedButton(onClick = onPickFile, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_pick_file)) }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_body)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            content()
        }
    }
}
