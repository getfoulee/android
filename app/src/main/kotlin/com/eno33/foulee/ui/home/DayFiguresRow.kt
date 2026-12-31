package com.eno33.foulee.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.eno33.foulee.R
import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.UnitSystem
import com.eno33.foulee.domain.distanceText
import com.eno33.foulee.domain.energyText
import com.eno33.foulee.ui.appLocale
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.Reading
import java.util.Locale

private const val MIN_TEXT_SCALE = 0.8f

/**
 * The day's distance and calories on one line, a rule between them (iOS `TodayDayFigures`).
 * A null reading is one not yet answered; it shows as a refused one does: a dash, never a zero (ADR 0011).
 * The cells are text, not buttons: the statistics they open come with M5.
 */
@Composable
internal fun DayFiguresRow(distance: Reading<Distance>?, energy: Reading<Energy>?) {
    val locale = appLocale()
    val colors = FouleeTheme.colors
    val dash = stringResource(R.string.home_figure_unknown)
    val unavailable = stringResource(R.string.home_steps_unavailable)
    val distanceName = stringResource(R.string.home_figure_distance)
    val energyName = stringResource(R.string.home_figure_energy)
    val distanceFigure = when (distance) {
        is Reading.Value -> distanceText(distance.value, locale)
        Reading.NoData -> distanceText(Distance(0.0), locale)
        else -> null
    }
    val energyFigure = when (energy) {
        is Reading.Value -> energyText(energy.value, locale)
        Reading.NoData -> energyText(Energy(0.0), locale)
        else -> null
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Cell(R.drawable.ic_location, colors.distanceGlyph, distanceFigure ?: dash, distanceName, distanceFigure?.let { spokenDistance(it, locale) } ?: unavailable)
        Box(Modifier.width(1.dp).height(20.dp).background(colors.outline))
        Cell(R.drawable.ic_flame, colors.caloriesGlyph, energyFigure ?: dash, energyName, energyFigure ?: unavailable)
    }
}

@Composable
private fun RowScope.Cell(@DrawableRes glyph: Int, tint: Color, text: String, name: String, spokenFigure: String) {
    val spoken = stringResource(R.string.home_spoken_pair, name, spokenFigure)
    Row(
        Modifier.weight(1f).defaultMinSize(minHeight = 44.dp).clearAndSetSemantics { contentDescription = spoken },
        horizontalArrangement = Arrangement.spacedBy(FouleeTheme.space.tightGap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(glyph), contentDescription = null, tint = tint)
        val style = FouleeTheme.type.headline
        Text(
            text,
            style = style,
            color = FouleeTheme.colors.ink,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize * MIN_TEXT_SCALE, maxFontSize = style.fontSize),
        )
    }
}

/** "4,1 km" read as "4,1 kilomètres", "2.5 mi" as "2.5 miles", as iOS `spokenDistanceText`. */
@Composable
private fun spokenDistance(text: String, locale: Locale): String {
    val number = text.substringBeforeLast(' ')
    return when (UnitSystem.of(locale)) {
        UnitSystem.Metric -> stringResource(R.string.home_distance_spoken_km, number)
        UnitSystem.Us, UnitSystem.Uk -> stringResource(R.string.home_distance_spoken_mi, number)
    }
}
