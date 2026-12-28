package com.eno33.foulee

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import com.eno33.foulee.usecase.AccessState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en")
class MainActivityAccessTest {
    private val fake = FakeAccess(AccessState.Granted)

    @get:Rule(order = 0)
    val install = FakeAccessRule(fake)

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `granted shows the granted content`() {
        rule.onNodeWithText("Foulée").assertExists()
        rule.onNodeWithText("Allow access").assertDoesNotExist()
    }

    @Test
    fun `access removed while in the background shows the missing state on return`() {
        rule.onNodeWithText("Foulée").assertExists()
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        fake.next = AccessState.Missing
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
        rule.onNodeWithText("Allow access").assertExists()
        rule.onNodeWithText("Open Health Connect settings").assertExists()
    }
}
