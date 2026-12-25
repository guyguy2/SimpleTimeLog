package com.happypuppy.simpletimelog.ui.util

import androidx.compose.ui.graphics.Color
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
