package fr.atable.menus.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.atable.menus.R
import fr.atable.menus.domain.Display
import fr.atable.menus.ui.RecipeMark
import fr.atable.menus.domain.Menu
import fr.atable.menus.domain.Slot
import fr.atable.menus.domain.SwitchTimes
import fr.atable.menus.domain.currentMeal
import fr.atable.menus.domain.mealDetails
import fr.atable.menus.domain.relativeLabel
import fr.atable.menus.ui.dateText
import fr.atable.menus.ui.detailsText
import fr.atable.menus.ui.illustrationFor
import fr.atable.menus.ui.labelText
import fr.atable.menus.ui.locale
import fr.atable.menus.ui.periodText
import fr.atable.menus.ui.rememberNow
import fr.atable.menus.ui.slotText
import java.time.LocalDate

@Composable
fun HomeScreen(
    menu: Menu?,
    times: SwitchTimes,
    onOpenMenus: () -> Unit,
    onOpenMeal: (LocalDate, Slot) -> Unit,
    modifier: Modifier = Modifier,
) {
    val now = rememberNow()
    val context = LocalContext.current
    val today = now.toLocalDate()
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text(
                dateText(today, context.locale),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            if (menu != null) {
                Text(
                    listOfNotNull(menu.title, periodText(menu.periodStart, menu.periodEnd, context.locale)).joinToString(" · "),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        when (val display = currentMeal(menu, now, times)) {
            Display.NoMenu -> Message(R.string.home_no_menu_title, R.string.home_no_menu_body, onOpenMenus)
            Display.Finished -> Message(R.string.home_finished_title, R.string.home_finished_body, onOpenMenus)
            is Display.Showing -> {
                val recipe = menu?.recipe(display.meal.recipeId)
                val details = mealDetails(recipe)
                Card(
                    onClick = { onOpenMeal(display.date, display.slot) },
                    // Only a recipe is worth a screen of its own.
                    enabled = recipe != null,
                    // Same look whether or not it can be opened.
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        disabledContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                ) {
                    Image(
                        painterResource(illustrationFor(display.meal.family, display.slot)),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(140.dp),
                    )
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            context.labelText(relativeLabel(today, display.date, display.slot)),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(display.meal.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        val secondary = listOfNotNull(
                            dateText(display.date, context.locale).takeIf { display.date != today },
                            details?.let { context.detailsText(it) },
                        ).joinToString(" · ")
                        if (secondary.isNotEmpty()) Text(secondary, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (recipe != null) RecipeMark(Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
        val todayMenu = menu?.day(today)
        if (menu != null && today in menu.periodStart..menu.periodEnd) {
            Column {
                Text(
                    stringResource(R.string.home_today),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 4.dp).semantics { heading() },
                )
                Slot.entries.forEachIndexed { index, slot ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val meal = todayMenu?.meals?.get(slot)
                    val hasRecipe = menu.recipe(meal?.recipeId) != null
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable(enabled = hasRecipe) { onOpenMeal(today, slot) }
                            .padding(vertical = 12.dp)
                            .semantics(mergeDescendants = true) {},
                    ) {
                        Text(context.slotText(slot), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(72.dp))
                        Column {
                            Text(
                                meal?.title ?: stringResource(R.string.nothing_planned),
                                color = if (meal == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            )
                            if (hasRecipe) RecipeMark()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Message(title: Int, body: Int, onOpenMenus: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(body), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = onOpenMenus) { Text(stringResource(R.string.action_open_menus)) }
        }
    }
}
