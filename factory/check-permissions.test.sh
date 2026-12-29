#!/usr/bin/env bash
# Tests of factory/check-permissions.sh with a fake aapt2 that prints the "APK" as is.
#   bash factory/check-permissions.test.sh
set -uo pipefail

CHECK="$(cd "$(dirname "$0")" && pwd)/check-permissions.sh"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
failures=0
mkdir -p "$TMP/bin"
printf '#!/usr/bin/env bash\ncat "$3"\n' >"$TMP/bin/aapt2"; chmod +x "$TMP/bin/aapt2"

# expect <code> <label> [permission line]...
expect() {
  local want="$1" label="$2" rc=0; shift 2
  rm -rf "$TMP/apk"; mkdir "$TMP/apk"
  printf '%s\n' "package: com.eno33.foulee" "$@" >"$TMP/apk/app-release.apk"
  PATH="$TMP/bin:$PATH" bash "$CHECK" "$TMP/apk" >"$TMP/out" 2>&1 || rc=$?
  if [ "$rc" = "$want" ]; then echo "ok   $label"
  else echo "FAIL $label (code $rc, expected $want)"; sed 's/^/     | /' "$TMP/out"; failures=$((failures + 1)); fi
}

expect 0 "no permission"
expect 0 "allowed permission" "uses-permission: name='android.permission.health.READ_EXERCISE'"
expect 0 "INTERNET, for the weather and the maps" "uses-permission: name='android.permission.INTERNET'"
expect 1 "permission outside the list" "uses-permission: name='android.permission.CAMERA'"
expect 1 "permission outside the list after an allowed one" "uses-permission: name='android.permission.health.READ_EXERCISE'" \
  "uses-permission: name='android.permission.CAMERA'"
expect 1 "advertising identifier" "uses-permission: name='com.google.android.gms.permission.AD_ID'"
expect 1 "permission limited to some versions" "uses-permission-sdk-23: name='android.permission.CAMERA' maxSdkVersion='34'"
expect 0 "permission declared, not asked for" "permission: com.eno33.foulee.OWN"

rc=0; rm -rf "$TMP/apk"; PATH="$TMP/bin:$PATH" bash "$CHECK" "$TMP/apk" >/dev/null 2>&1 || rc=$?
if [ "$rc" = 1 ]; then echo "ok   no APK: refused"; else echo "FAIL no APK (code $rc)"; failures=$((failures + 1)); fi
mkdir "$TMP/apk"; echo garbage >"$TMP/apk/a.apk"; rc=0
PATH="$TMP/bin:$PATH" bash "$CHECK" "$TMP/apk" >/dev/null 2>&1 || rc=$?
if [ "$rc" = 1 ]; then echo "ok   unreadable APK: refused"; else echo "FAIL unreadable APK (code $rc)"; failures=$((failures + 1)); fi

echo
if [ "$failures" -eq 0 ]; then echo "✓ check-permissions.sh: all tests pass"
else echo "✗ check-permissions.sh: $failures failure(s)"; exit 1; fi
