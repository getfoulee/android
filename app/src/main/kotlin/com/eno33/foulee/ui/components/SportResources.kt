package com.eno33.foulee.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.eno33.foulee.R
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.ui.theme.FouleeTheme

/** The name of a sport. */
internal val Sport.label: Int
    @StringRes get() = when (this) {
        Sport.Walking -> R.string.sport_walking
        Sport.Running -> R.string.sport_running
        Sport.Hiking -> R.string.sport_hiking
        Sport.TrailRunning -> R.string.sport_trail_running
        Sport.Strength -> R.string.sport_strength
        Sport.Hiit -> R.string.sport_hiit
        Sport.Yoga -> R.string.sport_yoga
        Sport.Rowing -> R.string.sport_rowing
        Sport.Elliptical -> R.string.sport_elliptical
        Sport.IndoorRunning -> R.string.sport_indoor_running
        Sport.Cycling -> R.string.sport_cycling
        Sport.IndoorCycling -> R.string.sport_indoor_cycling
        Sport.PoolSwimming -> R.string.sport_pool_swimming
        Sport.OpenWaterSwimming -> R.string.sport_open_water_swimming
        Sport.Triathlon -> R.string.sport_triathlon
        Sport.DownhillSkiing -> R.string.sport_downhill_skiing
        Sport.CrossCountrySkiing -> R.string.sport_cross_country_skiing
        Sport.Snowboarding -> R.string.sport_snowboarding
    }

/** The line icon of a sport, for lists: the 8 of `design/html/ChoixSports.html`, then Material Symbols for the others. */
internal val Sport.icon: Int
    @DrawableRes get() = when (this) {
        Sport.Walking -> R.drawable.ic_sport_walking
        Sport.Running -> R.drawable.ic_sport_running
        Sport.Hiking -> R.drawable.ic_sport_hiking
        Sport.TrailRunning -> R.drawable.ic_sport_trail_running
        Sport.Strength -> R.drawable.ic_sport_strength
        Sport.Hiit -> R.drawable.ic_sport_hiit
        Sport.Yoga -> R.drawable.ic_sport_yoga
        Sport.Rowing -> R.drawable.ic_sport_rowing
        Sport.Elliptical -> R.drawable.ic_sport_elliptical
        Sport.IndoorRunning -> R.drawable.ic_sport_indoor_running
        Sport.Cycling -> R.drawable.ic_sport_cycling
        Sport.IndoorCycling -> R.drawable.ic_sport_indoor_cycling
        Sport.PoolSwimming -> R.drawable.ic_sport_pool_swimming
        Sport.OpenWaterSwimming -> R.drawable.ic_sport_open_water_swimming
        Sport.Triathlon -> R.drawable.ic_sport_triathlon
        Sport.DownhillSkiing -> R.drawable.ic_sport_downhill_skiing
        Sport.CrossCountrySkiing -> R.drawable.ic_sport_cross_country_skiing
        Sport.Snowboarding -> R.drawable.ic_sport_snowboarding
    }

/** `design/TOKENS.md`, "Sports"; swimming takes the accent text. */
@Composable
internal fun Sport?.tint(): Color {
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
