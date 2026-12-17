package fr.atable.menus.widget

import fr.atable.menus.data.ParseResult
import fr.atable.menus.data.parseMenu
import fr.atable.menus.domain.Display
import fr.atable.menus.domain.Meal
import fr.atable.menus.domain.MealDetails
import fr.atable.menus.domain.RelativeLabel
import fr.atable.menus.domain.Slot
import fr.atable.menus.domain.SwitchTimes
import fr.atable.menus.domain.WidgetFormat
import fr.atable.menus.domain.WidgetStyle
import fr.atable.menus.domain.currentMeal
import fr.atable.menus.ui.LaunchTarget
import fr.atable.menus.ui.dateText
import fr.atable.menus.ui.durationText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale

/** Stands in for the translated resources: says which sentence was asked for, with its arguments. */
private object FakeTexts : WidgetTexts {
    override fun label(label: RelativeLabel) = "${label.day} ${label.slot}"
    override fun date(date: LocalDate) = dateText(date, Locale.FRENCH)
    override fun details(details: MealDetails) =
        listOfNotNull(details.duration?.let(::durationText), details.servings?.let { "$it pers." }).joinToString(", ")
    override val noMenu = "Aucun menu"
    override val finished = "Menus terminés"
    override fun importPrompt(format: WidgetFormat) = "import $format"
}

class WidgetContentTest {
    private val menu = (parseMenu(javaClass.getResource("/menu-example.json")!!.readText()) as ParseResult.Success).menu

    private fun content(
        day: Int,
        hour: Int,
        minute: Int,
        format: WidgetFormat,
        style: WidgetStyle = WidgetStyle.default(format),
    ): WidgetContent {
        val now = LocalDateTime.of(2026, 12, day, hour, minute)
        return widgetContent(currentMeal(menu, now, SwitchTimes()), menu, now.toLocalDate(), format, style, FakeTexts)
    }

    @Test
    fun `the large widget shows the meal, its date and what the recipe says`() {
        val content = content(19, 19, 31, WidgetFormat.LARGE)
        assertEquals("TODAY DINNER", content.label)
        assertEquals("Fondue savoyarde", content.title)
        assertEquals("Samedi 19 déc.", content.dateLine)
        assertEquals("20 min, 3 pers.", content.details)
        assertEquals(LaunchTarget.MealDetail(LocalDate.of(2026, 12, 19), Slot.DINNER), content.target)
        assertNotNull(content.imageRes)
    }

    @Test
    fun `a meal without a recipe has no details`() {
        val content = content(21, 18, 0, WidgetFormat.LARGE)
        assertEquals("Galettes de sarrasin complètes", content.title)
        assertNull(content.details)
    }

    @Test
    fun `the small widget never shows details and has no image by default`() {
        val content = content(19, 19, 31, WidgetFormat.SMALL)
        assertEquals("Fondue savoyarde", content.title)
        assertNull(content.details)
        assertNull(content.imageRes)
    }

    @Test
    fun `the small widget shows an image when asked to`() {
        val style = WidgetStyle.default(WidgetFormat.SMALL).copy(showImage = true)
        assertNotNull(content(19, 19, 31, WidgetFormat.SMALL, style).imageRes)
    }

    @Test
    fun `the large widget drops the image when asked to`() {
        val style = WidgetStyle.default(WidgetFormat.LARGE).copy(showImage = false)
        assertNull(content(19, 19, 31, WidgetFormat.LARGE, style).imageRes)
    }

    @Test
    fun `the label follows the day of the meal shown`() {
        assertEquals("TODAY BREAKFAST", content(19, 0, 0, WidgetFormat.LARGE).label)
        // Thursday 17th has no breakfast: the widget already shows lunch.
        assertEquals("TODAY LUNCH", content(17, 8, 0, WidgetFormat.LARGE).label)
    }

    @Test
    fun `without a menu the widget invites to import one`() {
        for (format in WidgetFormat.entries) {
            val content = widgetContent(Display.NoMenu, null, LocalDate.of(2026, 12, 19), format, WidgetStyle.default(format), FakeTexts)
            assertEquals("Aucun menu", content.label)
            assertEquals("import $format", content.title)
            assertNull(content.dateLine)
            assertNull(content.details)
            assertNull(content.imageRes)
            assertEquals(LaunchTarget.Menus, content.target)
        }
    }

    @Test
    fun `after the last meal the widget says the menu is finished`() {
        val content = content(23, 19, 0, WidgetFormat.LARGE)
        assertEquals("Menus terminés", content.label)
        assertEquals("import LARGE", content.title)
        assertNull(content.dateLine)
        assertEquals(LaunchTarget.Menus, content.target)
    }

    @Test
    fun `a long title with emoji is passed on untouched`() {
        val title = "🧀 Tartiflette géante au reblochon fermier, salade verte, cornichons et charcuterie 🥗"
        assertTrue(title.length > 80)
        val date = LocalDate.of(2026, 12, 19)
        val display = Display.Showing(date, Slot.DINNER, Meal(title, "gratin", null))
        for (format in WidgetFormat.entries) {
            assertEquals(title, widgetContent(display, menu, date, format, WidgetStyle.default(format), FakeTexts).title)
        }
    }

    @Test
    fun `a personal photo of the dish takes the place of the illustration`() {
        val photo = File("fondue.jpg")
        val now = LocalDateTime.of(2026, 12, 19, 19, 31)
        val display = currentMeal(menu, now, SwitchTimes())
        val asked = mutableListOf<String>()
        val content = widgetContent(display, menu, now.toLocalDate(), WidgetFormat.LARGE, WidgetStyle.default(WidgetFormat.LARGE), FakeTexts) {
            asked += it
            photo
        }
        assertEquals(photo, content.photo)
        assertEquals(listOf("Fondue savoyarde"), asked)
        // The illustration stays as a fallback, should the photo not be readable.
        assertNotNull(content.imageRes)
    }

    @Test
    fun `no photo is shown when the image is switched off, or when the dish has none`() {
        val now = LocalDateTime.of(2026, 12, 19, 19, 31)
        val display = currentMeal(menu, now, SwitchTimes())
        val hidden = WidgetStyle.default(WidgetFormat.LARGE).copy(showImage = false)
        assertNull(widgetContent(display, menu, now.toLocalDate(), WidgetFormat.LARGE, hidden, FakeTexts) { File("x.jpg") }.photo)
        assertNull(content(19, 19, 31, WidgetFormat.LARGE).photo)
    }
}
