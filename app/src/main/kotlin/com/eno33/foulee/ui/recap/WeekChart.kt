package com.eno33.foulee.ui.recap

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.eno33.foulee.R
import com.eno33.foulee.domain.PeriodDay
import com.eno33.foulee.domain.PeriodDayState
import com.eno33.foulee.ui.WeekdayStyle
import com.eno33.foulee.ui.appLocale
import com.eno33.foulee.ui.home.spokenDurationText
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.ui.weekdayName
import java.time.LocalDate

private const val MIN_TEXT_SCALE = 0.6f
private const val WEEK_LENGTH = 7

/**
 * The seven days of `BilanSemaine.png`, Monday first: the minutes above a bar, the weekday name below.
 * A bar is purple when the day is kept, orange with minutes short of the goal, grey with a "0" for a day lived with none,
 * and a flat light mark with no figure for a rest day, a day to come or a day before the readable history.
 * The bars are not read one by one: the chart has one spoken summary.
 */
@Composable
internal fun WeekChart(periodDays: List<PeriodDay>, today: LocalDate) {
    // A week in progress ends today: the days to come are drawn as upcoming, as the picture shows.
    val days = List(WEEK_LENGTH) { offset ->
        val date = periodDays.first().date.plusDays(offset.toLong())
        periodDays.firstOrNull { it.date == date } ?: PeriodDay(date, null, PeriodDayState.Upcoming)
    }
    val locale = appLocale()
    val space = FouleeTheme.space
    val tallest = days.maxOf { it.minutes ?: 0 }.coerceAtLeast(1)
    val spoken = days.mapNotNull { day ->
        val name = weekdayName(day.date.dayOfWeek, WeekdayStyle.Full, locale)
        if (day.state == PeriodDayState.Unknown) return@mapNotNull stringResource(R.string.recap_day_unknown, name)
        val minutes = day.minutes ?: return@mapNotNull null
        if (day.state == PeriodDayState.Rest && minutes == 0) {
            stringResource(R.string.recap_day_rest, name)
        } else {
            stringResource(R.string.recap_day_spoken, name, spokenDurationText(minutes))
        }
    }.joinToString(", ")
    // The area grows with the label line, so the tallest bar never meets the figure above it.
    val area = space.recapBarMax + space.dayChipGap + with(LocalDensity.current) { FouleeTheme.type.subheadline.lineHeight.toDp() } + space.recapBarAreaSlack
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken },
        horizontalArrangement = Arrangement.spacedBy(space.dayChipGap),
    ) {
        for (day in days) {
            val isToday = day.date == today
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(space.tightGap)) {
                Column(
                    Modifier.height(area),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(space.dayChipGap, Alignment.Bottom),
                ) {
                    Bar(day, tallest)
                }
                val name = FouleeTheme.type.subheadline
                Text(
                    weekdayName(day.date.dayOfWeek, WeekdayStyle.Short, locale),
                    style = name.copy(fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal),
                    color = if (isToday) FouleeTheme.colors.ink else FouleeTheme.colors.secondaryText,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = name.fontSize * MIN_TEXT_SCALE, maxFontSize = name.fontSize),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun Bar(day: PeriodDay, tallest: Int) {
    val colors = FouleeTheme.colors
    val space = FouleeTheme.space
    val minutes = day.minutes
    val figure = minutes != null && (minutes > 0 || day.state == PeriodDayState.Today || day.state == PeriodDayState.Missed)
    val color: Color = when {
        day.state == PeriodDayState.Kept -> colors.accent
        // A rest day has no goal to fall short of.
        day.state == PeriodDayState.Rest && minutes != null && minutes > 0 -> colors.accent
        minutes != null && minutes > 0 -> colors.minutes
        figure -> colors.outline
        else -> colors.divider
    }
    if (figure) {
        val label = FouleeTheme.type.subheadline
        Text(
            minutes.toString(),
            style = label.copy(fontWeight = FontWeight.Bold),
            color = colors.ink,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = label.fontSize * MIN_TEXT_SCALE, maxFontSize = label.fontSize),
        )
    }
    val height = if (minutes != null && minutes > 0) maxOf(space.recapBarFlat, space.recapBarMax * (minutes / tallest.toFloat())) else space.recapBarFlat
    Box(Modifier.width(space.recapBarWidth).height(height).clip(if (height > space.recapBarFlat) FouleeTheme.shapes.recapBar else FouleeTheme.shapes.recapFlatBar).background(color))
}
