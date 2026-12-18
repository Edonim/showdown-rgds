package dev.adrian.showdown

enum class ThorDisplayKind {
    UPPER,
    LOWER
}

object ThorDisplayProfile {
    const val UPPER_WIDTH_PIXELS = 1920
    const val UPPER_HEIGHT_PIXELS = 1080
    const val LOWER_WIDTH_PIXELS = 1240
    const val LOWER_HEIGHT_PIXELS = 1080
    const val UPPER_DIAGONAL_MILLIMETRES = 152.4f
    const val LOWER_DIAGONAL_MILLIMETRES = 99.6f
    const val UPPER_WIDTH_MILLIMETRES = 132.83f
    const val UPPER_HEIGHT_MILLIMETRES = 74.72f
    const val LOWER_WIDTH_MILLIMETRES = 75.11f
    const val LOWER_HEIGHT_MILLIMETRES = 65.42f
    const val ENCLOSURE_WIDTH_MILLIMETRES = 150f
    const val ENCLOSURE_HEIGHT_MILLIMETRES = 94f
    const val ENCLOSURE_DEPTH_MILLIMETRES = 25.6f
    const val LOWER_MINIMUM_TEXT_SP = 18f
    const val COMPACT_MAX_LONG_SIDE_PIXELS = 900
    const val COMPACT_MINIMUM_TEXT_PIXELS = 14f

    fun isThorLowerDisplay(widthPixels: Int, heightPixels: Int): Boolean =
        (widthPixels == LOWER_WIDTH_PIXELS && heightPixels == LOWER_HEIGHT_PIXELS) ||
            (widthPixels == LOWER_HEIGHT_PIXELS && heightPixels == LOWER_WIDTH_PIXELS)

    /** Small 4:3 handheld panels such as the 640 x 480 screens of the Anbernic RG DS. */
    fun isCompactDisplay(widthPixels: Int, heightPixels: Int): Boolean =
        maxOf(widthPixels, heightPixels) <= COMPACT_MAX_LONG_SIDE_PIXELS

    fun kindFor(widthPixels: Int, heightPixels: Int): ThorDisplayKind = if (
        widthPixels <= 1400 && heightPixels >= 900 && widthPixels.toFloat() / heightPixels < 1.4f
    ) {
        ThorDisplayKind.LOWER
    } else {
        ThorDisplayKind.UPPER
    }

    fun physicalWidthMillimetres(kind: ThorDisplayKind): Float = when (kind) {
        ThorDisplayKind.UPPER -> UPPER_WIDTH_MILLIMETRES
        ThorDisplayKind.LOWER -> LOWER_WIDTH_MILLIMETRES
    }

    fun physicalHeightMillimetres(kind: ThorDisplayKind): Float = when (kind) {
        ThorDisplayKind.UPPER -> UPPER_HEIGHT_MILLIMETRES
        ThorDisplayKind.LOWER -> LOWER_HEIGHT_MILLIMETRES
    }

    fun minimumReadablePixels(
        widthPixels: Int,
        heightPixels: Int,
        scaledDensity: Float = 1f,
        minimumTextSp: Float = LOWER_MINIMUM_TEXT_SP
    ): Float = if (isCompactDisplay(widthPixels, heightPixels)) {
        COMPACT_MINIMUM_TEXT_PIXELS
    } else when (kindFor(widthPixels, heightPixels)) {
        ThorDisplayKind.UPPER -> 24f
        ThorDisplayKind.LOWER -> maxOf(32f, minimumTextSp * scaledDensity)
    }
}
