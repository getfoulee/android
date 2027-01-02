# ADR 0014: looking back, the summary, the statistics, the detail of a session and sharing

- Status: proposed (2027-01)

## Context

Epic #410 (milestone M5) adds the summary ("Bilan") of the week and the month, the streak over 12
months, the statistics for minutes and steps, the detail of a session and sharing a picture. The
epic lists facts to verify before the code. This record answers them and takes the structural
decisions the stories share.

Facts checked on 2027-01-02:

- iOS: `getfoulee/foulee` at 4e8c9d2, which is still the head of `main` (GitHub API).
- Health Connect: the `connect-client` 1.1.0 API jar in the Gradle cache (class and constant names
  read from the classes), and developer.android.com "Exercise routes" (fetched 2027-01-02).
  `connect-client` 1.1.0 is still the latest stable: Google Maven metadata lists 1.2.0-alpha01 to
  1.2.0-alpha06 after it, no stable 1.2.0.
- Android: the `androidx.core` 1.20.0, `androidx.activity` 1.13.1 and Compose `ui-graphics` jars
  already in the build (Gradle cache), and developer.android.com "Photo picker" (fetched
  2027-01-02).

No new library is added: every API below is in a dependency the app already declares, so no version
check applies beyond the one above.

Nothing below was checked on an emulator or a phone. The environment has no emulator and no Health
Connect Toolbox.

## Facts

1. **Entry points on iOS** (`Foulee/Features/Home/TodayScreen.swift`):
   - the "Ta semaine" card (`RecapHomeCard`, line 183) opens the summary on the week;
   - the streak badge in the header (`TodayHeader.onOpenRecap`, line 171) opens it on the month;
   - the goal card opens the statistics of the minutes or the steps (`HeroAction.selectMetric`,
     line 478);
   - the distance and calories line opens their statistics (`TodayDayFigures`, line 189);
   - the last outing card opens its detail (`LastOutingCard`, line 186);
   - "Voir le Bilan" on the statistics opens the month for the month range, the week otherwise
     (`MetricStatsStore.swift`, doc of the range).
2. **Routes.** The permission is `android.permission.health.READ_EXERCISE_ROUTES`, plural, while the
   write one is singular (developer.android.com, "Exercise routes", "Required permissions").
   `connect-client` 1.1.0 has no constant for it, only `PERMISSION_WRITE_EXERCISE_ROUTE`. A route
   written by another app is read "through a dialog that allows the user to grant a one-time read
   of a route" (same page): `ExerciseSessionRecord.exerciseRouteResult` is
   `ExerciseRouteResult.ConsentRequired`, and `ExerciseRouteRequestContract` asks for it. The same
   page says an "Always allow" grant exists and that, even with it, background access to routes
   created by other apps is restricted. So there are two paths: the one-time dialog, and "Always
   allow" in the foreground. Not verified: whether a foreground read of another app's route with
   "Always allow" still returns `ConsentRequired`.
3. **Kilometre splits.** iOS cuts them from the route (`FouleeDomain/Sources/Session/RouteKilometres.swift`:
   "An outing's kilometres read back from its route"), `nil` without a dated route or under a
   kilometre. Health Connect `ExerciseLap` is a different thing: the laps a writer chose, of any
   length. So the splits of the picture need the route.
4. **Heart rate zones.** iOS computes no bound. `HeartRateZones` is "as HealthKit computes it for a
   workout written by a builder (iOS 27). Read from `HKWorkout`"
   (`FouleeDomain/Sources/Health/HeartRateZones.swift`). Health Connect has no zones record in 1.1.0.
   There is no iOS rule to port into `contract/`.
5. **Figures of one session in Health Connect 1.1.0.** Aggregates over an interval, not fields of
   the session: `HeartRateRecord.BPM_AVG`, `BPM_MIN`, `BPM_MAX`; `SpeedRecord.SPEED_MAX`;
   `ElevationGainedRecord.ELEVATION_GAINED_TOTAL`; plus the distance, steps and active calories
   already read by day (ADR 0011). The heart rate curve needs `readRecords(HeartRateRecord)`
   samples. The pace is the active time over the distance, with no extra type. The session itself
   is read by id with `readRecord(ExerciseSessionRecord::class, id)`.
6. **Source of a session.** `Metadata.device` is nullable, with `manufacturer` and `model`, both
   nullable. `Metadata.dataOrigin.packageName` is always there. Turning a package name into an app
   name needs the package to be visible to Foulée (package visibility, API 30 and later): not
   verified for Health Connect writers, and a `<queries>` entry per writer is not a general answer.
