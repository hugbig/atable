package fr.atable.menus.data

import fr.atable.menus.domain.Menu
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Instant

data class StoredMenu(val menu: Menu, val importedAt: Instant)

/**
 * The single active menu, kept as one JSON file in [dir] (the app's private storage).
 * Not thread-safe: callers serialise their writes.
 */
class MenuStore(private val dir: File) {
    private val file = File(dir, FILE_NAME)

    /** The active menu, or null when there is none or the file cannot be read as a menu. */
    fun load(): StoredMenu? {
        if (!file.isFile || file.length() > MAX_FILE_BYTES) return null
        return try {
            val text = file.readText()
            // The same checks as an import: a damaged file must not crash the app at startup. The
            // file is our own bare JSON, so it is not searched for the fences of a chat message.
            val root = Json.parseToJsonElement(text.takeUnless(::isNestedTooDeep) ?: return null).jsonObject
            val importedAt = Instant.parse(root.getValue(KEY_IMPORTED_AT).jsonPrimitive.content)
            val parsed = parseMenuJson(root.getValue(KEY_MENU).jsonObject.toString()) as? ParseResult.Success ?: return null
            StoredMenu(parsed.menu, importedAt)
        } catch (_: Exception) {
            null
        }
    }

    /** Replaces the active menu. The previous one stays untouched if this throws. */
    @Throws(IOException::class)
    fun save(menu: Menu, importedAt: Instant) {
        val content = buildJsonObject {
            put(KEY_IMPORTED_AT, JsonPrimitive(importedAt.toString()))
            put(KEY_MENU, Json.parseToJsonElement(encodeMenu(menu)) as JsonObject)
        }.toString()
        if (!dir.isDirectory && !dir.mkdirs()) throw IOException("Cannot create $dir")
        // Write next to the target, then rename: a crash mid-write never leaves half a menu.
        val temporary = File.createTempFile("menu", ".tmp", dir)
        try {
            temporary.writeText(content)
            Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            temporary.delete()
        }
    }

    fun delete() {
        file.delete()
    }

    private companion object {
        const val FILE_NAME = "active-menu.json"
        const val KEY_IMPORTED_AT = "importedAt"
        const val KEY_MENU = "menu"

        /** The stored form is slightly larger than the imported one; anything far above is not ours. */
        const val MAX_FILE_BYTES = 4L * MAX_IMPORT_BYTES
    }
}
