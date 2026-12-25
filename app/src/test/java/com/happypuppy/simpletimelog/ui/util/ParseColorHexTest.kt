package com.happypuppy.simpletimelog.ui.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// android.graphics.Color.parseColor is a JNI gate, so this test runs under
// Robolectric to back the platform call. SDK is pinned via @Config to keep
// it deterministic across machines.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ParseColorHexTest {

    @Test
    fun `null hex returns null`() {
        assertNull(parseColorHex(null))
    }

    @Test
    fun `empty hex returns null`() {
        assertNull(parseColorHex(""))
    }

    @Test
    fun `malformed hex returns null`() {
        assertNull(parseColorHex("#ZZZZZZ"))
        assertNull(parseColorHex("not a color"))
        assertNull(parseColorHex("#FFF")) // 3-digit shorthand isn't supported by Color.parseColor
    }

    @Test
    fun `valid 6-digit hex parses to expected color`() {
        val parsed = parseColorHex("#FF5722")
        assertNotNull(parsed)
        // Expected ARGB: alpha 0xFF (Color.parseColor defaults), then RGB 0xFF5722
        assertEquals(Color(0xFFFF5722).toArgb(), parsed!!.toArgb())
    }

    @Test
    fun `valid 8-digit hex preserves alpha`() {
        val parsed = parseColorHex("#80FF5722")
        assertNotNull(parsed)
        assertEquals(Color(0x80FF5722).toArgb(), parsed!!.toArgb())
    }

    @Test
    fun `lowercase hex still parses`() {
        val parsed = parseColorHex("#ff5722")
        assertNotNull(parsed)
        assertEquals(Color(0xFFFF5722).toArgb(), parsed!!.toArgb())
    }
}
