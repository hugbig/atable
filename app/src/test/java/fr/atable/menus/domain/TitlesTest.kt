package fr.atable.menus.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TitlesTest {
    @Test
    fun `case, accents, emoji, punctuation and spacing do not matter`() {
        assertEquals("fondue savoyarde", normalizeTitle("🧀 FONDUE SAVOYARDE ⭐"))
        assertEquals(normalizeTitle("🧀 FONDUE SAVOYARDE ⭐"), normalizeTitle("Fondue  savoyarde"))
        assertEquals("pates a la creme", normalizeTitle("Pâtes à la crème !"))
        assertEquals("steak hache frites", normalizeTitle("Steak haché + frites"))
        assertEquals("boeuf oeufs", normalizeTitle("Bœuf, œufs"))
    }

    @Test
    fun `two different dishes are never brought together`() {
        assertNotEquals(normalizeTitle("Tartiflette"), normalizeTitle("Tartiflette au reblochon"))
        assertNotEquals(normalizeTitle("Pizza 4 fromages"), normalizeTitle("Pizza 3 fromages"))
    }

    @Test
    fun `a title made of emoji only has no name`() {
        assertEquals("", normalizeTitle("🧀⭐ 🍕"))
        assertEquals("", normalizeTitle("  ... "))
    }
}
