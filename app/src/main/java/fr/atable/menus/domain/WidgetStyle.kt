package fr.atable.menus.domain

enum class WidgetFormat { LARGE, SMALL }

/** How one widget format looks. Colours are opaque ARGB values; [backgroundAlpha] goes from 0 to 100. */
data class WidgetStyle(
    val accent: Int,
    val background: Int,
    val backgroundAlpha: Int,
    val text: Int,
    val showImage: Boolean,
) {
    companion object {
        /** AMOLED black and red. Only the large format has room for an image by default. */
        fun default(format: WidgetFormat) = WidgetStyle(
            accent = 0xFFFF4545.toInt(),
            background = 0xFF000000.toInt(),
            backgroundAlpha = 100,
            text = 0xFFFFFFFF.toInt(),
            showImage = format == WidgetFormat.LARGE,
        )
    }
}
