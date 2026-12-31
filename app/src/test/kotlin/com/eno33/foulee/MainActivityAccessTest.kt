package com.eno33.foulee

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.health.connect.client.HealthConnectClient
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import com.eno33.foulee.usecase.AccessState
import com.eno33.foulee.usecase.AskedRead
import com.eno33.foulee.usecase.HistoryAccess
import com.eno33.foulee.usecase.HistoryLimit
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en", application = TestApplication::class)
class MainActivityAccessTest {
    private val app get() = ApplicationProvider.getApplicationContext<TestApplication>()
    private val fake get() = app.access

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun resumeWith(state: AccessState) {
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        fake.next = state
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
    }

    @Test
    fun `granted shows the home screen`() {
        rule.onNodeWithText("Nothing since", substring = true, useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Allow access").assertDoesNotExist()
    }

    @Test
    fun `access removed while in the background shows the missing state on return`() {
        rule.onNodeWithText("Nothing since", substring = true, useUnmergedTree = true).assertExists()
        resumeWith(AccessState.Missing)
        rule.onNodeWithText("Allow access").assertExists()
    }

    @Test
    fun `missing gives the history a chance to clear the anchor`() {
        var calls = 0
        app.history = object : HistoryLimit {
            override suspend fun access(): HistoryAccess {
                calls++
                return HistoryAccess.NotAllowed
            }
        }
        resumeWith(AccessState.Missing)
        assertTrue(calls > 0)
    }

    @Test
    fun `missing with a failed history offers a retry, not allow access`() {
        app.history = object : HistoryLimit {
            override suspend fun access() = HistoryAccess.Failed
        }
        resumeWith(AccessState.Missing)
        rule.onNodeWithText("Allow access").assertDoesNotExist()
        rule.onNodeWithText("Try again").assertExists()
    }

    @Test
    fun `allow access requests exercise, steps, distance and active calories`() {
        resumeWith(AccessState.Missing)
        rule.onNodeWithText("Allow access").performScrollTo().performClick()
        val started = shadowOf(rule.activity).nextStartedActivityForResult.intent
        assertEquals(
            setOf(
                "android.permission.health.READ_EXERCISE",
                "android.permission.health.READ_STEPS",
                "android.permission.health.READ_DISTANCE",
                "android.permission.health.READ_ACTIVE_CALORIES_BURNED",
            ),
            started.getStringArrayExtra(REQUEST_PERMISSIONS_NAMES)?.toSet(),
        )
    }

    @Test
    fun `settings button is hidden when nothing handles the settings intent`() {
        resumeWith(AccessState.Unavailable)
        rule.onNodeWithText("Open Health Connect settings").assertDoesNotExist()
    }

    @Test
    fun `settings button opens the settings when something handles the intent`() {
        val intent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
        val handler = ComponentName("com.example.settings", "com.example.settings.Home")
        shadowOf(rule.activity.packageManager).addActivityIfNotPresent(handler)
        shadowOf(rule.activity.packageManager)
            .addIntentFilterForActivity(handler, IntentFilter(intent.action).apply { addCategory(Intent.CATEGORY_DEFAULT) })
        resumeWith(AccessState.Unavailable)
        rule.onNodeWithText("Open Health Connect settings").performClick()
        assertEquals(intent.action, shadowOf(rule.activity).nextStartedActivity.action)
    }


    @Test
    fun `granted but never asked shows the access screen`() {
        app.asked.read = AskedRead.Read(false)
        resumeWith(AccessState.Granted)
        rule.onNodeWithText("Allow access").assertExists()
    }

    @Test
    fun `the day request result marks asked once and the home opens`() {
        app.asked.read = AskedRead.Read(false)
        resumeWith(AccessState.Granted)
        rule.onNodeWithText("Allow access").performScrollTo().performClick()
        val request = shadowOf(rule.activity).nextStartedActivityForResult
        // Only exercise answered: the result carries a partial set.
        val result = Intent().putExtra(RESULT_NAMES, arrayOf("android.permission.health.READ_EXERCISE"))
            .putExtra(RESULT_CODES, intArrayOf(0))
        shadowOf(rule.activity).receiveResult(request.intent, android.app.Activity.RESULT_OK, result)
        rule.waitForIdle()
        assertEquals(1, app.asked.marks)
        // The real return from the permission screen resumes the activity.
        resumeWith(AccessState.Granted)
        rule.onNodeWithText("Allow access").assertDoesNotExist()
    }
}

// Platform extra of android.content.pm.action.REQUEST_PERMISSIONS (hidden constant PackageManager.EXTRA_REQUEST_PERMISSIONS_NAMES).
private const val REQUEST_PERMISSIONS_NAMES = "android.content.pm.extra.REQUEST_PERMISSIONS_NAMES"
private const val RESULT_NAMES = "android.content.pm.extra.REQUEST_PERMISSIONS_NAMES"
private const val RESULT_CODES = "android.content.pm.extra.REQUEST_PERMISSIONS_RESULTS"
