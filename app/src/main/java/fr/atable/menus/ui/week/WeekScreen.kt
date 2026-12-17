package fr.atable.menus.ui.week

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.atable.menus.R
import fr.atable.menus.domain.Menu
import fr.atable.menus.domain.Slot
import fr.atable.menus.ui.RecipeMark
import fr.atable.menus.ui.dateText
import fr.atable.menus.ui.locale
import fr.atable.menus.ui.periodText
import fr.atable.menus.ui.rememberNow
import fr.atable.menus.ui.shortDayText
import fr.atable.menus.ui.slotText
import java.time.LocalDate

/** The whole menu, one day at a time. */
@Composable
fun WeekScreen(menu: Menu?, onOpenMeal: (LocalDate, Slot) -> Unit, onOpenMenus: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val today = rememberNow().toLocalDate()
    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
        Text(
            stringResource(R.string.tab_week),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() },
        )
        if (menu == null) {
            Text(
                stringResource(R.string.week_no_menu),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clickable(onClick = onOpenMenus).padding(horizontal = 20.dp, vertical = 16.dp),
            )
            return@Column
        }
        Text(
            listOfNotNull(menu.title, periodText(menu.periodStart, menu.periodEnd, context.locale)).joinToString(" · "),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        val days = weekDays(menu)
        // Kept as text: a date survives a rotation, and a new menu simply falls back to its default day.
        var chosen by rememberSaveable { mutableStateOf<String?>(null) }
        val selected = days.firstOrNull { it.toString() == chosen } ?: defaultDay(menu, today)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            days.forEach { day ->
                FilterChip(
                    selected = day == selected,
                    onClick = { chosen = day.toString() },
                    label = { Text(shortDayText(day, context.locale)) },
                )
            }
        }
        Text(
            dateText(selected, context.locale),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() },
        )
        dayRows(menu, selected).forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 20.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(enabled = row.hasRecipe) { onOpenMeal(selected, row.slot) }
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .semantics(mergeDescendants = true) {},
            ) {
                Text(context.slotText(row.slot), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(72.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        row.meal?.title ?: stringResource(R.string.nothing_planned),
                        color = if (row.meal == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    )
                    if (row.hasRecipe) RecipeMark()
                }
            }
        }
    }
}
