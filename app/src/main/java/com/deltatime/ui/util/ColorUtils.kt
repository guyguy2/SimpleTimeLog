package com.deltatime.ui.util

import androidx.compose.ui.graphics.Color

fun parseColorHex(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (e: IllegalArgumentException) {
        null
    } catch (e: IndexOutOfBoundsException) {
        // Color.parseColor throws StringIndexOutOfBoundsException on inputs like
        // "#" — broaden the catch so callers always get a clean null fallback.
        null
    }
}
