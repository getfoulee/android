package com.eno33.foulee.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.eno33.foulee.R

val DmSans = FontFamily(
    Font(R.font.dm_sans_regular, FontWeight.Normal),
    Font(R.font.dm_sans_bold, FontWeight.Bold),
)

private val Hero44 = style(44.sp, 52.sp, FontWeight.Bold)

private fun style(size: TextUnit, line: TextUnit, weight: FontWeight) =
    TextStyle(fontFamily = DmSans, fontSize = size, lineHeight = line, fontWeight = weight)

/** The styles of `design/TOKENS.md`, "Type". The clock of the running session comes with M8. */
@Immutable
data class FouleeType(
    // TOKENS says "40 to 58" for a hero figure: this is the smallest. The goal figure has its own role, `displayGoal`; another hero asks for a larger size with `copy`.
    val display: TextStyle = style(40.sp, 48.sp, FontWeight.Bold),
    /** The figure of the goal card: iOS `scaledNumericFont(size: 44)`, with tabular figures so it does not move while dragged. */
    val displayGoal: TextStyle = Hero44.copy(fontFeatureSettings = "tnum"),
    /** Title of the welcome, iOS `scaledDisplayFont(size: 44)` with kerning -1. */
    val welcomeTitle: TextStyle = Hero44.copy(letterSpacing = (-1).sp),
    /** Line under the welcome title, iOS `FouleeFont.lead`. */
    val lead: TextStyle = style(20.sp, 25.sp, FontWeight.Normal),
    /** Line under the sports title: body size with the 24 sp line of `ChoixSports.html`. */
    val sportsLine: TextStyle = style(17.sp, 24.sp, FontWeight.Normal),
    val largeTitle: TextStyle = style(34.sp, 41.sp, FontWeight.Bold),
    val title1: TextStyle = style(28.sp, 34.sp, FontWeight.Bold),
    val title2: TextStyle = style(22.sp, 28.sp, FontWeight.Bold),
    val title3: TextStyle = style(20.sp, 25.sp, FontWeight.Bold),
    val headline: TextStyle = style(17.sp, 22.sp, FontWeight.Bold),
    val body: TextStyle = style(17.sp, 22.sp, FontWeight.Normal),
    val callout: TextStyle = style(16.sp, 21.sp, FontWeight.Normal),
    /** Message of the reset dialog: callout size with the 22 sp line of `Reinitialiser.png`. */
    val dialogMessage: TextStyle = style(16.sp, 22.sp, FontWeight.Normal),
    /** Buttons of the reset dialog. */
    val dialogButton: TextStyle = style(16.sp, 21.sp, FontWeight.Bold),
    val subheadline: TextStyle = style(15.sp, 20.sp, FontWeight.Normal),
    val footnote: TextStyle = style(13.sp, 18.sp, FontWeight.Normal),
    val caption: TextStyle = style(12.sp, 16.sp, FontWeight.Normal),
    /** Section eyebrow: `SectionEyebrow` upper-cases the text itself, the caller passes it as written. */
    val eyebrow: TextStyle = style(13.sp, 18.sp, FontWeight.Bold).copy(letterSpacing = 1.2.sp),
    /** The streak figure of the Bilan card, `BilanSemaine.html`: 58 over 62. */
    val recapStreak: TextStyle = display.copy(fontSize = 58.sp, lineHeight = 62.sp),
    /** Health Connect link of the Bilan. */
    val recapLink: TextStyle = style(14.sp, 20.sp, FontWeight.Bold),
)
