package fr.atable.menus.ui

import androidx.annotation.DrawableRes
import fr.atable.menus.R
import fr.atable.menus.domain.Slot

/**
 * The illustration of each dish family. The drawings are made for this project; their sources
 * are in `design/illustrations/` and `scripts/svg_to_vector.py` turns them into these drawables.
 */
val ILLUSTRATED: Map<String, Int> = mapOf(
    "breakfast" to R.drawable.ill_breakfast,
    "pasta" to R.drawable.ill_pasta,
    "rice" to R.drawable.ill_rice,
    "soup" to R.drawable.ill_soup,
    "salad" to R.drawable.ill_salad,
    "eggs" to R.drawable.ill_eggs,
    "gratin" to R.drawable.ill_gratin,
    "fondue" to R.drawable.ill_fondue,
    "raclette" to R.drawable.ill_raclette,
    "poultry" to R.drawable.ill_poultry,
    "meat" to R.drawable.ill_meat,
    "barbecue" to R.drawable.ill_barbecue,
    "fish" to R.drawable.ill_fish,
    "seafood" to R.drawable.ill_seafood,
    "burger" to R.drawable.ill_burger,
    "pizza" to R.drawable.ill_pizza,
    "savory_tart" to R.drawable.ill_savory_tart,
    "crepes" to R.drawable.ill_crepes,
    "sandwich" to R.drawable.ill_sandwich,
    "tacos_wraps" to R.drawable.ill_tacos_wraps,
    "vegetables" to R.drawable.ill_vegetables,
    "legumes" to R.drawable.ill_legumes,
    "potatoes" to R.drawable.ill_potatoes,
    "stew" to R.drawable.ill_stew,
    "asian" to R.drawable.ill_asian,
    "world" to R.drawable.ill_world,
    "cold_cuts_cheese" to R.drawable.ill_cold_cuts_cheese,
    "leftovers" to R.drawable.ill_leftovers,
    "eating_out" to R.drawable.ill_eating_out,
    "dessert" to R.drawable.ill_dessert,
    "other" to R.drawable.ill_other,
)

/**
 * The image for a meal: the illustration of its family, or the one of its slot when the menu gives
 * no family or one this version does not know. There is always an image.
 */
@DrawableRes
fun illustrationFor(family: String?, slot: Slot): Int = ILLUSTRATED[family] ?: when (slot) {
    Slot.BREAKFAST -> R.drawable.ill_morning
    Slot.LUNCH -> R.drawable.ill_noon
    Slot.DINNER -> R.drawable.ill_evening
}
