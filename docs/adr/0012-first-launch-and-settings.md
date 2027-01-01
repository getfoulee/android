# ADR 0012: first launch, settings, theme, reset and what is new

- Status: accepted (2027-01); storage of the first launch and reset order amended by ADR 0013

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
  corruption handler as `goal` (ADR 0007): the existing `goalDataStore(...)` factory, renamed. Keys:
  - `favoriteSports`: string set of iOS raw values (`walking`, `trailRunning`...). Unknown values are
    skipped on read; an empty or missing set reads as `{Walking}`.
  - `theme`: `light`, `dark` or `system`. Missing or unknown reads as `system`.
  - `firstLaunch`: `welcome`, `sports`, `goal` or `done`. One key holds both the step and the end, so
    there is no second flag to keep in step with it. Missing reads as `welcome`.
  - `whatsNewLastSeen`: the version name last shown or skipped.
- A port `PreferencesStore` in `usecase`, same shape as `GoalStore`: a `Flow<PreferencesRead>`
  (`Read(Preferences)` or `Failed`) and one `suspend save(Preferences)` returning a sealed
  `PreferenceSave` (`Saved`, `Failed`). The adapter writes every key of the value in one `edit`, so
  a change that touches two keys (below) cannot be half written. Adapter in `adapter.storage`,
  catches `IOException` only.
- **M3 users skip the first launch.** A one-shot `DataMigration<Preferences>` on the `preferences`
  store (`PreferenceDataStoreFactory.create(corruptionHandler, migrations, scope, produceFile)`;
  `androidx/datastore/core/DataMigration.class` is in `datastore-core-api.jar` of the resolved
  DataStore 1.3.0, as the review checked) writes `firstLaunch = done` when the key is missing and
  the `goal` file holds a `minutes` key or the `access` file holds `dayTypesAsked = true`. It
  reads those two files through the shared instances. The migration is a no-op once `firstLaunch`
  exists. Every first-launch step writes that key before the next one can save anything (the goal
  step is only reached after `firstLaunch = goal` is saved), so a goal saved during a first launch
  never makes a new install read as an M3 one. The reset writes `firstLaunch = welcome` (not a
  removal), so it cannot re-trigger the migration either.
- **One instance per file.** A second DataStore on the same file throws at run time. `goal` and
  `access` are built inline in `Ports(...)` today: the storage story pulls the three instances out
  and shares them between the adapters, the migration and the reset.

### First launch

- `MainActivity` draws the first launch while `firstLaunch` is not `done`, in place of the home:
  welcome (`Bienvenue.png`), favourite sports (`ChoixSports.png`), then the goal screen in
  first-launch mode (`GoalScreen` with the step indicator and a "Continuer" footer in place of the
  back arrow, as `OnboardingGoalView`). It is one activity with a step state, not new activities.
- "Continuer" on the goal step saves `firstLaunch = done` and `whatsNewLastSeen = current` in the
  same save (one `edit`: a kill between two writes would show "Nouveautés" to a brand-new
  install). The fourth step is then the access gate that already exists: `AccessScreen`, drawn as
  `Acces.png`, shown by the existing rule (access not granted or day types never asked). It is
  chained, not redrawn, and it keeps its refusal path. When access is already granted and asked,
  the fourth step does not show, since it would have nothing to ask. The step indicator counts
  three as on iOS: our two screens show 1 and 2 of 3, and the access step is drawn as `Acces.png`
  without change. When it is skipped the flow ends on 2 of 3. Whether `Acces.png` carries its own
  indicator: not verified, the implementing story checks the picture.
- **Resume.** Each "Continuer" saves the next `firstLaunch` value before moving. Favourites and goal
  values are saved on each change, as today. After the app is killed the flow opens at the saved
  step.
- **Back gesture.** Android has a system back that iOS does not. On the sports and goal steps, back
  returns to the previous step (and saves it): every step has already saved its values, so going
  back loses nothing. On the welcome step, back leaves the app as usual, and the saved step stays.
  On the access step `firstLaunch` is already `done`, so back leaves the app too, on purpose: the
  goal is saved and the gate is the one an M3 user meets. This departs from iOS's forward-only flow
  on purpose (`VISION.md` principle 4: Android back gesture).
