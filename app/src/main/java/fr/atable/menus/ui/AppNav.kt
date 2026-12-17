package fr.atable.menus.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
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
import fr.atable.menus.domain.SwitchTimes
import fr.atable.menus.ui.home.HomeScreen
import fr.atable.menus.ui.importing.ImportScreen
import fr.atable.menus.ui.importing.ImportState
import fr.atable.menus.ui.menus.MenusScreen

enum class Tab(val label: Int, val icon: Int) {
    HOME(R.string.tab_home, R.drawable.ic_tab_home),
    MENUS(R.string.tab_menus, R.drawable.ic_tab_menus),
}

/** The tabs, or the import screen on top of them while an import is in progress. */
@Composable
fun AppNav(
    loaded: Boolean,
    stored: StoredMenu?,
    times: SwitchTimes,
    importState: ImportState,
    pendingTarget: LaunchTarget?,
    onTargetOpened: () -> Unit,
    onConfirmImport: (ImportState.Review) -> Unit,
    onCancelImport: () -> Unit,
    onPaste: () -> Unit,
    onPickFile: () -> Unit,
    onDeleteMenu: () -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    val importing = importState != ImportState.Idle
    // Waits for the stored menu: a meal can only be found once it is read.
    LaunchedEffect(pendingTarget, loaded) {
        if (pendingTarget != null && loaded) {
            tab = when (resolveTarget(pendingTarget, stored?.menu)) {
                LaunchTarget.Menus -> Tab.MENUS
                // The meal screen comes with the recipes; until then a meal opens Home.
                LaunchTarget.Home, is LaunchTarget.MealDetail -> Tab.HOME
            }
            onTargetOpened()
        }
    }
    BackHandler(enabled = importing) { onCancelImport() }
    BackHandler(enabled = !importing && tab != Tab.HOME) { tab = Tab.HOME }
    Scaffold(
        bottomBar = {
            if (!importing) {
                NavigationBar {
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
            tab == Tab.HOME -> HomeScreen(stored?.menu, times, onOpenMenus = { tab = Tab.MENUS }, modifier)
            else -> MenusScreen(stored, onPaste, onPickFile, onDeleteMenu, modifier)
        }
    }
}
