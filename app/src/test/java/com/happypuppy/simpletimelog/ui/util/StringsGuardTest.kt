package com.happypuppy.simpletimelog.ui.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StringsGuardTest {

    private fun locateResFile(relative: String): File {
        val candidates = listOf(
            File("src/main/res/$relative"),
            File("app/src/main/res/$relative"),
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Could not locate $relative from ${File(".").absolutePath}")
    }

    @Test
    fun stringsXmlContainsNoEmDashCharactersOrEntities() {
        val content = locateResFile("values/strings.xml").readText(Charsets.UTF_8)
        assertFalse("strings.xml must not contain literal U+2014 em dash", content.contains('\u2014'))
        assertFalse("strings.xml must not contain &#8212; em dash entity", content.contains("&#8212;"))
        assertFalse(
            "strings.xml must not contain &#x2014; em dash entity",
            content.contains("&#x2014;", ignoreCase = true),
        )
    }

    @Test
    fun stringsXmlHasNoUnquotedLeadingOrTrailingSpaces() {
        val content = locateResFile("values/strings.xml").readText(Charsets.UTF_8)
        val pattern = Regex("""<string\s+name="([^"]+)"[^>]*>([^<]+)</string>""")
        val offenders = mutableListOf<String>()
        pattern.findAll(content).forEach { match ->
            val name = match.groupValues[1]
            val value = match.groupValues[2]
            val startsWithSpace = value.startsWith(' ')
            val endsWithSpace = value.endsWith(' ')
            if ((startsWithSpace || endsWithSpace) && !(value.startsWith('"') && value.endsWith('"'))) {
                offenders.add(name)
            }
        }
        assertTrue(
            "Unquoted leading/trailing whitespace is stripped by AAPT in strings: $offenders",
            offenders.isEmpty(),
        )
    }

    @Test
    fun dataExtractionRulesExcludeTransientShmAndRequireCloudEncryption() {
        val content = locateResFile("xml/data_extraction_rules.xml").readText(Charsets.UTF_8)
        assertFalse("data_extraction_rules.xml must not back up transient -shm file", content.contains("-shm"))
        assertTrue(
            "cloud-backup must set disableIfNoEncryptionCapabilities=\"true\"",
            content.contains("""disableIfNoEncryptionCapabilities="true""""),
        )
    }
}
