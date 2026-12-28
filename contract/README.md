# Shared cases

The rules both apps must agree on, as data. Each app reads these files in its own tests.

| File | Rule | Cases |
|---|---|---|
| `streak.json` | Current streak, record, "at least" | 17 |
| `active-minutes.json` | Minutes per day from sessions | 14 |

## Format

- `source` says where the case comes from: an iOS test (`ios:Suite.test`) or `android`.
- Days are ISO dates. In `streak.json` they are already local days.
- Session times are UTC, and `zone` is the time zone they are counted in. `activeSeconds` leaves the
  pauses out.
- An empty `activeDays` means every day.
- `readableFrom` is the first day the system lets the app read, `null` with the whole history.
- A day without a session is absent from `expected` in `active-minutes.json`.

## Changing a rule

1. Change or add the case here, with the reason in the pull request.
2. Make it pass on Android.
3. Open an issue on the iOS repository that links to the pull request.

Only the board changes an expected value of an existing case.
