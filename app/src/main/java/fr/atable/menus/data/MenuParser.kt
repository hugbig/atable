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
/** Longest title kept for a menu, a meal, a recipe, a group or a shopping category. */
const val MAX_TITLE_LENGTH = 200

/** Longest ingredient, step, note or shopping item kept. */
const val MAX_TEXT_LENGTH = 2000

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
private const val FENCE = "```"

/** Deepest nesting of objects and arrays accepted. The format itself needs six levels. */
private const val MAX_DEPTH = 32

/** Years accepted for a menu date. Outside this range, date arithmetic could overflow. */
private val ACCEPTED_YEARS = 2000..2100

private val json = Json { ignoreUnknownKeys = true }

/**
 * Finds the JSON object inside [text], which may be a bare file or a chat message with prose and a
 * code fence around it. Returns null when there is no object at all.
 *
 * Plain index searches only: the content is untrusted and may be a megabyte of anything, so no
 * regular expression that could backtrack.
 */
fun extractJson(text: String): String? {
    var from = 0
    var until = text.length
    val opening = text.indexOf(FENCE)
    val closing = text.lastIndexOf(FENCE)
    if (opening in 0 until closing) {
        from = opening + FENCE.length
        until = closing
    }
    val start = text.indexOf('{', from)
    val end = text.lastIndexOf('}', until - 1)
    return if (start in from until end) text.substring(start, end + 1) else null
}

/** True when objects and arrays are nested deeper than [MAX_DEPTH], ignoring brackets inside texts. */
internal fun isNestedTooDeep(json: String): Boolean {
    var depth = 0
    var inString = false
    var escaped = false
    for (char in json) {
        when {
            escaped -> escaped = false
            inString -> when (char) {
                '\\' -> escaped = true
                '"' -> inString = false
            }
            char == '"' -> inString = true
            char == '{' || char == '[' -> if (++depth > MAX_DEPTH) return true
            char == '}' || char == ']' -> depth--
        }
    }
    return false
}

/** Reads and validates a `menu.json` content. Never throws: the content is untrusted. */
fun parseMenu(text: String): ParseResult {
    if (text.toByteArray(Charsets.UTF_8).size > MAX_IMPORT_BYTES) return ParseResult.Failure(ImportError.TooLarge)
    val candidate = extractJson(text) ?: return ParseResult.Failure(ImportError.NotAMenu)
    return parseMenuJson(candidate)
}

/**
 * Reads [candidate] as a menu, taking it as JSON from its first character to its last: nothing is
 * searched around it, so a text that holds a code fence is not mistaken for the end of a message.
 */
internal fun parseMenuJson(candidate: String): ParseResult {
    if (isNestedTooDeep(candidate)) return ParseResult.Failure(ImportError.NotAMenu)
    val dto = try {
        json.decodeFromString<MenuDto>(candidate)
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

/**
 * Cuts a text that no real menu would contain, so that a hostile file cannot make a screen or a
 * widget lay out megabytes of text every time it is shown. Never cuts an emoji in two.
 */
private fun String.limited(max: Int): String {
    if (length <= max) return this
    var end = max - 1
    if (this[end - 1].isHighSurrogate()) end--
    return substring(0, end) + "…"
}

private fun String.asTitle() = trim().limited(MAX_TITLE_LENGTH)

private fun List<String>.asTexts() = map { it.limited(MAX_TEXT_LENGTH) }

private fun date(value: String): LocalDate {
    val parsed = try {
        LocalDate.parse(value)
    } catch (_: DateTimeParseException) {
        throw Refused(ImportError.InvalidDate(value))
    }
    if (parsed.year !in ACCEPTED_YEARS) throw Refused(ImportError.InvalidDate(value))
    return parsed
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
                val title = meal.title?.asTitle().orEmpty()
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

    for (offset in 0..ChronoUnit.DAYS.between(start, end)) {
        val expected = start.plusDays(offset)
        if (expected !in seen) warnings += ImportWarning.MissingDay(expected)
    }

    val menu = Menu(
        title = dto.title?.asTitle()?.takeIf { it.isNotEmpty() },
        periodStart = start,
        periodEnd = end,
        days = days,
        recipes = recipes,
        shoppingList = dto.shoppingList.map { ShoppingCategory(it.category.asTitle(), it.items.asTexts()) },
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
    fun toGroup() = ItemGroup(title?.asTitle()?.takeIf { it.isNotEmpty() }, items.asTexts())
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
        title = title.asTitle(),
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

/** Writes [menu] back in the `menu.json` format, so that [parseMenu] reads it identical. */
fun encodeMenu(menu: Menu): String {
    fun meal(day: DayMenu, slot: Slot) = day.meals[slot]?.let { MealDto(it.title, it.family, it.recipeId) }
    fun groups(groups: List<ItemGroup>) = groups.map { GroupDto(it.title, it.items) }
    val dto = MenuDto(
        schemaVersion = SUPPORTED_VERSION,
        title = menu.title,
        periodStart = menu.periodStart.toString(),
        periodEnd = menu.periodEnd.toString(),
        days = menu.days.map { DayDto(it.date.toString(), meal(it, Slot.BREAKFAST), meal(it, Slot.LUNCH), meal(it, Slot.DINNER)) },
        recipes = menu.recipes.map { recipe ->
            RecipeDto(
                id = recipe.id,
                title = recipe.title,
                servings = recipe.servings?.let(::JsonPrimitive),
                prepMinutes = recipe.prepMinutes?.let(::JsonPrimitive),
                ingredients = groups(recipe.ingredients),
                steps = groups(recipe.steps),
                notes = groups(recipe.notes),
            )
        },
        shoppingList = menu.shoppingList.map { ShoppingDto(it.category, it.items) },
    )
    return encoder.encodeToString(MenuDto.serializer(), dto)
}

private val encoder = Json { encodeDefaults = true }
