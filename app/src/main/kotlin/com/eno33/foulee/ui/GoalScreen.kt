package com.eno33.foulee.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.eno33.foulee.R
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.toggling
import com.eno33.foulee.usecase.GoalSave
import com.eno33.foulee.usecase.GoalStore
import java.time.DayOfWeek
import java.time.format.TextStyle
import kotlinx.coroutines.launch

/** Holds the save outcome and applies the events to [store]. A change that leaves the goal as it is saves nothing. */
@Composable
fun GoalRoute(store: GoalStore) {
    val goal by store.goal.collectAsState(initial = Goal.Default)
    var save by remember { mutableStateOf<GoalSave?>(null) }
    val scope = rememberCoroutineScope()

    fun change(next: Goal) {
        if (next.minutes == goal.minutes && next.activeDays == goal.activeDays) return
        scope.launch { save = store.save(next) }
    }

    GoalScreen(
        goal,
        save,
        onMinutes = { change(Goal(it, goal.activeDays)) },
        onToggle = { change(Goal(goal.minutes, goal.activeDays.toggling(it, keepingOne = true))) },
    )
}

/** Stateless. The days are ticked from [Goal.activeDays]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalScreen(goal: Goal, save: GoalSave?, onMinutes: (Int) -> Unit, onToggle: (DayOfWeek) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val less = Goal.MinuteChoices.lastOrNull { it < goal.minutes }
    val more = Goal.MinuteChoices.firstOrNull { it > goal.minutes }
    val minutesText = pluralStringResource(R.plurals.goal_minutes_value, goal.minutes, goal.minutes)
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                stringResource(R.string.goal_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                val lessLabel = stringResource(R.string.goal_minutes_less)
                FilledTonalIconButton(
                    onClick = { less?.let(onMinutes) },
                    enabled = less != null,
                    modifier = Modifier.semantics { contentDescription = lessLabel },
                ) { Text("−", style = MaterialTheme.typography.titleLarge) }
                Text(
                    minutesText,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = minutesText },
                )
                val moreLabel = stringResource(R.string.goal_minutes_more)
                FilledTonalIconButton(
                    onClick = { more?.let(onMinutes) },
                    enabled = more != null,
                    modifier = Modifier.semantics { contentDescription = moreLabel },
                ) { Text("+", style = MaterialTheme.typography.titleLarge) }
            }
            Text(
                stringResource(R.string.goal_days_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DayOfWeek.entries.forEach { day ->
                    val full = day.getDisplayName(TextStyle.FULL, locale)
                    FilterChip(
                        selected = day in goal.activeDays,
                        onClick = { onToggle(day) },
                        label = { Text(day.getDisplayName(TextStyle.SHORT, locale)) },
                        modifier = Modifier.semantics { contentDescription = full },
                    )
                }
            }
            if (save == GoalSave.Failed) {
                Text(stringResource(R.string.goal_save_failed), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
