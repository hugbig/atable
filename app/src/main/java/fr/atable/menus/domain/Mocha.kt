package fr.atable.menus.domain

/** The Catppuccin Mocha colours used by the app and by the widgets, as opaque ARGB values. */
object Mocha {
    val BASE = 0xFF1E1E2E.toInt()
    val MANTLE = 0xFF181825.toInt()
    val CRUST = 0xFF11111B.toInt()
    val SURFACE0 = 0xFF313244.toInt()
    val SURFACE1 = 0xFF45475A.toInt()
    val OVERLAY0 = 0xFF6C7086.toInt()
    val SUBTEXT0 = 0xFFA6ADC8.toInt()
    val TEXT = 0xFFCDD6F4.toInt()
    val RED = 0xFFF38BA8.toInt()
    val PEACH = 0xFFFAB387.toInt()
    val YELLOW = 0xFFF9E2AF.toInt()
    val BLUE = 0xFF89B4FA.toInt()
    val MAUVE = 0xFFCBA6F7.toInt()
}

/** The accent colours the user can choose from. Red is the one the app starts with. */
enum class Accent(val argb: Int) {
    RED(Mocha.RED),
    MAUVE(Mocha.MAUVE),
    PEACH(Mocha.PEACH),
}
