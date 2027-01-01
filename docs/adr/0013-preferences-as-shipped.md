# ADR 0013: the preferences store as shipped, amending ADR 0012

- Status: accepted (2027-01)
- Amends: ADR 0012, sections "Storage", the first-launch save of "First launch", step 1 of "Reset",
  and the first two "Rejected" items.

## Context

ADR 0012 decided one `firstLaunch` key, a one-shot `DataMigration` for M3 installs and a single
`save(Preferences)`. Story #329 (PR #353) shipped a different design, and #355, #368 and the
settings stories were then built on it (issue #354). Checked on `main` at 27daaed:

- `usecase/PreferencesStore.kt`: two fields `firstLaunchStep` and `firstLaunchDone`, one save per
  field (`saveFavorites`, `saveTheme`, `saveFirstLaunchStep`, `finishFirstLaunch`,
  `saveWhatsNewSeen`) and `clear()`.
- `adapter/storage/DataStorePreferencesStore.kt:34-37`: every read combines the `preferences`,
  `goal` and `access` files; a missing `firstLaunchDone` reads as true when `goal` holds `minutes`
  or `access` holds `dayTypesAsked = true`. `saveFirstLaunchStep` writes `firstLaunchDone = false`
  when the key is absent (line 46). No `DataMigration`.
- `usecase/FirstLaunch.kt:49-50`: the last "Continuer" marks the current version seen, then
  finishes the first launch: two writes.
- `usecase/ResetFoulee.kt:24-27`: `finishFirstLaunch()` first, then goal, access, and
  `preferences.clear()` last.

The two risks ADR 0012 named are handled by ordering instead of by one `edit`:

- A kill between the two writes at the end of the first launch leaves "seen" without "done": the
  first launch shows again, never "Nouveautés" on a new install (#355 AC2).
- A reset that fails half way has already stored `firstLaunchDone = true`, so the M3 rule cannot
  read a half-cleared install; the first launch shows again only once every store is cleared.

Migrating to the ADR 0012 design would rewrite the port, its adapter, `FirstLaunch`, `ResetFoulee`
and their tests for no behaviour the user can see.

## Decision

- Keep the shipped design: keys `firstLaunchStep` (`welcome`, `sports`, `goal`) and
  `firstLaunchDone` (boolean), one save per field, `clear()`. No `DataMigration`.
- **M3 detection is bounded.** The adapter reads `goal` and `access` only while `firstLaunchDone`
  is absent from the `preferences` file. Once the key is stored (`false` after the first step,
  `true` at the end or at the start of a reset) the flow depends on the `preferences` file alone,
  so an `IOException` on `goal` or `access` no longer fails it and a goal write no longer re-emits
  it. The flow ends with `distinctUntilChanged()`. While the key is absent (a fresh install on the
  welcome step, an M3 install that never wrote it) an `IOException` on either file still gives
  `PreferencesRead.Failed`, which `FirstLaunch` maps to `Entry.Failed`, that is the app: accepted.
- **Shared key names.** `minutes` and `dayTypesAsked` are declared once, in `adapter.storage`, and
  used by `DataStoreGoalStore`, `DataStoreAccessAsked` and `DataStorePreferencesStore`, so a rename
  cannot silently break M3 detection.
- Ordering is the rule where ADR 0012 relied on one `edit`: at the end of the first launch "seen"
  is written before "done"; in the reset "done" is written first and the `preferences` clear
  comes last. A change to either order needs an ADR.

## Rejected

- **Migrating to the ADR 0012 design** (one key, `DataMigration`, one save): a rewrite of shipped
  code and tests for two risks the ordering already handles.
- **Keeping the three-file combine on every read**: couples the first-launch state to two other
  files for ever, which is what ADR 0012 objected to.
- **An atomic "finish and mark seen" port method**: the ordering above gives the same user-visible
  result without a second write path for `whatsNewLastSeen`.

## Consequences

- ADR 0012 "Rejected" no longer rejects the two keys or the per-read derivation; the rest of
  ADR 0012 stands.
- The cleanup and the bounded read are one small story (#354).
- Not verified on an emulator or a phone: an M3 upgrade, a kill between the two end writes, a reset
  killed half way. Unit tests on the adapter and the use cases cover them.
