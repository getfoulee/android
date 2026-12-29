#!/usr/bin/env bash
# Rules of docs/engineering/KOTLIN_STRICT.md that a search can check, on the current directory.
#   bash factory/check-rules.sh      (tests: bash factory/check-rules.test.sh)
set -euo pipefail

failures=0

# refuse <rule> <extended regex> <file>...   Comment lines are ignored.
refuse() {
  local rule="$1" regex="$2" found; shift 2
  [ "$#" -gt 0 ] || return 0
  found="$(grep -nHE -- "$regex" "$@" | grep -vE '^[^:]+:[0-9]+:[[:space:]]*(//|/?\*)' || true)"
  [ -n "$found" ] || return 0
  echo "$rule:"; sed 's/^/  /' <<<"$found"
  failures=$((failures + 1))
}

mapfile -t production < <(git ls-files -- '*.kt' | grep -vE '(^|/)src/(test|androidTest)/' || true)
mapfile -t domain < <(printf '%s\n' "${production[@]}" | grep -E '^domain/' || true)
mapfile -t outside_adapters < <(printf '%s\n' "${production[@]}" | grep -E '\.kt$' | grep -vE '/adapter/' || true)
mapfile -t network_adapters < <(printf '%s\n' "${production[@]}" | grep -E '/adapter/(weather|map)/' || true)
mapfile -t outside_network < <(printf '%s\n' "${production[@]}" | grep -E '\.kt$' | grep -vE '/adapter/(weather|map)/' || true)
mapfile -t domain_build < <(git ls-files -- 'domain/build.gradle.kts')
mapfile -t builds < <(git ls-files -- '*.gradle.kts' 'gradle/libs.versions.toml')
mapfile -t baselines < <(git ls-files -- '*lint-baseline.xml')

refuse "the domain depends on Android" '^import (android|androidx|com\.google\.android)\.' "${domain[@]}"
refuse "the domain build uses Android" 'com\.android\.|libs\.plugins\.android' "${domain_build[@]}"
refuse "not-null assertion" '[])[:alnum:]_]!!' "${production[@]}"
refuse "suppressed warning" '@(file:)?(Suppress|SuppressLint|SuppressWarnings)\b' "${production[@]}"
refuse "unfinished code" '\bTODO\(' "${production[@]}"
refuse "exception caught outside an adapter" '\bcatch[[:space:]]*\(|\brunCatching\b' "${outside_adapters[@]}"
refuse "network used outside adapter/weather and adapter/map" \
  '\bjava\.net\.(URL\b|URLConnection|HttpURLConnection|Socket|ServerSocket|DatagramSocket|http\b)|\bjavax\.net\.|\bokhttp3\b|\bretrofit2\b|\bio\.ktor\b|\bandroid\.webkit\b|\bandroid\.net\.http\b|\borg\.maplibre\b|\borg\.osmdroid\b|\bcom\.google\.android\.gms\b' \
  "${outside_network[@]}"
refuse "health data in an adapter that uses the network" 'androidx\.health\b|android\.health\b|\.adapter\.healthconnect\b' "${network_adapters[@]}"
refuse "global scope" '\bGlobalScope\b' "${production[@]}"
refuse "pre-release version" '"[0-9][^"]*-(alpha|beta|rc|RC|Beta|dev|SNAPSHOT)[^"]*"' "${builds[@]}"

if [ "${#baselines[@]}" -gt 0 ]; then
  echo "lint baseline: fix the findings instead of hiding them"; printf '  %s\n' "${baselines[@]}"
  failures=$((failures + 1))
fi

if [ "$failures" -gt 0 ]; then echo "$failures rule(s) broken"; exit 1; fi
echo "rules: ${#production[@]} production file(s) checked"
