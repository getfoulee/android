title: Check the streak rules against the cases shared with Android
labels:
---
## Why

The Android app follows the same rules for the streak and the active minutes. They are written as
data in the `contract/` folder of `getfoulee/android`. iOS should read the same cases, so that a rule
cannot change on one side only.

## Acceptance criteria

- [ ] `FouleeDomainTests` runs every case of `streak.json` and `active-minutes.json`
- [ ] The files are copied at a known commit of the Android repository, named in the test
- [ ] A case that fails is discussed on the Android repository before either app changes

## Notes

The expected values of the `ios:` cases come from the existing Swift tests. The `android` cases have
never run on iOS.
