# Foulée for Android: vision

> Protected file. Only the board (the human owner) changes it.

## Mission

Give Android users the same simple promise as on iPhone: move a little, every day, and see the
streak grow.

## Who it is for

People who want to stay regular, not to train for a race. They already record their activity with a
watch or another app, and Foulée reads it from Health Connect.

## Principles, in priority order

1. **The streak is right.** A wrong streak breaks the trust in the whole app. Same sessions, same
   streak as on iOS. When the app cannot know, it says so.
2. **The data stays on the phone.** No account, no server, no analytics. The manifest does not
   declare the `INTERNET` permission.
3. **Few permissions, each one explained.** The app asks for what a screen needs, when it needs it,
   and still opens when the answer is no.
4. **It feels like an Android app.** Native navigation, dynamic type, TalkBack, dark theme. It
   shares the rules and the tone of the iOS app, not its screens.
5. **Small and finished.** One feature that works beats three that almost do.

## Version 1

- Read exercise sessions from Health Connect
- A daily goal in minutes, on the days the user chose
- The current streak, the record, and today's minutes
- A summary of the week
- A home screen widget
- French and English

## Not in version 1

- Recording a session with GPS
- Wear OS and the Garmin companion app
- Strength sessions, routines, hydration, weather
- Android 13 and older

## Not a goal

- Matching every iOS feature. Android may be behind, and some features will never come.
- Any feature that needs a server.

## How we know it works

- Every case in `contract/` passes on both platforms.
- The release build requests no network permission. A gate checks it.
- At least three people use it every day on their own phone before the first public release.
