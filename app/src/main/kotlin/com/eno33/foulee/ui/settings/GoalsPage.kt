package com.eno33.foulee.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.eno33.foulee.R
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.domain.stepsText
import com.eno33.foulee.domain.toggling
import com.eno33.foulee.ui.SaveFailedNote
import com.eno33.foulee.ui.ScreenColumn
import com.eno33.foulee.ui.WeekdayStyle
import com.eno33.foulee.ui.appLocale
import com.eno33.foulee.ui.components.DayChip
import com.eno33.foulee.ui.components.DayChipStyle
import com.eno33.foulee.ui.components.FavoriteSportsList
import com.eno33.foulee.ui.components.RoundButton
import com.eno33.foulee.ui.components.ValueSlider
import com.eno33.foulee.ui.components.ValueSliderStyle
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.ui.weekdayName
import com.eno33.foulee.usecase.GoalRead
import com.eno33.foulee.usecase.GoalSave
import com.eno33.foulee.usecase.GoalStore
import com.eno33.foulee.usecase.PreferenceSave
import com.eno33.foulee.usecase.PreferencesRead
import com.eno33.foulee.usecase.PreferencesStore
import java.time.DayOfWeek
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Owns what the page shows: the goal and the favourites come from the two stores and every change is saved to them.
 * Nothing is drawn until both have answered. If either read failed, only the back button, the title and the message show:
 * nothing may be saved on top of a value the app could not read. An event during a save is ignored, so every change
 * builds on what the stores hold (accepted gap: ADR 0009, point 3). The shown value moves when the store emits it.
 */
@Composable
fun GoalsRoute(goals: GoalStore, preferences: PreferencesStore, onBack: () -> Unit) {
    var goalRead by remember { mutableStateOf<GoalRead?>(null) }
    var preferencesRead by remember { mutableStateOf<PreferencesRead?>(null) }
    var saving by remember { mutableStateOf(false) }
    var failures by remember { mutableIntStateOf(0) }
    var failure by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(goals) { goals.goal.collect { goalRead = it } }
    LaunchedEffect(preferences) { preferences.preferences.collect { preferencesRead = it } }

    fun save(write: suspend () -> Boolean) {
        if (saving) return
        saving = true
        scope.launch {
            val saved = withContext(NonCancellable) { write() }
            failure = if (saved) null else ++failures
            saving = false
        }
    }

    val goalNow = goalRead
    val preferencesNow = preferencesRead
    when {
        goalNow == null || preferencesNow == null -> Unit
        goalNow == GoalRead.Failed || preferencesNow == PreferencesRead.Failed -> GoalsReadFailed(onBack)
        goalNow is GoalRead.Read && preferencesNow is PreferencesRead.Read -> {
            val favorites = preferencesNow.preferences.favorites
            GoalsPage(
                goal = goalNow.goal,
                favorites = favorites,
                onGoal = { next -> save { goals.save(next) == GoalSave.Saved } },
                onToggle = { sport -> save { preferences.saveFavorites(favorites.toggling(sport)) == PreferenceSave.Saved } },
                onBack = onBack,
                failure = failure,
            )
        }
    }
}

/** Only the back button, the title and the message. */
@Composable
private fun GoalsReadFailed(onBack: () -> Unit) {
    GoalsFrame {
        GoalsHeader(onBack)
        Text(stringResource(R.string.goal_read_failed), style = FouleeTheme.type.body, color = FouleeTheme.colors.danger)
    }
}

/** Stateless, as `design/screens/ReglageObjectifs.png`. [failure] counts failed saves: each one is announced again. */
@Composable
fun GoalsPage(
    goal: Goal,
    favorites: FavoriteSports,
    onGoal: (Goal) -> Unit,
    onToggle: (Sport) -> Unit,
    onBack: () -> Unit,
    failure: Int? = null,
) {
    val locale = appLocale()
    val colors = FouleeTheme.colors
    val space = FouleeTheme.space
    GoalsFrame {
        GoalsHeader(onBack)
        GoalsCard(stringResource(R.string.goals_days_title), footer = stringResource(R.string.goal_days_note), gap = space.settingsDaysGap) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(space.dayChipGap)) {
                DayOfWeek.entries.forEach { day ->
                    DayChip(
                        label = weekdayName(day, WeekdayStyle.Narrow, locale, capitalise = false),
                        style = if (day in goal.activeDays) DayChipStyle.Selected else DayChipStyle.Unselected,
                        contentDescription = weekdayName(day, WeekdayStyle.Full, locale, capitalise = false),
                        onClick = { onGoal(goal.copy(chosenDays = goal.activeDays.toggling(day, keepingOne = true))) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        GoalsCard(stringResource(R.string.goal_activity_title)) {
            ValueSlider(
                value = goal.minutes,
                choices = Goal.MinuteChoices,
                label = stringResource(R.string.goal_activity_title),
                unitText = stringResource(R.string.goals_minutes_unit),
                color = colors.accent,
                onChange = { onGoal(goal.copy(minutes = it)) },
                style = ValueSliderStyle.Compact,
            )
        }
        GoalsCard(stringResource(R.string.goal_steps_title), footer = stringResource(R.string.goals_steps_footer)) {
            ValueSlider(
                value = goal.steps.count,
                choices = Goal.StepChoices,
                label = stringResource(R.string.goal_steps_title),
                unitText = stringResource(R.string.goal_steps_unit),
                color = colors.accent,
                onChange = { onGoal(goal.copy(steps = Steps(it))) },
                figureText = { stepsText(Steps(it), locale) },
                style = ValueSliderStyle.Compact,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(space.settingsDaysGap)) {
            CardTitle(stringResource(R.string.goals_sports_title))
            FavoriteSportsList(favorites, onToggle)
            Text(stringResource(R.string.goals_sports_footer), style = FouleeTheme.type.footnote, color = colors.secondaryText)
        }
        SaveFailedNote(failure)
    }
}

@Composable
private fun GoalsFrame(content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = FouleeTheme.colors.background) {
        ScreenColumn(title = null, spacing = FouleeTheme.space.cardGap, content = content)
    }
}

@Composable
private fun GoalsHeader(onBack: () -> Unit) {
    // ScreenColumn pads the top by the gutter; the rest brings the button to y = 52 of the picture.
    RoundButton(R.drawable.ic_back, stringResource(R.string.goal_back), onBack, Modifier.padding(top = FouleeTheme.space.settingsTop))
    Text(
        stringResource(R.string.goals_title),
        style = FouleeTheme.type.largeTitle,
        color = FouleeTheme.colors.ink,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun CardTitle(text: String) =
    Text(text, style = FouleeTheme.type.headline, color = FouleeTheme.colors.ink, modifier = Modifier.semantics { heading() })

/** A white card with its heading inside and, when there is one, its footnote inside too (unlike `CardSection`). */
@Composable
private fun GoalsCard(
    title: String,
    footer: String? = null,
    gap: Dp = FouleeTheme.space.settingsCardGap,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(FouleeTheme.shapes.card).background(FouleeTheme.colors.card)
            .padding(FouleeTheme.space.settingsCardInset),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        CardTitle(title)
        content()
        if (footer != null) Text(footer, style = FouleeTheme.type.footnote, color = FouleeTheme.colors.secondaryText)
    }
}
