package com.eno33.foulee

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/** Rules of docs/knowledge/FRENCH_WORDING.md, as functions of one string. */
object FrenchRules {
    private val formalPronoun = Regex("\\b(vous|votre|vos)\\b", RegexOption.IGNORE_CASE)
    private val imperativeEz = Regex("\\p{L}+ez(?![\\p{L}])", RegexOption.IGNORE_CASE)
    private val notImperative = setOf("chez", "assez", "nez")
    private val bannedVocabulary = Regex("minutes bougées|série|Health Connect", RegexOption.IGNORE_CASE)
    private const val NBSP = ' '
    private val noSpaceBefore = Regex("(?<=[\\p{L}\\p{N}»”’\"')\\]])[:;?!]")
    private val normalSpaceBefore = Regex(" [:;?!]")

    /** Rule 1: no "vous" form and no formal imperative ("-ez" verb). "rendez-vous" is a noun. */
    fun formalAddress(s: String): Boolean {
        val text = s.replace("rendez-vous", "", ignoreCase = true)
        return formalPronoun.containsMatchIn(text) ||
            imperativeEz.findAll(text).any { it.value.lowercase() !in notImperative }
    }

    /** Rule 2 and 3: fixed vocabulary. */
    fun bannedWording(s: String): Boolean = bannedVocabulary.containsMatchIn(s)

    /** Rule 4: `: ; ? !` need a no-break space before them, not a normal space and not nothing. */
    fun badHighPunctuation(s: String): Boolean =
        normalSpaceBefore.containsMatchIn(s) || noSpaceBefore.containsMatchIn(s)

    fun nbsp(s: String) = s.replace("&#160;", NBSP.toString())
}

class FrenchRulesTest {
    @Test
    fun `formal imperative is rejected`() {
        assertTrue(FrenchRules.formalAddress("Réessayez plus tard"))
        assertTrue(FrenchRules.formalAddress("Ouvrez les réglages"))
        assertTrue(FrenchRules.formalAddress("Votre objectif"))
    }

    @Test
    fun `informal wording and allowlisted words pass`() {
        assertFalse(FrenchRules.formalAddress("Réessaie plus tard"))
        assertFalse(FrenchRules.formalAddress("Chez toi, assez, le nez"))
        assertFalse(FrenchRules.formalAddress("Ton rendez-vous du jour"))
        assertFalse(FrenchRules.formalAddress("Rendez-vous demain"))
    }

    @Test
    fun `punctuation with nothing before it is rejected`() {
        assertTrue(FrenchRules.badHighPunctuation("Prêt?"))
        assertTrue(FrenchRules.badHighPunctuation("Total: 3"))
        assertTrue(FrenchRules.badHighPunctuation("Stop!"))
        assertTrue(FrenchRules.badHighPunctuation("« Oui»;"))
        assertTrue(FrenchRules.badHighPunctuation("Prêt ?"))
    }

    @Test
    fun `no-break space before punctuation passes`() {
        assertFalse(FrenchRules.badHighPunctuation("Prêt ?"))
        assertFalse(FrenchRules.badHighPunctuation(FrenchRules.nbsp("Total&#160;: 3")))
        assertFalse(FrenchRules.badHighPunctuation("Bonjour. Ça va"))
    }

    @Test
    fun `serie is banned anywhere`() {
        assertTrue(FrenchRules.bannedWording("Une série"))
        assertTrue(FrenchRules.bannedWording("Health Connect"))
        assertFalse(FrenchRules.bannedWording("jours d’affilée"))
    }
}

class FrenchStringsTest {
    private val strings: Map<String, String> =
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/values-fr/strings.xml"))
            .let { doc ->
                listOf("string", "item").flatMap { tag ->
                    doc.getElementsByTagName(tag).let { nodes -> (0 until nodes.length).map { nodes.item(it) as Element } }
                }
            }
            .let { all -> all.mapIndexed { i, e -> key(e, i) to e.textContent }.toMap() }

    private fun key(e: Element, index: Int) =
        if (e.tagName == "item") {
            "${(e.parentNode as Element).getAttribute("name")}/${e.getAttribute("quantity").ifEmpty { "$index" }}"
        } else {
            e.getAttribute("name")
        }

    private fun offenders(rule: (String) -> Boolean): List<String> =
        strings.filterValues(rule).keys.toList()

    @Test
    fun `the file is not empty`() = assertTrue(strings.isNotEmpty())

    @Test
    fun `no formal address`() = assertEquals(emptyList<String>(), offenders(FrenchRules::formalAddress))

    @Test
    fun `fixed vocabulary`() = assertEquals(emptyList<String>(), offenders(FrenchRules::bannedWording))

    @Test
    fun `high punctuation follows a no-break space`() =
        assertEquals(emptyList<String>(), offenders(FrenchRules::badHighPunctuation))
}
