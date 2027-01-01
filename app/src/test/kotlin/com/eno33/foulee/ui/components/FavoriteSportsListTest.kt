package com.eno33.foulee.ui.components

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w412dp-h915dp-notnight-mdpi")
class FavoriteSportsListTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private val toggled = mutableListOf<Sport>()
    private val three = FavoriteSports.of(setOf(Sport.Walking, Sport.Running, Sport.Hiking))

    private fun show(favorites: FavoriteSports) = rule.runOnUiThread {
        rule.activity.setContent {
            FouleeTheme { Column(Modifier.verticalScroll(rememberScrollState())) { FavoriteSportsList(favorites, onToggle = { toggled += it }) } }
        }
    }

    private fun state(label: String) =
        rule.onNodeWithText(label).performScrollTo().fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)

    private fun hint(label: String) =
        rule.onNodeWithText(label).fetchSemanticsNode().config.getOrNull(SemanticsActions.OnClick)?.label

    private val order = listOf(
        "Marche", "Course", "Randonnée", "Trail", "Renfo", "HIIT", "Yoga", "Rameur", "Elliptique", "Tapis", "Vélo",
        "Vélo d’intérieur", "Piscine", "Eau libre", "Triathlon", "Ski alpin", "Ski de fond", "Snowboard",
    )

    @Test
    fun `the 18 sports are listed in catalogue order and the favourites are ticked`() {
        show(three)
        val rows = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.StateDescription)).fetchSemanticsNodes()
        assertEquals(order, rows.map { it.config[SemanticsProperties.Text].single().text })
        assertEquals(Sport.entries.size, order.size)
        assertEquals(order.map { it to (it in listOf("Marche", "Course", "Randonnée")) }, order.map { it to (state(it) == "Favori") })
        assertEquals(setOf("Favori", "Pas favori"), order.mapNotNull { state(it) }.toSet())
    }

    @Test
    fun `a favourite listed late keeps its place`() {
        show(FavoriteSports.of(setOf(Sport.Snowboarding)))
        val walking = rule.onNodeWithText("Marche").getBoundsInRoot().top
        val snowboard = rule.onNodeWithText("Snowboard").performScrollTo().getBoundsInRoot().top
        assertTrue(walking < snowboard)
        assertEquals("Favori", state("Snowboard"))
    }

    @Test
    fun `a tap reports the sport`() {
        show(three)
        rule.onNodeWithText("Yoga").performScrollTo().performClick()
        rule.onNodeWithText("Marche").performClick()
        assertEquals(listOf(Sport.Yoga, Sport.Walking), toggled)
    }

    @Test
    fun `the note shows with one favourite only, and the row hint says so`() {
        show(FavoriteSports.Default)
        rule.onAllNodesWithText("Il te faut au moins un sport favori.").assertCountEquals(1)
        assertEquals("Il te faut au moins un sport favori.", hint("Marche"))
        assertEquals("Ajoute aux favoris", hint("Course"))
    }

    @Test
    fun `no note with two favourites and the hints follow the state`() {
        show(FavoriteSports.of(setOf(Sport.Walking, Sport.Running)))
        rule.onAllNodesWithText("Il te faut au moins un sport favori.").assertCountEquals(0)
        assertEquals("Retire des favoris", hint("Marche"))
        assertEquals("Ajoute aux favoris", hint("Yoga"))
    }

    @Test
    fun `rows are 48 dp high at least and are checkboxes`() {
        show(three)
        rule.onNodeWithText("Marche").assertHeightIsAtLeast(48.dp)
        rule.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assertCountEquals(Sport.entries.size)
    }

    @Test
    fun `rows expose a toggleable state`() {
        show(three)
        rule.onNodeWithText("Marche").assertIsOn()
        rule.onNodeWithText("Yoga").performScrollTo().assertIsOff()
    }

    @Test
    fun `the only favourite is on and says why it cannot be removed`() {
        show(FavoriteSports.Default)
        rule.onNodeWithText("Marche").assertIsOn()
        assertEquals("Il te faut au moins un sport favori.", hint("Marche"))
    }

    @Test
    @Config(qualifiers = "fr-w412dp-h915dp-night-mdpi", fontScale = 2f)
    fun `rows stay 48 dp high at font scale 2 in dark`() {
        show(three)
        for (label in order) rule.onNodeWithText(label).performScrollTo().assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `the icon starts 14 dp from the outer edge`() {
        show(three)
        val row = rule.onNodeWithText("Marche").getBoundsInRoot()
        val text = rule.onNodeWithText("Marche", useUnmergedTree = true).getBoundsInRoot()
        assertEquals((14 + 40 + 14).dp, text.left - row.left)
    }
}
