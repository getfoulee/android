# ADR 0008: what the home screen receives and where the app is joined

- Status: accepted (2026-12), amended by ADR 0009

## Context

Issue #6 (home screen) was blocked on three questions:

1. `TodayResult.Ready` carries `minutes`, `goal` and `streak`, not the first readable day
   (`TodayAndStreak.kt:11`). The product decision of #43 says that on the day the history starts
   (`readableFrom = today`, goal not met yet) the screen must not show "0" as a broken streak, while
   the domain keeps returning `Streak(0, 0, isAtLeast = false)` as iOS does. The screen cannot tell
   that case from a real broken streak. The criterion "nothing recorded yet" has the same problem:
   `Ready(0, goal, Streak(0, 0, false))` is also what sessions below the goal give. Both assumed
   `readableFrom` is often today; with this adapter it is not (see "What the adapter really gives").
2. The story is far above the ~300 lines a story may be.
3. `MainActivity.kt:66` uses a global mutable `accessCheckFactory` as a test seam. The home screen
   adds `HistoryLimit`, `SessionSource` and `GoalStore`, and ADR 0007 requires the goal DataStore to
   be held once per process. `FouleeApplication.ports`, a `by lazy`,
   does that (the first version used a top-level `preferencesDataStore` delegate, replaced in #233,
   see the amendment at the end), so the DataStore alone is not the reason for an application class;
   the four ports and the clock are.

Facts checked on 2026-12-29:

- iOS (`getfoulee/foulee` at `08536c3`): the home screen receives the history limit, not only the
  streak. `TodaySnapshot.streakLimit` is `StreakLimit` with three cases, `none` (whole history),
  `recordOnly` (older days hidden, the record is "at least") and `streakAndRecord` (the streak runs
  back to the first readable day), built from `historyStart` in
  `Foulee/Features/Home/TodaySnapshotBuilder.swift:153-163`. The badge speaks the three cases
  differently (`Foulee/Features/Home/TodayStreakBadge.swift:60-65`) and is hidden when the streak is
  0 (same file, line 25).
- `docs/engineering/KOTLIN_STRICT.md`, "Layers": "The application class joins them by hand: no
  dependency injection library." No `Application` subclass exists yet (`AndroidManifest.xml`).
- Robolectric 4.18.1 (`annotations-4.18.1.jar`, `javap org.robolectric.annotation.Config`):
  `Config.application()` returns `Class<? extends android.app.Application>`, so a test can run with
  a test subclass of the application.
- `HealthConnectHistoryLimit` already reads whether `FEATURE_READ_HEALTH_DATA_HISTORY` is available
  (`ClientGrants.read`, `GrantRead.Granted.historyFeature`) and drops it after deciding.
- `factory/permissions.allow` already lists `READ_HEALTH_DATA_HISTORY`.

## Decision

### What the use case returns

`TodayResult` tells the screen what it needs, so no screen works out a rule (ADR 0003):

```kotlin
sealed interface TodayResult {
    /** [readableFrom]: first readable day, null with the whole history. */
    data class Ready(val minutes: Int, val goal: Goal, val streak: Streak, val readableFrom: LocalDate?) : TodayResult

    /** No minutes on any day actually read; [since] is the first of them: `maxOf(window.first, readableFrom)`. */
    data class NothingRecorded(val goal: Goal, val since: LocalDate) : TodayResult

    data object Unavailable : TodayResult
    data object NotAllowed : TodayResult
    data object Failed : TodayResult
}
```

- `readableFrom` is the same value `TodayAndStreak` already computes and passes to `Streak.of`.
- With it the screen draws the iOS cases: `null` is `none`; non-null with `streak.isAtLeast` is
  `streakAndRecord` ("N+", N being the run that reaches `readableFrom`, never a fixed 30); non-null otherwise is `recordOnly`. The screen gets `today` from the
  same clock the use case was called with.
- `NothingRecorded` is decided in the use case from the daily minutes it already builds: every day
  it read is 0. A session that gives no minute (ADR 0002) counts as nothing. The use case reads
  only a window of 379 days (`WINDOW_DAYS`) and hides days before `readableFrom`, so `since` is the
  first day actually read, `maxOf(window.first, readableFrom)`, never an earlier date. It never
  means "nothing ever recorded": even with the whole history, sessions older than the window are not
  read (VISION: when the app cannot know, it says so). The screen always words it "nothing since
  <since>", with the goal, and never "nothing recorded yet". What iOS says here: not verified.
