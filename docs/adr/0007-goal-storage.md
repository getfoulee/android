# ADR 0007: storing the goal and the active days

- Status: accepted (2026-12), amended by ADR 0009

## Context

Issue #7 lets the user choose the daily goal in minutes and the active days. The choice must
survive a restart, stay on the phone, stay out of every backup and transfer, and the home screen
must follow a change at once. Nothing in `app` stores anything today. The facts below were checked
on 2026-12-28.

- iOS (`getfoulee/foulee` at 08536c3):
  - The goal screen offers 10 to 60 minutes in steps of 5
    (`Foulee/Features/Settings/SettingsGoalsPage.swift:29-31`). The limit lives in the screen only:
    the streak counts a day as met when `minutes >= goalMinutes`
    (`FouleeDomain/Sources/Streak/StreakCalculator.swift:44`).
  - The rule "the last active day cannot be unticked" is in the domain:
    `Set<Weekday>.toggling(_:keepingOne:)` (`FouleeDomain/Sources/Preferences/Weekday.swift`),
    tested by `FouleeDomainTests/WeekdayToggleTests.swift` (three cases).
  - iOS stores the days as a 7-bit mask, Monday on bit 0, in `UserDefaults`.
- `androidx.datastore:datastore-preferences` 1.3.0 is the latest stable release (Google Maven
  `maven-metadata.xml`: 1.3.0-rc01, 1.3.0, then 1.4.0-alpha01). POM `Last-Modified`
  2026-10-21, so older than 7 days. Licence Apache 2.0 (POM).
- `uses-sdk minSdkVersion="24"` and no `<uses-permission>` in the AAR manifests of
  `datastore-preferences-android`, `datastore-android`, `datastore-core-android` and
  `datastore-preferences-core-android` 1.3.0. Compile dependencies: `kotlin-stdlib` 2.2.20,
  `kotlinx-coroutines-core` 1.9.0, `okio-jvm` 3.17.0, `annotation-jvm` 1.9.1 (POMs).
- 1.3.0 sources: `DataStore.data` is a `Flow<T>`, writes go through `suspend fun updateData`.
  `Context.preferencesDataStoreFile(name)` is `filesDir/datastore/<name>.preferences_pb`, which is
  the `file` domain. `data_extraction_rules.xml` already excludes `file` from cloud backup, device
  transfer and the iOS transfer.

## Decision

- **Storage:** Preferences DataStore, `androidx.datastore:datastore-preferences` 1.3.0, one file
  named `goal`, in `app` only. Three keys: `minutes` (Int), `days` (Int, the iOS bitmask, Monday
  on bit 0) and `steps` (Int, read back only if in `Goal.StepChoices`, `2_000..15_000 step 500`). No other
  storage library.
- **Port** in `com.eno33.foulee.usecase`:

  ```kotlin
  interface GoalStore {
      /** The saved goal, then every later change. [Goal.Default] until a first save. */
      val goal: Flow<Goal>
      suspend fun save(goal: Goal): GoalSave
  }

  sealed interface GoalSave {
      data object Saved : GoalSave
      data object Failed : GoalSave   // IOException from updateData
  }
  ```

  The adapter lives in `com.eno33.foulee.adapter.storage`. The DataStore is built with
  `corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }` (both in 1.3.0), because
  the default handler rethrows `CorruptionException` (an `IOException`) and `updateData` reads the
  file first: a corrupt file would make every `save` fail for good. With the handler, a corrupt file
  reads as `Goal.Default` and the next save works. The adapter also catches `IOException` only, on
  the read (the flow then emits `Goal.Default` and completes) and on the write (`Failed`), and never
  swallows `CancellationException`.
- **Stored data is untrusted.** A stored `minutes` not in `Goal.MinuteChoices`, or a `days` mask
  outside `1..127`, is read as `Goal.Default` as a whole. A missing `minutes` or `days` is the same,
  even when `steps` is valid. A missing or invalid `steps` reads as `Goal.Default.steps` and keeps the
  stored minutes and days. Mask 0 is refused
  although the domain reads an empty set as every day, because the last-day guard makes 0 unreachable
  from the screen. `save` accepts any `Goal`: the screen is its only caller. The storage story builds
  goals from `activeDays` in its tests, since `Goal` equality compares the chosen days, not
  `activeDays`: an empty set saved reads back as
  the 7 days.
- **Domain:**
  - The minutes choice is a pure value in `domain`: `Goal.MinuteChoices = 10..60 step 5`. `Goal`
    itself keeps accepting any `Int`, so the shared cases and the streak keep the iOS rule. The
    screen offers only `MinuteChoices`, and the adapter refuses anything else on read. `MinuteChoices` is an Android
    addition: iOS keeps the range in the screen.
  - The day toggle is ported to `domain` with the same behaviour as `toggling(_:keepingOne:)`.
    Its three iOS cases become a new shared file, `contract/day-toggle.json`. `contract/` is
    protected, so the board adds that file and its row in `contract/README.md`, not an agent. The
    domain story tests the toggle with unit tests meanwhile. The toggle takes `activeDays`, not the
    raw chosen days: an empty set means every day on Android, whereas iOS semantics would give
    `{day}`. Unreachable today (mask 0 refused, last-day guard), but the toggle must not rely on it.
- **One DataStore per process.** Two active DataStores on one file throw `IllegalStateException`
  (1.3.0 `FileStorage.kt:50-58`) and the default scope is never cancelled. So the DataStore is built
  once, held by the application (or a top-level `preferencesDataStore` delegate), and the adapter
  receives it. It is never built per activity as `AccessCheck` is (`MainActivity.kt:29`): an activity
  recreation would crash.
- No dependency injection: the application joins `GoalStore` to the screens by hand.

## Rejected

- **SharedPreferences**: no `Flow`, so the home screen would need a hand-written listener to follow
  a change; writes are fire and forget with `apply()` and give no failure to report.
- **Proto DataStore**: needs a protobuf schema and plugin for three integers.
- **Room**: a database for three integers.
- **A typed refusal in `Goal`** (`Goal.of(...)` returning a sealed result): iOS does not refuse in
  the domain, the shared cases build goals directly, and the only ways in (the screen and the
  stored file) are already bounded. It would add a rule iOS does not have.

## Consequences

- The release manifest must still have no `INTERNET`. Not verified on a merged manifest: the
  storage story runs `:app:processReleaseMainManifest` and the permission gate.
- A new shared file means an issue on the iOS repository, as `contract/README.md` asks, and a
  `type:chore area:factory` issue for the board to add it.
- After a transient read error the flow completes, so the home screen stops following saves until it
  collects again. Accepted: with corruption handled, such errors are rare.
- The `steps` key was added by #246 so that an M2 install keeps its goal on update.
- The goal is not restored after a reinstall or on a new phone. This is on purpose (principle 2).
- Nothing here was seen on an emulator or a phone.
