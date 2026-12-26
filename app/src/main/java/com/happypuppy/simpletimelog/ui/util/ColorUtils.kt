package com.happypuppy.simpletimelog.ui.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.core.graphics.toColorInt

fun parseColorHex(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    return try {
        Color(hex.toColorInt())
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: IndexOutOfBoundsException) {
        null
    }
}

/**
 * Returns WCAG AA high-contrast foreground ink (Black or White) for an arbitrary swatch color,
 * using the standard relative luminance threshold sqrt(1.05 * 0.05) - 0.05 = 0.179.
 */
fun contrastTintFor(backgroundColor: Color): Color =
    if (backgroundColor.luminance() > 0.179f) Color.Black else Color.White
