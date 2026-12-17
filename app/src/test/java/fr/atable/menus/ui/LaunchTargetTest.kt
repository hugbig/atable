package fr.atable.menus.ui

import fr.atable.menus.data.ParseResult
import fr.atable.menus.data.parseMenu
import fr.atable.menus.domain.Slot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class LaunchTargetTest {
    private val menu = (parseMenu(javaClass.getResource("/menu-example.json")!!.readText()) as ParseResult.Success).menu
    private val fondue = LaunchTarget.MealDetail(LocalDate.of(2026, 12, 19), Slot.DINNER)

    @Test
    fun `a meal that is still in the menu stays the target`() {
        assertEquals(fondue, resolveTarget(fondue, menu))
    }

    @Test
    fun `a meal opens Home once the menu is gone`() {
        assertEquals(LaunchTarget.Home, resolveTarget(fondue, null))
    }

    @Test
    fun `a meal opens Home when the new menu no longer has that day or that slot`() {
        assertEquals(LaunchTarget.Home, resolveTarget(LaunchTarget.MealDetail(LocalDate.of(2026, 11, 2), Slot.DINNER), menu))
        // The example week has nothing on Wednesday evening.
        assertEquals(LaunchTarget.Home, resolveTarget(LaunchTarget.MealDetail(LocalDate.of(2026, 12, 23), Slot.DINNER), menu))
    }

    @Test
    fun `a meal without a recipe has no screen of its own and opens Home`() {
        // Monday's dinner is in the example week but has no recipe.
        assertEquals(LaunchTarget.Home, resolveTarget(LaunchTarget.MealDetail(LocalDate.of(2026, 12, 21), Slot.DINNER), menu))
    }

    @Test
    fun `Home and Menus do not depend on the menu`() {
        assertEquals(LaunchTarget.Home, resolveTarget(LaunchTarget.Home, null))
        assertEquals(LaunchTarget.Menus, resolveTarget(LaunchTarget.Menus, null))
    }

    @Test
    fun `a target survives the trip through an intent`() {
        for (target in listOf(LaunchTarget.Home, LaunchTarget.Menus, fondue)) {
            assertEquals(target, decodeTarget(target.encode()))
        }
    }

    @Test
    fun `anything else is not a target`() {
        for (text in listOf(null, "", "meal", "meal:2026-02-30:DINNER", "meal:2026-12-19:BRUNCH", "meal:+999999999-12-31:DINNER", "settings", "meal:2026-12-19:DINNER:extra")) {
            assertNull(text, decodeTarget(text))
        }
    }
}
