package com.eno33.foulee

import com.eno33.foulee.domain.AppVersion
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.usecase.FirstLaunchStep
import com.eno33.foulee.usecase.PreferenceSave
import com.eno33.foulee.usecase.Preferences
import com.eno33.foulee.usecase.PreferencesRead
import com.eno33.foulee.usecase.PreferencesStore
import com.eno33.foulee.usecase.Theme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

private val Fresh = Preferences(FavoriteSports.Default, Theme.System, FirstLaunchStep.Welcome, false, null)

class FakePreferencesStore(
    initial: Preferences = Fresh,
) : PreferencesStore {
    private val state = MutableStateFlow(initial)
    private var failingSaves = false
    private var failingReads = false
    private var failingClear = false

    val current: Preferences get() = state.value

    /** Number of write attempts, failed ones included. */
    var saveCount = 0
        private set

    override val preferences: Flow<PreferencesRead> = object : Flow<PreferencesRead> {
        override suspend fun collect(collector: kotlinx.coroutines.flow.FlowCollector<PreferencesRead>) {
            if (failingReads) return collector.emit(PreferencesRead.Failed)
            state.collect { collector.emit(PreferencesRead.Read(it)) }
        }
    }

    /** Replaces the stored preferences without counting a write. */
    fun seed(preferences: Preferences) {
        state.value = preferences
    }

    /** The flow emits [PreferencesRead.Failed] and ends. */
    fun failReads() {
        failingReads = true
    }

    /** Every write fails and stores nothing. */
    fun failSaves() {
        failingSaves = true
    }

    /** Only [clear] fails; the other writes work. */
    fun failClear() {
        failingClear = true
    }

    private fun update(change: (Preferences) -> Preferences): PreferenceSave {
        saveCount++
        if (failingSaves) return PreferenceSave.Failed
        state.value = change(state.value)
        return PreferenceSave.Saved
    }

    override suspend fun clear() = if (failingClear) PreferenceSave.Failed else update { Fresh }

    override suspend fun saveFavorites(favorites: FavoriteSports) = update { it.copy(favorites = favorites) }

    override suspend fun saveTheme(theme: Theme) = update { it.copy(theme = theme) }

    override suspend fun saveFirstLaunchStep(step: FirstLaunchStep) = update { it.copy(firstLaunchStep = step) }

    override suspend fun finishFirstLaunch() = update { it.copy(firstLaunchDone = true) }

    override suspend fun saveWhatsNewSeen(version: AppVersion) = update { it.copy(whatsNewLastSeen = version) }
}
