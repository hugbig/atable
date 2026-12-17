package fr.atable.menus.ui.shopping

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.atable.menus.R
import fr.atable.menus.domain.ShoppingCategory
import fr.atable.menus.ui.CheckLine
import fr.atable.menus.ui.ScreenHeader
import fr.atable.menus.ui.week.shoppingKey

/** The shopping list of the active menu. Ticks are kept until the next menu. */
@Composable
fun ShoppingScreen(
    list: List<ShoppingCategory>,
    checked: Set<String>,
    onToggle: (key: String, checked: Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.fillMaxSize()) {
        item { ScreenHeader(stringResource(R.string.shopping_title), onBack) }
        list.forEach { category ->
            item {
                Text(
                    category.category,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp).semantics { heading() },
                )
            }
            items(category.items) { item ->
                val key = shoppingKey(category.category, item)
                CheckLine(item, key in checked, { onToggle(key, it) })
            }
        }
        item { Column(Modifier.padding(bottom = 24.dp)) {} }
    }
}
