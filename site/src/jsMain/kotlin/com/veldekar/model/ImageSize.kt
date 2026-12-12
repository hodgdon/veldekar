package com.veldekar.model

import androidx.compose.runtime.Immutable

private const val DIMENSION_SHIFT = 16
private const val DIMENSION_MASK = 0xFFFF

/**
 * Image dimensions packed into a single 32-bit [Int]:
 * upper 16 bits = width (0..65535), lower 16 bits = height (0..65535).
 *
 * Uses [Int] instead of [Long] because Kotlin/JS compiles [Long] to a heap-allocated object,
 * whereas a non-null [Int]-backed value class unboxes to a primitive JS number.
 */
@Immutable
value class ImageSize(val packedValue: Int) {
    constructor(width: Int, height: Int) : this(packImageSize(width, height))

    val width: Int get() = packedValue ushr DIMENSION_SHIFT
    val height: Int get() = packedValue and DIMENSION_MASK
    val isSpecified: Boolean get() = packedValue != 0
    val widthOrNull: Int? get() = if (isSpecified) width else null
    val heightOrNull: Int? get() = if (isSpecified) height else null

    companion object {
        val Unspecified: ImageSize = ImageSize(0)
        val StandardOg: ImageSize = ImageSize(1200, 630)
        val StandardCard: ImageSize = ImageSize(520, 273)
    }
}

private fun packImageSize(width: Int, height: Int): Int {
    require(width in 0..DIMENSION_MASK && height in 0..DIMENSION_MASK) {
        "ImageSize dimensions out of 16-bit range: ${width}x$height"
    }
    return (width shl DIMENSION_SHIFT) or (height and DIMENSION_MASK)
}
