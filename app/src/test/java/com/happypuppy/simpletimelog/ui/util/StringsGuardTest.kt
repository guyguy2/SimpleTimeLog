package com.happypuppy.simpletimelog.ui.util

import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File

class StringsGuardTest {

    @Test
    fun stringsXmlContainsNoEmDashCharactersOrEntities() {
        val candidates = listOf(
            File("src/main/res/values/strings.xml"),
            File("app/src/main/res/values/strings.xml"),
        )
        val stringsFile = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate strings.xml from ${File(".").absolutePath}")

        val content = stringsFile.readText(Charsets.UTF_8)
        assertFalse("strings.xml must not contain literal U+2014 em dash", content.contains('\u2014'))
        assertFalse("strings.xml must not contain &#8212; em dash entity", content.contains("&#8212;"))
        assertFalse(
            "strings.xml must not contain &#x2014; em dash entity",
            content.contains("&#x2014;", ignoreCase = true),
        )
    }
}
