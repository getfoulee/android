# ADR 0004: how sessions are read from Health Connect

- Status: accepted (2026-12)

## Context

Issue #3 needs a library, a port and a set of outcomes before it can be coded. The facts below were
checked on 2026-12-28; the commands and their results are in the comment that unblocked #3.

- `androidx.health.connect:connect-client` 1.1.0 is the latest stable release (Google Maven
  metadata: every later version is `1.2.0-alpha*`). Its AAR was published on 2025-10-08. Licence
  Apache 2.0, `minSdkVersion` 26.
- With 1.1.0 added to `app`, the merged release manifest asks for one permission only,
  `com.eno33.foulee.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, which `factory/permissions.allow`
  already lists. No `INTERNET`. The library adds an exported service,
  `androidx.health.platform.client.impl.sdkservice.HealthDataSdkService`.
- `ExerciseSessionRecord.segments` lists `ExerciseSegment`s; a pause is
  `EXERCISE_SEGMENT_TYPE_PAUSE`. The record refuses segments that overlap or leave the session.
- `ReadRecordsRequest` reads 1000 records per page by default. The official guide says the last
  page may carry `""` instead of `null` as its `pageToken`.
- On the platform (AOSP `RecordHelper`, branch `main`), an interval record matches a time range
  when `start < range end` and `end >= range start`: a session begun before the range is returned.
  The 30-day history limit is a filter on the start time, not an error. Both were read in the AOSP
  source, not observed on an Android 14 phone.
- `readRecords` is documented to throw `SecurityException`, `RemoteException` and `IOException`;
  the guide adds `IllegalStateException` (service unavailable, rate limit).
  `CancellationException` is a subclass of `IllegalStateException`.
- iOS (`FouleeHealth/Sources/HealthKitTodaySums.swift`) reads every workout that overlaps the
  window and uses `HKWorkout.duration`, which leaves pauses out. Rest between sets is not a pause.

## Decision

- `app` uses `androidx.health.connect:connect-client` 1.1.0, declared in `gradle/libs.versions.toml`.
- The port lives in `com.eno33.foulee.usecase`:

  ```kotlin
  data class DayRange(val first: LocalDate, val last: LocalDate)

  interface SessionSource {
      suspend fun sessions(days: DayRange, zone: ZoneId): SessionRead
  }

  sealed interface SessionRead {
      data class Read(val sessions: List<Session>) : SessionRead
      data object Unavailable : SessionRead   // Health Connect missing or needs an update
      data object NotAllowed : SessionRead    // READ_EXERCISE not granted
      data object Failed : SessionRead        // I/O, IPC, rate limit
  }
  ```

  A range whose `first` is after `last` reads nothing and returns `Read(emptyList())`.
- The adapter lives in `com.eno33.foulee.adapter.healthconnect`. It reads
  `[first at 00:00, last + 1 day at 00:00)` in `zone`, follows `pageToken` until it is null or
  empty, keeps every exercise type, and returns sessions whole: cutting at midnight is the
  domain's job.
- `Session.active` is the session's clock time minus its `EXERCISE_SEGMENT_TYPE_PAUSE` segments.
  `EXERCISE_SEGMENT_TYPE_REST` counts as active, as on iOS.
- The adapter does not trust the platform filter: it drops a record whose end is not after the
  range start.
- Health Connect calls sit behind one adapter-internal seam, a page reader, so that paging, pauses
  and outcomes are tested with a hand-written fake on the JVM. The class that calls
  `HealthConnectClient` stays a few lines long and is checked on an emulator.
- `Unavailable` comes from `HealthConnectClient.getSdkStatus` before any read. `SecurityException`
  gives `NotAllowed`. `IOException`, `RemoteException` and `IllegalStateException` give `Failed`.
  `CancellationException` is caught first and rethrown.
- The first readable day (ADR 0003) is not part of this port: issue #5 decides it.

## Rejected

- **A mocking library** for `HealthConnectClient`: forbidden by KOTLIN_STRICT.md, and the seam
  keeps the fake small.
- **Widening the range back by a day** to catch long sessions: the platform already returns
  overlapping sessions, and the emulator check confirms it.
- **`1.2.0-alpha*`**: pre-releases are refused.

## Consequences

- The exported `HealthDataSdkService` must be looked at by the security audit.
- Overlap and the history filter come from the AOSP source on `main`. An Android 14 emulator check
  is part of the adapter story; a real phone has not checked them.
