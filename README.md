# Foulée for Android

> Move a little, every day.

The Android version of [Foulée](https://github.com/getfoulee/foulee), the app that helps you keep a
daily activity streak, whatever the sport. It reads your sessions from Health Connect, counts the
minutes of each day against your goal, and shows how many days in a row you have held.

No account, no server, no tracking. The health data stays on the phone.

## Status

In development. There is no release to install yet. The target is the iPhone app, screen by screen
([`design/`](design/README.md)); the order is in the [roadmap](docs/ROADMAP.md).

| Milestone | State |
|---|---|
| M0: Foundation | done |
| M1: Truth: sessions, minutes, streak | done |
| M2: The look | done |
| M3: The day: steps, distance, calories | done |
| M4: First launch and settings | done |
| M5: Looking back: summary, statistics, detail | planned |
| M6: At a glance: widgets, reminders | planned |
| M7: Hydration | planned |
| M8: Recording a session, GPS and map | planned |
| M9: Weather | planned |
| M10: Strength, routines, gyms | planned |
| M11: Garmin | planned |

## What the app does today

- On a fresh install, goes through a welcome, a choice of favourite sports, the goal and the access to
  Health Connect, then opens the home. It resumes at the same step after a back gesture or a kill, and
  shows these steps again only after a reset (`FirstLaunchFlow.kt:46-54`, `FirstLaunch.kt:35-60`).
- Asks for access to the exercise sessions and the steps of Health Connect, and says why. It also handles Health
  Connect missing or out of date, and a failed check, with a way to try again.
- Shows the active minutes of the day against the goal, with a "goal reached" and a "rest day" state.
- Shows the steps of the day against a steps goal, on a second track of the hero, and the distance on
  foot and the calories below it. A figure Health Connect refuses shows as unknown, never as 0, with
  a way to open the Health Connect settings.
- Shows the streak of days in a row, and a week strip of the days kept.
- Shows the last outing or session: its sport, its length and when it happened.
- Lets you choose the daily minutes, the daily steps and the active days. A day left unchecked never breaks the streak.
- Opens a settings screen from the gear button of the home (`HomeTop.kt:67`, `SettingsScreen.kt`), with
  four pages: goals, display (light, dark or system theme), permissions (opens Health Connect) and
  about (version, long press to copy it, links to the privacy policy, the support page and the source
  code, which open in the browser).
- Resets every setting of Foulée from the about page, after a confirmation, and shows the first launch
  again. No Health Connect data is touched (`AboutPage.kt:188`, `ResetFoulee.kt:23-30`).
- Says "at least" when Health Connect hides older days, and, where Health Connect allows it, can ask for the full history.
- Follows midnight and time zone changes while it is open.
- Works in French and English, in light and dark theme.

## How it stays in step with iOS

Both apps must give the same streak for the same sessions. The rules are written once as data, in
[`contract/`](contract/README.md): cases taken from the iOS tests and from Android edge cases.
A rule changes there first, then in each app.

## Layout

```
app/        Android app: screens (Jetpack Compose), use cases, adapters, pictures of the screens
domain/     pure Kotlin: goals, streak, active minutes, week, last outing, day figures, favourite sports, what is new. No Android import.
contract/   cases shared by the iOS and Android apps
design/     the target of every screen, taken from the iOS app
docs/       roadmap, decisions, engineering rules, factory, knowledge
factory/    orchestrator and gates
docker/     image the factory agents run in
setup/      scripts and texts that created the first labels and issues
```

## Documents

| Document | Content |
|---|---|
| [VISION.md](VISION.md) | What the app is, and what it will never do |
| [docs/ROADMAP.md](docs/ROADMAP.md) | Milestones |
| [docs/adr/](docs/adr/) | Architecture decisions |
| [docs/factory/FACTORY.md](docs/factory/FACTORY.md) | How the project is built, and how to start the factory |

## License

[MIT](LICENSE)