- A second "Continuer" within 400 ms of the previous one is ignored, as on iOS.

### Theme

- The stored `theme` is the truth. A port `AppTheme` (`fun apply(theme: Theme)`, in `usecase`),
  implemented by `UiModeAppTheme` in `adapter.system`, calls `UiModeManager.setApplicationNightMode`
  with `MODE_NIGHT_NO`, `MODE_NIGHT_YES` or `MODE_NIGHT_AUTO` (for `system`) only after a save
  returned `Saved`, and once at start from the stored value, so a `preferences` file replaced by the
  corruption handler cannot leave the system copy on dark. The system persists it and recreates the
  activities; `FouleeTheme` keeps reading `isSystemInDarkTheme()`, the status bar keeps
  `enableEdgeToEdge()` defaults. `values-night/themes.xml` already sets the dark
  `android:windowBackground`, so a cold start in dark does not flash the light colour. No
  `AppCompatDelegate`, no new library.

### Reset

- A use case `ResetFoulee` returns a sealed `ResetResult` (`Done`, `Failed`). It goes through the
  existing instances and their ports, never by deleting files under them: a live DataStore keeps its
  data in memory and would write it back on the next `edit`.
  1. `preferences`: one `edit` that clears every key and writes `firstLaunch = welcome`. Done first:
     if a later step fails or the app is killed, the first launch already shows again and the M3
     rule cannot read the install as done, since the key exists.
  2. `goal`: `GoalStore` gains a `clear` (`edit { clear() }`).
  3. `access`: `AccessAsked` gains a `clear` that drops the in-process `askedInProcess` flag as well
     as the stored key. Without it `asked()` keeps answering from memory and the access step is
     skipped until the process dies, although the Health Connect grants are kept.
  4. The theme `system` is applied, after the save as above.
  A `Failed` step stops the reset and gives `Failed`; running it again is safe, every step being
  idempotent. Every setting goes back to a new install's, and the first launch shows again,
  including the access step. Health Connect data and grants are not touched. The dialog drops the
  iOS clause about merged sessions.

### What is new

- The rule is ported to `domain`: a `value class AppVersion(val name: String)` with the iOS
  comparison, a `Release(version, items)` and `Release.toShow(releases, current, lastSeen)`.
- The Android notes are Kotlin data in `app` (`ui.whatsnew`): a list of releases whose items name a
  drawable and two string resources, in `values/` and `values-fr/`. No JSON, no parser. The list
  may be empty: then nothing ever shows.
- The end of the first launch saves the current version name as seen, in the same save as
  `firstLaunch = done`. The home shows the sheet once when `Release.toShow` returns one, saves the
  version when it appears, and saves it at once when there is nothing to show.
### Left out

- The six launcher icons and "Signaler un problème" wait for a research story (emulator check of
  `activity-alias` switching; what `ApplicationExitInfo` gives locally without an identifier). If
  either cannot be done cleanly, its block stays out (`VISION.md` principle 5).
- Blocks of later milestones, listed in epic #323.

## Rejected

- **Two keys `firstLaunchStep` and `firstLaunchDone`**: a step save would also have to write
  `done = false`, and ending the first launch would need two writes.
- **Deriving "done" from `goal` and `access` on every read**: re-derives the rule forever from two
  other files; a one-shot migration does it once.
- **Reusing `PrivacyActivity` for the access step, as the epic words it**: it is the Health Connect
  rationale page, not the access step. This ADR overrides that wording and reuses `GoalScreen` and
  `AccessScreen`.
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
- Three rules become shared cases: favourites order and toggle, `toShow`, and what a reset clears
  (favourites, theme, goal, first launch, what-is-new; not Health). Android has no merges, so the
  iOS merge undo is not a case. `contract/` is
  protected: a `type:chore area:factory` issue asks the board to add them; the domain stories test
  with unit tests meanwhile.
- Not verified on an emulator or a phone: the theme switch, the night window background, the
  resume after a kill, the back gesture on each step.
