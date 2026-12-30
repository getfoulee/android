package com.eno33.foulee.ui.components

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.onRoot
import org.robolectric.annotation.GraphicsMode
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.compose.ui.test.onNodeWithContentDescription
import com.eno33.foulee.R
import com.eno33.foulee.assertNoTextCut
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w412dp-h915dp-notnight-mdpi")
class ComponentsTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private fun show(fontScale: Float = 1f, content: @Composable () -> Unit) {
        rule.runOnUiThread {
            rule.activity.setContent {
                val density = LocalDensity.current
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale),
                ) { FouleeTheme { Box(Modifier.width(412.dp)) { content() } } }
            }
        }
    }

    @Test
    fun `primary pill is 56 dp high at least and fills its parent`() {
        show { PrimaryPill("Continuer", onClick = {}, modifier = Modifier.fillMaxWidth()) }
        rule.onNodeWithText("Continuer").assertHeightIsAtLeast(56.dp).assertWidthIsEqualTo(412.dp)
    }

    @Test
    fun `pill wraps its text unless the caller gives it a width`() {
        show { Row { PrimaryPill("Continuer", onClick = {}) } }
        assertTrue(rule.onNodeWithText("Continuer").getUnclippedBoundsInRoot().width < 300.dp)
    }

    @Test
    fun `round button description sits on the icon and the merged node still clicks`() {
        show { RoundButton(R.drawable.ic_back, "Retour", onClick = {}) }
        rule.onNode(hasContentDescription("Retour") and hasClickAction()).assertExists()
        rule.onNode(hasContentDescription("Retour") and !hasClickAction(), useUnmergedTree = true).assertExists()
    }

    @Test
    fun `primary pill grows around its text at font scale 2`() {
        show(fontScale = 2f) { PrimaryPill("Autoriser l'accès", onClick = {}) }
        val node = rule.onNodeWithText("Autoriser l'accès").assertHeightIsAtLeast(56.dp)
        val layout = rule.assertNoTextCut(expected = 1).single()
        assertTrue(node.fetchSemanticsNode().size.height >= layout.size.height + 24)
    }

    @Test
    fun `secondary pill is 56 dp high at least`() {
        show { SecondaryPill("Ouvrir", onClick = {}) }
        rule.onNodeWithText("Ouvrir").assertHeightIsAtLeast(56.dp)
    }

    @Test
    fun `disabled pill ignores taps and is announced as disabled`() {
        var clicks = 0
        show { PrimaryPill("Non", onClick = { clicks++ }, enabled = false) }
        rule.onNodeWithText("Non").performClick().assertIsNotEnabled()
        assertEquals(0, clicks)
    }

    @Test
    fun `enabled pill calls onClick`() {
        var clicks = 0
        show { SecondaryPill("Oui", onClick = { clicks++ }) }
        rule.onNodeWithText("Oui").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `round button drawn at 40 dp has a 48 dp touch target and reads as a button`() {
        var clicks = 0
        show { RoundButton(R.drawable.ic_back, "Retour", onClick = { clicks++ }, size = 40.dp) }
        val node = rule.onNodeWithContentDescription("Retour")
        node.assertTouchHeightIsEqualTo(48.dp)
        node.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, androidx.compose.ui.semantics.Role.Button))
        node.performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `settings icon exists`() {
        show { RoundButton(R.drawable.ic_settings, "Réglages", onClick = {}) }
        rule.onNode(hasContentDescription("Réglages")).assertExists()
    }

    @Test
    fun `eyebrow is a heading in capitals`() {
        show { SectionEyebrow("Jours") }
        rule.onNodeWithText("JOURS").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    @Test
    fun `card section shows title content and footer`() {
        show { CardSection("Objectif", "Une note") { androidx.compose.material3.Text("Dedans") } }
        rule.onNodeWithText("OBJECTIF").assertExists()
        rule.onNodeWithText("Dedans").assertExists()
        rule.onNodeWithText("Une note").assertExists()
    }

    private fun cornerRed(shape: Shape?): Float {
        show {
            val box = @Composable { Box(Modifier.width(100.dp).height(60.dp)) }
            if (shape == null) CardSection(null, null) { box() } else CardSection(null, null, shape = shape) { box() }
        }
        return rule.onRoot().captureToImage().toPixelMap()[5, 5].red
    }

    @Test
    fun `card section clips at the card radius by default and at a given shape`() {
        val default = cornerRed(null)
        // At (5, 5) a 22 dp corner has not reached the card fill yet, a 16 dp one has.
        assertEquals(cornerRed(RoundedCornerShape(22.dp)), default, 0f)
        assertTrue(default != cornerRed(RoundedCornerShape(16.dp)))
    }

    @Test
    fun `card section without title or footer shows only the content`() {
        show { CardSection(null, null) { androidx.compose.material3.Text("Seul") } }
        rule.onNodeWithText("Seul").assertExists()
        assertFalse(rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun `components hold no colour sp or radius literal`() {
        val files = componentsDir().listFiles { f -> f.extension == "kt" }.orEmpty()
        assertTrue("no component file found", files.isNotEmpty())
        val colors = "White|Black|Red|Green|Blue|Yellow|Cyan|Magenta|Gray|LightGray|DarkGray"
        val banned = Regex("""Color\(\s*(0x|red\s*=)|Color\.($colors)\b|\d\.?\d*\.sp\b|RoundedCornerShape\(\s*\d""")
        assertEquals(emptyList<String>(), files.filter { banned.containsMatchIn(it.readText()) }.map { it.name })
    }

    /** Walks up from the compiled test classes, so the working directory does not matter. */
    private fun componentsDir(): java.io.File {
        val start = java.io.File(checkNotNull(ComponentsTest::class.java.getResource("ComponentsTest.class")).toURI())
        return generateSequence(start) { it.parentFile }
            .map { java.io.File(it, "src/main/kotlin/com/eno33/foulee/ui/components") }
            .first { it.isDirectory }
    }
}
