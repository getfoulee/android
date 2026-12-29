package com.eno33.foulee

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/** Rules of docs/knowledge/FRENCH_WORDING.md, applied to every French string. */
class FrenchStringsTest {
    private val strings: Map<String, String> =
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/values-fr/strings.xml"))
            .let { doc ->
                listOf("string", "item").flatMap { tag ->
                    doc.getElementsByTagName(tag).let { nodes -> (0 until nodes.length).map { nodes.item(it) as Element } }
                }
            }
            .associate { key(it) to it.textContent }

    private fun key(e: Element) =
        if (e.tagName == "item") "${(e.parentNode as Element).getAttribute("name")}/${e.getAttribute("quantity")}" else e.getAttribute("name")

    private fun offenders(pattern: Regex): List<String> =
        strings.filterValues { pattern.containsMatchIn(it) }.keys.toList()

    @Test
    fun `the file is not empty`() = assertTrue(strings.isNotEmpty())

    @Test
    fun `no formal address`() =
        assertEquals(emptyList<String>(), offenders(Regex("\\b(vous|votre|vos)\\b", RegexOption.IGNORE_CASE)))

    @Test
    fun `fixed vocabulary`() {
        val banned = Regex("minutes bougées|série de jours|Health Connect", RegexOption.IGNORE_CASE)
        assertEquals(emptyList<String>(), offenders(banned))
    }

    @Test
    fun `no normal space before high punctuation`() =
        assertEquals(emptyList<String>(), offenders(Regex(" [:;?!]")))

    @Test
    fun `colons follow a no-break space`() {
        assertTrue(strings.getValue("privacy_read").contains(" :"))
        assertTrue(strings.getValue("privacy_why").contains(" :"))
    }
}
