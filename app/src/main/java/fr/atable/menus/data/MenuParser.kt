package fr.atable.menus.data

import fr.atable.menus.domain.DayMenu
import fr.atable.menus.domain.FAMILIES
import fr.atable.menus.domain.ItemGroup
import fr.atable.menus.domain.Meal
import fr.atable.menus.domain.Menu
import fr.atable.menus.domain.Recipe
import fr.atable.menus.domain.ShoppingCategory
import fr.atable.menus.domain.Slot
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit

/** Largest content accepted as a menu, in bytes. */
const val MAX_IMPORT_BYTES = 1_048_576

/** Longest period accepted, in days. A menu is a week or two; this only stops absurd files. */
const val MAX_PERIOD_DAYS = 366

/** Why a content was refused. The UI turns each case into a sentence. */
sealed interface ImportError {
    data object NotAMenu : ImportError
    data object TooLarge : ImportError
    data class UnsupportedVersion(val version: Int?) : ImportError
    data object MissingPeriod : ImportError
    data object ReversedPeriod : ImportError
    data object PeriodTooLong : ImportError
    data class InvalidDate(val value: String) : ImportError
    data class DuplicateDay(val date: LocalDate) : ImportError
    data class DayOutsidePeriod(val date: LocalDate) : ImportError
    data object NoDays : ImportError
}

/** Something that was tolerated but that the user should know before accepting the menu. */
sealed interface ImportWarning {
    data class MissingDay(val date: LocalDate) : ImportWarning
    data class MealWithoutTitle(val date: LocalDate, val slot: Slot) : ImportWarning
    data class UnknownRecipe(val date: LocalDate, val slot: Slot, val recipeId: String) : ImportWarning
}

sealed interface ParseResult {
    data class Success(val menu: Menu, val warnings: List<ImportWarning>) : ParseResult
    data class Failure(val error: ImportError) : ParseResult
}

private const val SUPPORTED_VERSION = 1
private val FENCE = Regex("```(?:json)?\\s*(\\{.*})\\s*```", RegexOption.DOT_MATCHES_ALL)
private val json = Json { ignoreUnknownKeys = true }

/**
 * Finds the JSON object inside [text], which may be a bare file or a chat message with prose and a
 * code fence around it. Returns null when there is no object at all.
 */
fun extractJson(text: String): String? {
    FENCE.find(text)?.let { return it.groupValues[1] }
    val start = text.indexOf('{')
    val end = text.lastIndexOf('}')
    return if (start in 0 until end) text.substring(start, end + 1) else null
}

/** Reads and validates a `menu.json` content. Never throws: the content is untrusted. */
fun parseMenu(text: String): ParseResult {
    if (text.toByteArray(Charsets.UTF_8).size > MAX_IMPORT_BYTES) return ParseResult.Failure(ImportError.TooLarge)
    val dto = try {
        json.decodeFromString<MenuDto>(extractJson(text) ?: return ParseResult.Failure(ImportError.NotAMenu))
    } catch (_: SerializationException) {
        return ParseResult.Failure(ImportError.NotAMenu)
    } catch (_: IllegalArgumentException) {
        return ParseResult.Failure(ImportError.NotAMenu)
    }
    return try {
        validate(dto)
    } catch (refused: Refused) {
        ParseResult.Failure(refused.error)
    }
}

private class Refused(val error: ImportError) : Exception()

private fun date(value: String): LocalDate = try {
    LocalDate.parse(value)
} catch (_: DateTimeParseException) {
    throw Refused(ImportError.InvalidDate(value))
}

