package fr.atable.menus.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import fr.atable.menus.domain.Accent
import fr.atable.menus.domain.Mocha

/** Catppuccin Mocha with the accent the user chose. The app is dark only, like the widgets. */
private fun colors(accent: Accent) = darkColorScheme(
    primary = Color(accent.argb),
    onPrimary = Color(Mocha.CRUST),
    secondary = Color(accent.argb),
    onSecondary = Color(Mocha.CRUST),
    background = Color(Mocha.BASE),
    onBackground = Color(Mocha.TEXT),
    surface = Color(Mocha.BASE),
    onSurface = Color(Mocha.TEXT),
    // Not the colour of the cards: Material would then give them the secondary text colour.
    surfaceVariant = Color(Mocha.SURFACE1),
    onSurfaceVariant = Color(Mocha.SUBTEXT0),
    // The tab bar, darker than the page, like the side bar of the editor this theme comes from.
    surfaceContainerLowest = Color(Mocha.MANTLE),
    surfaceContainerLow = Color(Mocha.SURFACE0),
    surfaceContainer = Color(Mocha.SURFACE0),
    surfaceContainerHigh = Color(Mocha.SURFACE0),
    surfaceContainerHighest = Color(Mocha.SURFACE1),
    secondaryContainer = Color(Mocha.SURFACE1),
    onSecondaryContainer = Color(accent.argb),
    outline = Color(Mocha.OVERLAY0),
    outlineVariant = Color(Mocha.SURFACE1),
    // Errors stay red whatever the accent.
    error = Color(Mocha.RED),
    onError = Color(Mocha.CRUST),
)

@Composable
fun ATableTheme(accent: Accent = Accent.RED, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors(accent), content = content)
}
