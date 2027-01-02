package com.eno33.foulee.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Gutters, gaps and sizes of `design/TOKENS.md`, "Shape and space". */
@Immutable
data class FouleeSpace(
    val gutter: Dp = 20.dp,
    val onboardingGutter: Dp = 24.dp,
    val sectionGap: Dp = 20.dp,
    val blockGap: Dp = 24.dp,
    val cardGap: Dp = 16.dp,
    val eyebrowGap: Dp = 12.dp,
    val dayChipGap: Dp = 6.dp,
    val hairGap: Dp = 4.dp,
    val tightGap: Dp = 8.dp,
    val textToPill: Dp = 14.dp,
    val firstDayTitleWidth: Dp = 220.dp,
    val pillHeight: Dp = 56.dp,
    val roundButton: Dp = 48.dp,
    val roundButtonBesidePill: Dp = 58.dp,
    val touchTarget: Dp = 48.dp,
    val dayChip: Dp = 44.dp,
    val iconSquare: Dp = 40.dp,
    /** Sizes read from `design/html/Acces.html`: TOKENS has no role for them. */
    val appMarkTile: Dp = 110.dp,
    val onboardingTop: Dp = 64.dp,
    val onboardingBottom: Dp = 32.dp,
    val onboardingGap: Dp = 28.dp,
    val appMarkShadow: Dp = 14.dp,
    val cardPadding: Dp = 14.dp,
    /** Sides of a card, from `Objectif.html`: TOKENS has no role for it. */
    val cardInset: Dp = 18.dp,
    /** Settings > Objectifs (`ReglageObjectifs.html`): inset of a card. */
    val settingsCardInset: Dp = 16.dp,
    /** Settings > Objectifs: extra space above the back button. */
    val settingsTop: Dp = 32.dp,
    /** Settings > Objectifs: gap between a card title and its content. */
    val settingsCardGap: Dp = 10.dp,
    /** Settings > Objectifs: gap between the days card title, the chips and the footer. */
    val settingsDaysGap: Dp = 14.dp,
    /** Pill text padding, `Acces.html`. */
    val pillPaddingX: Dp = 20.dp,
    val pillPaddingY: Dp = 12.dp,
    /** Day chip of the goal screen, `Objectif.html`. */
    val goalDayChip: Dp = 48.dp,
    /** Streak badge minimum height, `Main.html`. */
    val streakBadge: Dp = 44.dp,
    val rowTextGap: Dp = 2.dp,
    /** Notice with an action, `ReglageAutorisations.html`: text to pill, and the icon size. */
    val noticeGap: Dp = 14.dp,
    val noticeIcon: Dp = 22.dp,
    /** Settings > À propos (`ReglageApropos.html`): between the parts of a row */
    val aboutRowGap: Dp = 12.dp,
    /** Between the rows of the info card, `ReglageApropos.html`. */
    val aboutInfoGap: Dp = 14.dp,
    /** Icon sizes of a link row, `ReglageApropos.html` (svg width 21 and 17). */
    val aboutLinkIcon: Dp = 21.dp,
    val externalIcon: Dp = 17.dp,
    /** Inset of the reset dialog, `Reinitialiser.html`. */
    val resetDialogInset: Dp = 24.dp,
    /** Header to weekday grid of the home week, `Main.html` and iOS `RecapHomeCard`. */
    val weekHeaderGap: Dp = 14.dp,
    /** Brand rows of the home top, from `Main.html`. */
    val homeTopGap: Dp = 10.dp,
    val brandMarkHeight: Dp = 25.dp,
    /** Ring of a kept today: stroke and distance outside the circle, iOS `WeekStripRow`. */
    val todayRingWidth: Dp = 2.5.dp,
    val todayRingOffset: Dp = 4.dp,
    /** Distance and calories row of the home, `Main.html`: the rule between the cells and the cell minimum height. */
    val figureRuleWidth: Dp = 1.dp,
    val figureRuleHeight: Dp = 20.dp,
    val figureCellHeight: Dp = 44.dp,
    /** Welcome step, `Bienvenue.html`. */
    val welcomeTop: Dp = 52.dp,
    val welcomeColumnGap: Dp = 16.dp,
    val welcomeGap: Dp = 32.dp,
    val welcomeRowGap: Dp = 20.dp,
    val welcomeRowIconGap: Dp = 14.dp,
    val sportRowIconGap: Dp = 14.dp,
    val welcomeIconSquare: Dp = 36.dp,
    /** Sports step, `ChoixSports.html`. */
    val sportsTop: Dp = 56.dp,
    /** Nouveautés sheet, `Nouveautes.html`. */
    val whatsNewTop: Dp = 32.dp,
    val whatsNewRowGap: Dp = 24.dp,
    val whatsNewIconGap: Dp = 16.dp,
    val whatsNewIcon: Dp = 24.dp,
    val sportRowMin: Dp = 68.dp,
    val sportRowGap: Dp = 10.dp,
    /** 12 dp of padding inside the 2 dp border, which takes no layout space in Compose: content starts 14 dp in. */
    val sportRowInset: Dp = 14.dp,
    val sportRowBorder: Dp = 2.dp,
    val sportCheck: Dp = 18.dp,
    val stepDot: Dp = 8.dp,
    val stepDotActive: Dp = 22.dp,
    val stepDotGap: Dp = 6.dp,
    /** Bilan, `BilanSemaine.html`: streak card height, bar area, tallest bar, bar width, flat bar, session row icon and minimum height. */
    val recapStreakCard: Dp = 160.dp,
    /** Padding of the streak card, flame size, gap between "at least" and the number. */
    val recapStreakPad: Dp = 16.dp,
    val recapFlame: Dp = 20.dp,
    val recapNumberGap: Dp = 6.dp,
    /** Room under the label line of the bar area, so the tallest bar never meets the figure above it. */
    val recapBarAreaSlack: Dp = 2.dp,
    /** Empty week card padding and icon, Health Connect link padding and icon. */
    val recapEmptyH: Dp = 24.dp,
    val recapEmptyV: Dp = 28.dp,
    val recapEmptyIcon: Dp = 28.dp,
    val recapLinkPad: Dp = 8.dp,
    val recapLinkIcon: Dp = 18.dp,
    val recapRowPad: Dp = 4.dp,
    val recapBarMax: Dp = 100.dp,
    val recapBarWidth: Dp = 26.dp,
    val recapBarFlat: Dp = 3.dp,
    val recapRowIcon: Dp = 50.dp,
    val recapRowMin: Dp = 66.dp,
)
