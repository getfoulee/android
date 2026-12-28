title: Create the Gradle build with the domain and app modules
labels: type:chore,area:app,prio:p0,status:ready
---
## Why

`domain/` has sources and tests but no build. The app module does not exist yet.

## Acceptance criteria

- [ ] `:domain` is a pure Kotlin module and its existing tests pass through Gradle, with `contract/` as input
- [ ] `:app` starts on an Android 14 emulator and shows an empty screen with the app name
- [ ] Application id `com.eno33.foulee`, `minSdk` 34
- [ ] Versions live in one catalog, each checked at its source on the day of the change
- [ ] The merged manifest does not declare `INTERNET`

## Notes

See ADR 0001. `kotlinx-serialization-json` and JUnit are test dependencies only.
