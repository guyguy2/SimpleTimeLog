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
    fun stringsAndPluralsXmlContainNoBannedRawCharacters() {
        val content = locateResFile("values/strings.xml").readText(Charsets.UTF_8)
        assertFalse("strings.xml must not contain literal U+2014 em dash", content.contains('\u2014'))
        assertFalse("strings.xml must not contain &#8212; em dash entity", content.contains("&#8212;"))
        assertFalse(
            "strings.xml must not contain &#x2014; em dash entity",
            content.contains("&#x2014;", ignoreCase = true),
        )

        val entries = buildList {
            Regex("""<string\s+name="([^"]+)"[^>]*>([^<]+)</string>""").findAll(content).forEach {
                add("string:${it.groupValues[1]}" to it.groupValues[2])
            }
            Regex("""<plurals\s+name="([^"]+)"[^>]*>(.*?)</plurals>""", RegexOption.DOT_MATCHES_ALL)
                .findAll(content)
                .forEach { pluralMatch ->
                    val pluralName = pluralMatch.groupValues[1]
                    Regex("""<item\s+quantity="([^"]+)"[^>]*>([^<]+)</item>""")
                        .findAll(pluralMatch.groupValues[2])
                        .forEach { itemMatch ->
                            add("plurals:$pluralName[${itemMatch.groupValues[1]}]" to itemMatch.groupValues[2])
                        }
                }
        }

        val offenders = mutableListOf<String>()
        entries.forEach { (key, rawValue) ->
            val inner = if (rawValue.startsWith('"') && rawValue.endsWith('"') && rawValue.length >= 2) {
                rawValue.substring(1, rawValue.length - 1)
            } else {
                rawValue
            }
            if (inner.contains("...")) {
                offenders.add("$key contains raw '...' instead of &#8230;")
            }
            if (inner.contains('"')) {
                offenders.add("$key contains raw straight double quote instead of &#8220;/&#8221;")
            }
            val hasEmoji = inner.codePoints().anyMatch { cp ->
                cp in 0x1F300..0x1FAFF || cp in 0x2600..0x27BF
            }
            if (hasEmoji) {
                offenders.add("$key contains emoji code point")
            }
        }

        assertTrue(
            "strings.xml banned raw character violations:\n${offenders.joinToString("\n")}",
            offenders.isEmpty(),
        )
    }

    @Test
    fun stringsAndPluralsXmlHaveNoUnquotedLeadingOrTrailingSpaces() {
        val content = locateResFile("values/strings.xml").readText(Charsets.UTF_8)
        val offenders = mutableListOf<String>()

        fun checkEntry(key: String, value: String) {
            val startsWithSpace = value.startsWith(' ')
            val endsWithSpace = value.endsWith(' ')
            if ((startsWithSpace || endsWithSpace) && !(value.startsWith('"') && value.endsWith('"'))) {
                offenders.add(key)
            }
        }

        Regex("""<string\s+name="([^"]+)"[^>]*>([^<]+)</string>""").findAll(content).forEach { match ->
            checkEntry(match.groupValues[1], match.groupValues[2])
        }
        Regex("""<plurals\s+name="([^"]+)"[^>]*>(.*?)</plurals>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(content)
            .forEach { pluralMatch ->
                val pluralName = pluralMatch.groupValues[1]
                Regex("""<item\s+quantity="([^"]+)"[^>]*>([^<]+)</item>""")
                    .findAll(pluralMatch.groupValues[2])
                    .forEach { itemMatch ->
                        checkEntry("$pluralName[${itemMatch.groupValues[1]}]", itemMatch.groupValues[2])
                    }
            }

        assertTrue(
            "Unquoted leading/trailing whitespace is stripped by AAPT in entries: $offenders",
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
