package com.happypuppy.simpletimelog.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TypographyGuardTest {

    @Test
    fun allFifteenMaterial3SlotsMeetHappyPuppyTypographyInvariants() {
        val t = AppTypography
        val displaySlots = listOf(
            "displayLarge" to t.displayLarge,
            "displayMedium" to t.displayMedium,
            "displaySmall" to t.displaySmall,
            "headlineLarge" to t.headlineLarge,
            "headlineMedium" to t.headlineMedium,
            "headlineSmall" to t.headlineSmall,
            "titleLarge" to t.titleLarge,
        )
        val bodyAndLabelSlots = listOf(
            "titleMedium" to t.titleMedium,
            "titleSmall" to t.titleSmall,
            "bodyLarge" to t.bodyLarge,
            "bodyMedium" to t.bodyMedium,
            "bodySmall" to t.bodySmall,
            "labelLarge" to t.labelLarge,
            "labelMedium" to t.labelMedium,
            "labelSmall" to t.labelSmall,
        )

        (displaySlots + bodyAndLabelSlots).forEach { (name, style) ->
            assertNotEquals("$name must not fall back to FontFamily.Default", FontFamily.Default, style.fontFamily)
            assertEquals("$name must leave color Unspecified", Color.Unspecified, style.color)
            assertTrue("$name must have positive fontSize", style.fontSize.value > 0f)
            assertTrue("$name must have positive lineHeight", style.lineHeight.value > 0f)
        }

        displaySlots.forEach { (name, style) ->
            val ratio = style.lineHeight.value / style.fontSize.value
            assertTrue("$name lineHeight ratio %.2f < 1.12".format(ratio), ratio >= 1.12f)
        }

        bodyAndLabelSlots.forEach { (name, style) ->
            val ratio = style.lineHeight.value / style.fontSize.value
            assertTrue("$name lineHeight ratio %.2f < 1.20".format(ratio), ratio >= 1.20f)
            val weight = style.fontWeight?.weight ?: FontWeight.Normal.weight
            assertTrue("$name weight $weight < 400", weight >= 400)
        }

        assertEquals("tnum", t.bodyMedium.tabular().fontFeatureSettings)
    }
}
