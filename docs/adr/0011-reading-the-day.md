# ADR 0011: reading the steps, distance and calories of the day

- Status: accepted (2026-12)

## Context

Epic #242 (milestone M3) adds the steps of the day against a steps goal, and the distance and
calories of the day, to the home. Story #244 asks eight questions before any reading code exists.
Sources: connect-client 1.1.0 sources jar (read, Google Maven), developer.android.com (fetched
2026-12-30), `getfoulee/foulee` at 4e8c9d2. Version check: `connect-client` 1.1.0 is the latest
stable (Google Maven group index, 2026-12-30; POM dated 2025-10-08); 1.2.0 is alpha only. No new
dependency.

Nothing below was checked on an emulator or a phone: the environment has `adb` but no emulator and
no Health Connect Toolbox. Items marked "not verified" need one.

## Answers

1. **Phone steps.** Not verified. No page of developer.android.com read, nor the connect-client
   1.1.0 sources, says that the platform writes the phone's own steps to Health Connect. The
   features API of 1.1.0 (`HealthConnectFeatures`) has six flags (background read, skin
   temperature, planned exercise, history, mindfulness, personal health record) and none is about
   steps, so there is no flag to test. Choice despite it: the app cannot tell "no step source"
   from "no steps today". It is treated as one case (answer 6) and the real-phone check stays
   open (answer "what remains").
2. **Counting once.** Yes for `aggregate`. developer.android.com, "Aggregate data": "When you
   perform an aggregate read, the Aggregate API accounts for any duplicate data and keeps only the
   data from the app with the highest priority", with steps and distance as the examples. The
   user sets the priority. The page says nothing about `readRecords`; it returns every record,
   so summing it can count a phone and a watch twice (follows from the API, not tested). The
   adapter uses `aggregate` only. Calories totals: the same page names no exception; not
   verified for them, same call used.
3. **Calories.** iOS shows active energy in kcal (`MetricID.swift`, `healthKitSource`:
   `HKQuantityTypeIdentifierActiveEnergyBurned`, unit `kcal`) and truncates it with
   `Int(calories)` (`HealthMetricsClient+Live.swift`, `todayMetrics`). Which Health Connect types
   Samsung Health, Google Fit, Fitbit or Garmin Connect write: not verified, none checked.
   Decision: the app asks `READ_ACTIVE_CALORIES_BURNED` only and aggregates
   `ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL`, truncated to an `Int` of kilocalories
   (`Energy.inKilocalories`). `TotalCaloriesBurnedRecord` includes basal energy: it is not the
   figure iOS shows, so it never stands in for it, and `READ_TOTAL_CALORIES_BURNED` stays unused.
   When only total calories exist, the calories show as no data (answer 6).
4. **Distance.** iOS shows walking and running distance (`HKQuantityTypeIdentifierDistanceWalkingRunning`).
   `DistanceRecord` has no activity type (`DistanceRecord.kt`: start, end, distance). Decision for
   the first version: the plain `DistanceRecord.DISTANCE_TOTAL` of today. Subtracting the distance
   inside cycling, swimming or rowing sessions needs one aggregate per session over its window,
   which also removes any walking distance written in the same window, and cannot be tested without
   real data. The story that implements the row writes the difference in `contract/README.md`
   "Known differences". A refinement is a later story, after a phone check.
5. **One permission missing.** `HealthConnectClient.aggregate` declares `@throws SecurityException
   For requests with unpermitted access` (`HealthConnectClient.kt`, 1.1.0). Whether a call for two
   types with one refused fails whole or returns the granted one: not verified; the sources do not
   say. Decision: one `aggregate` call per type, so a refusal can only fail its own figure. The
   adapter turns `SecurityException` into a refused result (it is an adapter, `catch` allowed
   there). The rest of the mapping is the one of ADR 0004 (`HealthConnectHistoryLimit`):
   `CancellationException` is rethrown first (it is an `IllegalStateException`), then
   `RemoteException`, `IOException`, `IllegalStateException` (service unavailable, rate limit) and
   `IllegalArgumentException` become a failed result. Three calls per refresh make a rate limit
   more likely, so this mapping is not optional.
