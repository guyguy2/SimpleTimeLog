package com.happypuppy.simpletimelog.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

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

    @Test
    fun uiSourcesContainNoHardcodedSpColorHexOrRawUiTextLiterals() {
        val uiRoot = listOf(
            File("src/main/java/com/happypuppy/simpletimelog/ui"),
            File("app/src/main/java/com/happypuppy/simpletimelog/ui"),
        ).firstOrNull { it.isDirectory }
            ?: error("Could not locate ui source dir from ${File(".").absolutePath}")

        val spRegex = Regex("""\b\d+(\.\d+)?\.sp\b""")
        val colorHexRegex = Regex("""\bColor\(0x[0-9A-Fa-f]+""")
        val rawTextRegex = Regex("""\bText\(\s*(?:text\s*=\s*)?"""")

        val violations = mutableListOf<String>()
        uiRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filterNot { file ->
                val normalized = file.path.replace(File.separatorChar, '/')
                normalized.contains("/ui/theme/")
            }
            .forEach { file ->
                file.readLines(Charsets.UTF_8).forEachIndexed { idx, line ->
                    val lineNum = idx + 1
                    val code = line.substringBefore("//")
                    if (spRegex.containsMatchIn(code)) {
                        violations.add("${file.name}:$lineNum hardcoded .sp literal")
                    }
                    if (colorHexRegex.containsMatchIn(code)) {
                        violations.add("${file.name}:$lineNum hardcoded Color(0x...) literal")
                    }
                    if (rawTextRegex.containsMatchIn(code)) {
                        violations.add("${file.name}:$lineNum hardcoded Text(\"...\") literal")
                    }
                }
            }

        assertTrue(
            "UI source guard violations found:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }
}
