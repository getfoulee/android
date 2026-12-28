package com.eno33.foulee

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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
    fun `every transfer section is declared`() {
        for (tag in listOf("cloud-backup", "device-transfer", "cross-platform-transfer")) {
            assertTrue("missing <$tag>", root.getElementsByTagName(tag).length > 0)
        }
    }
}
