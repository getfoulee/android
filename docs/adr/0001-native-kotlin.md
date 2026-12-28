# ADR 0001: a native Kotlin app, separate from the iOS one

- Status: accepted (2026-12)

## Context

The iOS app is native Swift and depends closely on HealthKit, widgets and the Apple Watch. The
pure rules (streak, minutes, goals) live in one framework, FouleeDomain, without any system import.

## Decision

- The Android app is written in Kotlin with Jetpack Compose, in its own repository.
- The pure rules are ported to `domain`, a Kotlin module without any Android import.
- Nothing is compiled for both platforms. What they share is data: the cases in `contract/`.
- `minSdk` is 34 (Android 14), where Health Connect is part of the system. Older versions need a
  separate Health Connect app and one more state to explain at first launch.
- The application id is `com.eno33.foulee`, the same as on iOS. It cannot change after the first
  release on Google Play.

## Rejected

- **Kotlin Multiplatform**: it would mean rewriting a working iOS domain for a small amount of code.
- **Flutter or React Native**: health data, widgets and background work would each need native code
  anyway.

## Consequences

A rule is written twice. The shared cases are what makes that safe, so a rule without a case is not
finished.
