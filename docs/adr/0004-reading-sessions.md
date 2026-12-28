# ADR 0004: how sessions are read from Health Connect

- Status: accepted (2026-12)

## Context

Issue #3 needs a library, a port and a set of outcomes before it can be coded. The facts below were
checked on 2026-12-28.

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
- On the platform (AOSP `HealthFitness`, `RecordHelper.getReadTableWhereClause`, branch `main`,
  used by `readRecords`), a read matches an interval record on its **start time** only:
  `start >= range start` and `start < range end`. The overlap clause (`end >= range start`) exists
  only in the aggregate path. So a session begun before the range is **not** returned by a read of
  that range. The 30-day history limit is also a filter on the start time, not an error: a session
  that began before the cutoff and ends after it is not returned. Both were read in the AOSP
  source, not observed on a device (see Consequences).
- `readRecords` is documented to throw `SecurityException`, `RemoteException` and `IOException`;
  the guide adds `IllegalStateException` (service unavailable, rate limit).
  `CancellationException` is a subclass of `IllegalStateException`. The client also converts
  `ERROR_INVALID_ARGUMENT` into `IllegalArgumentException` (`ExceptionConverter.kt`).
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
- The adapter lives in `com.eno33.foulee.adapter.healthconnect`, in module `app`. Because a read
  filters on start time only, it reads
  `[first.minusDays(1).atStartOfDay(zone), last.plusDays(1).atStartOfDay(zone))` as `Instant`s
  (`TimeRangeFilter.between(Instant, Instant)`; the `LocalDateTime` overload would use each record's
  own offset). Not `minus 24 h`: a day is not always 24 h. Assumption: no session lasts more than
  a day. Known gap against iOS, which counts every overlapping workout: a session that began more
  than a day before `first` is not seen here. The adapter follows `pageToken` until it is
  null or empty, keeps every exercise type, and returns sessions whole: cutting at midnight is the
  domain's job.
- `Session.start` and `Session.end` are the record's start and end. `end` is set explicitly: the
  domain default (`start + active`) would hide the pauses. `Session.active` is the clock time minus
  the `EXERCISE_SEGMENT_TYPE_PAUSE` segments. `EXERCISE_SEGMENT_TYPE_REST` counts as active, as on
  iOS.
- The widened read returns sessions that ended before `first`. The adapter drops every record whose
  end is not after `first at 00:00` (the real range start, not the widened one).
- Issue #5 must know that the 30-day history limit cuts on start time: a session crossing the
  cutoff is missing, so the first readable day is not fully covered.
- Health Connect calls sit behind one adapter-internal seam, a page reader, so that paging, pauses
  and outcomes are tested with a hand-written fake on the JVM. The class that calls
  `HealthConnectClient` stays a few lines long and is checked on an emulator.
- `Unavailable` comes from `HealthConnectClient.getSdkStatus` before any read. `SecurityException`
  gives `NotAllowed` (this also covers a background read without `READ_HEALTH_DATA_IN_BACKGROUND`,
  from the documentation, not verified at the source). `IOException`, `RemoteException` and
  `IllegalStateException` give `Failed`. `IllegalArgumentException` also gives `Failed` (board decision,
  #32): it can mean a bad request built by the adapter, but also a foreign record that the platform
  accepts and `ExerciseSessionRecord` refuses (`require` on overlap, range and segment type, built
  in `RecordConverters.kt` on read), and one invalid record written by another app must never crash
  Foulée on every launch. A page token that comes back (any page already seen) also gives `Failed`, instead of
  paging for ever. The availability check comes first, so an inverted range on an unavailable
  Health Connect gives `Unavailable`, not `Read(emptyList())`.
  `CancellationException` is caught first and rethrown.
- The first readable day (ADR 0003) is not part of this port: issue #5 decides it.

## Rejected

- **A mocking library** for `HealthConnectClient`: forbidden by KOTLIN_STRICT.md, and the seam
  keeps the fake small.
- **Reading exactly the range and trusting the platform to return overlapping sessions**: the
  read filters on start time only, so a session from 23:30 the day before would be lost.
- **`1.2.0-alpha*`**: pre-releases are refused.

## Consequences

- The exported `HealthDataSdkService` must be looked at by the security audit.
- Start-time filtering and the history filter come from the AOSP source on `main`. Nothing was
  observed on a device, and `minSdk` is 34, so only the platform module is in scope. The story that adds the `READ_EXERCISE` permission (#4) must check them on
  an Android 14 emulator with the permission granted, with a seeded session that crosses midnight
  and one that crosses the history cutoff. #31 cannot: without the permission its read returns
  `NotAllowed` and no record is read. A real phone has not checked them.
