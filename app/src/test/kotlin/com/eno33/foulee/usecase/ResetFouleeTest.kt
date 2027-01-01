package com.eno33.foulee.usecase

import com.eno33.foulee.FakeAppTheme
import com.eno33.foulee.FakeAsked
import com.eno33.foulee.FakeGoalStore
import com.eno33.foulee.FakePreferencesStore
import com.eno33.foulee.domain.AppVersion
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Sport
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ResetFouleeTest {
    private val busy = Goal(60, setOf(java.time.DayOfWeek.MONDAY), Goal.Default.steps)
    private val preferences = FakePreferencesStore(
        Preferences(FavoriteSports.of(setOf(Sport.Running)), Theme.Dark, FirstLaunchStep.Goal, true, AppVersion("1.0")),
    )
    private val goals = FakeGoalStore(busy)
    private val asked = FakeAsked()
    private val theme = FakeAppTheme()
    private val reset = ResetFoulee(preferences, goals, asked, theme)

    @Test
    fun `a reset puts everything back to a new install`() = runTest {
        assertEquals(ResetResult.Done, reset.reset())
        assertEquals(GoalRead.Read(Goal.Default), goals.goal.first())
        assertEquals(AskedRead.Read(false), asked.asked())
        assertEquals(listOf(Theme.System), theme.applied)
        assertEquals(Preferences(FavoriteSports.Default, Theme.System, FirstLaunchStep.Welcome, false, null), preferences.current)
    }

    @Test
    fun `a goal failure stops before anything else`() = runTest {
        goals.failSaves()
        assertEquals(ResetResult.Failed, reset.reset())
        assertEquals(AskedRead.Read(true), asked.asked())
        assertEquals(emptyList<Theme>(), theme.applied)
        assertEquals(true, preferences.current.firstLaunchDone)
    }

    @Test
    fun `when finishFirstLaunch fails nothing else is reset`() = runTest {
        preferences.failSaves()
        assertEquals(ResetResult.Failed, reset.reset())
        assertEquals(GoalRead.Read(busy), goals.goal.first())
        assertEquals(AskedRead.Read(true), asked.asked())
        assertEquals(emptyList<Theme>(), theme.applied)
        assertEquals(Theme.Dark, preferences.current.theme)
    }

    @Test
    fun `an access flag failure leaves the theme and the preferences`() = runTest {
        asked.failClear = true
        assertEquals(ResetResult.Failed, reset.reset())
        assertEquals(GoalRead.Read(Goal.Default), goals.goal.first())
        assertEquals(emptyList<Theme>(), theme.applied)
        assertEquals(true, preferences.current.firstLaunchDone)
    }


    @Test
    fun `a preferences failure leaves everything else and the theme`() = runTest {
        preferences.failSaves()
        assertEquals(ResetResult.Failed, reset.reset())
        assertEquals(GoalRead.Read(busy), goals.goal.first())
        assertEquals(AskedRead.Read(true), asked.asked())
        assertEquals(emptyList<Theme>(), theme.applied)
        assertEquals(true, preferences.current.firstLaunchDone)
    }

    @Test
    fun `the theme is not reset when the preferences clear fails`() = runTest {
        preferences.failClear()
        assertEquals(ResetResult.Failed, reset.reset())
        assertEquals(emptyList<Theme>(), theme.applied)
        assertEquals(Theme.Dark, preferences.current.theme)
        assertEquals(true, preferences.current.firstLaunchDone)
    }
}
