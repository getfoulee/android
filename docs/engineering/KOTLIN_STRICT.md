# Strict Kotlin

> Protected file. A rule that no machine checks is marked "review".

## Rules

| Forbidden | Instead | Checked by |
|---|---|---|
| `!!` | `?:`, `requireNotNull` in tests only, a type that cannot be null | `factory/check-rules.sh` |
| `catch`, `runCatching` outside an adapter | A sealed result, handled by a `when` without `else` | `factory/check-rules.sh` |
| An exception as an expected outcome | One case of a sealed type per outcome | review |
| `@Suppress`, a lint baseline | Fix the cause | `factory/check-rules.sh` |
| `TODO()`, `GlobalScope` | Finish the story, a scope given by the caller | `factory/check-rules.sh` |
| `android` or `androidx` in `domain` | A port in `app`, implemented by an adapter | `factory/check-rules.sh` |
| A pre-release version | The latest stable one, at least 7 days old | `factory/check-rules.sh` |
| The network outside `adapter/weather` and `adapter/map`, or Health Connect inside them | A port, joined in the application class | `factory/check-rules.sh` |
| A colour, a text size or a radius written in a screen | The theme, from `design/TOKENS.md` | review |
| A compiler or lint warning | Fix it | The build, see below |
| `else` on a sealed type or an enum | Every case, so a new one breaks the build | review |
| A bare `Int` or `String` for a domain idea | A `value class`, when two of them could be mixed up | review |
| A dependency for a few lines of code | Our own code | review |

Coroutines: a `catch` in an adapter never swallows `CancellationException`.

## Layers

```
domain/                pure Kotlin: goals, streak, minutes. No Android, no clock, no coroutine.
app/…/foulee/usecase   use cases and the ports they need (interfaces)
app/…/foulee/adapter   ports implemented with Health Connect, storage, background work
app/…/foulee/ui        screens and widget: a state in, events out
```

`usecase` knows `domain`. `adapter` and `ui` know `usecase` and `domain`, never each other. The
application class joins them by hand: no dependency injection library.

## What the build must provide

The gates call these tasks and read these files. The build of issue #2 has to match them.

| Gate | Needs |
|---|---|
| `./gradlew lint` | Android Lint with `warningsAsErrors`, and `allWarningsAsErrors` for Kotlin in every module |
| `./gradlew test` | The unit tests of both modules, `contract/` declared as an input of the domain tests |
| `./gradlew :domain:jacocoTestReport` | The CSV report at `domain/build/reports/jacoco/test/jacocoTestReport.csv` |
| `./gradlew :app:assembleRelease` | An unsigned release APK in `app/build/outputs/apk/release` |

The agents' image has no Gradle: to create the wrapper, download the distribution from
services.gradle.org, check its published checksum, then run its `wrapper` task. `gradlew` is executable
in the index. JaCoCo comes with Gradle, so it adds no plugin.

## Tests

- Ports are tested with fakes written by hand, never with a mocking library.
- The clock and the time zone are parameters.
- Line coverage of `domain` stays at 90 % or more.
