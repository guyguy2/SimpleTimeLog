package com.deltatime.ui.util

import androidx.compose.ui.graphics.Color

fun parseColorHex(hex: String?): Color? {
    if (hex == null) return null
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (e: IllegalArgumentException) {
        null
    }
}
