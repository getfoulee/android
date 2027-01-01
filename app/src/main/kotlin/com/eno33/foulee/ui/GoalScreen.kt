package com.eno33.foulee.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.R
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.domain.stepsText
import com.eno33.foulee.domain.toggling
import com.eno33.foulee.ui.components.CardSection
import com.eno33.foulee.ui.components.DayChip
import com.eno33.foulee.ui.components.DayChipStyle
import com.eno33.foulee.ui.components.RoundButton
import com.eno33.foulee.ui.components.PrimaryPill
import com.eno33.foulee.ui.components.SectionEyebrow
import com.eno33.foulee.ui.components.StepIndicator
import com.eno33.foulee.ui.components.ValueSlider
import com.eno33.foulee.usecase.GoalRead
import com.eno33.foulee.usecase.GoalSave
import com.eno33.foulee.usecase.GoalStore
import java.time.DayOfWeek
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Where the goal screen is shown: as the settings page, or as the third step of the first launch. */
sealed interface GoalMode {
    /** The goal screen as today, with its back arrow. */
    data object Settings : GoalMode

    /** Step indicator and a "Continue" footer in place of the back arrow. */
    data class FirstLaunch(val onContinue: () -> Unit) : GoalMode
}

/** Puts [body] in the screen; in first launch the "Continue" pill stays at the bottom edge under the scrolling [body]. */
@Composable
private fun GoalFrame(mode: GoalMode, body: @Composable () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize()) {
        when (mode) {
            GoalMode.Settings -> body()
            is GoalMode.FirstLaunch -> {
                val space = FouleeTheme.space
                Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                    Box(Modifier.weight(1f)) { body() }
                    PrimaryPill(
                        stringResource(R.string.sports_continue),
                        onClick = mode.onContinue,
                        modifier = Modifier.fillMaxWidth()
                            .padding(start = space.onboardingGutter, end = space.onboardingGutter, bottom = space.onboardingBottom),
                    )
                }
            }
        }
    }
}

/** The onboarding gutter in first launch, so the content lines up with the footer pill. */
@Composable
private fun gutterFor(mode: GoalMode) = if (mode is GoalMode.FirstLaunch) FouleeTheme.space.onboardingGutter else FouleeTheme.space.gutter

/** What the route is doing with the store. [Failed.attempt] counts failures, so each one is a new live region. */
internal sealed interface SaveState<out T> {
    data object Idle : SaveState<Nothing>

    data class Saving<out T>(val next: T) : SaveState<T>

    data class Failed(val attempt: Int) : SaveState<Nothing>
}

/**
 * Owns the goal shown and applies the events to [store]. Nothing is shown until the store has answered. The screen shows the goal being saved until the save ends
 * (a failure brings the stored goal back), and an event during a save is ignored, so every change builds on the goal shown. Accepted gaps: ADR 0009, point 3.
 */
@Composable
fun GoalRoute(store: GoalStore, onBack: () -> Unit, mode: GoalMode = GoalMode.Settings) {
    var shown by remember { mutableStateOf<GoalRead?>(null) }
    var save by remember { mutableStateOf<SaveState<Goal>>(SaveState.Idle) }
    var failures by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(store) { store.goal.collect { shown = it } }

    fun change(next: Goal) {
        val current = (shown as? GoalRead.Read)?.goal ?: return
        if (save is SaveState.Saving<*> || next == current) return
        save = SaveState.Saving(next)
        scope.launch {
            val result = withContext(NonCancellable) { store.save(next) }
            if (result == GoalSave.Saved) {
                shown = GoalRead.Read(next)
                save = SaveState.Idle
            } else {
                save = SaveState.Failed(++failures)
            }
        }
    }

    when (val read = shown) {
        null -> Unit
        GoalRead.Failed -> GoalReadFailed(onBack, mode)
        is GoalRead.Read -> {
            val goal = (save as? SaveState.Saving<Goal>)?.next ?: read.goal
            GoalScreen(
                goal,
                (save as? SaveState.Failed)?.attempt,
                onBack = onBack,
                mode = mode,
                onMinutes = { change(goal.copy(minutes = it)) },
                onSteps = { change(goal.copy(steps = it)) },
                onToggle = { change(goal.copy(chosenDays = goal.activeDays.toggling(it, keepingOne = true))) },
            )
        }
    }
}

/** Only the back button (the step indicator and Continue on first launch): nothing may be saved on top of a goal the app could not read. */
@Composable
private fun GoalReadFailed(onBack: () -> Unit, mode: GoalMode) {
    GoalFrame(mode) {
        ScreenColumn(title = null, spacing = FouleeTheme.space.sectionGap, gutter = gutterFor(mode)) {
            GoalHeader(onBack, mode, subtitle = null)
            Text(stringResource(R.string.goal_read_failed), style = FouleeTheme.type.body, color = FouleeTheme.colors.danger)
        }
    }
}

