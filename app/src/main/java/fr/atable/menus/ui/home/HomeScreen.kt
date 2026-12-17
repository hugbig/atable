package fr.atable.menus.ui.home

import androidx.compose.foundation.Image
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import fr.atable.menus.R
import fr.atable.menus.domain.Display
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
import fr.atable.menus.ui.slotText
import kotlinx.coroutines.delay
import java.time.LocalDateTime

private const val CLOCK_REFRESH_MILLIS = 15_000L

/** The phone's local time, refreshed while the screen is visible. */
@Composable
private fun rememberNow(): LocalDateTime {
    val owner = LocalLifecycleOwner.current
    val now by produceState(LocalDateTime.now(), owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                value = LocalDateTime.now()
                delay(CLOCK_REFRESH_MILLIS)
            }
        }
    }
    return now
}

@Composable
fun HomeScreen(menu: Menu?, times: SwitchTimes, onOpenMenus: () -> Unit, modifier: Modifier = Modifier) {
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
                val details = mealDetails(menu?.recipe(display.meal.recipeId))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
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
                    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp).semantics(mergeDescendants = true) {}) {
                        Text(context.slotText(slot), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(72.dp))
                        val meal = todayMenu?.meals?.get(slot)
                        Text(
                            meal?.title ?: stringResource(R.string.nothing_planned),
                            color = if (meal == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        )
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
