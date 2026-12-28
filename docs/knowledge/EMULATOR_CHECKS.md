# Emulator checks of issue #51

Debug-only instrumented tests: `app/src/androidTest/.../EmulatorChecks.kt`. The debug manifest
(`app/src/debug`) adds `WRITE_EXERCISE` so the tests can seed sessions; the release manifest does not
(the `permissions` gate reads the release APK). Each test deletes the sessions it wrote.

Needs an Android 14 emulator with Health Connect (a Google Play image), and the debug build:

```sh
P=com.eno33.foulee
HC=android.permission.health
./gradlew :app:installDebug :app:installDebugAndroidTest
# Fresh grant, so the anchor is close to the platform grant time.
adb shell pm revoke $P $HC.READ_EXERCISE; adb shell pm revoke $P $HC.WRITE_EXERCISE
adb shell pm grant $P $HC.READ_EXERCISE;  adb shell pm grant $P $HC.WRITE_EXERCISE
adb shell am instrument -w -e class com.eno33.foulee.adapter.healthconnect.EmulatorChecks \
  -e notClass '*regrant*' com.eno33.foulee.test/androidx.test.runner.AndroidJUnitRunner
```

If `pm grant` refuses a health permission (not verified), grant through the screen of #50 and the
Health Connect settings instead. Say which was used.

Criteria 1 to 3: `sessionAcrossMidnightIsReturnedWhole`, `sessionStartingBeforeTheCutoffIsNotReturned`
(the observed start and returned starts are in logcat, tag `EmulatorChecks`),
`todayAndStreakCountOnlyWhatIsReadable`. Run the last one between 01:00 and 24:00 local time; it skips otherwise.

Criterion 4, regrant (run each step with `-e class ...EmulatorChecks#<name>`):

```sh
adb shell pm revoke $P $HC.READ_EXERCISE; adb shell pm revoke $P $HC.WRITE_EXERCISE
# step 1: the app sees no permission and drops the anchor
... -e class com.eno33.foulee.adapter.healthconnect.EmulatorChecks#regrantStep1WhileRevoked ...
SINCE=$(date +%s%3N)
adb shell pm grant $P $HC.READ_EXERCISE
# step 2: the new anchor is not before the grant
... -e class com.eno33.foulee.adapter.healthconnect.EmulatorChecks#regrantStep2AnchorIsNew -e since $SINCE ...
```

Not checked by these tests: a real phone, `READ_HEALTH_DATA_HISTORY` granted, other time zones.
