package fr.atable.menus.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PhotoStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val dir by lazy { File(folder.root, "photos") }
    private val store by lazy { PhotoStore(dir) }
    private val jpeg = byteArrayOf(1, 2, 3, 4)

    @Test
    fun `a saved photo is found again, whatever the spelling of the title`() {
        store.save("Fondue savoyarde", jpeg)
        assertArrayEquals(jpeg, store.photoFor("🧀 FONDUE  SAVOYARDE")!!.readBytes())
        assertEquals(1, store.count())
    }

    @Test
    fun `a dish without a photo has none`() {
        store.save("Fondue savoyarde", jpeg)
        assertNull(store.photoFor("Tartiflette"))
        assertNull(PhotoStore(File(folder.root, "never-created")).photoFor("Fondue"))
    }

    @Test
    fun `a new photo replaces the previous one`() {
        store.save("Fondue", jpeg)
        store.save("fondue", byteArrayOf(9))
        assertArrayEquals(byteArrayOf(9), store.photoFor("Fondue")!!.readBytes())
        assertEquals(1, store.count())
        assertTrue(dir.listFiles()!!.none { it.name.endsWith(".tmp") })
    }

    @Test
    fun `a title without a name gets no photo`() {
        store.save("🧀⭐", jpeg)
        assertNull(store.photoFor("🧀⭐"))
        assertNull(store.photoFor(""))
        assertEquals(0, store.count())
    }

    @Test
    fun `a photo can be removed`() {
        store.save("Fondue", jpeg)
        store.save("Pizza", jpeg)
        store.remove("FONDUE")
        assertNull(store.photoFor("Fondue"))
        assertNotNull(store.photoFor("Pizza"))
        assertEquals(1, store.count())
        store.remove("Never saved")
    }

    @Test
    fun `all photos can be removed at once`() {
        store.save("Fondue", jpeg)
        store.save("Pizza", jpeg)
        store.removeAll()
        assertEquals(0, store.count())
        assertNull(store.photoFor("Pizza"))
    }

    @Test
    fun `a hostile title cannot write outside the folder`() {
        for (title in listOf("../../evil", "..\\wicked", "/etc/passwd", "a/../../b", "x".repeat(5000))) {
            store.save(title, jpeg)
            assertNotNull(title, store.photoFor(title))
        }
        val written = folder.root.walkTopDown().filter { it.isFile }.toList()
        assertEquals(5, written.size)
        assertTrue(written.all { it.parentFile == dir })
    }

    @Test
    fun `every change is announced`() {
        val before = store.changes.value
        store.save("Fondue", jpeg)
        store.remove("Fondue")
        store.removeAll()
        assertEquals(before + 3, store.changes.value)
    }
}
