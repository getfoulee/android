---
name: check-versions
description: Checks at the source, now, the latest stable versions of Kotlin, Gradle, the Android Gradle Plugin, libraries, Docker images, pinned plugins and CLIs, then updates what is allowed and opens issues for the rest. Use for "/check-versions", "are we up to date", before adding or pinning anything, before any claim about a version or an API.
---

# check-versions

A version is **never** written from memory. A conclusion is **never** drawn without proof:
each line of the report cites the command that establishes it. Whatever could not be verified is
written "not verified", never guessed.

## Sources, queried now

| What | Command |
|---|---|
| AndroidX, Compose, Android Gradle Plugin | `curl -fsSL https://dl.google.com/dl/android/maven2/<group with slashes>/<artifact>/maven-metadata.xml` |
| Kotlin, kotlinx, JUnit | `curl -fsSL https://repo1.maven.org/maven2/<group with slashes>/<artifact>/maven-metadata.xml` |
| Gradle and its checksum | `curl -fsSL https://services.gradle.org/versions/current \| jq '{version, buildTime, checksumUrl}'` |
| Release date, breaking changes | The official release notes of the project |
| What is really resolved | `./gradlew :<module>:dependencies --configuration <name>` |
| An API | The `-sources.jar` of the declared version, or its official reference |
| Docker image | `curl -fsSL https://hub.docker.com/v2/repositories/library/<image>/tags/<tag> \| jq -r .last_updated` |
| Plugin / skill (`factory/plugins.lock`) | `gh api repos/<o>/<r>/releases --jq '[.[] \| select(.prerelease==false and .draft==false)][0:3][] \| "\(.tag_name) \(.published_at)"'`, then the commit of the tag |
| A CLI option | `<cli> --help` of the installed version |

`<latest>` in `maven-metadata.xml` can be a pre-release: read the whole list.

## Rules

1. **7-day delay**: a release less than 7 days old is noted, not adopted, except for a security
   fix (a cited GHSA or CVE).
2. **No pre-release.** The gates refuse one.
3. **Kotlin, Gradle and the Android Gradle Plugin move together**: check their compatibility tables
   before raising one of them.
4. **Major bump**: read the migration guide first; it is a separate story (`type:chore`).
5. **Protected files** (`factory/plugins.lock`, `docker/`): the agent does not modify them; it opens an
   `area:factory` issue with the exact line to change, the source and the verification date.

## Steps

1. List what is pinned: `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`,
   `docker/agent.Dockerfile`, `factory/plugins.lock`.
2. Query each source above.
3. Apply what is allowed in a story; open an issue for each protected or major item.
4. Add a dated entry to `docs/knowledge/LOG.md`.
5. Report: **changed**, **held back (and why)**, **not verified**.