6. **What the user sees.** iOS cannot tell refusal from absence and shows 0 from a zero sum. In
   `GoalTracks.swift` (4e8c9d2) `GoalTrack.steps(_ value: Int?, goal:)` has an unknown state:
   text "— / 8 000 pas", fill `nil`, spoken value "indisponible". Correction of the lead on #244:
   the iOS home never passes `nil`. `TodayGoalMessage.swift` calls `.steps(snapshot.steps, ...)`
   with an `Int`; `nil` appears only in `DesignSystemGallery.swift`. On a failed metrics read,
   `TodayStore.refresh` keeps the last counters or zero and shows an error banner
   (`TodayStoreMetricsFailureTests.swift`). So the unknown rendering exists in the iOS design
   system but is not reached by the home. Android reaches it, for the states where a figure would
   be invented:

   | State | Steps track | Distance and calories row |
   |---|---|---|
   | Value | "5 240 / 8 000 pas" | "4,1 km · 286 kcal" |
   | NoData (granted, `aggregate` has no value for today) | "0 / 8 000 pas", as iOS | "0 km", "0 kcal" |
   | Refused | "— / 8 000 pas", spoken "indisponible", no fill | "—" for that figure |
   | Unavailable (Health Connect missing or too old) | same as Refused | same as Refused |
   | Failed (read error) | same as Refused | same as Refused |

   Minutes, streak and the other figure are never changed by one state. NoData is shown as 0
   because the permission is held and Health Connect holds nothing: that is a fact, and what iOS
   shows. Risk: on a phone with no step source it reads "0 pas" all day (answer 1).
   Failed does not keep the previous figure (iOS does, `TodayStore.refresh`): no cache exists, and
   a stale figure is also invented. The story that implements it adds this difference to
   `contract/README.md` "Known differences", with the distance one. `Unavailable` is almost
   unreachable per figure (the home routes `AccessState.Unavailable` to the access screen first);
   the variant stays so the result is total.
7. **When the permissions are asked.** iOS asks every read type in one sheet
   (`OnboardingPermissions.askRemaining`, `requestSetupAuthorization`). Decision: the access
   screen of the stories that follow asks `READ_EXERCISE`, `READ_STEPS`, `READ_DISTANCE` and
   `READ_ACTIVE_CALORIES_BURNED` in one Health Connect request, with the "Pas" row of `Acces.png`
   and no own row for distance and calories. A permission enters the manifest with the story that
   reads it (VISION.md principle 3). After a refusal the home offers one action, "Open Health
   Connect settings", never a request loop. Limit: `HealthConnectAccessCheck` returns Granted on
   `READ_EXERCISE` alone, so a user who granted M2 is never asked the M3 types and Refused also
   covers "never asked"; the permissions story extends the check or offers the request once. Whether Android stops showing the dialog after
   repeated refusals: not verified, so the settings link is the safe path. The privacy rationale
   (`PrivacyActivity`) must name steps, distance and active calories, because Health Connect opens
   it from the permission screen for exactly the types asked; the story that adds the permissions
   updates it.
8. **API shapes** (connect-client 1.1.0 sources):
   - `AggregateRequest(metrics: Set<AggregateMetric<*>>, timeRangeFilter: TimeRangeFilter,
     dataOriginFilter: Set<DataOrigin> = emptySet())`; `client.aggregate(request): AggregationResult`
     (suspend).
   - `result[StepsRecord.COUNT_TOTAL]: Long?`, `result[DistanceRecord.DISTANCE_TOTAL]: Length?`
     (`Length.inMeters`), `result[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]: Energy?`
     (`Energy.inKilocalories`).
   - With no record contributing, the metric is absent: `get` returns `null`, never zero
     (`AggregationResult.kt` KDoc). `null` is therefore NoData, and the adapter maps it to 0.
   - Today is `TimeRangeFilter.between(Instant, Instant)` from `LocalDay`:
     `[date.atStartOfDay(zone), date.plusDays(1).atStartOfDay(zone))` as `Instant`s (the
     `LocalDateTime` overload uses each record's own offset, so steps and minutes could read two
     different days after a zone change). Corrected on #249: an earlier text said "to now, as ADR
     0004", but ADR 0004 and `HealthConnectSessions` end at the start of the next day, not at now.
     The whole day is kept: the port takes a `LocalDay` and no clock, the minutes and the figures
     cover the same window, and a DST day is 23 or 25 hours with no special case. iOS ends at now
     (`Calendar.current.startOfDay(for: .now)` to now); the two differ only for a record that
     starts after now, which a writer would have to date in the future. Whether Health Connect
     accepts such a record: not verified. ADR 0004 read the AOSP source: the
     aggregate path matches by overlap, so a record crossing midnight is counted, whereas iOS
     uses `.strictStartDate` (`HealthKitTodaySums.swift:47`). Not observed on a device: needs a
     phone check, and a line in `contract/README.md` if confirmed.
     `result.dataOrigins` lists the contributing apps; the app does not use it.

## Decisions for the next stories

- Use case port, one result per figure, three figures:
  `sealed interface Reading<out T> { Value(T), NoData, Refused, Unavailable, Failed }`. `NoData`
  is a variant so the screen and the adapter test agree; the first screens render it as 0. No
  "no step source" variant: it cannot be detected (answer 1).
- Permissions of `factory/permissions.allow` used by M3: `READ_STEPS`, `READ_DISTANCE`,
  `READ_ACTIVE_CALORIES_BURNED`, plus `READ_EXERCISE` already used. `READ_TOTAL_CALORIES_BURNED`
  stays unused.
- Steps never count towards a kept day (epic #242): the steps goal lives beside the minutes goal
  and no streak rule reads steps.
- Emulator: the adapter can be checked with the Health Connect Toolbox if story #61 gives an
  emulator image; this environment has none. Still needing a real phone: phone-written steps
  (answer 1), the calories types of common sources (answer 3), the partial-refusal behaviour of a
  two-type `aggregate` (answer 5), the repeated-refusal dialog (answer 7).
