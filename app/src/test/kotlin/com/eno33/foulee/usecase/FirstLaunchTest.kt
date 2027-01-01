package com.eno33.foulee.usecase

import com.eno33.foulee.FakePreferencesStore
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.domain.Sport
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FirstLaunchTest {
    private var clock = 10_000L

    private fun store(step: FirstLaunchStep = FirstLaunchStep.Welcome, done: Boolean = false) =
        FakePreferencesStore(Preferences(FavoriteSports.Default, Theme.System, step, done, null))

    private fun useCase(store: FakePreferencesStore) = FirstLaunch(store) { clock }

    @Test
    fun `a fresh install opens on the welcome`() = runTest {
        assertEquals(Entry.FirstLaunch(FirstLaunchStep.Welcome, FavoriteSports.Default), useCase(store()).entry.first())
    }

    @Test
    fun `it resumes at the saved step`() = runTest {
        assertEquals(
            Entry.FirstLaunch(FirstLaunchStep.Goal, FavoriteSports.Default),
            useCase(store(FirstLaunchStep.Goal)).entry.first(),
        )
    }

    @Test
    fun `done goes straight to the app`() = runTest {
        assertEquals(Entry.App, useCase(store(FirstLaunchStep.Goal, done = true)).entry.first())
    }

    @Test
    fun `a failed read goes on to the app`() = runTest {
        val store = store().apply { failReads() }
        assertEquals(Entry.Failed, useCase(store).entry.first())
    }

    @Test
    fun `next walks welcome, sports, goal then finishes`() = runTest {
        val store = store()
        val useCase = useCase(store)
        assertEquals(PreferenceSave.Saved, useCase.next(FirstLaunchStep.Welcome))
        assertEquals(FirstLaunchStep.Sports, store.current.firstLaunchStep)
        clock += 400
        useCase.next(FirstLaunchStep.Sports)
        assertEquals(FirstLaunchStep.Goal, store.current.firstLaunchStep)
        clock += 400
        useCase.next(FirstLaunchStep.Goal)
        assertEquals(true, store.current.firstLaunchDone)
        assertEquals(Entry.App, useCase.entry.first())
    }

    @Test
    fun `a second next within 400 ms passes one step only`() = runTest {
        val store = store()
        val useCase = useCase(store)
        useCase.next(FirstLaunchStep.Welcome)
        clock += 399
        useCase.next(FirstLaunchStep.Welcome)
        useCase.next(FirstLaunchStep.Sports)
        assertEquals(FirstLaunchStep.Sports, store.current.firstLaunchStep)
        assertEquals(1, store.saveCount)
    }

    @Test
    fun `back saves the previous step`() = runTest {
        val store = store(FirstLaunchStep.Goal)
        val useCase = useCase(store)
        useCase.back(FirstLaunchStep.Goal)
        assertEquals(FirstLaunchStep.Sports, store.current.firstLaunchStep)
        useCase.back(FirstLaunchStep.Sports)
        assertEquals(FirstLaunchStep.Welcome, store.current.firstLaunchStep)
    }

    @Test
    fun `back on the welcome writes nothing`() = runTest {
        val store = store()
        assertEquals(PreferenceSave.Saved, useCase(store).back(FirstLaunchStep.Welcome))
        assertEquals(0, store.saveCount)
    }

    @Test
    fun `toggle saves the favourites at once`() = runTest {
        val store = store()
        useCase(store).toggle(FavoriteSports.Default, Sport.Running)
        assertEquals(FavoriteSports.Default.toggling(Sport.Running), store.current.favorites)
    }

    @Test
    fun `a failed save is reported`() = runTest {
        val store = store().apply { failSaves() }
        assertEquals(PreferenceSave.Failed, useCase(store).next(FirstLaunchStep.Welcome))
    }
}
