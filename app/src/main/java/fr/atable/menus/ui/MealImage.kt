package fr.atable.menus.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.DefaultAlpha
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import fr.atable.menus.ATableApp
import fr.atable.menus.domain.Slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** The user's photo of the dish called [title] when there is one, otherwise its illustration. */
@Composable
fun MealImage(title: String, family: String?, slot: Slot, modifier: Modifier = Modifier, alpha: Float = DefaultAlpha) {
    val photos = (LocalContext.current.applicationContext as ATableApp).photos
    // Looked up again whenever a photo is added or removed.
    val changes by photos.changes.collectAsState()
    val photo by produceState<File?>(null, title, changes) { value = withContext(Dispatchers.IO) { photos.photoFor(title) } }
    PhotoOrIllustration(photo, illustrationFor(family, slot), modifier, alpha, changes)
}

/** [photo] when it can be read, otherwise the drawable [fallback]. */
@Composable
fun PhotoOrIllustration(photo: File?, fallback: Int, modifier: Modifier = Modifier, alpha: Float = DefaultAlpha, version: Int = 0) {
    val bitmap by produceState<ImageBitmap?>(null, photo, version) {
        value = withContext(Dispatchers.IO) { photo?.let { BitmapFactory.decodeFile(it.path) }?.asImageBitmap() }
    }
    val shown = bitmap
    if (shown != null) {
        Image(shown, contentDescription = null, contentScale = ContentScale.Crop, alpha = alpha, modifier = modifier)
    } else {
        // A drawing is shown whole; only a photo is cropped to fill its frame.
        Image(painterResource(fallback), contentDescription = null, contentScale = ContentScale.Fit, alpha = alpha, modifier = modifier)
    }
}
