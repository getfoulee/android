package com.eno33.foulee.ui.firstlaunch

import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.eno33.foulee.assertNoTextCut
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w412dp-h915dp-night-mdpi")
class SportsStepTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private var continues = 0
    private val toggled = mutableListOf<Sport>()

    private fun show(fontScale: Float = 1f, favorites: FavoriteSports = FavoriteSports.Default) = rule.runOnUiThread {
        rule.activity.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                FouleeTheme { SportsStep(favorites, onToggle = { toggled += it }, onContinue = { continues++ }) }
            }
        }
    }

    @Test
    fun `shows the indicator, the title as the only heading, the line and the pill`() {
        show()
        rule.onNodeWithContentDescription("Étape 1 sur 3").assertIsDisplayed()
        rule.onNode(isHeading()).assertTextEquals("Quels sont\ntes sports\u00A0?")
        rule.onAllNodes(isHeading()).assertCountEquals(1)
        rule.onNodeWithText("Coche tes favoris\u00A0: ils passent en tête. Tes jours d’affilée, eux, comptent toutes tes activités.").assertIsDisplayed()
        rule.onNodeWithText("Continuer").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `continue fires once and a row reports its sport`() {
        show()
        rule.onNodeWithText("Continuer").performClick()
        rule.onNodeWithText("Course").performClick()
        assertEquals(1, continues)
        assertEquals(listOf(Sport.Running), toggled)
    }

    @Test
    fun `at font scale 2 in dark nothing is cut and the pill stays reachable`() {
        show(fontScale = 2f)
        rule.assertNoTextCut()
        rule.onNodeWithText("Continuer").assertIsDisplayed()
    }
}
