package fr.atable.menus.ui.photos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.atable.menus.R
import fr.atable.menus.domain.Meal
import fr.atable.menus.domain.Menu
import fr.atable.menus.domain.Slot
import fr.atable.menus.domain.normalizeTitle
import fr.atable.menus.ui.MealImage
import fr.atable.menus.ui.ScreenHeader

/** One dish of the menu, as listed on the photos screen. */
data class Dish(val meal: Meal, val slot: Slot)

/** The dishes of [menu] that can carry a photo, each once, in the order of the week. */
fun dishes(menu: Menu?): List<Dish> = menu?.days.orEmpty()
    .flatMap { day -> Slot.entries.mapNotNull { slot -> day.meals[slot]?.let { Dish(it, slot) } } }
    .filter { normalizeTitle(it.meal.title).isNotEmpty() }
    .distinctBy { normalizeTitle(it.meal.title) }

/**
 * Where the user gives a dish a photo of their own, shown instead of the illustration in the app
 * and on the widgets, and kept for the next menus that have the same dish.
 */
@Composable
fun PhotosScreen(
    menu: Menu?,
    photoCount: Int,
    hasPhoto: (title: String) -> Boolean,
    onPick: (title: String) -> Unit,
    onRemove: (title: String) -> Unit,
    onRemoveAll: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmRemoveAll by rememberSaveable { mutableStateOf(false) }
    LazyColumn(modifier = modifier.fillMaxSize()) {
        item { ScreenHeader(stringResource(R.string.photos_title), onBack) }
        item {
            Text(
                stringResource(R.string.photos_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
        items(dishes(menu)) { dish ->
            val title = dish.meal.title
            val present = hasPhoto(title)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                MealImage(title, dish.meal.family, dish.slot, Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)))
                Column(Modifier.weight(1f)) {
                    Text(title)
                    Row {
                        TextButton(onClick = { onPick(title) }) {
                            Text(stringResource(if (present) R.string.action_change_photo else R.string.action_add_photo))
                        }
                        if (present) TextButton(onClick = { onRemove(title) }) { Text(stringResource(R.string.action_remove_photo)) }
                    }
                }
            }
        }
        if (photoCount > 0) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                    Text(
                        pluralStringResource(R.plurals.photos_count, photoCount, photoCount),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = { confirmRemoveAll = true }) { Text(stringResource(R.string.action_remove_all_photos)) }
                }
            }
        }
    }
    if (confirmRemoveAll) {
        AlertDialog(
            onDismissRequest = { confirmRemoveAll = false },
            title = { Text(stringResource(R.string.photos_remove_all_title)) },
            text = { Text(stringResource(R.string.photos_remove_all_body)) },
            confirmButton = {
                TextButton(onClick = { confirmRemoveAll = false; onRemoveAll() }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmRemoveAll = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}
