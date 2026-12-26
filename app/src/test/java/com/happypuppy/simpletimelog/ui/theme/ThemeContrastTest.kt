package com.happypuppy.simpletimelog.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.happypuppy.simpletimelog.ui.screens.cards.TRACKER_COLOR_OPTIONS
import com.happypuppy.simpletimelog.ui.screens.cards.colorChipCheckTint
import com.happypuppy.simpletimelog.ui.util.contrastTintFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ThemeContrastTest {

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val l1 = foreground.luminance().toDouble()
        val l2 = background.luminance().toDouble()
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun verifyScheme(name: String, scheme: ColorScheme) {
        val pairs = listOf(
            "onPrimary / primary" to (scheme.onPrimary to scheme.primary),
            "onPrimaryContainer / primaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer),
            "onSecondary / secondary" to (scheme.onSecondary to scheme.secondary),
            "onSecondaryContainer / secondaryContainer" to (scheme.onSecondaryContainer to scheme.secondaryContainer),
            "onTertiary / tertiary" to (scheme.onTertiary to scheme.tertiary),
            "onTertiaryContainer / tertiaryContainer" to (scheme.onTertiaryContainer to scheme.tertiaryContainer),
            "onError / error" to (scheme.onError to scheme.error),
            "onErrorContainer / errorContainer" to (scheme.onErrorContainer to scheme.errorContainer),
            "onSurface / surface" to (scheme.onSurface to scheme.surface),
            "onSurfaceVariant / surface" to (scheme.onSurfaceVariant to scheme.surface),
            "onSurface / surfaceContainerLow" to (scheme.onSurface to scheme.surfaceContainerLow),
            "onSurfaceVariant / surfaceContainerLow" to (scheme.onSurfaceVariant to scheme.surfaceContainerLow),
            "onSurface / surfaceContainerHigh" to (scheme.onSurface to scheme.surfaceContainerHigh),
            "onSurfaceVariant / surfaceContainerHigh" to (scheme.onSurfaceVariant to scheme.surfaceContainerHigh),
            "onSurfaceVariant / surfaceContainer" to (scheme.onSurfaceVariant to scheme.surfaceContainer),
            "onSurfaceVariant / surfaceVariant" to (scheme.onSurfaceVariant to scheme.surfaceVariant),
            "primary / surface" to (scheme.primary to scheme.surface),
            "primary / surfaceContainerLow" to (scheme.primary to scheme.surfaceContainerLow),
            "primary / secondaryContainer" to (scheme.primary to scheme.secondaryContainer),
            "error / surfaceContainerLow" to (scheme.error to scheme.surfaceContainerLow),
        )
        pairs.forEach { (label, colors) ->
            val ratio = contrastRatio(colors.first, colors.second)
            assertTrue(
                "$name $label contrast ratio was %.2f (< 4.5:1)".format(ratio),
                ratio >= 4.5,
            )
        }
    }

    @Test
    fun lightColorSchemeMeetsWcagAa() {
        verifyScheme("Light", LightColorScheme)
    }

    @Test
    fun darkColorSchemeMeetsWcagAa() {
        verifyScheme("Dark", DarkColorScheme)
    }

    @Test
    fun colorChipCheckTintMeetsWcagAaOnAllSwatches() {
        TRACKER_COLOR_OPTIONS.forEach { (hex, _) ->
            if (hex != null) {
                val rgb = hex.removePrefix("#").toLong(16)
                val swatch = Color(
                    red = ((rgb shr 16) and 0xFF).toInt(),
                    green = ((rgb shr 8) and 0xFF).toInt(),
                    blue = (rgb and 0xFF).toInt(),
                )
                val tint = colorChipCheckTint(swatch)
                val ratio = contrastRatio(tint, swatch)
                assertTrue(
                    "ColorChip $hex check tint contrast ratio was %.2f (< 4.5:1)".format(ratio),
                    ratio >= 4.5,
                )
            }
        }
    }

    @Test
    fun contrastTintForMeetsWcagAaOnAllBarColorsAndThemePrimaries() {
        val colors = TRACKER_COLOR_OPTIONS.mapNotNull { (hex, _) ->
            hex?.let {
                val rgb = it.removePrefix("#").toLong(16)
                it to Color(
                    red = ((rgb shr 16) and 0xFF).toInt(),
                    green = ((rgb shr 8) and 0xFF).toInt(),
                    blue = (rgb and 0xFF).toInt(),
                )
            }
        } + listOf(
            "LightPrimary" to LightColorScheme.primary,
            "DarkPrimary" to DarkColorScheme.primary,
        )
        colors.forEach { (label, bg) ->
            val ink = contrastTintFor(bg)
            val ratio = contrastRatio(ink, bg)
            assertTrue(
                "contrastTintFor($label) contrast ratio was %.2f (< 4.5:1)".format(ratio),
                ratio >= 4.5,
            )
        }
    }

    @Test
    fun splashColorsMatchLightAndDarkThemeSurfaces() {
        fun locateResFile(relative: String): File = listOf(
            File("src/main/res/$relative"),
            File("app/src/main/res/$relative"),
        ).firstOrNull { it.exists() }
            ?: error("Could not locate $relative from ${File(".").absolutePath}")

        fun extractColorHex(file: File, colorName: String): String {
            val regex = Regex("""<color\s+name="$colorName">\s*(#[0-9A-Fa-f]{6,8})\s*</color>""")
            return regex.find(file.readText(Charsets.UTF_8))?.groupValues?.get(1)?.uppercase()
                ?: error("Missing color $colorName in ${file.path}")
        }

        fun Color.toHexRgb(): String = String.format("#%06X", toArgb() and 0xFFFFFF)

        val lightColorsXml = locateResFile("values/colors.xml")
        val darkColorsXml = locateResFile("values-night/colors.xml")

        assertEquals(
            LightColorScheme.surface.toHexRgb(),
            extractColorHex(lightColorsXml, "splash_background"),
        )
        assertEquals(
            DarkColorScheme.surface.toHexRgb(),
            extractColorHex(darkColorsXml, "splash_background"),
        )

        val iconBgHex = extractColorHex(lightColorsXml, "splash_icon_background")
        val rgb = iconBgHex.removePrefix("#").toLong(16)
        val iconBg = Color(
            red = ((rgb shr 16) and 0xFF).toInt(),
            green = ((rgb shr 8) and 0xFF).toInt(),
            blue = (rgb and 0xFF).toInt(),
        )
        val iconContrast = contrastRatio(Color.White, iconBg)
        assertTrue(
            "splash_icon_background $iconBgHex contrast against white was %.2f (< 4.5:1)".format(iconContrast),
            iconContrast >= 4.5,
        )
    }
}
