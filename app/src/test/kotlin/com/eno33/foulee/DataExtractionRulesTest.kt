package com.eno33.foulee

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class DataExtractionRulesTest {
    private val root =
        DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(File("src/main/res/xml/data_extraction_rules.xml"))
            .documentElement

    @Test
    fun `no rule section includes any data`() {
        assertEquals(0, root.getElementsByTagName("include").length)
    }

    @Test
    fun `every transfer section excludes every domain`() {
        for (tag in listOf("cloud-backup", "device-transfer", "cross-platform-transfer")) {
            val sections = root.getElementsByTagName(tag)
            assertTrue("missing <$tag>", sections.length > 0)
            for (i in 0 until sections.length) {
                val excludes = (sections.item(i) as Element).getElementsByTagName("exclude")
                // A path-scoped exclude covers one folder, not the whole domain.
                val excluded =
                    (0 until excludes.length)
                        .map { excludes.item(it) as Element }
                        .filter { !it.hasAttribute("path") }
                        .map { it.getAttribute("domain") }
                val missing = DOMAINS - excluded.toSet()
                assertTrue("<$tag> does not exclude domains $missing", missing.isEmpty())
            }
        }
    }

    private companion object {
        // Source: https://developer.android.com/identity/data/autobackup (domain attribute values).
        val DOMAINS =
            listOf(
                "root", "file", "database", "sharedpref", "external",
                "device_root", "device_file", "device_database", "device_sharedpref",
            )
    }
}
