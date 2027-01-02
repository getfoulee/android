# Knowledge log

## 2027-01-01 (launcher icons and problem report, #326)

No emulator, no system image and no `emulator` binary exist in this environment (`adb devices`
empty; `/opt/android-sdk` has only `build-tools`, `cmdline-tools`, `platform-tools`, `platforms`).
Every emulator point below is **not verified**. What follows is read at the source.

### Launcher icons through `activity-alias`

- `setComponentEnabledSetting(ComponentName, int, int)` overrides the manifest state of an activity;
  `DONT_KILL_APP` means "you don't want to kill the app containing the component", with the warning
  that changing component states can make the app's behaviour unpredictable. Source:
  developer.android.com/reference/android/content/pm/PackageManager (fetched 2027-01-01).
- Without `DONT_KILL_APP` the process is killed: `ApplicationExitInfo.REASON_PACKAGE_STATE_CHANGE`
  (API 34) is "killed because ... any of its component states have changed without
  `PackageManager.DONT_KILL_APP`". Source: reference of `ApplicationExitInfo`.
- With `DONT_KILL_APP` the change is delayed, not immediate: `PackageManagerService` queues the
  component in `mPendingBroadcasts` and sends the package-changed broadcast after
  `BROADCAST_DELAY = 1 s` (`10 s` during system startup). A call that changes nothing returns at once.
  Source: `services/core/java/com/android/server/pm/PackageManagerService.java`, branch
  `android14-release`, lines 941-942, 4026-4056.
- AOSP Launcher3 reacts in `PackageUpdatedTask` (`OP_UPDATE`): a workspace shortcut whose target
  component is no longer enabled (`LauncherApps.isActivityEnabled`) is removed; when the component
  was removed and the app is still there, `updateWorkspaceItemIntent` retargets the shortcut to
  another launcher activity of the package. So on Launcher3 the home-screen icon probably follows the
  switch, and a pinned app icon survives. Source: `packages/apps/Launcher3/src/com/android/launcher3/model/PackageUpdatedTask.java`,
  branch `android14-release`, lines 133-150, 236-262. Pixel Launcher and OEM launchers are closed
  source: their behaviour is **not verified**.
- `ViewPermissionUsageActivity` (ADR 0006) is a separate alias with its own intent filter and no
  `LAUNCHER` category. Enabling or disabling other aliases does not touch it; it targets
  `PrivacyActivity`. Reading of `app/src/main/AndroidManifest.xml`; the runtime behaviour is **not
  verified**.
- Design consequence if the block is built: the `LAUNCHER` intent filter must move from `MainActivity`
  to one alias per icon (six), with `MainActivity` no longer a launcher entry, and exactly one alias
  enabled at a time. Existing installs switch launcher entry on update. Two enabled aliases would
  show two icons.
- Widgets (M6): a widget provider is a receiver, a separate component from the launcher aliases. By
  the same reading it is not disabled by the switch. **Not verified**, and nothing read on how a
  launcher treats a widget when the package-changed broadcast arrives.
- **Not verified, needs an emulator or phone:** whether the icon changes on API 34 and 35 or later
  with the default launcher; the delay seen by the user; whether the app is killed or the task
  survives; the recents entry and its icon; a pinned shortcut; Pixel Launcher.
- Conclusion: feasible on paper with the documented side effect (about one second of delay, launchers
  may briefly show no icon or reposition it). Not concluded as "without side effects".

### "Signaler un problème"

- iOS keeps MetricKit payloads on the device and builds `ProblemReport(version, device, system,
  records)`. Nothing is sent; the user attaches or shares it. Source: `getfoulee/foulee` at 4e8c9d2,
  `Foulee/Diagnostics/DiagnosticsCollector.swift`.
- `ActivityManager.getHistoricalProcessExitReasons(packageName, pid, maxNum)` exists since API 30;
  `packageName = null` matches the packages of the caller's UID, and another UID needs `DUMP`. No
  permission and no service are declared for one's own app. Records come from a ring buffer, so only
  the most recent ones remain. Source: reference of `ActivityManager` (fetched 2027-01-01).
- `ApplicationExitInfo` (API 37 stubs in `android.jar`, `javap`): `getReason()` with `REASON_CRASH`
  (unhandled Java exception), `REASON_CRASH_NATIVE`, `REASON_ANR`; `getTimestamp()`, `getImportance()`,
  `getStatus()`, `getPss()`, `getRss()`, `getProcessName()`, `getPid()`, `getDescription()` (system
  text, nullable), `getTraceInputStream()` (ANR traces; native tombstone protobuf from API 31, may be
  null after the global buffer wraps), `getProcessStateSummary()` (bytes the app set itself with
  `setProcessStateSummary`). The record holds no exception class, message or stack for a Java crash;
  what `getDescription()` holds for `REASON_CRASH` is **not verified**.
- A summary with no identifier, no health figure and no position: app version name and code, device
  model, Android version and API level, and per incident the reason name, the timestamp and the
  importance. Leave out `getTraceInputStream()` (stack traces and thread names), `getDescription()`,
  `getPid()`, `getProcessName()` and the UIDs unless a read of their content shows they are safe. This
  is a proposal from the API surface, not a tested result.
- A prefilled GitHub issue from the browser: `https://github.com/<owner>/<repo>/issues/new?title=...&body=...`;
  an over-long URL returns 414, an invalid one 404. Source: docs.github.com, "Creating an issue".
  The repository is `getfoulee/android` (`git remote`). Opening it is an `ACTION_VIEW` intent: the
  app keeps no `INTERNET` permission (manifest has none) and makes no connection. The exact URL length
  limit, and whether `startActivity` with an `https` intent needs a `<queries>` entry on API 34, are
  **not verified**. Keep the body to a few hundred characters and offer "copy the full report" or a share sheet for the rest, as iOS does.
- **Not verified, needs an emulator:** what records a real crash and a real ANR produce on API 34
  (fields filled, `description` text), and the latency of `getHistoricalProcessExitReasons`.
- Conclusion: feasible by the API surface and the browser path, with no permission and no connection.
  The content of the records must be read on an emulator before the story fixes what the summary holds.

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

## 2027-01-02 (looking back, epic #410, ADR 0014)

- `connect-client` 1.1.0 is still the latest stable; Google Maven lists 1.2.0-alpha01 to alpha06
  after it. Source: Google Maven metadata.
- Reading another app's route needs `android.permission.health.READ_EXERCISE_ROUTES` (plural) and a
  one-time dialog, or Always allow (see ADR 0014 fact 2; the foreground result with Always allow
  is not verified); 1.1.0 has no constant for the read permission. Source:
  developer.android.com, Health Connect, "Exercise routes".
- 1.1.0 has `HeartRateRecord.BPM_AVG/MIN/MAX`, `SpeedRecord.SPEED_MAX`,
  `ElevationGainedRecord.ELEVATION_GAINED_TOTAL`, `aggregateGroupByPeriod` and
  `aggregateGroupByDuration`. Source: 1.1.0 API jar.
- iOS heart rate zones come from HealthKit (`HKWorkout`, iOS 27), not from an iOS rule; iOS
  kilometre splits are cut from the route. Source: `getfoulee/foulee` at 4e8c9d2
  (`HeartRateZones.swift`, `RouteKilometres.swift`).
- `FileProvider` (core 1.20.0), `PickVisualMedia` (activity 1.13.1) and Compose `GraphicsLayer`
  are already in the build. Source: Gradle cache jars.
- Not verified: any of it on an emulator; which writers fill `Metadata.device`.
