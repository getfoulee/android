# Freshness: do not code with outdated knowledge

> Protected file.

Models have a cutoff date. **Their memory is never a source of truth** for a version or an API.

## Sources, in order

1. The sources of the declared version (`-sources.jar`)
2. Its official reference and release notes
3. The Maven metadata, for the list of versions
4. Memory, only for stable language concepts

## Rules

| Rule | Mechanism |
|---|---|
| Latest stable release, at least 7 days old, except for a security fix | Skill `check-versions`, Dependabot cooldown |
| Never a pre-release | `factory/check-rules.sh` |
| One place for versions | `gradle/libs.versions.toml` |
| Weekly watch | Agent `tech-watch`, `docs/knowledge/LOG.md` |

Health Connect behaviour depends on the phone's version: check the availability of a feature in the
code, not only in the documentation.

A hint is not proof. Whatever could not be verified is written "not verified".
