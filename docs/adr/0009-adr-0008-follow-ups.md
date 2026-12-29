# ADR 0009: test isolation, goal screen lifetime, goal read errors and the history permission

- Status: accepted (2026-12)
- Amends ADR 0006 (asked permissions, privacy wording), ADR 0007 (`GoalStore` port) and ADR 0008
  ("Where the app is joined").

## Context

Issue #84 gathers the questions left open by the reviews of PR #77, #75 (via #76) and #93. Points 2
and 3 of #84 are already done (triage comment of 2026-12-29). The ones still open:

1. ADR 0008 says tests never read the real `FouleeApplication.ports`, because the process-wide
   `preferencesDataStore` delegate may keep one test's context. `FouleeApplicationTest.kt:28-40`
   reads it and writes a goal through it. The ADR and the code disagree.
2. ADR 0008: "No `ViewModel` for now: the activity already refreshes on every resume, so state lost
   on rotation is read again at once." True for the read-only home screen, not for an edit in
   progress.
3. `GoalRoute` saves in `rememberCoroutineScope` (`GoalScreen.kt:51-62`). Rotating or closing the
   goal screen cancels the save.
4. `GoalStore.goal` emits `Goal.Default` on a read error (`DataStoreGoalStore.kt:22-24`). The goal
   screen then edits the default, and a save overwrites the stored goal with a goal built on it: the
   streak changes without the user knowing. The home screen computes the streak against the default
   in the same case.
5. #83 made the app ask for `READ_HEALTH_DATA_HISTORY` (`AndroidManifest.xml:5`,
   `MainActivity.kt:61`). ADR 0006 still says it is "not asked here", and `privacy_read` /
   `privacy_why` (`values/strings.xml:5-6`) do not mention it.

Facts checked on 2026-12-29, on `main` at 12dccd2, except the bullets marked "Added", which give
their own issue and source:

- `datastore-preferences-android` 1.3.0 sources, `PreferenceDataStoreDelegate.kt`:
  `PreferenceDataStoreSingletonDelegate` keeps one `@Volatile INSTANCE`, built on the first
  `getValue` from `thisRef.applicationContext`, with
  `produceFile = { applicationContext.preferencesDataStoreFile(name) }`. Later calls return that
  instance whatever the context.
- The leak is real under Robolectric 4.18.1. A throwaway test class (three tests, `@Config(sdk =
  [34])`, real `FouleeApplication`, not committed) printed, per test: a new `Application` identity,
  a new `filesDir` (`/tmp/robolectric-LeakProbeTest_<test>.../files`), and the **same** DataStore
  identity. The second and third tests read `Goal(45, [MONDAY])`, the goal the first test saved, and
  their own `filesDir/datastore` was empty: the file lives in the first test's directory. So a test
  that writes through `goalDataStore` changes what later tests of the same sandbox read, in an order
  JUnit does not fix.
- `withContext(NonCancellable) { ... }` inside a coroutine that is cancelled while the block runs
  (throwaway JUnit test on the app test classpath, not committed): the block ran to the end
  (`saved=true`), and the code after the block in the same coroutine also ran (`after=true`). So the
  write completes, and the state assignments that follow still run, on a composition that may be
  gone. Assigning a `mutableStateOf` that nothing reads any more has no effect.
