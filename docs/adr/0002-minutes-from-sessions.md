# ADR 0002: active minutes come from recorded sessions

- Status: accepted (2026-12)

## Context

On iOS a day is worth the larger of two figures: Apple's exercise minutes, and the time covered by
recorded workouts. Health Connect has no equivalent of the first one. The closest type,
`ActivityIntensityRecord`, sits behind a feature flag, so not every phone offers it.

## Decision

- A day's minutes are the time covered by its `ExerciseSessionRecord`s, all sports included.
- Overlapping sessions count once: a watch and an app often write the same walk.
- A session is cut at midnight in the phone's time zone.
- `ActivityIntensityRecord` is left out of version 1. If it is added, it joins as the larger of the
  two figures, never as a sum.

## Consequences

- A brisk walk that no app recorded counts on an iPhone with an Apple Watch, and does not count on
  Android. The app must say plainly that it counts recorded sessions.
- The same person can see different totals on the two platforms, but never for the same sessions.