7. **Merges on iOS** (question of the epic). A merge is "a link, not a rewrite of Santé", kept on
   the iPhone and applied when the workouts are read (`FouleeDomain/Sources/Health/OutingMerge.swift`,
   `Foulee/Health/HealthWorkoutsClient+Sessions.swift`): the parts become the legs of one outing in
   the outing list, the summary and the detail. Whether it changes the minutes, and so the streak:
   the minutes already count overlapping time once, and a merge of two parts that do not overlap
   keeps their active time. Not verified by a test; no iOS test reads a streak after a merge.
8. **Streak pause on iOS.** `StreakPauseRow.swift` is "Faire une pause" under the streak (#753):
   days the user steps back, "the streak neither grows nor breaks on them, as on a rest day"
   (`FouleeDomain/Sources/Streak/StreakPause.swift`). None of the M5 pictures shows it. Android has
   no pause, so a user who paused on iOS sees another streak on Android, as today.
9. **Readable history.** iOS pages the summary back 12 months (`RecapPeriod.historyMonths`, the
   streak's own year) and shows "Record d'au moins N jours" and a banner (`DegradedBanner(.historyLimited)`,
   `RecapScreen.swift:130`) when the history is limited. Android already reads 379 days for the
   streak (`TodayAndStreak.WINDOW_DAYS`) and knows the first readable day (ADR 0005).
10. **Sharing and photo.** `androidx.core.content.FileProvider` is in `androidx.core` 1.20.0;
    `ActivityResultContracts.PickVisualMedia` is in `androidx.activity` 1.13.1; Compose
    `GraphicsLayer` (record a composable, `toImageBitmap`) is in `ui-graphics`. The photo picker
    grants "access only to the items a user selects" (developer.android.com, "Photo picker"). The
    page read does not say in one sentence that no permission is needed: the gate
    `check-permissions.sh` on the APK proves it for our build.
11. **Group by day.** `HealthConnectClient.aggregateGroupByPeriod` and `aggregateGroupByDuration`
    exist in 1.1.0.

## Decision

### Screens and navigation

- One activity per screen, as `SettingsActivity` (ADR 0012): `RecapActivity` (week or month, by an
  extra), `StatsActivity` (minutes or steps), `SessionDetailActivity` (a session id). The system
  back gesture finishes the activity. The Bilan and statistics pictures show a close button
  ("Fermer", an X); only the detail has a back arrow. The epic asks for a back arrow on every
  screen: that conflict between epic and picture is for the PO to settle, not picked here. The share sheets are bottom sheets inside
  the summary and the detail.
- Entry points are those of fact 1, limited to this epic: the week card, the streak badge, the goal
  card (minutes and steps), the last outing banner, the session rows of the summary, "Voir le
  Bilan". The distance and calories line opens nothing yet: their statistics screens have no
  picture in `design/`, and a tap that opens a screen nobody compared with a picture is not the
  target. A later story adds them once the PO has a target.

### Reading a period

- Sessions: the existing `SessionSource` over a `DayRange`. The summary and the 12 months reuse the
  379-day window of the streak. The streak and record run only on that fixed window (the one
  extracted by #426, shared with `TodayAndStreak`), so they are the home's. Days read before it
  only feed the days and the comparison. The comparison card needs the period before the oldest page (example: today
  2027-12-31, oldest page Jan 2027, compared period Dec 2026, which starts before the window start
  of 2026-12-18). So the read starts at `min(oldest.comparedWith().first, today - 378)`. If the
  history limit cuts it anyway, the comparison is hidden, never shown undercounted.
- Steps, distance, active calories and elevation per day: a new port `PeriodFigures` with one call
  per type, `aggregateGroupByPeriod` over local date-times with a period of one day. A period total
  is the sum of its days, so the summary and the statistics give the same total by construction.
  The `LocalDateTime` filter uses each record's own offset (ADR 0011, answer 8): after a zone
  change a day of the summary can differ from the home's day, and today's total can differ
  between the Jour tab (`Instant` hours) and the Semaine tab (`LocalDateTime` days). Accepted, written in
  `contract/README.md` "Known differences" by the story that reads it, if iOS differs. ADR 0011
  picked `Instant` filters to avoid this mismatch; 0014 takes the `LocalDateTime` overload on
  purpose, because `aggregateGroupByPeriod` needs it. The gap exists between the home's steps and
  the summary's too, not only against iOS.
- Elevation: the summary shows "Dénivelé" (`BilanMois.html`), but `READ_ELEVATION_GAINED` is asked
  on the detail only. Until it is granted the row is hidden (a refused `Reading`).
- Steps per hour for the "Jour" tab: the same port, `aggregateGroupByDuration` of one hour over
  today's instants.
- Each figure is a `Reading` (ADR 0011): a refused or failed type hides its rows, never shows 0.
- Days before the first readable day are unknown: drawn with no bar, never counted as missed, left
  out of the kept and planned days, and the summary shows the limited history notice of the home.
  The summary pages back to the period holding `max(first day of the month 11 months back, first
  readable day)`.

### The detail of a session

- `Session` gains an id (`SessionId`, the Health Connect `metadata.id`) and its origin (package
  name, device model). A new port `SessionDetails` reads one session by id and each figure of
  fact 5 over the session's interval, filtered on the session's data origin, one call per type.
  The filter keeps other apps' data out. `DataOrigin` is a package name (fact 6), so the phone and
  watch data of one writer are not separated. Not verified which writers do this.
- "Mesurée par": the device as `manufacturer model` when Health Connect gives one, else the line is
  hidden. No app name from the package name (fact 6).
- Heart rate, speed and elevation are asked on the detail screen, in one Health Connect request,
  after a short explanation, on the first open of a detail, since the app cannot see these types before the grant (exact rule left to #436). A refusal hides their blocks and
  keeps the rest. `PrivacyActivity` names the three types. They enter the manifest with that story.
- **Left out of this epic:**
  - the kilometre splits: they need the route (fact 3), so the route consent of fact 2,
    which belongs with the route and the map of M8. `READ_EXERCISE_ROUTES` is not added in M5;
  - "Temps par zone": no iOS rule exists to pin in `contract/` (fact 4), and inventing bounds is a
    product rule the board has not decided. The heart rate card keeps the average, min, max and
    curve. Question to the board on the epic;
  - merge and delete, as the epic says.

### Sharing

- The picture is a composable recorded with `GraphicsLayer` and written as a PNG to
  `cacheDir/share/` under one fixed file name (health pictures do not pile up), served by a `FileProvider` with a fixed authority and a paths file limited to
  that folder, and handed to `Intent.createChooser(ACTION_SEND)` with
  `FLAG_GRANT_READ_URI_PERMISSION`. No permission, no network, no location in the picture.
- "Photo": `PickVisualMedia(ImageOnly)`. If the permission gate shows any new permission, the option
  is left out.
- "Carte" is left out with the map (M8). The session sheet offers "Sans carte" and "Photo".

## Consequences

- The summary, the statistics and the detail read Health Connect only through `SessionSource`,
  `PeriodFigures`, `SessionDetails` and `HistoryLimit`: the screens stay testable with fakes.
- New shared rules (period days and kept days, comparison, best day, 12 months, most regular
  weekday) are ported with unit tests first; the board adds their `contract/` cases, then a story
  runs them in `ContractTest`.
- Three blocks of the pictures are not drawn in M5: kilometre splits, time per zone, the map. The
  epic's criteria on splits and zones are answered by this record, not by code.

## Alternatives

- **Computing zones from a maximum heart rate (220 minus age, or the session max).** Needs an age
  Foulée does not have, or gives zones that change from one session to the next. Either way a new
  rule with no iOS counterpart: refused without a board decision.
- **Splits from `ExerciseLap`.** Laps are what the writer chose, often none, often not a kilometre:
  not the picture's rule. Refused.
- **One aggregate per day for a period.** 365 calls for the year tab, against Health Connect's rate
  limit. Refused for `aggregateGroupByPeriod`. The year tab keeps the per-day sum for the "total = sum of
  its days" invariant. `aggregateGroupByPeriod` is one call per type whatever the bucket count.
- **Reading the route now for the splits only.** Adds the consent of fact 2 and a
  permission for one block, before the map that gives the route its main use. Deferred to M8.
- **One activity with a navigation library.** A new dependency for four screens, when separate
  activities already work for the settings. Refused.

## What remains

- On an emulator with the Health Connect Toolbox: the figures of fact 5 for a session entered
  there, the origin filter, the group-by reads across a zone change, and the share sheet receiving
  the PNG.
- On a real phone: whether one writer files phone and watch data under one package, which writers fill `Metadata.device`, and whether they write heart rate,
  speed and elevation at all.
