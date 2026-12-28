#!/usr/bin/env bash
# Tests of factory/check-rules.sh, on throwaway Git repositories.
#   bash factory/check-rules.test.sh
set -uo pipefail

CHECK="$(cd "$(dirname "$0")" && pwd)/check-rules.sh"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
failures=0

# expect <code> <label> <path> <content>
expect() {
  local want="$1" label="$2" path="$3" rc=0
  rm -rf "$TMP/r"; git init -q "$TMP/r"; mkdir -p "$TMP/r/$(dirname "$path")"
  printf '%s\n' "$4" >"$TMP/r/$path"
  git -C "$TMP/r" add -A
  (cd "$TMP/r" && bash "$CHECK" >"$TMP/out" 2>&1) || rc=$?
  if [ "$rc" = "$want" ]; then echo "ok   $label"
  else echo "FAIL $label (code $rc, expected $want)"; sed 's/^/     | /' "$TMP/out"; failures=$((failures + 1)); fi
}

D=domain/src/main/kotlin/A.kt
U=app/src/main/kotlin/com/eno33/foulee/ui/A.kt
H=app/src/main/kotlin/com/eno33/foulee/adapter/health/A.kt

expect 0 "repository without Kotlin" README.md "x"
expect 0 "plain domain file" "$D" "import java.time.LocalDate"
expect 1 "Android import in the domain" "$D" "import android.content.Context"
expect 1 "AndroidX import in the domain" "$D" "import androidx.compose.runtime.State"
expect 0 "Android import in the app" "$U" "import android.content.Context"
expect 1 "Android plugin in the domain build" domain/build.gradle.kts 'plugins { alias(libs.plugins.android.library) }'
expect 1 "not-null assertion" "$U" 'val a = b!!'
expect 0 "double negation is not an assertion" "$U" 'val a = !!b'
expect 1 "suppressed warning" "$U" '@Suppress("UNUSED") val a = 1'
expect 1 "warning suppressed for a file" "$U" '@file:Suppress("UNUSED")'
expect 1 "unfinished code" "$D" 'fun a(): Int = TODO("later")'
expect 1 "catch in a screen" "$U" 'try { a() } catch (e: Exception) { }'
expect 1 "runCatching in the domain" "$D" 'val a = runCatching { b() }'
expect 0 "catch in an adapter" "$H" 'try { a() } catch (e: SecurityException) { NotAllowed }'
expect 0 "catch in a test" domain/src/test/kotlin/A.kt 'try { a() } catch (e: Exception) { }'
expect 0 "forbidden word in a comment" "$D" '// no catch (e: Exception) here, no TODO( either'
expect 1 "global scope" "$H" 'GlobalScope.launch { }'
expect 1 "pre-release library" gradle/libs.versions.toml 'health = "1.2.0-alpha06"'
expect 0 "stable library" gradle/libs.versions.toml 'health = "1.1.0"'
expect 1 "lint baseline" app/lint-baseline.xml '<issues/>'

echo
if [ "$failures" -eq 0 ]; then echo "✓ check-rules.sh: all tests pass"
else echo "✗ check-rules.sh: $failures failure(s)"; exit 1; fi
