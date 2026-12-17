package fr.atable.menus.domain

import java.text.Normalizer
import java.util.Locale

private val COMBINING_MARKS = Regex("\\p{M}+")
private val NOT_A_LETTER_OR_DIGIT = Regex("[^\\p{L}\\p{N}]+")

/**
 * The name under which a dish is recognised from one menu to the next: lower case, no accents,
 * no emoji or punctuation, single spaces. Deliberately exact: "Tartiflette" and "Tartiflette au
 * reblochon" stay two dishes. Empty when the title has no letter or digit.
 */
fun normalizeTitle(title: String): String {
    val plain = Normalizer.normalize(title.lowercase(Locale.ROOT), Normalizer.Form.NFKD)
        .replace(COMBINING_MARKS, "")
        .replace("œ", "oe")
        .replace("æ", "ae")
    return plain.replace(NOT_A_LETTER_OR_DIGIT, " ").trim()
}
