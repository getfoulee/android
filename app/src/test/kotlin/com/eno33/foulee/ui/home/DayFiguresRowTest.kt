package com.eno33.foulee.ui.home

import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import com.eno33.foulee.assertNoTextCut
import com.eno33.foulee.textLayouts
import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.Reading
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fr-rFR")
class DayFiguresRowTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private fun show(distance: Reading<Distance>?, energy: Reading<Energy>?, fontScale: Float? = null) = rule.runOnUiThread {
        rule.activity.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale ?: density.fontScale)) {
                FouleeTheme { DayFiguresRow(distance, energy) }
            }
        }
    }

    private fun texts() = rule.textLayouts().map { it.layoutInput.text.text }

    private val value = Reading.Value(Distance(4_100.0))
    private val kcal = Reading.Value(Energy(286.4))

    @Test
    fun `known figures read in the unit of the region`() {
        show(value, kcal)
        assertEquals(listOf("4,1 km", "286 kcal"), texts())
    }

    @Test
    @Config(qualifiers = "en-rUS")
    fun `english in the US reads miles`() {
        show(value, kcal)
        assertEquals(listOf("2.5 mi", "286 kcal"), texts())
    }

    @Test
    fun `no data reads the zero the domain writes`() {
        show(Reading.NoData, Reading.NoData)
        assertEquals(listOf("0,0 km", "0 kcal"), texts())
    }

    @Test
    fun `a refused, unavailable, failed or unanswered figure is a dash in its cell only`() {
        for (unknown in listOf(Reading.Refused, Reading.Unavailable, Reading.Failed, null)) {
            show(unknown, kcal)
            assertEquals(listOf("—", "286 kcal"), texts())
            show(value, unknown)
            assertEquals(listOf("4,1 km", "—"), texts())
        }
        show(Reading.Refused, Reading.Refused)
        assertEquals(listOf("—", "—"), texts())
    }

    @Test
    fun `each cell speaks its name and its figure`() {
        show(value, kcal)
        rule.onNode(hasContentDescription("À pied, 4,1 kilomètres")).assertIsDisplayed()
        rule.onNode(hasContentDescription("Calories, 286 kcal")).assertIsDisplayed()
    }

    @Test
    fun `an unknown figure speaks unavailable`() {
        show(Reading.Failed, null)
        rule.onNode(hasContentDescription("À pied, indisponible")).assertIsDisplayed()
        rule.onNode(hasContentDescription("Calories, indisponible")).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "en-rUS")
    fun `english speaks miles and the English names`() {
        show(value, kcal)
        rule.onNode(hasContentDescription("On foot, 2.5 miles")).assertIsDisplayed()
        rule.onNode(hasContentDescription("Calories, 286 kcal")).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "fr-rFR-w320dp-h640dp")
    fun `at font scale 2 the values stay whole on one line`() {
        show(Reading.Value(Distance(1_234_500.0)), Reading.Value(Energy(12_345.0)), fontScale = 2f)
        for (layout in rule.assertNoTextCut(expected = 2)) assertEquals(1, layout.lineCount)
    }
}
