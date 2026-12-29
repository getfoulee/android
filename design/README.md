# The target: what every screen must look like

> Protected folder. Only the board changes it.

Board decision of 2026-12-29: the Android app is a faithful copy of the iPhone app. Someone who
switches phone must not feel lost. Same colours, same illustrations, same buttons, same texts, same
order of the blocks. The screens below are the target, 412 dp wide.

- `screens/`: one picture per screen, 1 px = 1 dp. **Look at it before writing or reviewing a screen.**
- `html/`: the source of each picture. Read it for exact sizes, spacing, radii and colours. It is a
  drawing, not code to translate line by line.
- `assets/`: the illustrations and icons the pictures use.
- [`TOKENS.md`](TOKENS.md): colours, type, radii and shared components.

## Which source wins

1. A **rule** (streak, minutes, thresholds, what a figure means): `contract/`, then the iOS code.
2. The **look and the order** of a screen: the picture here.
3. A **state no picture shows** (loading, failure, large text, a longer list): the iOS view named in the
   table, in `Foulee/Features/` of [getfoulee/foulee](https://github.com/getfoulee/foulee).
4. The **French text**: the picture, then `Localizable.xcstrings` of the iOS app, then
   `docs/knowledge/FRENCH_WORDING.md`. The English text comes from the iOS catalogue.

A picture that contradicts a rule is a mistake in the picture: say so in the issue, follow the rule.

## Screens

| Milestone | Screen | What it is | iOS view |
|---|---|---|---|
| M2 | [Main](screens/Main.png) | Home, morning, goal not reached | `Home/TodayScreen` |
| M2 | [AccueilDefile](screens/AccueilDefile.png) | Home scrolled: the start capsule appears at the bottom | `Home/StartCapsule` |
| M2 | [AccueilSombre](screens/AccueilSombre.png) | Home in dark theme, goal reached | `Home/TodayHeroCard` |
| M2 | [AccueilPremierJour](screens/AccueilPremierJour.png) | Home on the first day | `Home/LastOutingCard` |
| M2 | [Objectif](screens/Objectif.png) | Goal | `Onboarding/OnboardingGoalView` |
| M2 | [Acces](screens/Acces.png) | Health Connect access | `Onboarding/OnboardingPermissionsView` |
| M4 | [Bienvenue](screens/Bienvenue.png) | First launch 1: welcome | `Onboarding/OnboardingWelcomeView` |
| M4 | [ChoixSports](screens/ChoixSports.png) | First launch 2: favourite sports | `Onboarding/OnboardingActivityView` |
| M4 | [Reglages](screens/Reglages.png) | Settings | `Settings/SettingsScreen` |
| M4 | [ReglageObjectifs](screens/ReglageObjectifs.png) | Settings: goals | `Settings/SettingsGoalsPage` |
| M4 | [ReglageAffichage](screens/ReglageAffichage.png) | Settings: display | `Settings/SettingsDisplayPage` |
| M4 | [ReglageAutorisations](screens/ReglageAutorisations.png) | Settings: permissions | `Settings/SettingsAccessPage` |
| M4 | [ReglageApropos](screens/ReglageApropos.png) | Settings: about | `Settings/SettingsAboutPage` |
| M4 | [Reinitialiser](screens/Reinitialiser.png) | Settings: reset dialog | `Settings/SettingsResetSection` |
| M4 | [Nouveautes](screens/Nouveautes.png) | What is new after an update | `WhatsNew/WhatsNewSheet` |
| M5 | [BilanSemaine](screens/BilanSemaine.png) | Summary of the week | `Recap/RecapScreen` |
| M5 | [BilanMois](screens/BilanMois.png) | Summary of the month | `Recap/RecapDays` |
| M5 | [BilanAnnee](screens/BilanAnnee.png) | Streak over 12 months | `Recap/RecapStreak` |
| M5 | [BilanVide](screens/BilanVide.png) | Week without activity | `Recap/RecapScreen` |
| M5 | [PartageBilan](screens/PartageBilan.png) | Share the summary | `Recap/RecapShareSheet` |
| M5 | [StatsMinutes](screens/StatsMinutes.png) | Statistics: minutes | `Stats/MetricStatsScreen` |
| M5 | [StatsPas](screens/StatsPas.png) | Statistics: steps | `Stats/MetricStatsScreen` |
| M5 | [DetailCourse](screens/DetailCourse.png) | Detail of a run | `SessionDetail/WorkoutDetailSheet` |
| M5 | [PartageSeance](screens/PartageSeance.png) | Share a session | `SessionShare/SessionShareSheet` |
| M6 | [Widgets](screens/Widgets.png) | Home screen widgets | `FouleeWidget (snapshots in FouleeSnapshotTests)` |
| M6 | [AccueilRappel](screens/AccueilRappel.png) | Menu of the reminder button | `Home/TodayHeroCard` |
| M6 | [ReglageNotifications](screens/ReglageNotifications.png) | Settings: notifications | `Settings/SettingsNotificationsPage` |
| M6 | [EcranVerrouille](screens/EcranVerrouille.png) | Reminders and running session on the lock screen (session part: M8) | `FouleeLiveActivity` |
| M7 | [Hydratation](screens/Hydratation.png) | Hydration | `Hydration/HydrationScreen` |
| M7 | [ReglageHydratation](screens/ReglageHydratation.png) | Settings: hydration | `Settings/HydrationSettingsContent` |
| M8 | [AutreSport](screens/AutreSport.png) | Choose another sport | `SportPicker/SportPickerSheet` |
| M8 | [Position](screens/Position.png) | Before asking for the location | `ActiveSession/LocationNoticeView` |
| M8 | [SeanceEnCours](screens/SeanceEnCours.png) | Session running | `ActiveSession/ActiveSessionScreen` |
| M8 | [SeancePause](screens/SeancePause.png) | Session paused, indoor sport | `ActiveSession/LiveSessionControls` |
| M8 | [CarteSeance](screens/CarteSeance.png) | Map at full size | `ActiveSession/SessionRouteMapView` |
| M8 | [SeanceTerminee](screens/SeanceTerminee.png) | Session finished | `ActiveSession/FinishedSessionView` |
| M8 | [SeancePauseNotif](screens/SeancePauseNotif.png) | Paused session on the lock screen, figures hidden | `FouleeLiveActivity` |
| M9 | [Meteo](screens/Meteo.png) | Weather | `Weather/WeatherDetailSheet` |
| M9 | [MeteoIndisponible](screens/MeteoIndisponible.png) | Weather without the location | `Weather/WeatherDetailSheet` |
| M10 | [DetailRenfo](screens/DetailRenfo.png) | Detail of a strength session | `SessionDetail/WorkoutDetailSets` |
| M10 | [ProgressionExercice](screens/ProgressionExercice.png) | Progress of an exercise | `SessionDetail/StrengthExerciseSheet` |
| M10 | [Routines](screens/Routines.png) | Routines | `Routines/RoutinesScreen` |
| M10 | [RoutinesVide](screens/RoutinesVide.png) | No routine yet | `Routines/RoutinesScreen` |
| M10 | [RoutineRenfo](screens/RoutineRenfo.png) | Edit a strength routine | `Routines/RoutineEditor` |
| M10 | [RoutineIntervalles](screens/RoutineIntervalles.png) | Edit intervals | `Routines/RoutineEditor` |
| M10 | [Salles](screens/Salles.png) | Gyms | `Gyms/GymsScreen` |
| M10 | [SalleEdition](screens/SalleEdition.png) | Edit a gym | `Gyms/GymEditor` |
| M11 | [LancerGarmin](screens/LancerGarmin.png) | Start on the Garmin | `Home/GarminStartSheet` |
| M11 | [SeanceMontre](screens/SeanceMontre.png) | Session followed from the Garmin | `ActiveSession/MirroredSessionScreen` |
| M11 | [ReglageMontre](screens/ReglageMontre.png) | Settings: watch | `Settings/SettingsWatchPage` |
| M11 | [GuideGarmin](screens/GuideGarmin.png) | Connect a Garmin | `Garmin/GarminSetupSheet` |

A screen is built in its milestone (`docs/ROADMAP.md`). Until then, a block that belongs to a later
milestone (weather, hydration, start button...) is **left out**, never drawn as a dead button or with
an invented figure. The remaining blocks keep their order and spacing.

## What is only an example

Figures, dates, sport lists, exercise names, the watch model and the drawn maps are sample data. The
sport list is shortened: the full list is `SportDescriptor+Catalog.swift` on iOS. Real icons of the
app are drawn as vector drawables from the ones in `html/`: Apple's SF Symbols cannot be used on
Android.

## Differences from the iPhone, on purpose

| iPhone | Android |
|---|---|
| Apple Health ("Santé") | Health Connect ("Santé Connect") |
| Apple Watch | Garmin |
| Glass cards | Flat cards, white in light theme, ink in dark theme |
| 44 pt touch targets | 48 dp |
| Swipe back | Back arrow, and the system back gesture |
| Live Activity | Notification of a running session |
| "Programmer sur ta montre" (WorkoutKit) | Does not exist |
| Hidden detection traces | Do not exist |

## Texts that depend on a milestone

- `Acces` says that Internet serves the weather and the maps. It is true from the milestone that first
  uses the network. Before that, the app keeps "Rien ne quitte ton téléphone" and the sentence that says
  it has no network access.
- `Acces` lists what is read. The screen names only what the app reads at that point.
- `Meteo` shows `[SERVICE À CHOISIR]`: replaced by the attribution the chosen service requires.
- `Nouveautes` shows the notes of an iOS version as sample data.

## How a screen is judged

The PR of a screen carries a picture of the real composable, made by the tests, in light and dark
theme, in French. The reviewer opens it next to the target and checks, in this order: blocks and their
order, texts, colours, sizes and spacing, illustration, touch targets. A gap is blocking unless the
PR explains it with a reason from this page. Font rasterisation and sample data are not gaps.
