package com.eno33.foulee.ui.home

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.eno33.foulee.R
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.KeptDays
import com.eno33.foulee.domain.PlannedDays
import com.eno33.foulee.domain.WeekDay
import com.eno33.foulee.domain.WeekDayState
import com.eno33.foulee.domain.WeekStrip
import com.eno33.foulee.ui.components.DayChip
import com.eno33.foulee.ui.components.DayChipStyle
import com.eno33.foulee.ui.WeekdayStyle
import com.eno33.foulee.ui.appLocale
import com.eno33.foulee.ui.weekdayName
import com.eno33.foulee.ui.theme.FouleeTheme
import java.util.Locale

private const val MIN_NAME_SCALE = 0.6f
private const val STACK_FROM_SCALE = 1.3f

/** An upcoming day that is not an active day is drawn as a rest day, as `Main.png` shows. */
internal fun chipStyle(day: WeekDay, goal: Goal): DayChipStyle = when (day.state) {
    WeekDayState.Kept -> if (day.isToday) DayChipStyle.KeptToday else DayChipStyle.Kept
    WeekDayState.Today -> DayChipStyle.Today
    WeekDayState.Missed -> DayChipStyle.Missed
    WeekDayState.Rest -> DayChipStyle.Rest
    WeekDayState.Upcoming -> if (goal.isActive(day.date)) DayChipStyle.Upcoming else DayChipStyle.Rest
}

/** "Lun": the locale's short name without its abbreviation dot, first letter capitalised. */
private fun shortName(day: WeekDay, locale: Locale): String =
    weekdayName(day.date.dayOfWeek, WeekdayStyle.Short, locale)

// The only calls to pluralStringResource for the counts: typed, so a swap does not compile.
@Composable
private fun weekSpoken(kept: KeptDays, planned: PlannedDays): String =
    pluralStringResource(R.plurals.home_week_spoken, kept.value, kept.value, planned.value)

@Composable
internal fun weekCount(kept: KeptDays, planned: PlannedDays): String =
    pluralStringResource(R.plurals.home_week_count, planned.value, kept.value, planned.value)

/**
 * "Ta semaine" of the home: the count of kept days, the weekday names and the seven day chips.
 * One element for TalkBack that opens the week summary (Bilan), with the spoken hint of iOS `RecapHomeCard`.
 */
@Composable
internal fun WeekSection(week: WeekStrip, goal: Goal, onOpen: () -> Unit) {
    val locale = appLocale()
    val title = stringResource(R.string.home_week_title)
    // As iOS: no count to read when no day is planned.
    val spoken = if (week.plannedDays.value > 0) {
        weekSpoken(week.keptDays, week.plannedDays)
    } else {
        title
    }
    val names = FouleeTheme.type.footnote.copy(fontWeight = FontWeight.SemiBold)
    Column(verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.cardGap)) {
        HorizontalDivider(color = FouleeTheme.colors.outline)
        Column(
            modifier = Modifier
                .clickable(onClickLabel = stringResource(R.string.home_week_hint), role = Role.Button, onClick = onOpen)
                .clearAndSetSemantics { contentDescription = spoken },
            verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.weekHeaderGap),
        ) {
            val header: @Composable (Modifier) -> Unit = { baseline ->
                Text(title, style = FouleeTheme.type.title2, color = FouleeTheme.colors.ink, modifier = baseline)
                if (week.plannedDays.value > 0) {
                    Text(
                        weekCount(week.keptDays, week.plannedDays),
                        style = FouleeTheme.type.callout,
                        color = FouleeTheme.colors.secondaryText,
                        modifier = baseline,
                    )
                }
            }
            // A big font puts the count under the title: side by side the title would be squeezed and cut.
            if (LocalDensity.current.fontScale > STACK_FROM_SCALE) {
                Column(verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.hairGap)) { header(Modifier) }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) { header(Modifier.alignByBaseline()) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(FouleeTheme.space.dayChipGap)) {
                for (day in week.days) {
                    // Not read by TalkBack (the section is one element); the test finds the chips by it.
                    val said = "${weekdayName(day.date.dayOfWeek, WeekdayStyle.Full, locale, capitalise = false)} ${day.date.dayOfMonth}"
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.tightGap)) {
                        Text(
                            shortName(day, locale),
                            style = names,
                            color = if (day.isToday) FouleeTheme.colors.ink else FouleeTheme.colors.secondaryText,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            autoSize = TextAutoSize.StepBased(minFontSize = names.fontSize * MIN_NAME_SCALE, maxFontSize = names.fontSize),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        DayChip(
                            label = day.date.dayOfMonth.toString(),
                            style = chipStyle(day, goal),
                            contentDescription = said,
                            onClick = null,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
