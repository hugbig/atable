package fr.atable.menus.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.InputStream

class BoundedReaderTest {
    /** An endless stream that counts what was asked of it. */
    private class Endless : InputStream() {
        var served = 0L
        override fun read(): Int = 'a'.code.also { served++ }
        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            buffer.fill('a'.code.toByte(), offset, offset + length)
            served += length
            return length
        }
    }

    @Test
    fun `a small content is read as UTF-8 text`() {
        assertEquals("Crème brûlée 🍮", readBounded(ByteArrayInputStream("Crème brûlée 🍮".toByteArray())))
    }

    @Test
    fun `an empty content is an empty text`() {
        assertEquals("", readBounded(ByteArrayInputStream(ByteArray(0))))
    }

    @Test
    fun `a content of exactly the limit is read`() {
        assertEquals(100, readBounded(ByteArrayInputStream(ByteArray(100) { 'x'.code.toByte() }), max = 100)!!.length)
    }

    @Test
    fun `a content over the limit is refused`() {
        assertNull(readBounded(ByteArrayInputStream(ByteArray(101)), max = 100))
    }

    @Test(timeout = 5_000)
    fun `an endless content is refused without reading much past the limit`() {
        val endless = Endless()
        assertNull(readBounded(endless))
        assertTrue("read ${endless.served} bytes", endless.served <= MAX_IMPORT_BYTES + 64 * 1024)
    }
}
