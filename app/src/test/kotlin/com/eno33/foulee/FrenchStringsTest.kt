package com.eno33.foulee

import java.io.File
import java.io.InputStream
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
    private val bannedVocabulary = Regex("minutes bougées|\\bséries?\\b|Health Connect", RegexOption.IGNORE_CASE)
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
}

/** Every `<string>` and each `<item>`, keyed by name, `parent/quantity` or `parent/position` in its parent. */
fun parseStrings(xml: InputStream): Map<String, String> {
    val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml)
    fun elements(tag: String) = doc.getElementsByTagName(tag).let { n -> (0 until n.length).map { n.item(it) as Element } }
    val items = elements("item").groupBy { it.parentNode as Element }.flatMap { (parent, list) ->
        list.mapIndexed { i, e -> "${parent.getAttribute("name")}/${e.getAttribute("quantity").ifEmpty { "$i" }}" to e.textContent }
    }
    return elements("string").map { it.getAttribute("name") to it.textContent }.plus(items).toMap()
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
        assertFalse(FrenchRules.badHighPunctuation("Total : 3"))
        assertFalse(FrenchRules.badHighPunctuation("Bonjour. Ça va"))
    }

    @Test
    fun `serie is banned as a word`() {
        assertTrue(FrenchRules.bannedWording("Une série"))
        assertTrue(FrenchRules.bannedWording("Health Connect"))
        assertFalse(FrenchRules.bannedWording("jours d’affilée"))
        assertFalse(FrenchRules.bannedWording("C’est sérieux"))
    }
}

class ParseStringsTest {
    private fun parse(body: String) = parseStrings("<resources>$body</resources>".byteInputStream())

    @Test
    fun `array and plurals items are checked with a key each`() {
        val offenders = parse(
            """<string-array name="tips"><item>Réessaie</item><item>Réessayez</item></string-array>
               <plurals name="days"><item quantity="one">Un jour</item><item quantity="other">Votre jour</item></plurals>""",
        ).filterValues(FrenchRules::formalAddress).keys
        assertEquals(setOf("tips/1", "days/other"), offenders)
    }

    @Test
    fun `character reference becomes a no-break space`() =
        assertEquals("Total : 3", parse("""<string name="a">Total&#160;: 3</string>""")["a"])
}

class FrenchStringsTest {
    private val strings = parseStrings(File("src/main/res/values-fr/strings.xml").inputStream())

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
