# Shared cases

The rules both apps must agree on, as data. Each app reads these files in its own tests.

| File | Rule | Cases |
|---|---|---|
| `streak.json` | Current streak, record, "at least" | 17 |
| `active-minutes.json` | Minutes per day from sessions | 14 |
| `outing-rows.json` | Sessions covering the same clock collapse to one row, newest first | 11 |
| `week-strip.json` | State of each day of the week, kept days out of planned days | 5 |
| `day-toggle.json` | Choosing the active days, with or without keeping at least one | 6 |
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
- `readableFrom` is the first day the system lets the app read, `null` with the whole history.
- In `outing-rows.json`, a session has `start`, `activeSeconds`, an optional `end` (default start + active) and a `sport` name or `null`. `expected` is the rows, in order.
- A day without a session is absent from `expected` in `active-minutes.json`.

## Changing a rule

1. Change or add the case here, with the reason in the pull request.
2. Make it pass on Android.
3. Open an issue on the iOS repository that links to the pull request.

Only the board changes an expected value of an existing case.