- Added 2026-12-29 (issue #109), `datastore-core-android` 1.3.0 sources, `DataStoreImpl.kt`: a new
  collector of `data` emits the state it reads first (`readState(requireLock = false)`), then the
  cache states of a higher version. `transformAndWrite` holds the write lock during the edit. Inside
  `FileStorage.writeScope`, `writeData` bumps the version, writes the scratch file `.tmp` (with
  `fd.sync()`), puts the new value in the cache, and only after that block returns does
  `writeScope` move `.tmp` over the old file (`atomicMoveTo`). Until the cache is updated, a
  collector that starts during an edit emits the old value (from the cache, or from the file still
  in place), then the new one. Edits are serialized by `coordinator.lock`.
- Added 2026-12-29 (issue #122), same sources, plus `DataStoreInMemoryCache.kt` and
  `datastore-preferences-core-android` 1.3.0 `PreferenceDataStoreFactory.jvmAndAndroid.kt` (the
  goal DataStore uses `FileStorage`): if `atomicMoveTo` throws, `writeScope` deletes `.tmp` and
  rethrows an `IOException`. Nothing rolls the cache back: `handleUpdate` only completes the edit's
  ack with the failure, and `tryUpdate` (`DataStoreInMemoryCache.kt`) replaces `Data` only with a
  strictly higher version (`newState.version > cached.version`). The cache then holds the unsaved
  value at the latest version, so `readDataAndUpdateCache` returns it without reading the file, and
  every collector of `data` sees a value that is not on disk. Amended for issue #152, it lasts
  until one of: the next write that changes the file and succeeds; a later write that fails after
  `writeData` called `coordinator.incrementAndGetVersion()` (for example while writing `.tmp`),
  since the coordinator version is then ahead of the cache and the next read of `data` reads the
  file again; or a process restart. A save back to the value on disk does none of these (see
  below). The next edit is not affected: `transformAndWrite` reads
  the file under the lock, not the cache. A write that fails earlier (writing or syncing `.tmp`)
  throws before the cache update and leaves the cache true. A restoring edit cannot repair the
  cache: the file already holds the old value, so `transformAndWrite` sees no change and skips the
  write.
- Added 2026-12-29 (issue #109), `kotlinx-coroutines-core-jvm` 1.9.0 (the version the app resolves)
  sources, `Builders.common.kt`, amended for issues #122 and #152 with `internal/Scopes.kt:21-23`
  and `CoroutineContext.kt` (JVM): `withContext` keeps the caller's dispatcher on its two fast
  paths (`ScopeCoroutine`, `UndispatchedCoroutine`). The slow path (`DispatchedCoroutine`, a new
  dispatcher) returns its result "in a cancellable way with a prompt cancellation guarantee": a
  caller cancelled by then gets `CancellationException` instead of the result. The KDoc says this
  happens "if and only if the dispatcher is being changed" (`Builders.common.kt:135-137`). That is
  true only when the block body returns with no child still running: `UndispatchedCoroutine`
  overrides `afterResume` only, and when a child started inside the block outlives the body, the
  scope completes through `ScopeCoroutine.afterCompletion`, which resumes the caller with
  `resumeCancellableWith`. A cancelled caller then gets `CancellationException`, even on the same
  dispatcher.
- Added 2026-12-29 (issue #152), `DataStoreImpl.kt:185-210`: `updateData` (called by `edit`) runs
  inside `withContext(childContextElement)`, which keeps the dispatcher, offers the edit to
  `writeActor`, which runs in DataStore's own scope, and waits on `ack.await()`. It starts no child
  in the caller's scope. Its `trace` wrapper only runs the block when there is no tracer: `tracer`
  defaults to `null` (`DataStoreImpl.kt:62`) and `datastore-preferences-android` 1.3.0 never sets
  one.
- `TodayResult.Failed` exists and the home screen already draws it with a retry button
  (`TodayAndStreak.kt:28`, `HomeScreen.kt`).

## Decision

### 1. Tests and the process DataStore (amends ADR 0008)

The ADR 0008 sentence stays, and it now names its reason as a checked fact: **no test reads the real
`FouleeApplication.ports`, and no test reads or writes goal data through `Context.goalDataStore`.**
A test that needs a real DataStore builds its own with `PreferenceDataStoreFactory.create` on a file
of its own, as `GoalDataStoreTest` already does. Identity checks on the delegate
(`assertSame(context.goalDataStore, ...)`) stay allowed: they do no I/O.

`FouleeApplicationTest` changes accordingly:

- "the manifest names `FouleeApplication`" checks the application Robolectric built from the merged
  manifest (`ApplicationProvider.getApplicationContext<Context>() is FouleeApplication`), without
  building `MainActivity`.
- "`ports` is built once" and "`ports.goals` saves into the goal DataStore of the process" are
  removed. Their wiring (`by lazy`, `DataStoreGoalStore(goalDataStore)`) is two lines of
  `FouleeApplication.kt` that a test could only check by reading the real `ports`. What still checks
  it: review, and the emulator check of the goal screen (a saved goal survives a restart).

### 2. "No ViewModel", scoped (amends ADR 0008)

The sentence becomes: "No dependency injection library and no `ViewModel` for now. The home screen
holds read-only state that the activity reads again on every resume, so a rotation loses nothing.
The goal screen holds an edit, handled by point 3."

### 3. The goal save outlives the screen

No `ViewModel`. `GoalRoute` runs `store.save(next)` inside `withContext(NonCancellable)`, still
launched from `rememberCoroutineScope`. Rotating or closing the screen no longer cancels the write.
The recreated screen reads the stored goal from `store.goal`, so it shows what was saved.

Accepted loss: if the write fails while the screen is being recreated, the failure message is not
shown on the new screen. The new screen shows the stored goal, which is the previous one, so what
the user sees is true, except after a failed rename (next paragraph). A process kill during the
write is not covered.

Accepted gap (added 2026-12-29, issue #122): when the final rename of the DataStore file fails (see
the DataStore fact above), the goal screen and the home screen show the unsaved goal until the next
save that changes the file, a later write that fails after bumping the version, or a process
restart (amended for issue #152). A save back to the goal on disk ends nothing: DataStore skips
the write, `save` returns `GoalSave.Saved`, the screen that saved shows that goal, and the home
screen and a reopened goal screen still show the unsaved one. A change made after the failed
rename builds on the unsaved goal shown, so its save also saves the change reported as failed:
what the user sees is still what gets saved. The screen that started the save still shows the failure
message. No story: a rename inside the app's own directory, after the scratch file was written and
synced, fails only on a broken file system, and no fix inside the adapter is small. A restoring
edit is skipped by DataStore, and checking the file against the cache means reading DataStore's
file outside DataStore. To revisit if a phone ever reports a save failure.

Accepted loss (added 2026-12-29, issue #109): the "one save at a time" guard (`saving`) is
`remember` state, so a recreated screen starts with `saving = false` while the first save may still
run. During that write the new screen shows the old goal (see the DataStore fact above). A change
tapped in that window builds on the old goal, and its save, queued after the first one, overwrites
the first change without a message. When it ends the screen shows the stored goal, so what the user
sees is still true; only the change made just before the rotation is lost. The window is one
DataStore write, which includes an `fd.sync()` and can last longer than a few milliseconds on slow
flash. A rotation opens it, and so does "save, back, reopen the goal screen".

Rejected for that window: a `Mutex` in `DataStoreGoalStore.save` (DataStore already serializes
edits; the second goal is built from a stale read before `save` is called, so a lock in `save`
changes nothing); a `NonCancellable` in `save` (the write already outlives the screen); a
read-modify-write port (`save(change: (Goal) -> Goal)` applied inside `edit`): it would apply a day
toggle to a goal the user does not see, which can untick a day the user meant to tick, and it
changes the port for a window of one write.

Resume assumption: the lines after `withContext(NonCancellable) { store.save(next) }`
(`shown`, `save`, `saving`) run after a cancellation only under two conditions (see the coroutines
facts above): the block keeps the caller's dispatcher (no `+ Dispatchers.IO`, for example), and the
block starts no child that outlives its body. `save` meets both today: `GoalRoute` passes no
dispatcher, and `edit` starts no child in the caller's scope (see the `updateData` fact above). If either breaks, a cancelled
caller gets `CancellationException` and those lines are skipped. Harmless: they only touch the
state of a screen that is gone. A change there must keep the write complete and must not rely on
those lines for anything but that screen.

The `GoalRoute` KDoc points to this point 3 as a whole for its accepted gaps.

Rejected: a `ViewModel` (survives rotation but `viewModelScope` is cancelled when the screen
closes, so it does not cover "save then back"); an application-wide scope in `Ports` (a new seam
for one call, and the result still has no screen to go to).

### 4. A goal read error is reported (amends ADR 0007)

The port reports what it could read:

```kotlin
interface GoalStore {
    /** The saved goal, then every later change. A read error emits [GoalRead.Failed], then the flow ends. */
    val goal: Flow<GoalRead>

    suspend fun save(goal: Goal): GoalSave
}

sealed interface GoalRead {
    /** [goal] is [Goal.Default] when nothing valid is stored: no save yet, keys missing, values out of range, or a corrupt file. */
    data class Read(val goal: Goal) : GoalRead

    /** An `IOException` other than corruption: the stored goal is unknown. */
    data object Failed : GoalRead
}
```

- Missing, invalid and corrupt data still read as `Read(Goal.Default)` (ADR 0007): there is no
  stored goal to protect, and the next save repairs the file.
- Goal screen, on `Failed`: shows a message and no minute or day control, so nothing can be saved
  on top of an unknown goal. Leaving and opening the screen again reads again.
- Home screen, on `Failed`: shows `TodayResult.Failed` (the existing failure state and retry). The
  retry reads the goal again before reading the sessions. The use case is not called with a goal
  the app does not know.
- `GoalSave` does not change.

### 5. The history permission (amends ADR 0006)

ADR 0006 "Asked permission" now reads: `READ_EXERCISE` is asked from the access screen.
`READ_HEALTH_DATA_HISTORY` is asked only from the home screen, only when the user taps "Read the
full history" (#83, ADR 0008), on its own. `READ_HEALTH_DATA_IN_BACKGROUND` is still not asked.

The privacy screen says it. `privacy_read` and `privacy_why` (English and French) gain the history
permission: what it reads (exercise sessions older than the last 30 days before access was given,
the same fields) and why (so the streak and the record can go back further). The `privacy_*`
strings stay true when the permission is not granted.

## Consequences

- Four stories, linked to #84: the test isolation fix, the save that outlives the screen, the
  `GoalRead` port change, the privacy wording.
- The ADR 0007 consequence "after a transient read error the flow completes, so the home screen
  stops following saves until it collects again" still holds, but the home screen now shows the
  failure instead of a streak computed against the default.
- A test reading `goalDataStore` for data can still be written by mistake. No rule in
  `factory/check-rules.sh` catches it. Review does.
- Nothing here was seen on an emulator or a phone. The leak and the `NonCancellable` behaviour were
  seen in Robolectric and JVM unit tests only. The DataStore write order, the cache left ahead of the
  disk after a failed rename, and the `withContext` resume paths come from reading sources only, with
  no test.
- Accepted gaps of point 3: a failure message lost on recreation, a change lost when tapped during
  a write still running for a recreated screen, and the unsaved goal shown after a failed rename.
