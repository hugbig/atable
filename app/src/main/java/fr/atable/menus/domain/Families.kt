package fr.atable.menus.domain

/**
 * Dish families a meal can declare in `menu.json`. Each one has its own illustration.
 * Keep in sync with `claude-menus/weekly-menu-atable/menu-json-format.md`.
 */
val FAMILIES: Set<String> = setOf(
    "breakfast", "pasta", "rice", "soup", "salad", "eggs", "gratin", "fondue", "raclette",
    "poultry", "meat", "barbecue", "fish", "seafood", "burger", "pizza", "savory_tart", "crepes",
    "sandwich", "tacos_wraps", "vegetables", "legumes", "potatoes", "stew", "asian", "world",
    "cold_cuts_cheese", "leftovers", "eating_out", "dessert", "other",
)
