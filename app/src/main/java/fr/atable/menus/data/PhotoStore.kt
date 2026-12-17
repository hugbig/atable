package fr.atable.menus.data

import fr.atable.menus.domain.normalizeTitle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

private const val EXTENSION = ".jpg"
private const val NAME_LENGTH = 32

/**
 * The user's own photos of dishes, one per dish name (see [normalizeTitle]), kept from one menu to
 * the next. They never leave [dir], which is inside the app's private storage.
 */
class PhotoStore(private val dir: File) {
    private val _changes = MutableStateFlow(0)

    /** Goes up at every change, so that screens showing photos know when to look again. */
    val changes: StateFlow<Int> = _changes.asStateFlow()

    fun photoFor(title: String): File? = fileFor(title)?.takeIf { it.isFile }

    /** Writes the photo in one go: a reader never sees half a file. A title without a name is ignored. */
    @Synchronized
    @Throws(IOException::class)
    fun save(title: String, jpeg: ByteArray) {
        val target = fileFor(title) ?: return
        dir.mkdirs()
        val temp = File(dir, target.name + ".tmp")
        try {
            temp.writeBytes(jpeg)
            Files.move(temp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            temp.delete()
        }
        _changes.value++
    }

    @Synchronized
    fun remove(title: String) {
        fileFor(title)?.delete()
        _changes.value++
    }

    fun count(): Int = photos().size

    @Synchronized
    fun removeAll() {
        photos().forEach { it.delete() }
        _changes.value++
    }

    private fun photos(): List<File> = dir.listFiles { file -> file.name.endsWith(EXTENSION) }.orEmpty().toList()

    /**
     * The file name is a digest of the dish name, never the name itself: whatever a menu calls a
     * dish, the file stays inside [dir] and has a short, plain name.
     */
    private fun fileFor(title: String): File? {
        val name = normalizeTitle(title)
        if (name.isEmpty()) return null
        val digest = MessageDigest.getInstance("SHA-256").digest(name.toByteArray(Charsets.UTF_8))
        return File(dir, digest.joinToString("") { "%02x".format(it) }.take(NAME_LENGTH) + EXTENSION)
    }
}
