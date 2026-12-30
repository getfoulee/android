# Knowledge log

Dated facts, each with its source. Newest first.

## 2026-12-28 (Compose for #4)

- Compose BOM 2026.12.00 (2026-12-02), activity-compose 1.13.1 (2026-12-18),
  lifecycle-runtime-compose 2.11.1 (2026-11-19), material3 1.5.0 and ui 1.13.1 from the BOM. Source:
  Google Maven metadata and POM `Last-Modified`.
- Adding them to `app` leaves the merged release manifest with one permission, no `INTERNET`, and adds
  the exported `ProfileInstallReceiver` guarded by `DUMP`. Source: `:app:processReleaseMainManifest`
  in a throwaway worktree at 518f6a1. See ADR 0006.

## 2026-12-28 (tech watch)

Repo state: there is no `gradle/libs.versions.toml` and no Gradle wrapper yet (issue 2 creates the
build), so nothing is pinned and no version gap exists. Latest stable versions, for that story:

- Gradle 9.9.4, built 2026-12-10. Source: `services.gradle.org/versions/current`.
- Kotlin 2.5.0, released 2026-12-02; 2.5.20 planned for March 2027. Source: kotlinlang.org release
  page and the 2.5.0 artifact dates on Maven Central.
- Android Gradle Plugin 9.5.3 is the latest stable (9.6.0-rc01 and 9.7.0-alpha01 exist). Source: Google
  Maven metadata. Release date of 9.5.3 and its Kotlin compatibility: not verified.
- Compose BOM 2026.12.00 is the latest (Google Maven metadata); Compose 1.13.1 and Material 3 1.5.0
  were stable on 2026-12-16 (AndroidX Compose release page). `compose.compiler` is frozen at 1.5.15,
  so the `org.jetbrains.kotlin.plugin.compose` plugin is the way.
- `connect-client` 1.1.0 is still the latest stable; 1.2.0-alpha06 is the newest alpha. Source: Google
  Maven metadata.
- Google Play: a search found no 2026 change to the Health Connect or health apps policy. The last
  change found is the Health Connect policy of 2025-03-05. Not verified at the Play Console.
- `docker/agent.Dockerfile` pins were not compared with upstream this week (not verified).

Pinned plugins (`factory/plugins.lock`), checked with the GitHub API:

- `ponytail`: v5.4.0 (2026-12-12, commit 4b36f09c) is newer than the pin v5.3.3.
- `caveman`: v5.1.0 (2026-11-30, commit 35c0b306) is newer than the pin v4.1.0.
- `impeccable`: skill-v4.13.16 (2026-12-14, commit df119e72) is newer than skill-v4.10.0. Newer
  stable tags are less than 7 days old or too close to the limit.
- `security-audit-skill`: main has commit ff8913ca (2026-12-17), newer than the pin c1c8a8c1.
- `hallmark`, `ECC` (v2.2.3), `mattpocock/skills` (v1.3.2): pin is current.

iOS `FouleeDomain` (getfoulee/foulee, commits since 2026-11-28 via the GitHub API): new unit system
by region (#1680), midnight-crossing outing assigned to the day it ends on (#1754), pace rounding
unified (#1655), an unreadable session file told apart from an absent one (#1741). Whether any of
these changes the streak or active-minutes rule in `contract/`: not verified (the Swift sources
were not diffed).

## 2026-12-28

- Health Connect has no exercise minutes. `ActivityIntensityRecord` is behind
  `FEATURE_ACTIVITY_INTENSITY`. Source: developer.android.com, Health Connect data types.
- By default an app reads the 30 days before its first permission. More needs
  `READ_HEALTH_DATA_HISTORY`. Source: `HealthPermission` reference.
- `connect-client` 1.1.0 is the latest stable version; 1.2.0 is still in alpha. Source: AndroidX
  release notes.
- Android Gradle Plugin 9.5: Gradle 9.6.0 or later, JDK 17 or later, build tools 36.0.0. Source: its
  release notes.
- A new personal Google Play account needs a physical phone and a test with 12 people for 14 days.
  Whether a fitness app needs an organisation account: not verified.

## 2026-12-28 (goal storage)

- `androidx.datastore:datastore-preferences` 1.3.0 is the latest stable release (2026-10-21);
  1.4.0-alpha01 exists. AAR `minSdk` 24, no permission in its manifests. Source: Google Maven
  metadata, POMs and AARs.
- iOS keeps the last active day in the domain (`toggling(_:keepingOne:)`) and limits the goal to 10
  to 60 minutes in the screen only. Source: `getfoulee/foulee` at 08536c3.

## 2026-12-30 (reading the day, #244)

- `connect-client` 1.1.0 is still the latest stable (Google Maven group index); 1.2.0 is alpha.
  `HealthConnectFeatures` has six flags and none is about steps. Source: 1.1.0 sources jar.
- `aggregate` removes duplicates between apps by the user's priority list; steps and distance are
  the page's examples. Source: developer.android.com, Health Connect, "Aggregate data".
- `AggregationResult.get` returns null when no record contributes, not zero. `aggregate` declares
  `SecurityException` for unpermitted access. Source: connect-client 1.1.0 sources.
- `DistanceRecord` has no activity type. Source: 1.1.0 sources.
- iOS `GoalTrack.steps(_:goal:)` has an unknown state, but the home never passes `nil`; only
  `DesignSystemGallery` does. A failed metrics read keeps the last counters or zero. Source:
  `getfoulee/foulee` at 4e8c9d2 (`GoalTracks.swift`, `TodayGoalMessage.swift`, `TodayStore.swift`).
- Not verified: which Android versions write phone steps to Health Connect; which calories types
  common sources write; what a two-type `aggregate` does with one refused permission. No emulator
  in this environment.
