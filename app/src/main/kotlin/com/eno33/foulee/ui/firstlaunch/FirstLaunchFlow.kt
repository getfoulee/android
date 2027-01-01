package com.eno33.foulee.ui.firstlaunch

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.ui.GoalMode
import com.eno33.foulee.ui.GoalRoute
import com.eno33.foulee.usecase.Entry
import com.eno33.foulee.usecase.FirstLaunch
import com.eno33.foulee.usecase.FirstLaunchStep
import com.eno33.foulee.usecase.GoalStore
import com.eno33.foulee.usecase.PreferenceSave
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The three first-launch steps, the one of [entry] shown. The step and the favourites live in the store, so a recreation
 * or a kill resumes here. The back gesture goes one step back and saves it; on the welcome it is left to the system.
 * A tick during a write is ignored, so every tick builds on what is shown (as `GoalsRoute`).
 */
@Composable
fun FirstLaunchFlow(entry: Entry.FirstLaunch, firstLaunch: FirstLaunch, goals: GoalStore) {
    val scope = rememberCoroutineScope()
    val step = entry.step
    // Lasts until the store emits the new favourites (the key), or the write fails.
    var pendingFavorites by remember(entry.favorites) { mutableStateOf<FavoriteSports?>(null) }
    val next: () -> Unit = { scope.launch { withContext(NonCancellable) { firstLaunch.next(step) } } }
    val back: () -> Unit = { scope.launch { withContext(NonCancellable) { firstLaunch.back(step) } } }
    fun toggle(sport: Sport) {
        val shown = entry.favorites
        val changed = shown.toggling(sport)
        if (pendingFavorites != null || changed == shown) return
        pendingFavorites = changed
        scope.launch {
            val saved = withContext(NonCancellable) { firstLaunch.toggle(shown, sport) } == PreferenceSave.Saved
            if (!saved) pendingFavorites = null
        }
    }
    BackHandler(enabled = step != FirstLaunchStep.Welcome, onBack = back)
    when (step) {
        FirstLaunchStep.Welcome -> WelcomeStep(onStart = next)
        FirstLaunchStep.Sports -> SportsStep(
            favorites = pendingFavorites ?: entry.favorites,
            onToggle = ::toggle,
            onContinue = next,
        )
        FirstLaunchStep.Goal -> GoalRoute(goals, onBack = back, mode = GoalMode.FirstLaunch(onContinue = next))
    }
}
