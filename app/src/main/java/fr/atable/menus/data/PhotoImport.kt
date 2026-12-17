package fr.atable.menus.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.core.graphics.scale
import java.io.ByteArrayOutputStream
import java.io.IOException

/** Side of the stored photos, in pixels: enough for the largest widget, small enough to stay light. */
const val PHOTO_SIDE = 512

private const val JPEG_QUALITY = 85

/**
 * Reads the picture behind [uri] and returns it as a square JPEG of [PHOTO_SIDE] pixels, cropped
 * around its centre. Null when it cannot be read as a picture. The picture is decoded at a reduced
 * size from the start, so that a huge photo does not exhaust the memory.
 */
fun squareJpeg(resolver: ContentResolver, uri: Uri): ByteArray? {
    val decoded = try {
        decode(resolver, uri)
    } catch (_: IOException) {
        null
    } catch (_: RuntimeException) {
        // The source is another app, and a broken picture fails in many ways: all mean "not usable".
        null
    } ?: return null
    val side = minOf(decoded.width, decoded.height)
    if (side <= 0) return null
    val square = Bitmap.createBitmap(decoded, (decoded.width - side) / 2, (decoded.height - side) / 2, side, side)
    val scaled = if (side > PHOTO_SIDE) square.scale(PHOTO_SIDE, PHOTO_SIDE) else square
    return ByteArrayOutputStream().use { out ->
        if (scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) out.toByteArray() else null
    }
}

/** How much to shrink a [width] × [height] picture while decoding, keeping its short side over [PHOTO_SIDE]. */
internal fun sampleSize(width: Int, height: Int): Int {
    var sample = 1
    while (minOf(width, height) / (sample * 2) >= PHOTO_SIDE) sample *= 2
    return sample
}

/** Follows the orientation recorded by the camera. */
private fun decode(resolver: ContentResolver, uri: Uri): Bitmap =
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.setTargetSampleSize(sampleSize(info.size.width, info.size.height))
    }