- The later request for the whole history (story of #6) adds `canAskWhole: Boolean` to
  `HistoryAccess.Since`, set from the feature status the adapter already reads. Whether it also
  reaches `NothingRecorded` is decided in #83: that is the case where asking matters most for a
  long-time walker with a quiet month.

### What the adapter really gives

`HealthConnectHistoryLimit.decide` returns `Since(anchor - WINDOW)` with `WINDOW` = 30 x 24 h, and
the anchor is the first grant time (ADR 0005). So `firstReadableDay` is about `today - 29` on the
day of the grant, not `today` (`HealthConnectHistoryLimit.kt:78`, `TodayAndStreak.firstReadableDay`).

- On the first day, a user with sessions in the last 29 days gets `Ready` with `readableFrom` about
  `today - 29` (about 30 readable days, today included): `recordOnly`, or `streakAndRecord`
  ("N+") when the run reaches `readableFrom` (`Streak.isAtLeast = readableFrom != null &&
  reachesStart`, `Streak.kt:60`). With no session in those days: `NothingRecorded(goal, today - 29)`,
  worded "nothing since <date>".
- `readableFrom == today` is unreachable with this adapter: `anchor = minOf(stored ?: current,
  current)` and the cutoff is `anchor - 720 h` (`HealthConnectHistoryLimit.kt:74-78`), so it is
  never after `now - 720 h`, even with a wrong clock. It would need the `today` of the use case and
  the adapter's `Instant.now` to differ by about 29 days. The guard in `firstReadableDay` stays
  because `HistoryLimit` is a port, and the "the count starts today" row of #43 stays in the screen
  for the same reason: a branch no real adapter reaches.
- The real first-day experience differs from what #43 pictured. Flagged to the product owner on
  #6: keep it as is, or give the first days their own wording. No code depends on the answer.
- Two time sources today: `today` comes from `ports.clock()`, the cutoff from `Instant::now` inside
  `healthConnectHistoryLimit`. #79 gives that factory a `now` parameter, fed by `{ clock().instant() }`.

### Where the app is joined

- `com.eno33.foulee.FouleeApplication : Application`, declared in the manifest, holds one
  `Ports` built lazily on first use:

  ```kotlin
  class Ports(
      val access: AccessCheck,
      val history: HistoryLimit,
      val sessions: SessionSource,
      val goals: GoalStore,
      /** Read on every refresh: a `Clock` freezes its zone when built. */
      val clock: () -> Clock,
  )
  ```

  `FouleeApplication` is an `open class` (a test subclass needs it) and exposes
  `open val ports: Ports`, built from `healthConnectAccessCheck`,
  `healthConnectHistoryLimit`, `healthConnectSessions`,
  `DataStoreGoalStore(goalDataStore { preferencesDataStoreFile("goal") })` and
  `{ Clock.systemDefaultZone() }`. A `Clock` keeps the zone it was built with (jshell, JDK 21: built
  under `Europe/Paris`, then `TimeZone.setDefault(America/New_York)`, `getZone()` still gave
  `Europe/Paris`), so a process that outlives a trip would give the wrong day to the screen, the
  widget (#10) and the work (#11). Each caller calls `ports.clock()` once per refresh and uses that
  one `Clock` for both `LocalDate.now(clock)` and `clock.zone`. It lives in the root package: it is the only place that knows both
  `adapter` and `usecase`, and `ui` still never sees an adapter.
- `MainActivity` reads `(application as FouleeApplication).ports`. `accessCheckFactory` and
  `FakeAccessRule` are removed. Tests run with `@Config(application = TestApplication::class)`,
  a subclass whose `ports` holds fakes. Tests never read the real `FouleeApplication.ports`:
  `ports` holds the one DataStore of the process, on the real `goal` file, which an instrumented
  test would share and write to, and the real Health Connect adapters (ADR 0009 point 1). Only
  `TestApplication` fakes are used.
- No dependency injection library, no `ViewModel` for now: the activity already refreshes on every
  resume, so state lost on rotation is read again at once.

### The split

#6 becomes an epic with six stories: the result type, the composition root, the screen states,
TalkBack and large fonts, the wiring with refresh on resume, and the whole history request. The
stories are linked to #6.

## Rejected

- **The screen compares `streak.current == 0` and `minutes == 0`**: cannot tell a new user from
  sessions below the goal, nor the first readable day from a broken streak.
- **A `StreakLimit` enum in the use case as on iOS**: it loses `readableFrom`, which "the count
  starts today" needs. The three iOS cases stay derivable from the field.
- **Changing `Streak` in `domain`**: the shared rule is pinned by `contract/streak.json` and iOS
  (#43). This is display only.
- **Keeping a static factory per port**: four global mutable seams that tests must reset by hand.
- **A dependency injection library**: refused by KOTLIN_STRICT for four ports.

## Consequences

- Every test that used `FakeAccessRule` moves to the test application in the composition root
  story.
- The cast `application as FouleeApplication` fails at start if the manifest loses
  `android:name`. A Robolectric test of the merged manifest covers it.
- The widget (#10) and the background work (#11) will read the same `Ports`. Who writes the history
  anchor when both run (ADR 0005) is still to be decided there.
- Nothing here was seen on an emulator or a phone.

## Amendment (2026-12-30, issue #234)

PR #233 removed the `Context.goalDataStore` delegate (decision on #87). The goal DataStore is built
by `goalDataStore(scope, produceFile)` in `adapter/storage/DataStoreGoalStore.kt` and held once per
process by `FouleeApplication.ports` (`by lazy`), with
`goalDataStore { preferencesDataStoreFile("goal") }`: same file as before. Any sentence above that
names the delegate describes the first version. "Once per process" is now a convention, not
enforced: a story that needs the goal store (#10, #11) reads `Ports` and builds no second
`goalDataStore` on `goal`.
