package fr.atable.menus.ui.recipe

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.atable.menus.R
import fr.atable.menus.domain.ItemGroup
import fr.atable.menus.domain.Meal
import fr.atable.menus.domain.Recipe
import fr.atable.menus.domain.Slot
import fr.atable.menus.domain.mealDetails
import fr.atable.menus.domain.relativeLabel
import fr.atable.menus.ui.CheckLine
import fr.atable.menus.ui.ScreenHeader
import fr.atable.menus.ui.dateText
import fr.atable.menus.ui.detailsText
import fr.atable.menus.ui.labelText
import fr.atable.menus.ui.locale
import fr.atable.menus.ui.rememberNow
import java.time.LocalDate

private val SIDE = Modifier.padding(horizontal = 20.dp)

/** One meal and its recipe. */
@Composable
fun MealDetailScreen(meal: Meal, recipe: Recipe, date: LocalDate, slot: Slot, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val today = rememberNow().toLocalDate()
    KeepScreenOn()
    // Ticks help while cooking and are forgotten when the screen is left.
    val ticked = remember(recipe) { mutableStateMapOf<Pair<Int, Int>, Boolean>() }
    LazyColumn(modifier = modifier.fillMaxSize()) {
        item { ScreenHeader(context.labelText(relativeLabel(today, date, slot)), onBack) }
        item {
            Column(SIDE.padding(bottom = 8.dp)) {
                Text(meal.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                val secondary = listOfNotNull(
                    dateText(date, context.locale),
                    mealDetails(recipe)?.let { context.detailsText(it) },
                ).joinToString(" · ")
                Text(secondary, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (recipe.ingredients.isNotEmpty()) item { SectionTitle(stringResource(R.string.recipe_ingredients)) }
        recipe.ingredients.forEachIndexed { groupIndex, group ->
            group.title?.let { title -> item { GroupTitle(title) } }
            itemsIndexed(group.items) { itemIndex, text ->
                val key = groupIndex to itemIndex
                CheckLine(text, ticked[key] == true, { ticked[key] = it })
            }
        }
        if (recipe.steps.isNotEmpty()) item { SectionTitle(stringResource(R.string.recipe_steps)) }
        itemsIndexed(recipe.steps) { index, step -> Step(index + 1, step) }
        if (recipe.notes.isNotEmpty()) item { SectionTitle(stringResource(R.string.recipe_notes)) }
        itemsIndexed(recipe.notes) { _, note -> Note(note) }
        item { Column(Modifier.padding(bottom = 24.dp)) {} }
    }
}

/** Cooking means reading with busy hands: the screen must not switch off in the middle of a step. */
@Composable
private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = SIDE.padding(top = 24.dp, bottom = 4.dp).semantics { heading() },
    )
}

@Composable
private fun GroupTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = SIDE.padding(top = 12.dp).semantics { heading() },
    )
}

@Composable
private fun Step(number: Int, step: ItemGroup) {
    Column(SIDE.padding(vertical = 8.dp)) {
        Text(
            step.title?.let { stringResource(R.string.recipe_step_titled, number, it) } ?: stringResource(R.string.recipe_step, number),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        step.items.forEach { Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp)) }
    }
}

@Composable
private fun Note(note: ItemGroup) {
    Column(SIDE.padding(vertical = 8.dp)) {
        note.title?.let { Text(it, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        note.items.forEach { Text(it, modifier = Modifier.padding(top = 4.dp)) }
    }
}
