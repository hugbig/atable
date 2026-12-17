package fr.atable.menus.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import fr.atable.menus.R
import fr.atable.menus.data.StoredMenu
import fr.atable.menus.domain.Slot
import fr.atable.menus.domain.SwitchTimes
import fr.atable.menus.ui.home.HomeScreen
import fr.atable.menus.ui.importing.ImportScreen
import fr.atable.menus.ui.importing.ImportState
import fr.atable.menus.ui.menus.MenusScreen
import fr.atable.menus.ui.recipe.MealDetailScreen
import fr.atable.menus.ui.shopping.ShoppingScreen
import fr.atable.menus.ui.week.WeekScreen
import java.time.LocalDate

enum class Tab(val label: Int, val icon: Int) {
    HOME(R.string.tab_home, R.drawable.ic_tab_home),
    WEEK(R.string.tab_week, R.drawable.ic_tab_week),
    MENUS(R.string.tab_menus, R.drawable.ic_tab_menus),
    SETTINGS(R.string.tab_settings, R.drawable.ic_tab_settings),
}

/**
 * The tabs, with at most one screen on top of them: an import in progress, a meal, the shopping
 * list or the personal photos.
 */
@Composable
fun AppNav(
    loaded: Boolean,
    stored: StoredMenu?,
    times: SwitchTimes,
    importState: ImportState,
    pendingTarget: LaunchTarget?,
    onTargetOpened: () -> Unit,
    checkedShopping: Set<String>,
    onToggleShopping: (key: String, checked: Boolean) -> Unit,
    onConfirmImport: (ImportState.Review) -> Unit,
    onCancelImport: () -> Unit,
    onPaste: () -> Unit,
    onPickFile: () -> Unit,
    onDeleteMenu: () -> Unit,
    settingsScreen: @Composable (Modifier) -> Unit,
    photoCount: Int,
    photosScreen: @Composable (modifier: Modifier, onBack: () -> Unit) -> Unit,
) {
    val menu = stored?.menu
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    // The meal on screen, as text so that it survives a rotation; see LaunchTarget.encode.
    var openMeal by rememberSaveable { mutableStateOf<String?>(null) }
    var shoppingOpen by rememberSaveable { mutableStateOf(false) }
    var photosOpen by rememberSaveable { mutableStateOf(false) }
    val openMealTarget: (LocalDate, Slot) -> Unit = { date, slot -> openMeal = LaunchTarget.MealDetail(date, slot).encode() }

    // Waits for the stored menu: a meal can only be found once it is read.
    LaunchedEffect(pendingTarget, loaded) {
        if (pendingTarget != null && loaded) {
            shoppingOpen = false
            photosOpen = false
            openMeal = null
            when (val target = resolveTarget(pendingTarget, menu)) {
                LaunchTarget.Menus -> tab = Tab.MENUS
                LaunchTarget.Home -> tab = Tab.HOME
                is LaunchTarget.MealDetail -> {
                    tab = Tab.HOME
                    openMeal = target.encode()
                }
            }
            onTargetOpened()
        }
    }

    val importing = importState != ImportState.Idle
    // A meal that the menu no longer has, after a new import or a deletion, is simply not shown.
    // Neither is a meal without a recipe: there would be nothing more to read than on the tabs.
    val shownMeal = (decodeTarget(openMeal)?.let { resolveTarget(it, menu) } as? LaunchTarget.MealDetail)
    val shoppingList = menu?.shoppingList.orEmpty()
    val showShopping = shoppingOpen && shoppingList.isNotEmpty()
    val overTabs = importing || shownMeal != null || showShopping || photosOpen

    BackHandler(enabled = importing) { onCancelImport() }
    BackHandler(enabled = !importing && shownMeal != null) { openMeal = null }
    BackHandler(enabled = !importing && shownMeal == null && showShopping) { shoppingOpen = false }
    BackHandler(enabled = !importing && shownMeal == null && !showShopping && photosOpen) { photosOpen = false }
    BackHandler(enabled = !overTabs && tab != Tab.HOME) { tab = Tab.HOME }
    Scaffold(
        bottomBar = {
            if (!overTabs) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                    Tab.entries.forEach { entry ->
                        NavigationBarItem(
                            selected = tab == entry,
                            onClick = { tab = entry },
                            icon = { Icon(painterResource(entry.icon), contentDescription = null) },
                            label = { Text(stringResource(entry.label)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when {
            importing -> ImportScreen(importState, onConfirmImport, onCancelImport, modifier)
            // Nothing rather than a false "no menu" while the stored menu is still being read.
            !loaded -> Unit
            shownMeal != null && menu != null -> {
                val meal = menu.day(shownMeal.date)?.meals?.get(shownMeal.slot)
                val recipe = menu.recipe(meal?.recipeId)
                if (meal != null && recipe != null) {
                    MealDetailScreen(meal, recipe, shownMeal.date, shownMeal.slot, onBack = { openMeal = null }, modifier)
                }
            }
            showShopping -> ShoppingScreen(shoppingList, checkedShopping, onToggleShopping, onBack = { shoppingOpen = false }, modifier)
            photosOpen -> photosScreen(modifier) { photosOpen = false }
            tab == Tab.HOME -> HomeScreen(menu, times, onOpenMenus = { tab = Tab.MENUS }, onOpenMeal = openMealTarget, modifier)
            tab == Tab.WEEK -> WeekScreen(menu, onOpenMeal = openMealTarget, onOpenMenus = { tab = Tab.MENUS }, modifier)
            tab == Tab.SETTINGS -> settingsScreen(modifier)
            else -> MenusScreen(
                stored,
                onPaste,
                onPickFile,
                onDeleteMenu,
                onOpenShopping = if (shoppingList.isNotEmpty()) ({ shoppingOpen = true }) else null,
                photoCount = photoCount,
                onOpenPhotos = { photosOpen = true },
                modifier,
            )
        }
    }
}
