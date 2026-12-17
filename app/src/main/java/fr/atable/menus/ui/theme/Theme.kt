package fr.atable.menus.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Accent = Color(0xFFFF4545)
val Surface = Color(0xFF141416)
val SurfaceHigh = Color(0xFF202024)
val TextSecondary = Color(0xFFB7B7BD)
val Border = Color(0xFF292929)

/** AMOLED black with a red accent. The app is dark only, like the widgets. */
private val Colors = darkColorScheme(
    primary = Accent,
    onPrimary = Color.Black,
    secondary = Accent,
    onSecondary = Color.Black,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color.Black,
    onSurface = Color.White,
    surfaceVariant = SurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = Surface,
    surfaceContainerLow = Surface,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHigh,
    secondaryContainer = SurfaceHigh,
    onSecondaryContainer = Accent,
    outline = Color(0xFF55555B),
    outlineVariant = Border,
    error = Accent,
    onError = Color.Black,
)

@Composable
fun ATableTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, content = content)
}
