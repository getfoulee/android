#!/usr/bin/env bash
# Fails if the release APK asks for INTERNET, or for a permission missing from permissions.allow.
# Reads the APK, not the manifest of the sources: a library can add a permission on its own.
#   bash factory/check-permissions.sh [folder of the APK]   (tests: check-permissions.test.sh)
set -euo pipefail

APK_DIR="${1:-app/build/outputs/apk/release}"
ALLOW="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/permissions.allow"

mapfile -t apks < <(find "$APK_DIR" -name '*.apk' 2>/dev/null | sort)
if [ "${#apks[@]}" -eq 0 ]; then echo "no release APK in $APK_DIR"; exit 1; fi

aapt2="$(command -v aapt2 || find "${ANDROID_HOME:-/nonexistent}/build-tools" -name aapt2 2>/dev/null | sort -V | tail -n 1)"
if [ -z "$aapt2" ]; then echo "aapt2 missing: install the Android build tools"; exit 1; fi

failures=0
for apk in "${apks[@]}"; do
  dump="$("$aapt2" dump permissions "$apk")"
  if ! grep -q '^package: ' <<<"$dump"; then echo "$apk: unreadable aapt2 output"; exit 1; fi
  while read -r permission; do
    [ -n "$permission" ] || continue
    if [ "$permission" = android.permission.INTERNET ]; then
      echo "$apk asks for INTERNET: the data stays on the phone (VISION.md, principle 2)"
      failures=$((failures + 1))
    elif ! grep -qxF -- "$permission" "$ALLOW"; then
      echo "$apk asks for $permission, missing from factory/permissions.allow (board decision)"
      failures=$((failures + 1))
    fi
  done < <(sed -nE "s/^uses-permission[^:]*: name='([^']+)'.*/\1/p" <<<"$dump" | sort -u)
done

[ "$failures" -eq 0 ] || exit 1
echo "permissions: ${#apks[@]} APK checked"
