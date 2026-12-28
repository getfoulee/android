title: Compute today's minutes and the streak from real sessions
labels: type:story,area:app,prio:p0,status:backlog
---
## Why

This joins the adapter and the domain, and ends milestone M1.

## Acceptance criteria

- [ ] A use case returns today's minutes, the goal and the `Streak`
- [ ] It reads the history the phone allows and passes the first readable day to the domain
- [ ] A streak that reaches this day is "at least"
- [ ] A change of time zone or of day gives a fresh result
- [ ] On the emulator, sessions added with the Health Connect Toolbox give the expected streak (steps written in the pull request)

## Notes

See ADR 0003.
