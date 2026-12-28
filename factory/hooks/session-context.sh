#!/usr/bin/env bash
# SessionStart hook: injects the reality of the moment into the agent's context
# (date, toolchain, declared versions) to counter its cutoff date.
set -uo pipefail
echo "## Factual context (injected at startup, takes precedence over your memory)"
echo "- Today's date: $(date +%F)"
echo "- $(java -version 2>&1 | grep -m1 version || echo 'java missing')"
echo "- Gradle wrapper: $(sed -n 's/^distributionUrl=.*gradle-\(.*\)-bin\.zip$/\1/p' gradle/wrapper/gradle-wrapper.properties 2>/dev/null || true)"
echo "- Declared versions (gradle/libs.versions.toml):"
sed -n '/^\[versions\]/,/^\[/p' gradle/libs.versions.toml 2>/dev/null | grep '=' | sed 's/^/  - /'
echo "- Your knowledge of APIs may be outdated: check at the source (docs/engineering/FRESHNESS.md)."
