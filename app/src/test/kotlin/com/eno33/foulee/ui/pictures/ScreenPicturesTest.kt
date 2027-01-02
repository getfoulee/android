package com.eno33.foulee.ui.pictures

import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.eno33.foulee.FakeGoalStore
import com.eno33.foulee.R
import com.eno33.foulee.domain.Goal
import com.eno33.foulee.domain.Distance
import com.eno33.foulee.domain.Energy
import com.eno33.foulee.domain.Steps
import com.eno33.foulee.domain.LastOuting
import com.eno33.foulee.domain.Sport
import com.eno33.foulee.domain.Streak
import com.eno33.foulee.domain.WeekStrip
import com.eno33.foulee.sampleRelease
import com.eno33.foulee.ui.whatsnew.WhatsNewContent
import com.eno33.foulee.ui.AccessScreen
import com.eno33.foulee.ui.GoalRoute
import com.eno33.foulee.ui.GoalMode
import com.eno33.foulee.ui.GoalScreen
import com.eno33.foulee.ui.HomeScreen
import com.eno33.foulee.ui.recap.RecapFixtures
import com.eno33.foulee.ui.recap.RecapScreen
import com.eno33.foulee.ui.firstlaunch.WelcomeStep
import com.eno33.foulee.ui.firstlaunch.SportsStep
import com.eno33.foulee.ui.settings.GoalsPage
import com.eno33.foulee.domain.FavoriteSports
import com.eno33.foulee.ui.components.CardSection
import com.eno33.foulee.ui.components.DayChip
import com.eno33.foulee.ui.components.DayChipStyle
import com.eno33.foulee.ui.components.DayHero
import com.eno33.foulee.ui.components.HeroTrack
import com.eno33.foulee.ui.components.BannerArt
import com.eno33.foulee.ui.components.IllustrationBanner
import com.eno33.foulee.ui.components.PrimaryPill
import com.eno33.foulee.ui.components.RoundButton
import com.eno33.foulee.ui.components.SecondaryPill
import com.eno33.foulee.ui.components.StreakBadge
import com.eno33.foulee.ui.components.ValueSlider
import com.eno33.foulee.ui.components.ValueSliderStyle
import com.eno33.foulee.ui.theme.FouleeTheme
import com.eno33.foulee.usecase.AccessState
import com.eno33.foulee.usecase.GoalSave
import com.eno33.foulee.usecase.DayFigures
import com.eno33.foulee.usecase.Reading
import com.eno33.foulee.usecase.TodayResult
import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import com.eno33.foulee.domain.PeriodKind
import com.eno33.foulee.domain.RecapPeriod
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class ScreenPicturesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 29)
    private val weekdays = setOf(
        DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY,
    )
    private val goal30 = Goal(30, weekdays)
    private val goalWithSteps = Goal(30, weekdays, Steps(8_000))
    // Monday kept and Tuesday under goal, as in Main.png and AccueilSombre.png (whose 34 min hero and 1/5 count disagree in the drawing).
    private val week = WeekStrip.of(mapOf(today.minusDays(1) to 40, today to 18), goal30, today)
    private val emptyWeek = WeekStrip.of(emptyMap(), goal30, today)

    @Composable
    private fun Home(result: TodayResult, figures: DayFigures? = null) = HomeScreen(
        result, today, ZoneOffset.UTC,
        onRetry = {}, onAsk = {}, onAskWhole = {}, onOpenSettings = {}, onOpenAppSettings = {}, onOpenRecap = {},
        canOpenSettings = true, figures = figures,
    )

    @Test
    fun main() = picture("Main", 1130) {
        Home(TodayResult.Ready(18, goalWithSteps, Streak(current = 12, best = 12, isAtLeast = false), readableFrom = null, canAskWhole = false, week = week, lastOuting = LastOuting(Sport.Running, Instant.parse("2026-12-29T08:00:00Z"), 18)), figures = DayFigures(Reading.Value(Steps(5_240)), Reading.Value(Distance(4_100.0)), Reading.Value(Energy(286.4))))
    }

    @Test
    fun accueilSombre() = picture("AccueilSombre", 1263) {
        Home(TodayResult.Ready(34, goalWithSteps, Streak(current = 30, best = 30, isAtLeast = true), readableFrom = today.minusDays(30), canAskWhole = true, week = week, lastOuting = LastOuting(Sport.Hiking, Instant.parse("2026-12-29T08:00:00Z"), 34)), figures = DayFigures(Reading.Value(Steps(9_120)), Reading.Value(Distance(4_100.0)), Reading.Value(Energy(286.4))))
    }

    @Test
    fun accueilPremierJour() = picture("AccueilPremierJour", 1104) {
        Home(TodayResult.NothingRecorded(goalWithSteps, since = today, canAskWhole = false, week = emptyWeek), figures = DayFigures(Reading.Value(Steps(1_200)), Reading.Value(Distance(4_100.0)), Reading.Value(Energy(286.4))))
    }

    @Test
    fun accueilRefus() = picture("AccueilRefus", 1000) {
        Home(TodayResult.Ready(18, goalWithSteps, Streak(current = 12, best = 12, isAtLeast = false), readableFrom = null, canAskWhole = false, week = week, lastOuting = LastOuting(Sport.Running, Instant.parse("2026-12-29T08:00:00Z"), 18)), figures = DayFigures(Reading.Value(Steps(5_240)), Reading.Refused, Reading.Value(Energy(286.4))))
    }

    @Test
    fun bilanSemaine() = picture("BilanSemaine", 915) {
        RecapScreen(RecapFixtures.ready(), AccessState.Granted, RecapFixtures.today, ZoneOffset.UTC, onClose = {}, onRetry = {}, onAsk = {}, onOpenSettings = {}, canOpenSettings = true, onEarlier = {}, onLater = {}, onAskWhole = {})
    }

    @Test
    fun bilanSemainePassee() = picture("BilanSemainePassee", 915) {
        RecapScreen(
            RecapFixtures.ready(
                period = RecapPeriod(PeriodKind.Week, LocalDate.parse("2026-12-21"), LocalDate.parse("2026-12-27")),
                minutes = mapOf(LocalDate.parse("2026-12-23") to 35, LocalDate.parse("2026-12-24") to 20),
                readableFrom = LocalDate.parse("2026-12-23"), canGoLater = true, canAskWhole = true,
            ),
            AccessState.Granted, RecapFixtures.today, ZoneOffset.UTC, onClose = {}, onRetry = {}, onAsk = {}, onOpenSettings = {}, canOpenSettings = true, onEarlier = {}, onLater = {}, onAskWhole = {},
        )
    }

    @Test
    fun bilanVide() = picture("BilanVide", 915) {
        RecapScreen(RecapFixtures.empty(), AccessState.Granted, RecapFixtures.today, ZoneOffset.UTC, onClose = {}, onRetry = {}, onAsk = {}, onOpenSettings = {}, canOpenSettings = true, onEarlier = {}, onLater = {}, onAskWhole = {})
    }

    @Test
    fun objectif() = picture("Objectif", 915) {
        GoalScreen(goalWithSteps, failure = null, onBack = {}, onMinutes = {}, onSteps = {}, onToggle = {})
    }

    @Test
    fun objectifSaveFailed() = picture("Objectif-saveFailed", 915) {
        GoalScreen(goalWithSteps, failure = 1, onBack = {}, onMinutes = {}, onSteps = {}, onToggle = {})
    }

    @Test
    fun objectifReadFailed() = picture("Objectif-readFailed", 915) {
        GoalRoute(FakeGoalStore().also { it.fail() }, onBack = {})
    }

    @Test
    fun objectifPremierLancement() = picture("ObjectifPremierLancement", 915) {
        GoalScreen(goalWithSteps, failure = null, onBack = {}, onMinutes = {}, onSteps = {}, onToggle = {}, mode = GoalMode.FirstLaunch {})
    }

    @Test
    fun nouveautes() = picture("Nouveautes", 915) { WhatsNewContent(sampleRelease, onClose = {}, Modifier.fillMaxSize()) }

    @Test
    fun bienvenue() = picture("Bienvenue", 915) { WelcomeStep(onStart = {}) }

    @Test
    fun choixSports() = picture("ChoixSports", 1000) {
        SportsStep(FavoriteSports.of(setOf(Sport.Walking, Sport.Running, Sport.Hiking)), onToggle = {}, onContinue = {})
    }

    @Test
    fun reglageObjectifs() = picture("ReglageObjectifs", 1397) {
        GoalsPage(
            goalWithSteps, FavoriteSports.of(setOf(Sport.Walking, Sport.Running, Sport.Hiking)),
            onGoal = {}, onToggle = {}, onBack = {},
        )
    }

    @Test
    fun reglages() = picture("Reglages", 915) {
        com.eno33.foulee.ui.settings.SettingsScreen(
            "En semaine · 30 min · 8 000 pas", "À autoriser\u00A0: Pas et Distance", "Système", "Version 0.1.0",
            onOpenGoals = {}, onOpenDisplay = {}, onOpenAccess = {}, onOpenAbout = {}, onClose = {},
        )
    }

    @Test
    fun reglageAffichage() = picture("ReglageAffichage", 420) {
        com.eno33.foulee.ui.settings.DisplayPage(com.eno33.foulee.usecase.Theme.System, onTheme = {}, onBack = {})
    }

    @Test
    fun reglageApropos() = picture("ReglageApropos", 740) {
        com.eno33.foulee.ui.settings.AboutPage(
            "0.1.0", com.eno33.foulee.ui.settings.appLinks(java.util.Locale.FRENCH),
            onCopyVersion = {}, onOpenLink = {}, confirming = false, failure = null, onAskReset = {}, onCancelReset = {}, onConfirmReset = {}, onBack = {},
        )
    }

    @Test
    fun reinitialiser() = picture("Reinitialiser", 1184) {
        // A dialog is a window the capture does not see: the page, the scrim of the drawing, then the dialog card.
        Box(Modifier.fillMaxSize()) {
            com.eno33.foulee.ui.settings.AboutPage(
                "0.1.0", com.eno33.foulee.ui.settings.appLinks(java.util.Locale.FRENCH),
                onCopyVersion = {}, onOpenLink = {}, confirming = false, failure = null,
                onAskReset = {}, onCancelReset = {}, onConfirmReset = {}, onBack = {},
            )
            Box(Modifier.fillMaxSize().background(Color(0xFF241731).copy(alpha = 0.45f)))
            Box(Modifier.padding(start = 32.dp, end = 32.dp, top = 330.dp)) {
                com.eno33.foulee.ui.settings.ResetDialogBody(onCancel = {}, onConfirm = {})
            }
        }
    }

    @Test
    fun reglageAutorisations() = picture("ReglageAutorisations", 915) {
        com.eno33.foulee.ui.settings.AccessPage(canOpenHealthConnect = true, onOpenHealthConnect = {}, onBack = {})
    }

    @Test
    fun acces() = picture("Acces", 915) {
        AccessScreen(AccessState.Missing, onAsk = {}, onOpenSettings = {}, onRetry = {}, canOpenSettings = true)
    }

    @Test
    fun accesUnavailable() = picture("Acces-unavailable", 915) {
        AccessScreen(AccessState.Unavailable, onAsk = {}, onOpenSettings = {}, onRetry = {}, canOpenSettings = true)
    }

    @Test
    fun accesFailed() = picture("Acces-failed", 915) {
        AccessScreen(AccessState.Failed, onAsk = {}, onOpenSettings = {}, onRetry = {}, canOpenSettings = true)
    }

    @Test
    fun componentsPills() = picture("Components-pills", 470) {
        Column(Modifier.fillMaxSize().background(FouleeTheme.colors.background).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundButton(R.drawable.ic_back, "Retour", onClick = {})
                RoundButton(R.drawable.ic_settings, "Réglages", onClick = {}, size = 58.dp)
            }
            PrimaryPill("Autoriser l’accès", onClick = {}, modifier = Modifier.fillMaxWidth())
            SecondaryPill("Ouvrir Santé Connect", onClick = {}, modifier = Modifier.fillMaxWidth())
            PrimaryPill("Désactivé", onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth())
            CardSection("Objectif d’activité", "Au moins un jour.") { Text("30 minutes", color = FouleeTheme.colors.ink) }
        }
    }

    @Test
    fun componentsDays() = picture("Components-days", 300) {
        Column(Modifier.fillMaxSize().background(FouleeTheme.colors.background).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                DayChip("", DayChipStyle.Kept, "Kept", null)
                DayChip("28", DayChipStyle.Missed, "Missed", null)
                DayChip("29", DayChipStyle.Today, "Today", null)
                DayChip("30", DayChipStyle.Upcoming, "Upcoming", null)
                DayChip("2", DayChipStyle.Rest, "Rest", null)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (letter in listOf("L", "M", "M", "J", "V")) DayChip(letter, DayChipStyle.Selected, letter, {})
                for (letter in listOf("S", "D")) DayChip(letter, DayChipStyle.Unselected, letter, {})
            }
        }
    }

    @Test
    fun componentsBadge() = picture("Components-badge", 160) {
        Column(Modifier.fillMaxSize().background(FouleeTheme.colors.background).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            StreakBadge("12 j", "12 jours")
            StreakBadge("30+ j", "Au moins 30 jours")
        }
    }

    @Test
    fun componentsHero() = picture("Components-hero", 900) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            for ((progress, label) in listOf(0f to "0 / 30 min", 0.6f to "18 / 30 min", 1.3f to "39 / 30 min")) {
                DayHero(
                    "Encore 12 min", "pour atteindre ton objectif",
                    listOf(HeroTrack(label, progress, FouleeTheme.colors.heroMinutes, "Minutes", label)), label,
                )
            }
        }
    }

    @Test
    fun componentsBanner() = picture("Components-banner", 700) {
        Column(Modifier.fillMaxSize().background(FouleeTheme.colors.background).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            IllustrationBanner(BannerArt.Picture(R.drawable.sport_running), "Dernière sortie", "Course", "Ce matin · 2,9 km · 18 min", "Course")
            IllustrationBanner(BannerArt.Picture(R.drawable.sport_walking), "Dernière sortie", "Marche", "Hier · 3,4 km · 40 min", "Marche")
            IllustrationBanner(BannerArt.Tint(FouleeTheme.colors.neutralTint), "Dernière sortie", "Course", "Ce matin · 2,9 km · 18 min", "Course")
            IllustrationBanner(
                BannerArt.Picture(R.drawable.sport_walking), "Dernière séance", "Ta première t’attend", null, "Ta première t’attend",
                titleStyle = FouleeTheme.type.title1, titleWidth = 220.dp,
            )
        }
    }

    @Test
    fun componentsSlider() = picture("Components-slider", 220) {
        Column(Modifier.fillMaxSize().background(FouleeTheme.colors.background).padding(20.dp)) {
            CardSection(title = null, footer = null) {
                ValueSlider(
                    value = 30, choices = Goal.MinuteChoices, unitText = "minutes",
                    label = "Objectif quotidien", style = ValueSliderStyle.Centered("10 min", "60 min"), color = FouleeTheme.colors.minutes, onChange = {}, enabled = true,
                )
            }
        }
    }

    @Test
    fun writesPngsOfTheAskedSizeToThePicturesDir() {
        val dir = folder.newFolder()
        withPicturesDir(dir.path) {
            picture("Size", 640) { AccessScreen(AccessState.Missing, {}, {}, {}, true) }
        }
        assertEquals(setOf("Size-light.png", "Size-dark.png"), dir.list().orEmpty().toSet())
        for (file in dir.listFiles().orEmpty()) {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, options)
            assertEquals(PICTURE_WIDTH_DP, options.outWidth)
            assertEquals(640, options.outHeight)
        }
    }

    @Test
    fun writesNothingWithoutAPicturesDir() {
        val dir = File("build/pictures")
        val before = dir.list().orEmpty().toSet()
        withPicturesDir(null) {
            picture("Nowhere", 640) { AccessScreen(AccessState.Missing, {}, {}, {}, true) }
        }
        assertEquals(before, dir.list().orEmpty().toSet())
    }

    private fun withPicturesDir(path: String?, block: () -> Unit) {
        val previous = System.getProperty(PICTURES_DIR_PROPERTY)
        if (path == null) System.clearProperty(PICTURES_DIR_PROPERTY) else System.setProperty(PICTURES_DIR_PROPERTY, path)
        try {
            block()
        } finally {
            if (previous == null) System.clearProperty(PICTURES_DIR_PROPERTY) else System.setProperty(PICTURES_DIR_PROPERTY, previous)
        }
    }

    @Test
    fun aThrowingComposableFailsTheTest() {
        val failure = assertThrows(IllegalStateException::class.java) {
            picture("Boom", 100) { error("boom") }
        }
        assertEquals("boom", failure.message)
    }
}
