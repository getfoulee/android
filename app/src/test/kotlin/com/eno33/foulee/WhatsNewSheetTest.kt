package com.eno33.foulee

import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.ui.whatsnew.WhatsNewContent
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en")
class WhatsNewSheetTest {
    private fun shown(onClose: () -> Unit = {}, check: androidx.compose.ui.test.AndroidComposeUiTest<PrivacyActivity>.() -> Unit) =
        runAndroidComposeUiTest<PrivacyActivity> {
            // PrivacyActivity sets its own content; this replaces it, as the picture helper does.
            runOnUiThread { requireNotNull(activity).setContent { FouleeTheme { WhatsNewContent(sampleRelease, onClose) } } }
            check()
        }

    @Test
    fun showsVersionTitleAndEveryNote() = shown {
        onNodeWithText("VERSION 1.76").assertIsDisplayed()
        onNodeWithText("Every sport counts toward your streak").assertExists()
        onNodeWithText("The app has no internet access.", substring = true).assertExists()
    }

    @Test
    fun titleIsAHeading() = shown {
        onNodeWithText("What’s new").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    @Test
    fun closeButtonCloses() {
        var closed = 0
        shown(onClose = { closed++ }) { onNodeWithContentDescription("Close").performClick() }
        assertEquals(1, closed)
    }
}
