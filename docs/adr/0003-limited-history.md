# ADR 0003: a streak limited by the history says "at least"

- Status: accepted (2026-12)

## Context

By default Health Connect only lets an app read the 30 days before its first permission was
granted. Reading further needs the separate `READ_HEALTH_DATA_HISTORY` permission, which the user can
refuse and which may not be available. The iOS app met the same limit with iOS 27.

## Decision

- The app works with 30 days and asks for the full history only when the streak reaches that limit.
- Such a streak is shown as "30+", and the record as the best of what can be read.
- `Streak.isAtLeast` carries this. No screen works it out on its own.

## Consequences

A new user with a long habit sees "30+" on the first day instead of a wrong exact number.
