package dev.adrian.showdown

import android.graphics.Color

enum class UiThemeMode(val label: String) {
    CLASSIC("Classic blue"),
    BLACK_WHITE("Black & White")
}

/**
 * Black & White interface theme. The blue/teal/violet/pink chrome colours become neutral greys with the same
 * brightness (slightly stretched for contrast); greens, yellows, oranges and reds, which carry meaning
 * (HP, status, warnings), are left untouched. Mapping a grey again returns the same grey.
 */
object UiTheme {
    @Volatile
    var mode: UiThemeMode = UiThemeMode.BLACK_WHITE

    fun map(color: Int): Int {
        if (mode == UiThemeMode.CLASSIC) return color
        val alpha = color ushr 24 and 0xFF
        val red = color shr 16 and 0xFF
        val green = color shr 8 and 0xFF
        val blue = color and 0xFF
        val max = maxOf(red, green, blue)
        val min = minOf(red, green, blue)
        if (max == 0) return color
        val delta = max - min
        if (delta.toFloat() / max < 0.10f) return color
        val hue = when (max) {
            red -> 60f * (((green - blue).toFloat() / delta) + if (green < blue) 6f else 0f)
            green -> 60f * (((blue - red).toFloat() / delta) + 2f)
            else -> 60f * (((red - green).toFloat() / delta) + 4f)
        }
        if (hue < 140f || hue > 345f) return color
        val brightness = (0.299f * red + 0.587f * green + 0.114f * blue) / 255f
        val stretched = ((brightness - 0.5f) * 1.2f + 0.5f).coerceIn(0f, 1f)
        val grey = (stretched * 255f + 0.5f).toInt()
        return (alpha shl 24) or (grey shl 16) or (grey shl 8) or grey
    }

    fun fromName(name: String?): UiThemeMode = UiThemeMode.values().firstOrNull { it.name == name } ?: UiThemeMode.BLACK_WHITE
}

/** Drop-in replacement for android.graphics.Color in the interface files: colours go through [UiTheme]. */
object ThemedColor {
    const val WHITE = Color.WHITE
    const val BLACK = Color.BLACK
    const val TRANSPARENT = Color.TRANSPARENT

    fun argb(alpha: Int, red: Int, green: Int, blue: Int): Int = UiTheme.map(Color.argb(alpha, red, green, blue))
    fun rgb(red: Int, green: Int, blue: Int): Int = UiTheme.map(Color.rgb(red, green, blue))
    fun alpha(color: Int): Int = Color.alpha(color)
    fun red(color: Int): Int = Color.red(color)
    fun green(color: Int): Int = Color.green(color)
    fun blue(color: Int): Int = Color.blue(color)
    fun luminance(color: Int): Float = Color.luminance(color)
}