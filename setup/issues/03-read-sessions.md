title: Read exercise sessions from Health Connect
labels: type:story,area:adapter,prio:p0,status:backlog
---
## Why

Everything the app shows starts from the recorded sessions.

## Acceptance criteria

- [ ] A port in the app layer returns the sessions of a range of days as domain `Session`s
- [ ] The adapter reads every page of `ExerciseSessionRecord`, whatever the sport
- [ ] Pause segments are removed from the active time
- [ ] A session begun before the range and ending inside it is included
- [ ] Unavailable, not allowed and failed reads are three distinct typed results, not exceptions
- [ ] Tests run against a fake client, without an emulator

## Notes

See ADR 0002. Check how each API behaves at the source before relying on it.
