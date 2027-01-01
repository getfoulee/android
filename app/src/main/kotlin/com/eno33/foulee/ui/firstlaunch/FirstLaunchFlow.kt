package com.eno33.foulee.ui.firstlaunch

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import com.eno33.foulee.ui.GoalMode
import com.eno33.foulee.ui.GoalRoute
import com.eno33.foulee.usecase.Entry
import com.eno33.foulee.usecase.FirstLaunch
import com.eno33.foulee.usecase.FirstLaunchStep
import com.eno33.foulee.usecase.GoalStore
import kotlinx.coroutines.launch

/**
 * The three first-launch steps, the one of [entry] shown. The step and the favourites live in the store, so a recreation
 * or a kill resumes here. The back gesture goes one step back and saves it; on the welcome it is left to the system.
 */
@Composable
fun FirstLaunchFlow(entry: Entry.FirstLaunch, firstLaunch: FirstLaunch, goals: GoalStore) {
    val scope = rememberCoroutineScope()
    val step = entry.step
    val next: () -> Unit = { scope.launch { firstLaunch.next(step) } }
    val back: () -> Unit = { scope.launch { firstLaunch.back(step) } }
    BackHandler(enabled = step != FirstLaunchStep.Welcome, onBack = back)
    when (step) {
        FirstLaunchStep.Welcome -> WelcomeStep(onStart = next)
        FirstLaunchStep.Sports -> SportsStep(
            favorites = entry.favorites,
            onToggle = { sport -> scope.launch { firstLaunch.toggle(entry.favorites, sport) } },
            onContinue = next,
        )
        FirstLaunchStep.Goal -> GoalRoute(goals, onBack = back, mode = GoalMode.FirstLaunch(onContinue = next))
    }
}
