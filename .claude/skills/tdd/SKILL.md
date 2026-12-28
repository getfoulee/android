---
name: tdd
description: Red-green-refactor loop for Foulée in Kotlin, failing test first, minimal code, refactor while green, innermost layer first (domain, use cases, adapters, screens). Use for any new behaviour or bug fix, "/tdd", "in TDD".
argument-hint: "<behaviour to add or bug to fix>"
---

# tdd

Behaviour: `$ARGUMENTS`.

## 0. Pick the layer (innermost first)

1. `domain`: pure types and functions. Simple tests, no fakes. A rule shared with iOS is a case of
   `contract/`, which only the board changes: ask for it in an `area:factory` issue.
2. `app/…/usecase`: use cases with **fakes** of the ports written in the test sources. Never a
   mocking library.
3. `app/…/adapter`: against a fake of the platform client. No real Health Connect in unit tests.
4. `app/…/ui`: the state of a screen is a plain value, tested without a device. The drawing stays
   thin.

## 1. Red

- A test for the next smallest behaviour, named after it:
  `` fun `a rest day today keeps the streak`() ``.
- Run only that one: `./gradlew :<module>:test --tests '*<name>*'`. It must fail **on the
  assertion**, not on a compilation error. Bug: the first test reproduces the bug.

## 2. Green

- The least code that passes. No option or abstraction "for later".
- Always within the rules of `docs/engineering/KOTLIN_STRICT.md`.

## 3. Refactor

- Only while green: duplication, names, function > ~40 lines, file > ~300 lines.
- `./gradlew lint` green.

## 4. Widen, then finish

- Next cases: no session, a session across midnight, a change of time zone, the night the clocks
  change, access refused, access removed while the app is open, history cut at 30 days.
- Done: `factory/gates.sh --local` green.

## Rules

- No production code without a test that required it. Never weaken or delete a test to pass.
- No network, no real clock (the clock is a parameter), no `sleep`, no order dependency.
- No `git stash`: commit work in progress on the branch (the PR is squashed).
- Test names, comments and messages in English.
