# ADR 0005: where the first readable day comes from

- Status: accepted (2026-12)

## Context

ADR 0003 limits the streak to what Health Connect lets the app read. `TodayAndStreak` (#5) takes
the first fully readable day as a parameter. Issue #35 must say where it comes from. The facts
below were checked on 2026-12-28.

- On the platform (AOSP `HealthFitness`, branch `main`):
  - `HealthConnectPermissionHelper.getHealthDataStartDateAccess` returns
    `firstGrantTime.minus(Period.ofDays(30))`. `Instant.minus(Period)` takes 30 x 86 400 s: the
    cutoff is an instant, not a local day.
  - `HealthConnectServiceImpl` applies that cutoff to reads and aggregates only when
    `READ_HEALTH_DATA_HISTORY` is not granted.
  - `FirstGrantTimeManager.updateFirstGrantTimesFromPermissionState`: when an app no longer holds
    any health permission, its grant time is removed; the next grant sets it to `Instant.now()`.
    So revoking every health permission and granting again **moves the window**. Revoking one of
    several does not. The grant time is also dropped when the package is removed, and may be
    restored from staged data (Health Connect migration or restore).
  - `HealthConnectManager.getHealthDataHistoricalAccessStartDate` exists but is `@hide` and needs
    `MANAGE_HEALTH_PERMISSIONS`. An app cannot call it.
- `androidx.health.connect:connect-client` 1.1.0 (sources jar read): nothing exposes the grant
  time. It exposes `HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY` and
  `HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_HISTORY`, checked with
  `client.features.getFeatureStatus(...) == FEATURE_STATUS_AVAILABLE`. On the platform this needs
  API 34 with SDK extension 13 (`FEATURE_TO_VERSION_INFO_MAP`).
- ADR 0004: the cutoff filters on session start time, so the cutoff day is only partly known.
- iOS (`getfoulee/foulee` at `9283bd6`): the first readable date comes from the platform
  (`earliestAuthorizedSampleDate`), `nil` with the whole history. Streak history is read over
  `StreakCalculator.historyWindowDays` = 12 x 31 + 7 = 379 days, today included
  (`Calendar.recentDays`). With `nil`, the streak is never "at least".
- Review of PR #36 (board): a `readableFrom` after today gives `Ready(0, streak 0)`, "no exercise"
  instead of "cannot know".

## Decision

- **The app keeps its own anchor.** The first time it sees any of its health permissions granted,
  it stores that instant on the phone. It sees the grant at or after the platform recorded it, so
  its cutoff is never earlier than the real one, except for the known gap below: the error can
  only make a streak "at least" too soon, never give a wrong exact number (VISION.md principle 1).
- When a read of the granted permissions succeeds and the set holds no health permission, it
  removes the anchor, as the platform does. It never removes it on `Unavailable`, `Failed` or an
  exception. If the stored anchor is after now (clock moved back), the adapter treats it as now.
  Residual risk: if the clock went back past the platform grant time, that cutoff is earlier than
  the real one. Very rare, accepted.
- **Storage:** a private `SharedPreferences` file, written by the adapter. No new library. The
  `sharedpref` domain is already excluded from every backup and transfer path in
  `data_extraction_rules.xml`, and `allowBackup` is false. That is required, not only allowed: an
  anchor restored on another phone would be earlier than that phone's grant time.
- **Port** in `com.eno33.foulee.usecase`:

  ```kotlin
  interface HistoryLimit {
      suspend fun access(): HistoryAccess
  }

  sealed interface HistoryAccess {
      data object Whole : HistoryAccess                     // READ_HEALTH_DATA_HISTORY granted
      data class Since(val cutoff: Instant) : HistoryAccess // anchor minus 30 x 24 h
      data object NotAllowed : HistoryAccess                // no health permission at all
      data object Unavailable : HistoryAccess
      data object Failed : HistoryAccess
  }
  ```

  The adapter returns `Whole` only when `READ_HEALTH_DATA_HISTORY` is in `getGrantedPermissions()`
  **and** `client.features.getFeatureStatus(FEATURE_READ_HEALTH_DATA_HISTORY)` is
  `FEATURE_STATUS_AVAILABLE`; otherwise `Since`. The feature check is a local call, so the design
  needs no claim about what the platform does with a permission it does not offer (not verified,
  and no longer needed). `NotAllowed` means no health permission at all: `Since` and `Whole` can
  come with `READ_EXERCISE` missing, so #39 still maps `SessionRead.NotAllowed`. Asking for the
  permission belongs to #6. `minSdk` is 34, so only the platform module applies.
- **The day**, in the use case: `readableFrom` is the first local day in `zone` whose start is at
  or after `cutoff`. If that day is after `today`, it is `today` (guard: the adapter already
  maps a future anchor to now).
- **The window** is the same for `Since` and `Whole`: the 379 days ending today, as iOS, which
  always reads `StreakCalculator.historyWindowDays`, limited or not (`TodayStore.refresh`), because
  a different window makes the record diverge (iOS #176). Only `readableFrom` differs.
- `TodayAndStreak.of` no longer takes `readableFrom`; it asks `HistoryLimit`.
  - `Since`: reads the window, keeps the days from `readableFrom` on. `ActiveMinutes.daily` gets
    those days only; earlier days are 0 (iOS reads nothing there either, so `best` is the same).
    The partial cutoff day is not counted. `Streak.of(..., readableFrom)`.
  - `Whole`: reads the window, `Streak.of(..., readableFrom = null)`.
  - When `readableFrom` is older than the window start, it is kept as is, not clamped: iOS passes
    `historyStart` unchanged to `reachesHistoryStart` (`TodaySnapshotBuilder.streakLimit`), and a
    streak cannot reach a day older than the history it was given, so it is capped by the window,
    as with `Whole`, and `isAtLeast` is false. #39 asks
    for a case in `contract/streak.json` (`readableFrom` older than the window).
  - `NotAllowed`, `Unavailable`, `Failed`: the matching `TodayResult`, without reading sessions.

## Rejected

- **Asking the platform for the grant time**: the only API is hidden and signature-protected.
- **Probing for the oldest readable record**: an empty day cannot be told from a hidden day.
- **DataStore or Room**: a new library for one `Long`.
- **Counting the cutoff day**: the product owner decided it is unreadable (#35).
- **Reading the whole history with `Whole`**: iOS caps at 379 days, and the record must match.

## Consequences

- Known gap, narrowed by #120: when the app opens or resumes with `READ_EXERCISE` missing, it calls
  `HistoryLimit.access()`, which removes the anchor if no health permission is left. The gap left is
  a revoke-all followed by a grant before the app is opened again (for example from the Health
  Connect settings): the app never sees the gap and keeps the old anchor. Its cutoff is then up to
  the gap earlier than the real one, and a streak can look broken on days the platform hides. No
  public signal tells the app. To revisit if Health Connect publishes the grant time.
- A streak of 379 days or more, with `Whole` or with `Since` and an anchor older than the window,
  shows a number capped by the window, as on iOS.
- On the first readable day, a session that starts before the cutoff is dropped whole (ADR 0004),
  so that day can lose minutes after the cutoff. Known gap, for the product owner.
- Revoking a runtime permission may kill the app, so revoke-all then grant again may be the usual
  path, not a rare one. Not verified.
- Two writers of the anchor (app, widget, background work) are not designed yet: #10 and #11 must
  say who writes it.
- A permission granted before the app first runs gives a later anchor: "at least" earlier than
  needed for up to that delay. Accepted.
- Nothing here was observed on a device. The Android 14 emulator check (grant, seed a session
  before the cutoff, read, revoke all and grant again) goes with #4, which first grants the
  permission. A real phone has not checked it.
- The removal of the anchor is written with `commit()`, not `apply()` (#116). With `apply()` the
  change stays in memory and the process may end before the disk write, so the old anchor comes
  back (seen by `RegrantChecks` on an emulator). `clear()` returns whether the write is durable;
  if not, `access()` returns `Failed`, never `NotAllowed`. The write runs on `Dispatchers.IO`
  (injected for tests), not on the main thread that calls `access()`. Not verified: the fix itself
  on an emulator (the board reruns `RegrantChecks`).
