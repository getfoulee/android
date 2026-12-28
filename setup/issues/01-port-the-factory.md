title: Port the factory from Vigie
labels: type:chore,area:factory,prio:p0,board
---
## Why

The project needs its gates before its first line of app code.

## Acceptance criteria

- [ ] The orchestrator, hooks, labels and attribution rules of Vigie run here with their own tests green
- [ ] `factory/gates.sh --local` runs every gate that `docs/factory/FACTORY.md` lists and that has something to check
- [ ] The agent image builds with a JDK and the Android SDK
- [ ] A pull request that touches a protected file is refused
- [ ] A pull request that turns a shared case red is refused

## Notes

Board task: these files are protected. See `docs/factory/FACTORY.md`.
