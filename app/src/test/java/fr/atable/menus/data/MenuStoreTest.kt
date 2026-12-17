package fr.atable.menus.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.time.Instant

class MenuStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val example = javaClass.getResource("/menu-example.json")!!.readText()
    private val menu = (parseMenu(example) as ParseResult.Success).menu
    private val importedAt = Instant.parse("2026-12-17T10:15:30Z")

    private fun store() = MenuStore(folder.root)
    private fun file() = File(folder.root, "active-menu.json")

    @Test
    fun `a saved menu is read back identical, with its import time`() {
        store().save(menu, importedAt)
        assertEquals(StoredMenu(menu, importedAt), store().load())
    }

    @Test
    fun `a saved menu whose texts hold code fences is read back`() {
        val fenced = menu.copy(title = "```un``` puis ```deux```")
        store().save(fenced, importedAt)
        assertEquals(StoredMenu(fenced, importedAt), store().load())
    }

    @Test
    fun `nothing is loaded when nothing was saved`() {
        assertNull(store().load())
    }

    @Test
    fun `a damaged file is treated as no menu`() {
        listOf("", "abîmé {", "{}", """{"importedAt":"hier","menu":{}}""", "[".repeat(100_000)).forEach { content ->
            file().writeText(content)
            assertNull("for <${content.take(20)}>", store().load())
        }
    }

    @Test
    fun `a file from an unknown format version is treated as no menu`() {
        store().save(menu, importedAt)
        file().writeText(file().readText().replace("\"schemaVersion\":1", "\"schemaVersion\":99"))
        assertNull(store().load())
    }

    @Test
    fun `saving replaces the previous menu and leaves no temporary file`() {
        val other = menu.copy(title = "Autre semaine")
        store().save(menu, importedAt)
        store().save(other, importedAt.plusSeconds(60))
        assertEquals("Autre semaine", store().load()!!.menu.title)
        assertEquals(listOf("active-menu.json"), folder.root.list()!!.toList())
    }

    @Test
    fun `a save that fails keeps the previous menu`() {
        store().save(menu, importedAt)
        assumeTrue("cannot make the folder read-only here", folder.root.setWritable(false) && !folder.root.canWrite())
        try {
            assertThrows(IOException::class.java) { store().save(menu.copy(title = "Perdu"), importedAt) }
            assertEquals(menu.title, store().load()!!.menu.title)
        } finally {
            folder.root.setWritable(true)
        }
    }

    @Test
    fun `a deleted menu is gone, and deleting twice is harmless`() {
        store().save(menu, importedAt)
        store().delete()
        store().delete()
        assertNull(store().load())
    }
}
