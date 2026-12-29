# ADR 0006: the first screens and the Health Connect access request

- Status: accepted (2026-12), amended by ADR 0009

## Context

Issue #4 needs a UI toolkit, a way to ask for `READ_EXERCISE`, a privacy rationale entry point and
a status bar that stays readable in both themes (defect seen in #21). ADR 0001 names Jetpack
Compose, but no Compose, Activity or Lifecycle library is declared. The facts below were checked on
2026-12-28.

- Latest stable releases, Google Maven metadata, POM `Last-Modified` dates (all at least 7 days old):
  - `androidx.compose:compose-bom` 2026.12.00, 2026-12-02. It maps `androidx.compose.ui:ui`,
    `ui-test-junit4` and `ui-tooling` to 1.13.1 and `androidx.compose.material3:material3` to 1.5.0.
  - `androidx.activity:activity-compose` 1.13.1, 2026-12-18.
  - `androidx.lifecycle:lifecycle-runtime-compose` 2.11.1, 2026-11-19.
  - The Compose compiler is the Kotlin plugin `org.jetbrains.kotlin.plugin.compose`, same version as
    Kotlin (2.5.0 on Maven Central, 2026-12-02).
- `minSdkVersion` in the AARs: activity-compose 23, lifecycle-runtime-compose-android 23,
  ui-android 24, material3-android 1.5.0 24. All below our 34.
- Licence: Apache 2.0, like every AndroidX artifact (not re-read per POM).
- With those four libraries and the plugin added to `app` (throwaway worktree on `main` at
  518f6a1, `:app:processReleaseMainManifest`), the merged release manifest still asks for one
  permission only, `com.eno33.foulee.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. **No `INTERNET`.**
  It gains one exported component: `androidx.profileinstaller.ProfileInstallReceiver`, guarded by
  `android:permission="android.permission.DUMP"`.
- `connect-client` 1.1.0 sources: `PermissionController.createRequestPermissionResultContract()`
  returns `ActivityResultContract<Set<String>, Set<String>>` (input: asked permissions, output:
  granted ones). It needs `androidx.activity`, which `activity-compose` brings.
  `HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS` is
  `android.health.connect.action.HEALTH_HOME_SETTINGS` on API 34 and later.
- Official guide (developer.android.com, Health Connect "Get started"): on Android 14 and later the
  privacy rationale is an `activity-alias`, `android:exported="true"`,
  `android:permission="android.permission.START_VIEW_PERMISSION_USAGE"`, with action
  `android.intent.action.VIEW_PERMISSION_USAGE` and category
  `android.intent.category.HEALTH_PERMISSIONS`. The `androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE`
  activity is for Android 13 and earlier only. The guide also says to check the granted permissions
  before every use, since the user can remove them at any time.
- activity 1.13.1 sources (`EdgeToEdge.kt`): `enableEdgeToEdge()` defaults to
  `SystemBarStyle.auto(...)`, which picks dark or light icons from
  `Configuration.UI_MODE_NIGHT_MASK`.

## Decision

- `app` uses Compose through the BOM 2026.12.00 (`ui`, `material3`; `ui-test-junit4` and
  `ui-test-manifest` for Robolectric tests), `activity-compose` 1.13.1,
  `lifecycle-runtime-compose` 2.11.1, and the `org.jetbrains.kotlin.plugin.compose` plugin with
  `version.ref = "kotlin"`. No other UI library.
- `MainActivity` becomes a `ComponentActivity`, calls `enableEdgeToEdge()` with its defaults before
  `setContent`, and draws inside a Material 3 theme that follows the system light or dark setting.
  Content pads for the system bars. Dynamic colour is not used: the board has no phone to see it.
- **Asked permission:** `READ_EXERCISE` only, the one manifest `<uses-permission>` this ADR adds.
  `READ_HEALTH_DATA_HISTORY` and `READ_HEALTH_DATA_IN_BACKGROUND` are not asked here.
- **Port** in `com.eno33.foulee.usecase`:

  ```kotlin
  interface AccessCheck {
      suspend fun state(): AccessState
  }

  sealed interface AccessState {
      data object Granted : AccessState      // READ_EXERCISE in getGrantedPermissions()
      data object Missing : AccessState      // available, READ_EXERCISE not granted
      data object Unavailable : AccessState  // getSdkStatus != SDK_AVAILABLE
      data object Failed : AccessState       // IPC, I/O, IllegalState: same catches as ADR 0005
  }
  ```

  The adapter lives in `com.eno33.foulee.adapter.healthconnect`, reusing the `Grants` seam of
  `HealthConnectHistoryLimit`. `CancellationException` is rethrown.
- The screen asks `AccessCheck` on every `ON_RESUME` (`LifecycleResumeEffect` or
  `repeatOnLifecycle(RESUMED)`), and again after the request result. It does not trust the result
  set of the contract alone. So a refusal and a permission removed later in the settings give the
  same `Missing` state, with no special path.
- `Missing` shows what is read and why, a button that launches the contract with
  `setOf(READ_EXERCISE)`, and a button that opens `ACTION_HEALTH_CONNECT_SETTINGS`. After a refusal
  the system may stop showing its dialog; the settings button is the way out.
- **Privacy rationale:** a separate `PrivacyActivity` (Compose, same theme) with
  `android:exported="false"` and no intent filter, and an `activity-alias` named
  `.ViewPermissionUsageActivity` targeting it, exported, guarded by
  `START_VIEW_PERMISSION_USAGE`, with the action and category above. No
  `ACTION_SHOW_PERMISSIONS_RATIONALE` activity: `minSdk` is 34.
- Text is in `values/strings.xml` and `values-fr/strings.xml`.

## Rejected

- **Views and XML layouts**: ADR 0001 chose Compose, and widgets (#10) will use Glance or
  RemoteViews anyway.
- **Trusting the contract's result only**: it misses a removal done later in the settings.
- **Asking `READ_HEALTH_DATA_HISTORY` in the same request**: the criterion says one permission, and
  ADR 0005 already works without it.
- **Exporting `PrivacyActivity` itself with the intent filter**: the alias keeps the guarded entry
  point apart from the class.

## Consequences

- The security audit must look at three exported entries: `MainActivity` (launcher), the
  `ViewPermissionUsageActivity` alias (guarded by `START_VIEW_PERMISSION_USAGE`, whose protection
  level was not verified), and `ProfileInstallReceiver` (guarded by `DUMP`), plus the
  `HealthDataSdkService` of ADR 0004.
- Not verified: whether an exported alias can open an activity declared `exported="false"`, and
  whether Health Connect on Android 14 refuses the request when no rationale is declared. The
  rationale story comes before the request story, so the second question does not matter; the
  first is checked on the emulator in that story (fallback: target exported with no intent filter,
  noted in the PR for the audit).
- `factory/permissions.allow` already lists `READ_EXERCISE`; the manifest gains nothing else.
- Nothing here was seen on a real phone.
