---
name: security-audit-run
description: Runs a full security audit of the app with the security-audit skill (Cloudflare) and opens issues for what it confirms. Use for "/security-audit-run", "full security audit", before a release, and at the end of each epic by the security-auditor agent.
argument-hint: "[quick|standard]"
---

# security-audit-run

Profile: `$ARGUMENTS`, `quick` if empty.

1. Load the `security-audit` skill in **full audit mode** with this profile. Target: this
   repository at the current `main` commit (clean tree; say so if it is not). Companion domains:
   `DESKTOP-MOBILE-AND-LOCAL-IPC.md` (mobile app, exported components),
   `SUPPLY-CHAIN-AND-RELEASE.md` (Gradle plugins, libraries, Docker image, pinned plugins).
2. Output folder outside the repository: `~/security-audit-skill/foulee-android/run-<N>` (the skill's default).
   Never an audit file in the repository.
3. Scope to give the auditors: an Android app that reads exercise sessions from Health Connect and
   shows a streak. No account, no server of ours. The network serves the weather and the map
   background only (`adapter/weather`, `adapter/map`). The sensitive asset is the health
   data and what can be deduced from it.
4. Nothing controlled by the target runs outside the sandbox the skill requires. No real
   health data during the audit: findings that need a phone stay `needs_validation`.
5. At the end, read `REPORT.md`. For each `confirmed` finding: a `type:bug` issue, severity in
   the title, Finding / To do sections, unless it already exists. `needs_validation` findings: a
   single summary issue. A finding exploitable against users: **no public issue**; open a private
   GitHub security advisory (`gh api repos/{owner}/{repo}/security-advisories -X POST ...`) and
   mention it in the weekly report.
6. Report: profile, the report's coverage statement, issues opened.
