# ADR 0012: first launch, settings, theme, reset and what is new

- Status: accepted (2027-01)

## Context

Epic #323 (milestone M4) adds four first-launch steps, a settings screen with its pages, a theme
choice, a reset and a "Nouveautés" sheet. It needs decisions on where the new preferences live,
how the first launch is chained with the goal and access screens that already exist, how the theme
is applied, what a reset clears and where the Android release notes live. No new library is added,
so no version check applies.

Facts checked on 2027-01-01. iOS sources: `getfoulee/foulee` at 4e8c9d2 (read through the GitHub
API).

- **Favourite sports.** The list is `SessionActivity.allCases`, the same 18 cases in the same
  order as `SportID` (`FouleeDomain/Sources/Shared/SessionActivity.swift`), so the same 18 cases as
  our `domain` `Sport` enum (`Foulee/DesignSystem/Components/FavoriteSportsList.swift`). The default
  is `[.walking]` (`Foulee/Preferences/PreferencesSnapshot.swift:51`); the picture's three ticks are
  sample data. `SportChoice.toggling` never leaves the set empty: unticking the only favourite keeps
  it, and the list shows "Il te faut au moins un sport favori." `SportChoice.sections` lists the
  favourites first, then the others, each group in catalogue order
  (`FouleeDomain/Sources/Sport/SportChoice.swift`). iOS stores the set as a sorted array of raw
  values (`walking`, `trailRunning`...) and skips unknown values on read; an empty set reads as
  walking (`FavoriteSportsPreference.swift`). The step writes each tap at once, so an abandoned
  first launch keeps the choice (`OnboardingActivityView.swift`). Favourites never change the
  streak (same file, doc comment).
- **First launch.** Four steps `welcome, activity, goal, permissions`; the indicator counts the last
  three (`OnboardingStep.swift`). The flow is forward only on iOS and ignores a second "Continuer"
  within 0.4 s of the previous one (`OnboardingProgress.minimumInterval`). The goal and
  permissions steps show the indicator and a "Continuer" footer in place of a back arrow
  (`OnboardingGoalView.swift`, `OnboardingScaffold.swift`).
- **Theme.** iOS `ThemeMode`: `light`, `dark`, `system`, default `system`
  (`ThemeMode.swift`, `PreferencesSnapshot.swift:32`). Android:
  `UiModeManager.setApplicationNightMode(int)`, API 31, "Sets and persist the night mode for this
  application ... will result in a configuration change ... persisted ... until it is either
  modified by the application, the user clears the data for the application, or this application
  is uninstalled" (developer.android.com reference, fetched 2027-01-01). In AOSP
  `UiModeManagerService.java` (android14-release, lines 881-898), `MODE_NIGHT_YES` gives
  `UI_MODE_NIGHT_YES`, `MODE_NIGHT_NO` gives `UI_MODE_NIGHT_NO`, and `MODE_NIGHT_AUTO` or
  `CUSTOM` give `UI_MODE_NIGHT_UNDEFINED`, so the app follows the system. No permission check was
  seen in that method; not verified on an emulator.
- **Reset.** iOS `UserPreferences.reset()` removes every setting, undoes outing merges, clears the
  completed-onboarding flag, then shows the first launch again; nothing in Health is touched
  (`UserPreferences.swift`, `SettingsResetSection.swift`). Android has no merge of sessions
  (no such state in `app/` or `domain/`).
- **What is new.** `WhatsNewRelease.toShow(in:current:lastSeen:)` returns the newest release above
  `lastSeen` and up to `current`; versions compare number by number, a missing part counting as
  zero. `WhatsNewStore.pending()` returns nothing when `lastSeen == current`, and marks a version
  with nothing to show as seen at once. The end of the first launch marks the current version as
  seen (`WhatsNew.swift`, `WhatsNewStore.swift`). iOS keeps the notes in a bundled JSON with SF
  Symbol names.
- **Links.** iOS links to `https://getfoulee.app/confidentialite` and `/assistance` (French) or
  `/en/privacy` and `/en/support` (other languages), and to its repository for the source
  (`AppLinks.swift`). Whether those pages describe the Android app: not verified.