private fun validate(dto: MenuDto): ParseResult.Success {
    if (dto.schemaVersion != SUPPORTED_VERSION) throw Refused(ImportError.UnsupportedVersion(dto.schemaVersion))
    if (dto.periodStart == null || dto.periodEnd == null) throw Refused(ImportError.MissingPeriod)
    val start = date(dto.periodStart)
    val end = date(dto.periodEnd)
    if (end < start) throw Refused(ImportError.ReversedPeriod)
    if (ChronoUnit.DAYS.between(start, end) >= MAX_PERIOD_DAYS) throw Refused(ImportError.PeriodTooLong)
    if (dto.days.isEmpty()) throw Refused(ImportError.NoDays)

    val warnings = mutableListOf<ImportWarning>()
    val recipes = dto.recipes.map { it.toRecipe() }
    val recipeIds = recipes.map { it.id }.toSet()
    val seen = mutableSetOf<LocalDate>()
    val days = dto.days.map { day ->
        val dayDate = date(day.date)
        if (!seen.add(dayDate)) throw Refused(ImportError.DuplicateDay(dayDate))
        if (dayDate < start || dayDate > end) throw Refused(ImportError.DayOutsidePeriod(dayDate))
        val meals = buildMap {
            for ((slot, meal) in listOf(Slot.BREAKFAST to day.breakfast, Slot.LUNCH to day.lunch, Slot.DINNER to day.dinner)) {
                if (meal == null) continue
                val title = meal.title?.trim().orEmpty()
                if (title.isEmpty()) {
                    warnings += ImportWarning.MealWithoutTitle(dayDate, slot)
                    continue
                }
                val recipeId = meal.recipeId?.takeIf { it in recipeIds }
                if (meal.recipeId != null && recipeId == null) {
                    warnings += ImportWarning.UnknownRecipe(dayDate, slot, meal.recipeId)
                }
                put(slot, Meal(title, meal.family?.takeIf { it in FAMILIES }, recipeId))
            }
        }
        DayMenu(dayDate, meals)
    }.sortedBy { it.date }

    generateSequence(start) { it.plusDays(1) }.takeWhile { it <= end }
        .filter { it !in seen }
        .forEach { warnings += ImportWarning.MissingDay(it) }

    val menu = Menu(
        title = dto.title?.trim()?.takeIf { it.isNotEmpty() },
        periodStart = start,
        periodEnd = end,
        days = days,
        recipes = recipes,
        shoppingList = dto.shoppingList.map { ShoppingCategory(it.category, it.items) },
    )
    return ParseResult.Success(menu, warnings.sortedBy { it.sortKey() })
}

/** Warnings in reading order: by date, then by slot. */
private fun ImportWarning.sortKey(): String = when (this) {
    is ImportWarning.MissingDay -> "$date 0"
    is ImportWarning.MealWithoutTitle -> "$date ${slot.ordinal + 1}"
    is ImportWarning.UnknownRecipe -> "$date ${slot.ordinal + 1}"
}

@Serializable
private data class MenuDto(
    val schemaVersion: Int? = null,
    val title: String? = null,
    val periodStart: String? = null,
    val periodEnd: String? = null,
    val days: List<DayDto> = emptyList(),
    val recipes: List<RecipeDto> = emptyList(),
    val shoppingList: List<ShoppingDto> = emptyList(),
)

@Serializable
private data class DayDto(
    val date: String,
    val breakfast: MealDto? = null,
    val lunch: MealDto? = null,
    val dinner: MealDto? = null,
)

@Serializable
private data class MealDto(val title: String? = null, val family: String? = null, val recipeId: String? = null)

@Serializable
private data class GroupDto(val title: String? = null, val items: List<String> = emptyList()) {
    fun toGroup() = ItemGroup(title?.trim()?.takeIf { it.isNotEmpty() }, items)
}

@Serializable
private data class RecipeDto(
    val id: String,
    val title: String,
    // Read as raw primitives so that "3 personnes" leaves the value unknown instead of failing the import.
    val servings: JsonPrimitive? = null,
    val prepMinutes: JsonPrimitive? = null,
    val ingredients: List<GroupDto> = emptyList(),
    val steps: List<GroupDto> = emptyList(),
    val notes: List<GroupDto> = emptyList(),
) {
    fun toRecipe() = Recipe(
        id = id,
        title = title,
        servings = servings?.wholeNumber(),
        prepMinutes = prepMinutes?.wholeNumber(),
        ingredients = ingredients.map { it.toGroup() },
        steps = steps.map { it.toGroup() },
        notes = notes.map { it.toGroup() },
    )
}

private fun JsonPrimitive.wholeNumber(): Int? = if (isString) null else intOrNull?.takeIf { it > 0 }

@Serializable
private data class ShoppingDto(val category: String, val items: List<String> = emptyList())
