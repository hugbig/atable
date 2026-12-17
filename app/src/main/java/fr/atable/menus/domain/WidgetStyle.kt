package fr.atable.menus.domain

enum class WidgetFormat { LARGE, SMALL }

/** Opacity, out of 255, of the secondary lines, so that the dish name stands out. */
const val SECONDARY_TEXT_ALPHA = 0xB3

/** Opacity, out of 255, of the image when it lies under the text of the small widget. */
const val SMALL_IMAGE_ALPHA = 89

/** How one widget format looks. Colours are opaque ARGB values; [backgroundAlpha] goes from 0 to 100. */
data class WidgetStyle(
    val accent: Int,
    val background: Int,
    val backgroundAlpha: Int,
    val text: Int,
    val showImage: Boolean,
) {
    companion object {
        /**
         * The Mocha background and text with the [accent] of the app. Only the large format has
         * room for an image by default.
         */
        fun default(format: WidgetFormat, accent: Accent = Accent.RED) = WidgetStyle(
            accent = accent.argb,
            background = Mocha.BASE,
            backgroundAlpha = 100,
            text = Mocha.TEXT,
            showImage = format == WidgetFormat.LARGE,
        )
    }
}
