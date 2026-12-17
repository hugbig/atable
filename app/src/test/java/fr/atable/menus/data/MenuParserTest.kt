package fr.atable.menus.data

import fr.atable.menus.domain.FAMILIES
import fr.atable.menus.domain.Slot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class MenuParserTest {
    private val example = javaClass.getResource("/menu-example.json")!!.readText()

    private fun success(text: String) = parseMenu(text) as ParseResult.Success
    private fun failure(text: String) = (parseMenu(text) as ParseResult.Failure).error
    private fun day(d: Int) = LocalDate.of(2026, 12, d)

    /** A one-day menu whose single day object is [dayBody], to keep each case readable. */
    private fun oneDay(dayBody: String, extra: String = "") =
        """{"schemaVersion":1,"periodStart":"2026-12-19","periodEnd":"2026-12-19","days":[{$dayBody}]$extra}"""

    @Test
    fun `reads the example menu`() {
        val result = success(example)
        assertEquals("Semaine d'exemple", result.menu.title)
        assertEquals(day(17), result.menu.periodStart)
        assertEquals(day(23), result.menu.periodEnd)
        assertEquals(7, result.menu.days.size)
        assertEquals(19, result.menu.days.sumOf { it.meals.size })
        assertEquals(emptyList<ImportWarning>(), result.warnings)
    }

    @Test
    fun `a slot left out of the file has no meal`() {
        val menu = success(example).menu
        assertNull(menu.day(day(17))!!.meals[Slot.BREAKFAST])
        assertNull(menu.day(day(23))!!.meals[Slot.DINNER])
    }

    @Test
    fun `a slot set to null has no meal`() {
        val result = success(oneDay(""""date":"2026-12-19","breakfast":null,"dinner":{"title":"Soupe"}"""))
        assertEquals(setOf(Slot.DINNER), result.menu.days.single().meals.keys)
        assertEquals(emptyList<ImportWarning>(), result.warnings)
    }

    @Test
    fun `reads the title, family and recipe link of a meal`() {
        val meal = success(example).menu.day(day(19))!!.meals[Slot.DINNER]!!
        assertEquals("Fondue savoyarde", meal.title)
        assertEquals("fondue", meal.family)
        assertEquals("fondue", meal.recipeId)
    }

    @Test
    fun `reads a recipe with its groups`() {
        val recipe = success(example).menu.recipe("fondue")!!
        assertEquals("Fondue savoyarde", recipe.title)
        assertEquals(3, recipe.servings)
        assertEquals(20, recipe.prepMinutes)
        assertEquals(listOf("Fromages", "Base", "Accompagnement"), recipe.ingredients.map { it.title })
        assertEquals("200 g de comté", recipe.ingredients.first().items.first())
        assertEquals(2, recipe.steps.size)
        assertEquals("Si la fondue est trop épaisse", recipe.notes.single().title)
    }

    @Test
    fun `a group without a title keeps its items`() {
        val group = success(example).menu.recipe("poulet-roti")!!.ingredients.single()
        assertNull(group.title)
        assertEquals(5, group.items.size)
    }

    @Test
    fun `reads the shopping list`() {
        val list = success(example).menu.shoppingList
        assertEquals(listOf("Crèmerie", "Boucherie"), list.map { it.category })
        assertEquals("12 œufs", list.first().items.last())
    }

    @Test
    fun `days are sorted by date`() {
        val text = """{"schemaVersion":1,"periodStart":"2026-12-19","periodEnd":"2026-12-20","days":[
            {"date":"2026-12-20","lunch":{"title":"B"}},{"date":"2026-12-19","lunch":{"title":"A"}}]}"""
        assertEquals(listOf(day(19), day(20)), success(text).menu.days.map { it.date })
    }

    @Test
    fun `an unknown family is dropped without a warning`() {
        val result = success(oneDay(""""date":"2026-12-19","lunch":{"title":"Plat","family":"licorne"}"""))
        assertNull(result.menu.days.single().meals[Slot.LUNCH]!!.family)
        assertEquals(emptyList<ImportWarning>(), result.warnings)
    }

    @Test
    fun `every documented family is accepted`() {
        FAMILIES.forEach { family ->
            val result = success(oneDay(""""date":"2026-12-19","lunch":{"title":"Plat","family":"$family"}"""))
            assertEquals(family, result.menu.days.single().meals[Slot.LUNCH]!!.family)
        }
        assertEquals(31, FAMILIES.size)
    }

    @Test
    fun `the app knows exactly the families documented for Claude`() {
        val format = File("../claude-menus/weekly-menu-atable/menu-json-format.md").readText()
        val documented = Regex("^\\| `([a-z_]+)` \\|", RegexOption.MULTILINE).findAll(format.substringAfter("## Dish families"))
            .map { it.groupValues[1] }.toSet()
        assertEquals(FAMILIES, documented)
    }

    @Test
    fun `the families added for seafood, Asian food, tacos, barbecue, pulses and meals out are accepted`() {
        assertTrue(FAMILIES.containsAll(listOf("seafood", "asian", "tacos_wraps", "barbecue", "legumes", "eating_out")))
    }

    @Test
    fun `a recipe link to a missing recipe is dropped with a warning`() {
        val result = success(oneDay(""""date":"2026-12-19","dinner":{"title":"Plat","recipeId":"absente"}"""))
        assertNull(result.menu.days.single().meals[Slot.DINNER]!!.recipeId)
        assertEquals(listOf(ImportWarning.UnknownRecipe(day(19), Slot.DINNER, "absente")), result.warnings)
    }

    @Test
    fun `a day of the period missing from the file gives a warning`() {
        val text = """{"schemaVersion":1,"periodStart":"2026-12-19","periodEnd":"2026-12-21","days":[
            {"date":"2026-12-19","lunch":{"title":"A"}},{"date":"2026-12-21","lunch":{"title":"C"}}]}"""
        val result = success(text)
        assertEquals(listOf(ImportWarning.MissingDay(day(20))), result.warnings)
        assertNull(result.menu.day(day(20)))
    }

    @Test
    fun `a meal without a usable title is skipped with a warning`() {
        listOf("""{"family":"soup"}""", """{"title":""}""", """{"title":"   "}""").forEach { meal ->
            val result = success(oneDay(""""date":"2026-12-19","lunch":$meal,"dinner":{"title":"Soupe"}"""))
            assertEquals(setOf(Slot.DINNER), result.menu.days.single().meals.keys)
            assertEquals(listOf(ImportWarning.MealWithoutTitle(day(19), Slot.LUNCH)), result.warnings)
        }
    }

    @Test
    fun `a title is trimmed but otherwise kept as written`() {
        val result = success(oneDay(""""date":"2026-12-19","lunch":{"title":"  Steak haché + frites (rituel) 🍟 "}"""))
        assertEquals("Steak haché + frites (rituel) 🍟", result.menu.days.single().meals[Slot.LUNCH]!!.title)
    }

    @Test
    fun `unknown fields are ignored`() {
        val result = success(oneDay(""""date":"2026-12-19","snack":{"title":"Goûter"},"lunch":{"title":"A","kcal":500}""", ""","author":"x""""))
        assertEquals(setOf(Slot.LUNCH), result.menu.days.single().meals.keys)
    }

    @Test
    fun `servings and duration that are not whole numbers are left unknown`() {
        val recipes = ""","recipes":[{"id":"r","title":"R","servings":"3 personnes","prepMinutes":"1 h 30"}]"""
        val recipe = success(oneDay(""""date":"2026-12-19","lunch":{"title":"A","recipeId":"r"}""", recipes)).menu.recipe("r")!!
        assertNull(recipe.servings)
        assertNull(recipe.prepMinutes)
    }

    @Test
    fun `reads a menu surrounded by prose and a code fence`() {
        val result = success("Voici ton menu :\n```json\n$example\n```\nBon appétit !")
        assertEquals(7, result.menu.days.size)
    }

    @Test
    fun `reads a menu surrounded by prose without a fence`() {
        assertEquals(7, success("Voici ton menu : $example Bon appétit !").menu.days.size)
    }

    @Test
    fun `reads a menu that starts with a byte order mark`() {
        assertEquals(7, success("﻿$example").menu.days.size)
    }

    @Test
    fun `text that is not a menu is refused`() {
        listOf("", "   ", "pas du json", "{", "[1,2]", "{\"days\": 3}", "PK\u0003\u0004\u0014\u0000{\u0008}binary").forEach {
            assertEquals("for <$it>", ImportError.NotAMenu, failure(it))
        }
    }

    @Test
    fun `an unsupported schema version is refused`() {
        assertEquals(ImportError.UnsupportedVersion(2), failure(example.replace("\"schemaVersion\": 1", "\"schemaVersion\": 2")))
        assertEquals(ImportError.UnsupportedVersion(null), failure(example.replace("\"schemaVersion\": 1,", "")))
    }

    @Test
    fun `a missing period is refused`() {
        assertEquals(ImportError.MissingPeriod, failure("""{"schemaVersion":1,"periodStart":"2026-12-19","days":[{"date":"2026-12-19"}]}"""))
        assertEquals(ImportError.MissingPeriod, failure("""{"schemaVersion":1,"periodEnd":"2026-12-19","days":[{"date":"2026-12-19"}]}"""))
    }

    @Test
    fun `a period that ends before it starts is refused`() {
        val text = """{"schemaVersion":1,"periodStart":"2026-12-20","periodEnd":"2026-12-19","days":[{"date":"2026-12-19"}]}"""
        assertEquals(ImportError.ReversedPeriod, failure(text))
    }

    @Test
    fun `a date that does not exist is refused`() {
        val text = """{"schemaVersion":1,"periodStart":"2026-02-27","periodEnd":"2026-03-01","days":[{"date":"2026-02-30"}]}"""
        assertEquals(ImportError.InvalidDate("2026-02-30"), failure(text))
        assertEquals(ImportError.InvalidDate("19/12/2026"), failure(example.replace("\"periodStart\": \"2026-12-17\"", "\"periodStart\": \"19/12/2026\"")))
    }

    @Test
    fun `a day that appears twice is refused`() {
        val text = """{"schemaVersion":1,"periodStart":"2026-12-19","periodEnd":"2026-12-19","days":[{"date":"2026-12-19"},{"date":"2026-12-19"}]}"""
        assertEquals(ImportError.DuplicateDay(day(19)), failure(text))
    }

    @Test
    fun `a day outside the period is refused`() {
        val text = """{"schemaVersion":1,"periodStart":"2026-12-19","periodEnd":"2026-12-19","days":[{"date":"2026-12-24"}]}"""
        assertEquals(ImportError.DayOutsidePeriod(day(24)), failure(text))
    }

    @Test
    fun `a menu without days is refused`() {
        assertEquals(ImportError.NoDays, failure("""{"schemaVersion":1,"periodStart":"2026-12-19","periodEnd":"2026-12-19","days":[]}"""))
        assertEquals(ImportError.NoDays, failure("""{"schemaVersion":1,"periodStart":"2026-12-19","periodEnd":"2026-12-19"}"""))
    }

    @Test
    fun `a text over one megabyte is refused`() {
        val padding = " ".repeat(MAX_IMPORT_BYTES)
        assertEquals(ImportError.TooLarge, failure(example + padding))
    }

    @Test
    fun `a text of exactly one megabyte is accepted`() {
        val text = example + " ".repeat(MAX_IMPORT_BYTES - example.toByteArray().size)
        assertEquals(MAX_IMPORT_BYTES, text.toByteArray().size)
        assertTrue(parseMenu(text) is ParseResult.Success)
    }

    @Test
    fun `a very long period is refused instead of flooding warnings`() {
        val text = """{"schemaVersion":1,"periodStart":"2026-01-01","periodEnd":"2028-01-01","days":[{"date":"2026-01-01"}]}"""
        assertEquals(ImportError.PeriodTooLong, failure(text))
    }

    @Test(timeout = 5_000)
    fun `a megabyte of unclosed code fences is refused quickly`() {
        val hostile = "```{".repeat(MAX_IMPORT_BYTES / 4)
        assertEquals(ImportError.NotAMenu, failure(hostile))
    }

    @Test(timeout = 5_000)
    fun `a megabyte of fences around braces is refused quickly`() {
        val hostile = "```json {".repeat(MAX_IMPORT_BYTES / 16) + "```"
        assertEquals(ImportError.NotAMenu, failure(hostile))
    }

    @Test
    fun `a deeply nested value is refused instead of exhausting the stack`() {
        val depth = 200_000
        val nested = "[".repeat(depth) + "]".repeat(depth)
        val recipes = ""","recipes":[{"id":"r","title":"R","servings":$nested}]"""
        assertEquals(ImportError.NotAMenu, failure(oneDay(""""date":"2026-12-19","lunch":{"title":"A"}""", recipes)))
        assertEquals(ImportError.NotAMenu, failure(oneDay(""""date":"2026-12-19","lunch":{"title":"A"}""", ""","unknown":$nested""")))
    }

    @Test
    fun `brackets inside a text do not count as nesting`() {
        val title = "[".repeat(100) + " \\\" {{{"
        val result = success(oneDay(""""date":"2026-12-19","lunch":{"title":"$title"}"""))
        assertEquals("[".repeat(100) + " \" {{{", result.menu.days.single().meals[Slot.LUNCH]!!.title)
    }

    @Test
    fun `a date far outside any real menu is refused`() {
        val far = "+999999999-12-31"
        val text = """{"schemaVersion":1,"periodStart":"$far","periodEnd":"$far","days":[{"date":"$far"}]}"""
        assertEquals(ImportError.InvalidDate(far), failure(text))
        assertEquals(ImportError.InvalidDate("1999-12-31"), failure(example.replace("\"periodStart\": \"2026-12-17\"", "\"periodStart\": \"1999-12-31\"")))
        assertEquals(ImportError.InvalidDate("2101-01-01"), failure(example.replace("\"periodEnd\": \"2026-12-23\"", "\"periodEnd\": \"2101-01-01\"")))
    }

    @Test
    fun `a menu on the last accepted day is read without overflow`() {
        val last = "2100-12-31"
        val text = """{"schemaVersion":1,"periodStart":"$last","periodEnd":"$last","days":[{"date":"$last","lunch":{"title":"A"}}]}"""
        assertEquals(emptyList<ImportWarning>(), success(text).warnings)
    }

    @Test
    fun `the test copy of the example is the one published with the skill`() {
        val published = File("../claude-menus/weekly-menu-atable/menu-example.json").readText()
        assertEquals(published, example)
    }

    @Test
    fun `an oversized title is shortened instead of being stored whole`() {
        val long = "Gratin ".repeat(2000)
        val menu = success(example.replace("Fondue savoyarde", long).replace("Semaine d'exemple", long)).menu
        val meal = menu.day(day(19))!!.meals.getValue(Slot.DINNER)
        assertEquals(MAX_TITLE_LENGTH, meal.title.length)
        assertTrue(meal.title.startsWith("Gratin Gratin"))
        assertTrue(meal.title.endsWith("…"))
        assertEquals(MAX_TITLE_LENGTH, menu.title!!.length)
        assertEquals(MAX_TITLE_LENGTH, menu.recipe("fondue")!!.title.length)
    }

    @Test
    fun `shortening never cuts an emoji in two`() {
        val menu = success(example.replace("Fondue savoyarde", "🧀".repeat(500))).menu
        val title = menu.day(day(19))!!.meals.getValue(Slot.DINNER).title
        assertTrue(title.length <= MAX_TITLE_LENGTH)
        assertTrue(title.dropLast(1).all { it.isSurrogate() })
        assertEquals(0, title.dropLast(1).length % 2)
    }

    @Test
    fun `an oversized ingredient, step or shopping item is shortened`() {
        val long = "x".repeat(50_000)
        val menu = success(example.replace("200 g de comté", long).replace("Salade verte", long)).menu
        val texts = menu.recipes.flatMap { r -> (r.ingredients + r.steps + r.notes).flatMap { it.items } } +
            menu.shoppingList.flatMap { it.items }
        assertTrue(texts.any { it.length == MAX_TEXT_LENGTH })
        assertTrue(texts.all { it.length <= MAX_TEXT_LENGTH })
    }

    @Test
    fun `ordinary titles are left alone`() {
        assertEquals("Fondue savoyarde", success(example).menu.day(day(19))!!.meals.getValue(Slot.DINNER).title)
    }
}
