# Shared cases

The rules both apps must agree on, as data. Each app reads these files in its own tests.

| File | Rule | Cases |
|---|---|---|
| `streak.json` | Current streak, record, "at least" | 17 |
| `active-minutes.json` | Minutes per day from sessions | 14 |
| `week-strip.json` | State of each day of the week, kept days out of planned days | 5 |
| `day-toggle.json` | Choosing the active days, with or without keeping at least one | 6 |
| `outing-rows.json` | Overlapping sessions shown as one row, newest first | 11 |
| `last-outing.json` | The last outing of the home, from those rows | 15 |
| `day-figures.json` | Steps, distance, spoken distance and energy of the day as text | 31 |
| `steps-goal.json` | Steps goal reached, and a rest day the user moved on anyway | 14 |
| `favorite-sports.json` | Ticking a favourite sport, and the order of the sports | 7 |
| `whats-new.json` | The release shown by "what is new" after an update | 14 |
| [`garmin/`](garmin/README.md) | The messages of the Garmin watch app, for M11, with their own format | 109 |

## Format

- `source` says where the case comes from: an iOS test (`ios:Suite.test`) or `android`.
- Days are ISO dates. In `streak.json` they are already local days.
- Session times are UTC, and `zone` is the time zone they are counted in. `activeSeconds` leaves the
  pauses out.
- An empty `activeDays` means every day, except in `day-toggle.json`, where a set is only the days
  ticked.
- In `week-strip.json`, `minutes` holds the days already lived, and `state` is `kept`, `today`,
  `missed`, `rest` or `upcoming`. The week runs from Monday to Sunday and there is no pause.
- In `outing-rows.json` and `last-outing.json`, `sport` is a name of the Android `Sport`, `null` for a
  sport Foulée cannot name. `end` is given only when a pause makes it later than `start` plus
  `activeSeconds`. The order of `sessions` never changes `expected`, itself `null` without an outing.
- `readableFrom` is the first day the system lets the app read, `null` with the whole history.
- A day without a session is absent from `expected` in `active-minutes.json`.
- In `day-figures.json`, `kind` is `steps`, `distance`, `spokenDistance` or `energy`, `locale` a BCP 47
  tag, `input` the value (`steps`, `metres` or `kilocalories`) and `expected` the text. The narrow no-break
  space of French is written `\u202f`. When `source` is `systemOfALocale` or `chosenSystem`, iOS pins the
  unit system, not the whole text. Ties (4.05 km) are left out, and so
  is `en-FR`, whose decimal separator changes with the version of CLDR.
- In `steps-goal.json`, `kind` is `reached` or `movedOnRestDay`. `steps` is `null` when the figure is
  unknown, which only Android has: it counts as not reached.
- In `favorite-sports.json`, sports are names of the Android `Sport`. `kind` is `toggle`, where `expected`
  is a set, or `order`, where it is the full list. The order of `favorites` never matters, and the list is
  the one of iOS with `device = .watch`, which holds every sport.
- In `whats-new.json`, `releases`, `current`, `lastSeen` and `expected` are version names. `lastSeen` is
  `null` on an install from before the screen, `expected` is `null` when nothing is shown. The iOS source
  `comparison` pins the order of the versions, not the release shown.

## Known differences with iOS

- A session that rounds to 0 minutes is never the last outing on Android (ADR 0002). iOS
  (`RecapStore.latestOuting`, 4e8c9d2) has no such filter and would show it.
- iOS prefers its own recording in a merged row (#1221). Android records nothing yet, so no case
  covers it.
- The distance of the day is the total of Health Connect `DistanceRecord`, whatever the activity. iOS
  counts walking and running only (`HKQuantityTypeIdentifierDistanceWalkingRunning`, `MetricID.swift`,
  4e8c9d2). ADR 0011, answer 4.
- A figure that fails to read shows "—" on Android. iOS keeps the previous figure
  (`TodayStore.refresh`). ADR 0011, answer 6.
- A period is read by day with `aggregateGroupByPeriod` on local date-times, so Android groups each
  record by its own offset and leaves a day without a value out of the map. iOS
  (`LiveHealthStore.statisticsCollection`, 4e8c9d2) buckets with `HKStatisticsCollectionQuery` from
  an absolute `Date` anchor and zero-fills empty buckets (`sumQuantity() ?? 0`). ADR 0014, "Reading
  a period". How HealthKit picks the calendar zone of a bucket: not verified.

## Changing a rule

1. Change or add the case here, with the reason in the pull request.
2. Make it pass on Android.
3. Open an issue on the iOS repository that links to the pull request.

Only the board changes an expected value of an existing case.
