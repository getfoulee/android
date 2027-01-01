package com.eno33.foulee.ui.settings

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.eno33.foulee.FakeAppTheme
import com.eno33.foulee.FakeAsked
import com.eno33.foulee.FakeGoalStore
import com.eno33.foulee.FakePreferencesStore
import com.eno33.foulee.domain.AppVersion
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.usecase.FirstLaunchStep
import com.eno33.foulee.usecase.Preferences
import com.eno33.foulee.usecase.ResetFoulee
import com.eno33.foulee.usecase.Theme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ResetModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val goals = FakeGoalStore()
    private val asked = FakeAsked()
    private val theme = FakeAppTheme()
    private val preferences = FakePreferencesStore(
        Preferences(FavoriteSports.Default, Theme.Dark, FirstLaunchStep.Goal, true, AppVersion("1.0")),
    )
    private val store = ViewModelStore()
    private val model = ViewModelProvider.create(
        store,
        viewModelFactory { initializer { ResetModel(ResetFoulee(preferences, goals, asked, theme)) } },
    )[ResetModel::class]

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `clearing the model while a store write is pending still runs every step`() {
        val gate = CompletableDeferred<Unit>()
        goals.clearGate = gate
        model.start()
        dispatcher.scheduler.runCurrent()
        store.clear()
        gate.complete(Unit)
        dispatcher.scheduler.runCurrent()
        assertEquals(listOf(Theme.System), theme.applied)
        assertFalse(preferences.current.firstLaunchDone)
    }

    @Test
    fun `a failure can be dismissed and a new one counts again`() {
        preferences.failSaves()
        model.start()
        dispatcher.scheduler.runCurrent()
        assertEquals(1, model.failures)
        model.dismissFailure()
        assertEquals(0, model.failures)
        model.start()
        dispatcher.scheduler.runCurrent()
        assertEquals(1, model.failures)
        assertFalse(model.done)
    }

    @Test
    fun `running is true while a store write is pending and false once it returns`() {
        val gate = CompletableDeferred<Unit>()
        goals.clearGate = gate
        assertFalse(model.running)
        model.start()
        dispatcher.scheduler.runCurrent()
        assertTrue(model.running)
        gate.complete(Unit)
        dispatcher.scheduler.runCurrent()
        assertFalse(model.running)
        assertTrue(model.done)
    }
}
