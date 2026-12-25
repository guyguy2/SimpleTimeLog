package com.happypuppy.simpletimelog.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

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
            "primary / surface" to (scheme.primary to scheme.surface),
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
}
