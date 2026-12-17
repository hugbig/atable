package fr.atable.menus.domain

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

private val HEX_COLOR = Regex("#?([0-9a-fA-F]{6})")

/** WCAG contrast ratio between two opaque ARGB colours, from 1 (identical) to 21 (black on white). */
fun contrastRatio(foreground: Int, background: Int): Double {
    val first = luminance(foreground)
    val second = luminance(background)
    return (max(first, second) + 0.05) / (min(first, second) + 0.05)
}

private fun luminance(color: Int): Double {
    fun channel(shift: Int): Double {
        val value = ((color shr shift) and 0xFF) / 255.0
        return if (value <= 0.03928) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
}

/** Reads "#FF4545" or "ff4545" as an opaque colour. Null for anything else. */
fun parseHexColor(text: String): Int? {
    val digits = HEX_COLOR.matchEntire(text.trim())?.groupValues?.get(1) ?: return null
    return (0xFF000000 or digits.toLong(16)).toInt()
}
