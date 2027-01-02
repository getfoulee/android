package com.eno33.foulee.ui.recap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.eno33.foulee.R
import com.eno33.foulee.domain.Session
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.domain.durationText
import com.eno33.foulee.ui.WeekdayStyle
import com.eno33.foulee.ui.appLocale
import com.eno33.foulee.ui.components.IconSquare
import com.eno33.foulee.ui.components.icon
import com.eno33.foulee.ui.components.label
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.ui.weekdayName
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * A row of "Tes séances": the sport, its weekday and time, and the duration. One element for TalkBack.
 * Not tappable until the detail story: no chevron, no click.
 */
@Composable
internal fun SessionRowItem(session: Session, zone: ZoneId) {
    val locale = appLocale()
    val sport = session.sport
    val start = remember(session.start, zone) { session.start.atZone(zone) }
    val time = remember(start, locale) { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(start) }
    val moment = stringResource(R.string.home_last_outing_line, weekdayName(start.dayOfWeek, WeekdayStyle.Full, locale), time)
    Row(
        Modifier.fillMaxWidth().heightIn(min = FouleeTheme.space.recapRowMin).semantics(mergeDescendants = true) {}.padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(FouleeTheme.space.textToPill),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconSquare(sport?.icon ?: R.drawable.ic_flame, sport.tint(), size = FouleeTheme.space.recapRowIcon)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(FouleeTheme.space.hairGap)) {
            Text(stringResource(sport?.label ?: R.string.sport_unknown), style = FouleeTheme.type.headline, color = FouleeTheme.colors.ink)
            Text(moment, style = FouleeTheme.type.subheadline, color = FouleeTheme.colors.secondaryText)
        }
        Text(durationText(session.active.toMinutes().toInt(), locale), style = FouleeTheme.type.headline, color = FouleeTheme.colors.ink)
    }
}

/** `design/TOKENS.md`, "Sports"; swimming takes the accent text. */
@Composable
private fun Sport?.tint(): Color {
    val colors = FouleeTheme.colors
    return when (this) {
        null -> colors.neutralTint
        Sport.Running, Sport.TrailRunning, Sport.IndoorRunning -> colors.sportRun
        Sport.Walking, Sport.DownhillSkiing, Sport.CrossCountrySkiing, Sport.Snowboarding -> colors.sportWalk
        Sport.Hiking -> colors.sportHike
        Sport.Cycling, Sport.IndoorCycling, Sport.Triathlon -> colors.sportRide
        Sport.Strength, Sport.Hiit, Sport.Yoga, Sport.Rowing, Sport.Elliptical -> colors.sportStrength
        Sport.PoolSwimming, Sport.OpenWaterSwimming -> colors.accentText
    }
}
