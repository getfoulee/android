# Foulée for Android: vision

> Protected file. Only the board (the human owner) changes it.

## Mission

Give Android users the same app as on iPhone: move a little, every day, and see the streak grow.

## Who it is for

People who want to stay regular, not to train for a race. They record their activity with a watch,
another app or Foulée itself, and everything meets in Health Connect.

## Principles, in priority order

1. **The streak is right.** A wrong streak breaks the trust in the whole app. Same sessions, same
   streak as on iOS. When the app cannot know, it says so.
2. **The health data stays on the phone.** No account, no server of ours, no analytics, no crash
   reporting service. The network serves two things only: the weather and the background of the maps.
   No health figure, session, route or identifier ever goes in a request, and the weather gets a rounded
   position. Everything else works without a network.
3. **Few permissions, each one explained.** The app asks for what a screen needs, when it needs it,
   and still opens when the answer is no.
4. **It is the iPhone app, on Android.** Same screens, colours, illustrations, buttons and texts:
   `design/` is the target. Under the surface it behaves as an Android app: back gesture, dynamic type,
   TalkBack, dark theme.
5. **Small and finished.** One feature that works beats three that almost do. A block whose feature
   is not there yet is left out, never faked.

## Scope

The screens of `design/`, in the order of `docs/ROADMAP.md`:

1. The look, the home, the goal, the streak
2. Steps, distance and calories of the day
3. First launch and settings
4. Summary, statistics, detail of a session
5. Widgets and reminders
6. Hydration
7. Recording a session on the phone, with GPS and a map
8. Weather
9. Strength sessions, routines, gyms
10. Garmin

French and English everywhere.

## Out of scope

- Wear OS, Android 13 and older
- An account, a server of ours, a paid service or an API key that has to stay secret
- Features that only exist through Apple (WorkoutKit, Apple Watch)
- Redesigning a screen. A better idea goes to the iOS app first.

## How we know it works

- Every case in `contract/` passes on both platforms.
- Every screen is compared with its picture in `design/` before it is merged.
- The release build asks for no permission outside `factory/permissions.allow`, and only the weather
  and map adapters use the network. Gates check both.
- At least three people use it every day on their own phone before the first public release.
