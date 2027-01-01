package com.eno33.foulee.ui.settings

import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.eno33.foulee.FakeAppTheme
import com.eno33.foulee.FakePreferencesStore
import com.eno33.foulee.assertNoTextCut
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.ui.PrivacyActivity
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.FirstLaunchStep
import com.eno33.foulee.usecase.PreferenceSave
import com.eno33.foulee.usecase.Preferences
import com.eno33.foulee.usecase.PreferencesRead
import com.eno33.foulee.usecase.PreferencesStore
import com.eno33.foulee.usecase.Theme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w412dp-h915dp-notnight-mdpi")
class DisplayPageTest {
    @get:Rule
    val rule = createAndroidComposeRule<PrivacyActivity>()

    private val appTheme = FakeAppTheme()
    private var store = FakePreferencesStore()

    // Held by the gated test; released after every test, also when an assertion failed.
    private val gate = CompletableDeferred<Unit>()

    @After
    fun releaseGate() {
        gate.complete(Unit)
    }

    private fun show(preferences: PreferencesStore = store, fontScale: Float = 1f, onBack: () -> Unit = {}) = rule.runOnUiThread {
        rule.activity.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                FouleeTheme { DisplayRoute(preferences, appTheme, onBack) }
            }
        }
    }

    private fun stored(theme: Theme) = FakePreferencesStore(Preferences(FavoriteSports.Default, theme, FirstLaunchStep.Welcome, false, null))

    @Test
    fun `a fresh install selects System and applies nothing`() {
        show()
        rule.onNodeWithText("System").assertIsSelected()
        rule.onNodeWithText("Light").assertIsNotSelected()
        rule.onNodeWithText("Dark").assertIsNotSelected()
        assertEquals(emptyList<Theme>(), appTheme.applied)
    }

    @Test
    fun `picking Dark saves it then applies it`() {
        show()
        rule.onNodeWithText("Dark").performClick()
        rule.waitForIdle()
        assertEquals(Theme.Dark, store.current.theme)
        assertEquals(listOf(Theme.Dark), appTheme.applied)
        rule.onNodeWithText("Dark").assertIsSelected()
    }

    @Test
    fun `picking Light saves it then applies it`() {
        store = stored(Theme.Dark)
        show()
        rule.onNodeWithText("Dark").assertIsSelected()
        rule.onNodeWithText("Light").performClick()
        rule.waitForIdle()
        assertEquals(Theme.Light, store.current.theme)
        assertEquals(listOf(Theme.Light), appTheme.applied)
    }

    @Test
    fun `picking System applies the system mode`() {
        store = stored(Theme.Dark)
        show()
        rule.onNodeWithText("System").performClick()
        rule.waitForIdle()
        assertEquals(listOf(Theme.System), appTheme.applied)
    }

    @Test
    fun `picking the selected option writes nothing`() {
        show()
        rule.onNodeWithText("System").performClick()
        rule.waitForIdle()
        assertEquals(0, store.saveCount)
        assertEquals(emptyList<Theme>(), appTheme.applied)
    }

    @Test
    fun `a save failure snaps the choice back, applies nothing and says so`() {
        store.failSaves()
        show()
        rule.onNodeWithText("Dark").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("System").assertIsSelected()
        rule.onNodeWithText("Your choice could not be saved. The previous theme is kept.").assertExists()
        assertEquals(emptyList<Theme>(), appTheme.applied)
    }

    private val failureNote = "Your choice could not be saved. The previous theme is kept."

    @Test
    fun `a second failure shows the note again as a new one`() {
        store.failSaves()
        show()
        rule.onNodeWithText("Dark").performClick()
        rule.waitForIdle()
        val first = rule.onNodeWithText(failureNote).fetchSemanticsNode().id
        rule.onNodeWithText("Dark").performClick()
        rule.waitForIdle()
        assertNotEquals(first, rule.onNodeWithText(failureNote).fetchSemanticsNode().id)
    }

    @Test
    fun `a pick during a theme save is ignored`() {
        var saves = 0
        show(object : PreferencesStore by store {
            override suspend fun saveTheme(theme: Theme): PreferenceSave {
                saves++
                gate.await()
                return store.saveTheme(theme)
            }
        })
        rule.onNodeWithText("Dark").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Light").performClick()
        rule.waitForIdle()
        assertEquals(1, saves)
        rule.onNodeWithText("Dark").assertIsSelected()
    }

    @Test
    fun `a store emission during the theme save keeps the new theme`() {
        val other = Preferences(FavoriteSports.Default, Theme.System, FirstLaunchStep.Welcome, true, null)
        val reads = MutableStateFlow<PreferencesRead>(PreferencesRead.Read(store.current))
        show(object : PreferencesStore by store {
            override val preferences: Flow<PreferencesRead> = reads

            // Another writer changes a field while the theme is written, as a real store would emit it.
            override suspend fun saveTheme(theme: Theme): PreferenceSave {
                reads.value = PreferencesRead.Read(other.copy(theme = theme))
                return PreferenceSave.Saved
            }
        })
        rule.onNodeWithText("Dark").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Dark").assertIsSelected()
        assertEquals(listOf(Theme.Dark), appTheme.applied)
    }

    @Test
    fun `nothing is drawn while the store has not answered`() {
        show(object : PreferencesStore by store {
            override val preferences: Flow<PreferencesRead> = flow { awaitCancellation() }
        })
        rule.onNodeWithText("Display").assertDoesNotExist()
    }

    @Test
    fun `a read failure shows a message and no control`() {
        store.failReads()
        show()
        rule.onNodeWithText("Display").assertExists()
        rule.onNodeWithText("Your theme could not be read, so it cannot be changed now. Close this screen and open it again.").assertExists()
        rule.onAllNodesWithText("Dark").assertCountEquals(0)
    }

    @Test
    fun `the options are radio buttons at least 48 dp high`() {
        show()
        listOf("Light", "Dark", "System").forEach {
            rule.onNode(hasText(it) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
                .assertExists().assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun `the headings are the title and the card title`() {
        show()
        rule.onNode(isHeading() and hasText("Display")).assertExists()
        rule.onNode(isHeading() and hasText("Theme")).assertExists()
    }

    @Test
    fun `system back calls onBack`() {
        var backs = 0
        show(onBack = { backs++ })
        rule.waitForIdle()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        assertEquals(1, backs)
    }

    @Test
    fun `at font scale 2 no text is cut`() {
        show(fontScale = 2f)
        rule.assertNoTextCut()
    }
}
