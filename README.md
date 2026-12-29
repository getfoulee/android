# Foulée for Android

> Move a little, every day.

The Android version of [Foulée](https://github.com/getfoulee/foulee), the app that helps you keep a
daily activity streak, whatever the sport. It reads your sessions from Health Connect, counts the
minutes of each day against your goal, and shows how many days in a row you have held.

No account, no server, no tracking. The health data stays on the phone.

## Status

Early development. There is no app to install yet. What exists today:

| Part | State |
|---|---|
| Streak and active minutes rules, in Kotlin | done, checked against the shared cases |
| Shared cases with the iOS app (`contract/`) | done on Android, to be wired on iOS |
| Gradle build, Health Connect, screens, widget | planned, see [docs/ROADMAP.md](docs/ROADMAP.md) |

## How it stays in step with iOS

Both apps must give the same streak for the same sessions. The rules are written once as data, in
[`contract/`](contract/README.md): 30 cases taken from the iOS tests and from Android edge cases.
A rule changes there first, then in each app.

## Layout

```
contract/   cases shared by the iOS and Android apps
design/     the target of every screen, taken from the iOS app
domain/     pure Kotlin: goals, streak, active minutes. No Android import.
docs/       roadmap, decisions, engineering rules, factory
factory/    orchestrator and gates
```

The `app` module (Jetpack Compose, Health Connect, widget) arrives with the first issue.

## Documents

| Document | Content |
|---|---|
| [VISION.md](VISION.md) | What the app is, and what it will never do |
| [docs/ROADMAP.md](docs/ROADMAP.md) | Milestones |
| [docs/adr/](docs/adr/) | Architecture decisions |
| [docs/factory/FACTORY.md](docs/factory/FACTORY.md) | How the project is built, and how to start the factory |

## License

[MIT](LICENSE)
