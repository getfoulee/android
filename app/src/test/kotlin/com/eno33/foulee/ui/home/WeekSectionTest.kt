package com.eno33.foulee.ui.home

import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.KeptDays
import com.eno33.foulee.domain.PlannedDays
import com.eno33.foulee.domain.WeekDay
import com.eno33.foulee.domain.WeekDayState
import com.eno33.foulee.domain.WeekStrip
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.components.DayChipStyle
import com.eno33.foulee.ui.theme.FouleeTheme
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w320dp-h640dp-mdpi")
class WeekSectionTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private val tuesday = LocalDate.of(2026, 12, 29)
    private val goal = Goal(30, setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY))

    private fun show(week: WeekStrip, fontScale: Float = 1f) = rule.runOnUiThread {
        rule.activity.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                FouleeTheme { WeekSection(week, goal) }
            }
        }
    }

    private val keptMonday = WeekStrip.of(mapOf(tuesday.minusDays(1) to 40, tuesday to 18), goal, tuesday)

    @Test
    fun `each state draws its chip, and an upcoming rest day is dashed`() {
        val styles = keptMonday.days.map { chipStyle(it, goal) }
        assertEquals(
            listOf(
                DayChipStyle.Kept, DayChipStyle.Today, DayChipStyle.Upcoming, DayChipStyle.Upcoming,
                DayChipStyle.Upcoming, DayChipStyle.Rest, DayChipStyle.Rest,
            ),
            styles,
        )
        val missed = WeekDay(tuesday.minusDays(1), WeekDayState.Missed, isToday = false)
        assertEquals(DayChipStyle.Missed, chipStyle(missed, goal))
    }

    @Test
    fun `the count and the weekday names follow the target`() {
        show(keptMonday)
        rule.onNodeWithText("1/5 jours tenus", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Lun", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Mar", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("29", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `nothing recorded counts zero kept and shows the missed monday`() {
        show(WeekStrip.of(emptyMap(), goal, tuesday))
        rule.onNodeWithText("0/5 jours tenus", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("28", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `no planned day hides the count`() {
        // An empty chosen set means every day, so a week with no planned day is built by hand.
        val none = keptMonday.copy(keptDays = KeptDays(0), plannedDays = PlannedDays(0))
        show(none)
        rule.onNodeWithText("Ta semaine", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("0/0 jours tenus", useUnmergedTree = true).assertDoesNotExist()
        rule.onNode(hasContentDescription("Ta semaine")).assertExists()
        rule.onNode(hasContentDescription("Ta semaine, 0 jour tenu sur 0")).assertDoesNotExist()
    }

    @Test
    fun `talkback reads one element without click action`() {
        show(keptMonday)
        val node = rule.onNode(hasContentDescription("Ta semaine, 1 jour tenu sur 5"))
        node.assertHasNoClickAction()
        node.assertExists()
    }

    @Test
    @Config(qualifiers = "en-w320dp-h640dp-mdpi")
    fun `talkback in english`() {
        show(keptMonday)
        rule.onNode(hasContentDescription("Your week, 1 day kept out of 5")).assertExists()
        rule.onNodeWithText("Mon", useUnmergedTree = true).assertExists()
    }

    private fun bounds(text: String) = rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun chipBounds(description: String) =
        rule.onNode(hasContentDescription(description), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    @Test
    fun `gaps follow the target, 14 dp under the header, 8 dp under the name, 6 dp between columns`() {
        show(keptMonday)
        val density = rule.activity.resources.displayMetrics.density
        val title = bounds("Ta semaine")
        val monday = bounds("Lun")
        assertEquals(14f, (monday.top - title.bottom) / density, 0.6f)
        val chip = chipBounds("lundi 28")
        assertEquals(8f, (chip.top - monday.bottom) / density, 0.6f)
        assertEquals(6f, (chipBounds("mardi 29").left - chip.right) / density, 0.6f)
    }

    @Test
    fun `the title and the count share their first baseline`() {
        show(keptMonday)
        fun baseline(text: String): Float {
            val node = rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
            val results = mutableListOf<TextLayoutResult>()
            assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) ?: false)
            return node.boundsInRoot.top + results.single().getLineBaseline(0)
        }
        assertEquals(baseline("Ta semaine"), baseline("1/5 jours tenus"), 1f)
    }

    @Test
    fun `a kept today gets the ring style, another kept day does not`() {
        val keptToday = WeekStrip.of(mapOf(tuesday to 40), goal, tuesday)
        assertEquals(DayChipStyle.KeptToday, chipStyle(keptToday.days[1], goal))
        assertEquals(DayChipStyle.Kept, chipStyle(keptMonday.days[0], goal))
    }

    @Test
    fun `at 320 dp and font scale 2 the chips share one width within a pixel and nothing is cut`() {
        show(keptMonday, fontScale = 2f)
        val labels = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertTrue(labels.isNotEmpty())
        for (node in labels) {
            val results = mutableListOf<TextLayoutResult>()
            assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) ?: false)
            val layout = results.single()
            // didOverflowWidth compares with the layout width, not the node: check the lines against the node itself.
            val widest = (0 until layout.lineCount).maxOf { layout.getLineRight(it) }
            assertTrue("${layout.layoutInput.text} cut in width: $widest > ${node.size.width}", widest <= node.size.width + 1)
            assertFalse("${layout.layoutInput.text} cut in height", layout.didOverflowHeight)
        }
        val chipWidths = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .filter { it.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()?.let { d -> Regex("""\p{L}+ \d+""").matches(d) } == true }
            .map { it.size.width }
        assertEquals(7, chipWidths.size)
        // The 6 dp gaps leave 40.6 dp slots: the weights round some of them up by one pixel.
        assertTrue("chip widths $chipWidths", chipWidths.max() - chipWidths.min() <= 1)
    }
}