/** The back button and the title, then the [subtitle] when there is one. */
@Composable
private fun GoalHeader(onBack: () -> Unit, mode: GoalMode, subtitle: String?) {
    // First launch uses the sports step's indicator-to-title gap, so the title stays put between steps.
    val gap = if (mode is GoalMode.FirstLaunch) FouleeTheme.space.blockGap else FouleeTheme.space.sectionGap
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        when (mode) {
            GoalMode.Settings -> RoundButton(R.drawable.ic_back, stringResource(R.string.goal_back), onBack)
            // ScreenColumn already pads the top by the gutter; add the rest to reach the sports step's top.
            is GoalMode.FirstLaunch -> Box(Modifier.padding(top = FouleeTheme.space.sportsTop - FouleeTheme.space.onboardingGutter)) {
                StepIndicator(current = 2, count = 3)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.tightGap)) {
            Text(
                stringResource(R.string.goal_title),
                style = FouleeTheme.type.largeTitle,
                color = FouleeTheme.colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) Text(subtitle, style = FouleeTheme.type.body, color = FouleeTheme.colors.secondaryText)
        }
    }
}

/** Stateless, as `design/screens/Objectif.png`. The days are ticked from [Goal.activeDays]. */
@Composable
fun GoalScreen(
    goal: Goal,
    failure: Int?,
    onBack: () -> Unit,
    onMinutes: (Int) -> Unit,
    onSteps: (Steps) -> Unit,
    onToggle: (DayOfWeek) -> Unit,
    mode: GoalMode = GoalMode.Settings,
) {
    val locale = appLocale()
    val colors = FouleeTheme.colors
    val space = FouleeTheme.space
    GoalFrame(mode) {
        ScreenColumn(title = null, spacing = space.blockGap, gutter = gutterFor(mode)) {
            GoalHeader(onBack, mode, stringResource(R.string.goal_subtitle))
            Column(verticalArrangement = Arrangement.spacedBy(space.eyebrowGap)) {
                SectionEyebrow(stringResource(R.string.goal_days_title))
                Row(horizontalArrangement = Arrangement.spacedBy(space.dayChipGap)) {
                    DayOfWeek.entries.forEach { day ->
                        DayChip(
                            label = weekdayName(day, WeekdayStyle.Narrow, locale, capitalise = false),
                            style = if (day in goal.activeDays) DayChipStyle.Selected else DayChipStyle.Unselected,
                            contentDescription = weekdayName(day, WeekdayStyle.Full, locale, capitalise = false),
                            onClick = { onToggle(day) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Text(stringResource(R.string.goal_days_note), style = FouleeTheme.type.footnote, color = colors.secondaryText)
            }
            CardSection(title = stringResource(R.string.goal_activity_title), footer = null, shape = FouleeTheme.shapes.inner) {
                ValueSlider(
                    value = goal.minutes,
                    choices = Goal.MinuteChoices,
                    label = stringResource(R.string.goal_slider_label),
                    unitText = stringResource(R.string.goal_minutes_unit),
                    minLabel = stringResource(R.string.goal_slider_min, Goal.MinuteChoices.first),
                    maxLabel = stringResource(R.string.goal_slider_max, Goal.MinuteChoices.last),
                    color = colors.minutes,
                    onChange = onMinutes,
                )
            }
            CardSection(
                title = stringResource(R.string.goal_steps_title),
                footer = stringResource(R.string.goal_steps_footer),
                shape = FouleeTheme.shapes.inner,
            ) {
                ValueSlider(
                    value = goal.steps.count,
                    choices = Goal.StepChoices,
                    label = stringResource(R.string.goal_steps_title),
                    unitText = stringResource(R.string.goal_steps_unit),
                    minLabel = stepsText(Steps(Goal.StepChoices.first), locale),
                    maxLabel = stepsText(Steps(Goal.StepChoices.last), locale),
                    color = colors.steps,
                    onChange = { onSteps(Steps(it)) },
                    figureText = { stepsText(Steps(it), locale) },
                )
            }
            SaveFailedNote(failure)
        }
    }
}

/** The save-failure message, read aloud when it appears and scrolled into view; each [failure] count is a new announcement. */
@Composable
internal fun SaveFailedNote(failure: Int?, @StringRes message: Int = R.string.goal_save_failed) {
    if (failure == null) return
    key(failure) {
        val requester = remember { BringIntoViewRequester() }
        LaunchedEffect(Unit) { requester.bringIntoView() }
        Text(
            stringResource(message),
            style = FouleeTheme.type.body,
            color = FouleeTheme.colors.danger,
            modifier = Modifier.bringIntoViewRequester(requester).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}
