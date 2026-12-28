# Setting up the factory

The factory comes from [Vigie](https://github.com/EnO33/vigie/blob/main/docs/factory/FACTORY.md).
Its orchestrator only talks to GitHub and calls `factory/gates.sh`, so it does not depend on the
language of the project. What needs work is the part around it.

## What carries over

| From Vigie | Work needed |
|---|---|
| `factory/orchestrator.sh` and its tests | Change the name in the header, the notification title and the test repository |
| `factory/bin/setup-labels.sh` | Change the `area:*` labels |
| `factory/attribution.patterns`, `.githooks/` | None |
| `factory/hooks/guard.sh` | Change the list of protected files |
| `factory/hooks/session-context.sh` | Print the Gradle and Kotlin versions |
| `factory/gates.sh` and its tests | Replace the Rust steps, see below |
| `docker/`, `docker-compose.yml` | JDK and Android SDK instead of the Rust toolchain |
| Agent roles and skills | Replace the Rust rules with the Kotlin ones |

## Gates

| Gate | Blocks when |
|---|---|
| Format and lint | ktlint or Android Lint reports anything |
| Domain tests | A test or a shared case fails |
| App tests | A test fails |
| Architecture | `domain` imports anything from Android |
| Privacy | The merged release manifest declares `INTERNET` |
| Contract | An expected value of an existing case changed without the board |
| Coverage | `domain` is under 90 % |
| Release build | The release variant does not build |
| Integrity and attribution | Same as Vigie |

Two gates stay outside the container at first: emulator tests, which need hardware virtualisation,
and mutation testing, whose support for Kotlin is still to be checked.

## Protected files

`VISION.md`, `docs/factory/`, `contract/`, `factory/`, `docker/`, `.github/`, `.githooks/`, the
plugin versions of the version catalog, and the lint configuration. New cases go in `contract/` through a
board pull request.

## Keeping the cost down

- `WIP_LIMIT=1`, and stop the container when the board is away.
- The repository is public, so standard GitHub runners are free.
- Start with stories of the `domain` and `app` modules. Emulator runs are the slow part.

## Versions to start from

Read in release notes and in recent upgrade pull requests on 2026-12-28, not built here. Check them again at the
source when the build is created.

| Tool | Version |
|---|---|
| Kotlin | 2.5.0 |
| Android Gradle Plugin | 9.5.3 |
| Gradle | 9.9.4 |
| Compose BOM | 2026.12.00, which needs `compileSdk` 37.1 or later |
| Health Connect client | 1.1.0 |
