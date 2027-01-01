package com.eno33.foulee.ui.settings

import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import com.eno33.foulee.assertNoTextCut
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w412dp-h915dp-notnight-mdpi")
class AboutPageTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private var backs = 0

    private fun show(largestFont: Boolean = false) {
        rule.runOnUiThread {
            rule.activity.setContent {
                FouleeTheme {
                    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, if (largestFont) 2f else 1f)) {
                        AboutRoute("0.1.0", onBack = { backs++ })
                    }
                }
            }
        }
    }

    /** A browser that handles https addresses. */
    private fun installBrowser() {
        val browser = ComponentName("browser", "browser.Main")
        val filter = IntentFilter(Intent.ACTION_VIEW).apply {
            addCategory(Intent.CATEGORY_DEFAULT)
            addCategory(Intent.CATEGORY_BROWSABLE)
            addDataScheme("https")
        }
        shadowOf(rule.activity.packageManager).run {
            addActivityIfNotPresent(browser)
            addIntentFilterForActivity(browser, filter)
        }
    }

    @Test
    fun `shows the real version, the author and the licence under a heading`() {
        show()
        rule.onNode(isHeading() and hasText("About")).assertExists()
        rule.onNodeWithText("0.1.0").assertExists()
        rule.onNodeWithText("EnO33").assertExists()
        rule.onNodeWithText("MIT").assertExists()
        rule.onNodeWithText("Long press the version to copy it.").assertExists()
    }

    @Test
    fun `long press on the version copies it`() {
        show()
        rule.onNode(hasText("Version") and hasText("0.1.0")).performTouchInput { longClick() }
        val clip = (rule.activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip
        assertEquals("0.1.0", clip?.getItemAt(0)?.text?.toString())
    }

    @Test
    fun `a link starts a view intent on its https address`() {
        installBrowser()
        show()
        rule.onNode(hasText("Privacy policy") and hasClickAction()).performClick()
        val started = shadowOf(rule.activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals("https://getfoulee.app/en/privacy", started.dataString)
    }

    @Test
    fun `with no browser a tap does nothing and nothing crashes`() {
        show()
        rule.onNode(hasText("Source code") and hasClickAction()).performClick()
        assertNull(shadowOf(rule.activity).nextStartedActivity)
    }

    @Test
    fun `links say they open in the browser`() {
        show()
        val opensInBrowser = SemanticsMatcher("click label is Opens in the browser") {
            it.config.getOrNull(SemanticsActions.OnClick)?.label == "Opens in the browser"
        }
        listOf("Privacy policy", "Support", "Source code").forEach { rule.onNode(hasText(it) and opensInBrowser).assertExists() }
    }

    @Test
    fun `back button goes back`() {
        show()
        rule.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun `largest font scale cuts no text`() {
        show(largestFont = true)
        rule.assertNoTextCut()
    }
}
