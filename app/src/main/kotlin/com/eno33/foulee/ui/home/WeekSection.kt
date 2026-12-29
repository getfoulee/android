package com.eno33.foulee.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.dp
import com.eno33.foulee.R
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.WeekDay
import com.eno33.foulee.domain.WeekDayState
import com.eno33.foulee.domain.WeekStrip
import com.eno33.foulee.ui.components.DayChip
import com.eno33.foulee.ui.components.DayChipStyle
import com.eno33.foulee.ui.theme.FouleeTheme
import java.time.format.TextStyle
import java.util.Locale

private const val MIN_NAME_SCALE = 0.6f
private const val STACK_FROM_SCALE = 1.3f

/** An upcoming day that is not an active day is drawn as a rest day, as `Main.png` shows. */
internal fun chipStyle(day: WeekDay, goal: Goal): DayChipStyle = when (day.state) {
    WeekDayState.Kept -> DayChipStyle.Kept
    WeekDayState.Today -> DayChipStyle.Today
    WeekDayState.Missed -> DayChipStyle.Missed
    WeekDayState.Rest -> DayChipStyle.Rest
    WeekDayState.Upcoming -> if (goal.isActive(day.date)) DayChipStyle.Upcoming else DayChipStyle.Rest
}

/** "Lun": the locale's short name without its abbreviation dot, first letter capitalised. */
private fun shortName(day: WeekDay, locale: Locale): String =
    day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale).trimEnd('.').replaceFirstChar { it.titlecase(locale) }

/**
 * "Ta semaine" of the home: the count of kept days, the weekday names and the seven day chips.
 * One element for TalkBack, with no action: the week summary (Bilan) is not there yet.
 */
@Composable
internal fun WeekSection(week: WeekStrip, goal: Goal) {
    val locale = LocalConfiguration.current.locales[0]
    val title = stringResource(R.string.home_week_title)
    val spoken = pluralStringResource(R.plurals.home_week_spoken, week.keptDays, week.keptDays, week.plannedDays)
    Column(verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.cardGap)) {
        HorizontalDivider(color = FouleeTheme.colors.outline)
        Column(
            modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
            verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.cardGap),
        ) {
            val header: @Composable () -> Unit = {
                Text(title, style = FouleeTheme.type.title2, color = FouleeTheme.colors.ink, modifier = Modifier.semantics { heading() })
                if (week.plannedDays > 0) {
                    Text(
                        pluralStringResource(R.plurals.home_week_count, week.plannedDays, week.keptDays, week.plannedDays),
                        style = FouleeTheme.type.callout,
                        color = FouleeTheme.colors.secondaryText,
                    )
                }
            }
            // A big font puts the count under the title: side by side the title would be squeezed and cut.
            if (LocalDensity.current.fontScale > STACK_FROM_SCALE) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { header() }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { header() }
            }
            Row(Modifier.fillMaxWidth()) {
                for (day in week.days) {
                    val style = FouleeTheme.type.footnote
                    Text(
                        shortName(day, locale),
                        style = if (day.isToday) style.copy(fontWeight = FontWeight.Bold) else style,
                        color = if (day.isToday) FouleeTheme.colors.ink else FouleeTheme.colors.secondaryText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize * MIN_NAME_SCALE, maxFontSize = style.fontSize),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Row(Modifier.fillMaxWidth()) {
                for (day in week.days) {
                    val said = "${day.date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)} ${day.date.dayOfMonth}"
                    DayChip(
                        label = day.date.dayOfMonth.toString(),
                        style = chipStyle(day, goal),
                        contentDescription = said,
                        onClick = null,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
