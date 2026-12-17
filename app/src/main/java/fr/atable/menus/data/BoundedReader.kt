package fr.atable.menus.data

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * Reads [input] as UTF-8 text, giving up as soon as it holds more than [max] bytes.
 * Returns null when it is too large. The stream is untrusted and may never end.
 */
@Throws(IOException::class)
fun readBounded(input: InputStream, max: Int = MAX_IMPORT_BYTES): String? {
    val collected = ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    while (true) {
        val read = input.read(buffer)
        if (read < 0) break
        collected.write(buffer, 0, read)
        if (collected.size() > max) return null
    }
    return collected.toString(Charsets.UTF_8.name())
}
