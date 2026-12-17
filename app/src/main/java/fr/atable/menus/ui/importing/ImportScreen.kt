package fr.atable.menus.ui.importing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.atable.menus.R
import fr.atable.menus.domain.Slot
import fr.atable.menus.ui.dateText
import fr.atable.menus.ui.failureText
import fr.atable.menus.ui.locale
import fr.atable.menus.ui.periodText
import fr.atable.menus.ui.slotText
import fr.atable.menus.ui.warningText

/** Longest list of empty slots or warnings shown in full; a real menu has a handful. */
private const val MAX_LINES = 12

/** Shown instead of the tabs while an import is being read, reviewed or has failed. */
@Composable
fun ImportScreen(state: ImportState, onConfirm: (ImportState.Review) -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when (state) {
            ImportState.Idle -> Unit
            ImportState.Reading -> {
                Title(R.string.review_reading)
                CircularProgressIndicator()
            }
            is ImportState.Error -> {
                Title(R.string.error_title)
                Text(LocalContext.current.failureText(state.failure))
                Button(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_close)) }
            }
            is ImportState.Review -> Review(state, onConfirm, onCancel)
        }
    }
}

@Composable
private fun Title(text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun Review(state: ImportState.Review, onConfirm: (ImportState.Review) -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    val menu = state.menu
    Title(R.string.review_title)
    Block {
        menu.title?.let { Text(it, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        Text(periodText(menu.periodStart, menu.periodEnd, context.locale), fontWeight = FontWeight.SemiBold)
        val meals = menu.days.sumOf { it.meals.size }
        Secondary(pluralStringResource(R.plurals.review_days, menu.days.size, menu.days.size))
        Secondary(pluralStringResource(R.plurals.review_meals, meals, meals))
        Secondary(pluralStringResource(R.plurals.review_recipes, menu.recipes.size, menu.recipes.size))
        Secondary(stringResource(if (menu.shoppingList.isEmpty()) R.string.review_shopping_no else R.string.review_shopping_yes))
    }
    val emptySlots = menu.days.flatMap { day -> Slot.entries.filter { it !in day.meals }.map { day.date to it } }
    if (emptySlots.isNotEmpty()) {
        Block {
            Secondary(stringResource(R.string.review_empty_title))
            emptySlots.take(MAX_LINES).forEach { (date, slot) ->
                Text(stringResource(R.string.review_empty_slot, dateText(date, context.locale), context.slotText(slot)))
            }
            if (emptySlots.size > MAX_LINES) Secondary("+ ${emptySlots.size - MAX_LINES}")
        }
    }
    if (state.warnings.isNotEmpty()) {
        Block {
            Secondary(stringResource(R.string.review_warnings_title))
            state.warnings.take(MAX_LINES).forEach { Text(context.warningText(it)) }
            if (state.warnings.size > MAX_LINES) Secondary("+ ${state.warnings.size - MAX_LINES}")
        }
    }
    Button(onClick = { onConfirm(state) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_use_menu)) }
    OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_cancel)) }
    Secondary(stringResource(R.string.review_keep_note))
}

@Composable
private fun Block(content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { content() }
    }
}

@Composable
private fun Secondary(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