- **Android state today.** Two DataStore files: `goal` (ADR 0007) and `access` (the
  `dayTypesAsked` flag of #290). `MainActivity` shows `AccessScreen` (the `Acces.png` target)
  whenever access is not granted or the day types were never asked, then the home.

## Decision

### Storage

- A third Preferences DataStore file, `preferences`, built once by the application with the same
  corruption handler as `goal` (ADR 0007). Keys:
  - `favoriteSports`: string set of iOS raw values (`walking`, `trailRunning`...). Unknown values are
    skipped on read; an empty or missing set reads as `{Walking}`.
  - `theme`: `light`, `dark` or `system`. Missing or unknown reads as `system`.
  - `firstLaunchStep`: `welcome`, `sports` or `goal`, the step to show. Missing reads as `welcome`.
  - `firstLaunchDone`: boolean.
  - `whatsNewLastSeen`: the version name last shown or skipped.
- A port `PreferencesStore` in `usecase`, same shape as `GoalStore`: a `Flow<PreferencesRead>`
  (`Read(Preferences)` or `Failed`) and one `suspend` save per field returning a sealed
  `PreferenceSave` (`Saved`, `Failed`). Adapter in `adapter.storage`, catches `IOException` only.
- **M3 users skip the first launch.** When `firstLaunchDone` is missing, the adapter reads it as
  true if the `goal` file holds a `minutes` key or the `access` file holds `dayTypesAsked = true`.
  The adapter receives the three DataStores; no other layer sees raw keys. Saving a first-launch
  step also writes `firstLaunchDone = false`, so a goal saved during the first launch never makes a
  new install read as an M3 one after a kill.

### First launch

- `MainActivity` draws the first launch while `firstLaunchDone` is false, in place of the home:
  welcome (`Bienvenue.png`), favourite sports (`ChoixSports.png`), then the goal screen in
  first-launch mode (`GoalScreen` with the step indicator and a "Continuer" footer in place of the
  back arrow, as `OnboardingGoalView`). It is one activity with a step state, not new activities.
- "Continuer" on the goal step saves `firstLaunchDone = true`. The fourth step is then the access
  gate that already exists: `AccessScreen`, drawn as `Acces.png`, shown by the existing rule
  (access not granted or day types never asked). It is chained, not redrawn, and it keeps its
  refusal path. When access is already granted and asked, the fourth step does not show, since it
  would have nothing to ask.
- **Resume.** Each "Continuer" saves the next step before moving. Favourites and goal values are
  saved on each change, as today. After the app is killed the flow opens at the saved step.
- **Back gesture.** Android has a system back that iOS does not. On the sports and goal steps, back
  returns to the previous step (and saves it): every step has already saved its values, so going
  back loses nothing. On the welcome step, back leaves the app as usual, and the saved step stays.
  This departs from iOS's forward-only flow on purpose (`VISION.md` principle 4: Android back
  gesture).
- A second "Continuer" within 400 ms of the previous one is ignored, as on iOS.

### Theme

- The stored `theme` is the truth. A port `AppTheme` (`fun apply(theme: Theme)`, in `usecase`), implemented by
  `UiModeAppTheme` in `adapter.system`, calls `UiModeManager.setApplicationNightMode` with `MODE_NIGHT_NO`,
  `MODE_NIGHT_YES` or `MODE_NIGHT_AUTO` (for `system`) after each save. The system persists it and
  recreates the activities; `FouleeTheme` keeps reading `isSystemInDarkTheme()`, the status bar
  keeps `enableEdgeToEdge()` defaults, and `Theme.Foulee` gains a `values-night` window background so
  a cold start in dark does not flash the light colour. No `AppCompatDelegate`, no new library.

### Reset

- A use case `ResetFoulee` clears the three DataStore files (`preferences`, `goal`, `access`) and
  applies the theme `system`. Every setting goes back to a new install's, and the first launch shows
  again, including the access step. Health Connect data and grants are not touched. The dialog drops
  the iOS clause about merged sessions.

### What is new

- The rule is ported to `domain`: a `value class AppVersion(val name: String)` with the iOS
  comparison, a `Release(version, items)` and `Release.toShow(releases, current, lastSeen)`.
- The Android notes are Kotlin data in `app` (`ui.whatsnew`): a list of releases whose items name a
  drawable and two string resources, in `values/` and `values-fr/`. No JSON, no parser. The list
  may be empty: then nothing ever shows.
- The end of the first launch saves the current version name as seen. The home shows the sheet once
  when `Release.toShow` returns one, saves the version when it appears, and saves it at once when
  there is nothing to show.

### Left out

- The six launcher icons and "Signaler un problème" wait for a research story (emulator check of
  `activity-alias` switching; what `ApplicationExitInfo` gives locally without an identifier). If
  either cannot be done cleanly, its block stays out (`VISION.md` principle 5).
- Blocks of later milestones, listed in epic #323.

## Rejected

- **Re-using `GoalActivity` and starting new activities for each step**: the resume and back rules
  would be split across activities and their task stack; one step state in `MainActivity` is one
  place to test.
- **Forward-only first launch, as iOS**: it fights the Android back gesture, and going back loses
  no data here.
- **A fourth first-launch screen drawn for access**: `AccessScreen` already is `Acces.png`, with its
  refusal and unavailable states.
- **`AppCompatDelegate.setDefaultNightMode`**: needs AppCompat and `AppCompatActivity`, a library for
  what the platform does from API 31 (`minSdk` 34).
- **Passing the theme to `FouleeTheme` only**: the window background and the recents thumbnail would
  still follow the system until Compose draws.
- **Notes in a bundled JSON as iOS**: needs a parser and icon names mapped at run time, for a list
  written by hand.
- **Keeping `dayTypesAsked` on reset**: the first launch would then skip its access step for a reason
  the user cannot see.

## Consequences

- `data_extraction_rules.xml` already excludes the `file` domain, so the new file stays out of
  backups (checked by `DataExtractionRulesTest`).
- The system keeps its own copy of the night mode; "Clear storage" in the system settings resets
  both, a reset in the app applies `system` explicitly.
- Two rules become shared cases: favourites order and toggle, and `toShow`. `contract/` is
  protected: a `type:chore area:factory` issue asks the board to add them; the domain stories test
  with unit tests meanwhile.
- Not verified on an emulator or a phone: the theme switch, the night window background, the
  resume after a kill, the back gesture on each step.
