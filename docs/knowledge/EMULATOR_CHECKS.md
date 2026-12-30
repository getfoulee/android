# Emulator checks of issue #51

Debug-only instrumented tests in `app/src/androidTest/.../adapter/healthconnect/`: `EmulatorChecks` and
`RegrantChecks`. The debug manifest (`app/src/debug`) adds `WRITE_EXERCISE` so the tests can seed sessions; the
release manifest does not (the `permissions` gate reads the release APK). Each test deletes the sessions it wrote,
unless the run is killed.

Criterion 2 (the 30-day cutoff on start time) is cited from the source, not observed. AOSP `HealthFitness`,
branch `main`, `RecordHelper.getFilterByStartAccessDateWhereClauses` builds `app_info_id = <caller> OR
start_time >= startDateAccess`, so records written by the calling app always skip the cutoff and a test seeded by
Foulée cannot show it. Foulée never writes in production, so the cutoff applies to every record it reads. Not
observed on an emulator or a real phone: whether the Mainline module on Android 14 behaves like `main`.
Optional: add one session in Health Connect Toolbox starting 1 h before the cutoff and ending 1 h after it
(the cutoff is in logcat, tag `EmulatorChecks`), and check that Foulée does not show it.

Needs an Android 14 emulator with Health Connect (a Google Play image), and the debug build:

```sh
P=com.eno33.foulee
HC=android.permission.health
R=$P.test/androidx.test.runner.AndroidJUnitRunner
./gradlew :app:installDebug :app:installDebugAndroidTest
# pm clear drops the stored history anchor and every grant, so the anchor matches the new grant.
adb shell pm clear $P
adb shell pm grant $P $HC.READ_EXERCISE; adb shell pm grant $P $HC.WRITE_EXERCISE
adb shell am instrument -w -e class com.eno33.foulee.adapter.healthconnect.EmulatorChecks $R
```

If `pm grant` refuses a health permission (not verified), grant through the screen of #50 and the
Health Connect settings instead. Say which was used.

`EmulatorChecks` covers criterion 1 (`sessionAcrossMidnightIsReturnedWhole`) and criterion 3
(`todayAndStreakCountOnlyWhatIsReadable`; run it between 01:00 and 24:00 local time, it skips otherwise). The
observed values are in logcat, tag `EmulatorChecks`. Criterion 3 seeds from the app itself, so it checks the
cutoff applied by `TodayAndStreak`, not by the platform. It expects no other session today: delete leftovers
(Toolbox, a killed run) first.

Criterion 4, regrant (`RegrantChecks`, one step at a time):

```sh
RG=com.eno33.foulee.adapter.healthconnect.RegrantChecks
adb shell pm revoke $P $HC.READ_EXERCISE; adb shell pm revoke $P $HC.WRITE_EXERCISE
# step 1: the app sees no permission and has no anchor
adb shell am instrument -w -e class $RG#step1WhileRevoked $R
SINCE=$(( $(adb shell date +%s | tr -d '\r') * 1000 ))   # emulator clock
adb shell pm grant $P $HC.READ_EXERCISE
# step 2: the new anchor is not before the grant
adb shell am instrument -w -e class $RG#step2AnchorIsNew -e since $SINCE $R
```

Step 2 writes the anchor in the same call it checks, so it is weak alone. The path "permissions removed and
granted again before the app is opened again" (known gap of ADR 0005) is not covered. The app clears the anchor when it opens with every permission removed (#120): see the check below.

Other checks to do in the same emulator session (from the triage of #51):

- `adb shell am start -a android.intent.action.VIEW_PERMISSION_USAGE -c android.intent.category.HEALTH_PERMISSIONS -p $P`
  is refused (permission `START_VIEW_PERMISSION_USAGE`).
- On Foulée's page in the Health Connect app, the privacy link opens `PrivacyActivity`. This answers the open
  question of ADR 0006 (exported alias starting a target with `exported="false"`). If it does not, open a `type:bug`.
- Access screen in the Missing state, light and dark, API 34 and, if an image exists, API 37: no text under the
  system bars. Screenshots.
- Grant, refuse, then remove access in the Health Connect settings while the app runs: same Missing state, no crash.

Not checked by these tests: a real phone, `READ_HEALTH_DATA_HISTORY` granted, other time zones.

## Anchor cleared when the app opens with every permission removed (#120)

Debug build installed, an anchor stored (grant `READ_EXERCISE`, open the app once). Then:

```sh
P=com.eno33.foulee
adb shell pm revoke $P android.permission.health.READ_EXERCISE   # and every other Foulee health permission
adb shell am force-stop $P   # a surviving process would resume the old home screen
adb shell am start -W -n $P/.MainActivity
# The anchor is cleared in a coroutine after the activity is resumed: wait for the Missing access screen
# (row "Exercise sessions", used by no other screen; English locale) before reading the file.
# The dump goes to the host, so no stale file on the device can match.
ok=
for i in $(seq 10); do
  adb exec-out uiautomator dump /dev/tty | grep -q "Exercise sessions" && ok=1 && break
  sleep 1
done
[ -n "$ok" ] || echo "Missing access screen not seen after 10 tries: do not report a code bug, check the screen"
adb shell run-as $P cat shared_prefs/history_anchor.xml          # must not contain anchor_epoch_ms
```

`am start -W` returns once the activity is launched, not once the anchor is cleared, hence the loop. A missing
file means the anchor is gone too, so `cat` failing with "No such file" also passes.

`pm revoke` of a health permission: the Android versions where it works are not verified (no AOSP or Android
developer source found). If it is refused, remove the access in the Health Connect settings and say so.

Not verified on an emulator or a phone: `am start -W`, `uiautomator dump /dev/tty` through `exec-out` and the
text match were not run on any image.

## Recents thumbnail hides health data (#216)

Debug build installed. Open the app so the home screen shows today's minutes and the streak, then open the recent
apps screen. The Foulée card must show no picture of the home screen. `MainActivityRecentsTest` pins the call
`setRecentsScreenshotEnabled(false)` on the JVM only.

Not verified on an emulator or a phone. Not verified: whether `adb shell dumpsys activity` shows the flag.
