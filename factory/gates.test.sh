#!/usr/bin/env bash
# Tests of the "gates.sh --pr" path: a red step must publish the failure status.
#   bash factory/gates.test.sh
# Throwaway environment: a bare origin, pull requests as refs/pull/N/head, a fake Gradle wrapper
# that fails on the requested task, a fake aapt2 and a fake gh that records the statuses.
set -uo pipefail

GATES="$(cd "$(dirname "$0")" && pwd)/gates.sh"
REPO_ROOT="$(git -C "$(dirname "$0")" rev-parse --show-toplevel)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
failures=0

mkdir -p "$TMP/bin"
cat >"$TMP/bin/gh" <<'EOF'
#!/usr/bin/env bash
# "gh api …/statuses/<sha> -f state=X" records the sha and X.
case "$1 $2" in
  "pr view") printf '%s\n' "${PR_TITLE:-docs: test}" "Body of the test PR." ;;
  api\ *)
    for arg in "$@"; do
      case "$arg" in
        */statuses/*) echo "${arg##*/}" >>"$GATES_TEST_DIR/status-shas" ;;
        state=*) echo "${arg#state=}" >>"$GATES_TEST_DIR/statuses" ;;
      esac
    done ;;
esac
EOF
printf '#!/usr/bin/env bash\ncat "$3"\n' >"$TMP/bin/aapt2"
chmod +x "$TMP/bin/gh" "$TMP/bin/aapt2"

git init -q --bare --initial-branch=main "$TMP/origin.git"
git -C "$REPO_ROOT" push -q "$TMP/origin.git" HEAD:refs/heads/main
git clone -q "$TMP/origin.git" "$TMP/wd"
g() { git -C "$TMP/wd" -c core.hooksPath=/dev/null -c commit.gpgsign=false \
  -c user.name=t -c user.email=t@example.invalid "$@"; }

# pr <n> <base>: commits the working tree on top of <base> and publishes it as PR <n>.
pr() { g add -A; g commit -q --allow-empty -m "docs: PR $1"; g push -q origin "HEAD:refs/pull/$1/head"; }

# main gets the fake wrapper. FAIL_TASK fails; the outputs follow COVERED and PERMISSION.
cat >"$TMP/wd/gradlew" <<'EOF'
#!/usr/bin/env bash
task="${*: -1}"
echo "$task" >>"$GATES_TEST_DIR/calls"
[ -z "${GH_TOKEN:-}${CLAUDE_CODE_OAUTH_TOKEN:-}" ] || { echo "a token reached the build" >&2; exit 1; }
[ "$task" = "${FAIL_TASK:-}" ] && { echo "fake gradle: $task failed" >&2; exit 1; }
[ "$task" = test ] && [ -n "${REQUIRE_FILE:-}" ] && [ ! -f "$REQUIRE_FILE" ] && exit 1
case "$task" in
  :domain:jacocoTestReport)
    mkdir -p domain/build/reports/jacoco/test
    printf 'GROUP,PACKAGE,CLASS,LINE_MISSED,LINE_COVERED\nd,p,A,%s,%s\n' "$((100 - ${COVERED:-95}))" "${COVERED:-95}" \
      >domain/build/reports/jacoco/test/jacocoTestReport.csv ;;
  :app:assembleRelease)
    mkdir -p app/build/outputs/apk/release
    printf "package: x\nuses-permission: name='%s'\n" "${PERMISSION:-android.permission.health.READ_EXERCISE}" \
      >app/build/outputs/apk/release/app-release-unsigned.apk ;;
esac
exit 0
EOF
chmod +x "$TMP/wd/gradlew"
g checkout -q -B base; g add -A; g commit -q -m "chore: fake build"; g push -q -f origin base:refs/heads/main
B="$(g rev-parse HEAD)"

g checkout -q -B pr1 "$B"; g rm -q gradlew; pr 1                               # removes the build
g checkout -q -B pr2 "$B"; pr 2                                              # nothing wrong
g checkout -q -B pr3 "$B"; printf '#!/usr/bin/env bash\nexit 0\n' >"$TMP/wd/factory/gates.sh"; pr 3   # weakens the gates
g checkout -q -B pr4 "$B"; echo ' ' >>"$TMP/wd/contract/streak.json"; pr 4     # touches a shared case
g checkout -q -B pr5 "$B"; mkdir -p "$TMP/wd/domain/src/main/kotlin"
echo 'import android.content.Context' >"$TMP/wd/domain/src/main/kotlin/Bad.kt"; pr 5   # breaks a rule
g checkout -q -B pr6 "$B"; sed -i '1s/.*/# title on the PR side/' "$TMP/wd/README.md"; pr 6   # conflicts with main
g checkout -q -B pr7 "$B"; g commit -q --allow-empty -m "docs: x" -m "Assisted-By: someone"; pr 7   # attribution
# main moves on.
g checkout -q base; sed -i '1s/.*/# title on the main side/' "$TMP/wd/README.md"; echo x >"$TMP/wd/marker-main"
g add -A; g commit -q -m "docs: main moves on"; g push -q origin base:refs/heads/main

# run <n>: runs "gates.sh --pr <n>"; the variables of the caller reach the fakes.
run() {
  : >"$TMP/calls"; : >"$TMP/statuses"; : >"$TMP/status-shas"
  (cd "$TMP/wd" && PATH="$TMP/bin:$PATH" GATES_TEST_DIR="$TMP" GH_TOKEN=fake CLAUDE_CODE_OAUTH_TOKEN=fake \
    bash "$GATES" --pr "$1" >"$TMP/out" 2>&1)
}
fail() { echo "FAIL $1"; failures=$((failures + 1)); sed 's/^/     | /' "$TMP/out" | tail -n 12; }
# expect <status> <label> [text of the output]
expect() {
  local got; got="$(tail -n 1 "$TMP/statuses")"
  if [ "$got" != "$1" ]; then fail "$2: status \"$got\", expected \"$1\""
  elif [ -n "${3:-}" ] && ! grep -qF -- "$3" "$TMP/out"; then fail "$2: \"$3\" missing from the output"
  else echo "ok   $2: $got"; fi
}

run 2; expect success "no red step"
[ "$(sort -u "$TMP/status-shas")" = "$(g rev-parse pr2)" ] && echo "ok   status published on the PR head" || fail "status on another commit"
for task in clean lint test :domain:jacocoTestReport :app:assembleRelease; do
  FAIL_TASK="$task" run 2; expect failure "task $task red"
  [ "$(tail -n 1 "$TMP/calls")" = "$task" ] || fail "a task ran after $task"
done
COVERED=89 run 2; expect failure "coverage below the minimum" "89.0 %"
COVERED=90 run 2; expect success "coverage at the minimum"
PERMISSION=android.permission.CAMERA run 2; expect failure "permission outside the list in the APK" "asks for android.permission.CAMERA"
REQUIRE_FILE=marker-main run 2; expect success "PR behind main: judged on the merge"
PR_TITLE="docs: x, assisted-by: y" run 2; expect failure "attribution in the title" "attribution found"
run 1; expect failure "no Gradle build" "gradlew missing"
run 3; expect failure "PR that weakens the gates" "protected files modified"
run 4; expect failure "PR that changes a shared case" "contract/streak.json"
run 5; expect failure "PR that breaks a rule" "the domain depends on Android"
run 6; expect failure "PR in conflict with main" "branch conflicts with main"
[ -s "$TMP/calls" ] && fail "PR in conflict: gradle ran" || echo "ok   PR in conflict: gradle did not run"
run 7; expect failure "attribution in a commit" "attribution found"

echo
if [ "$failures" -eq 0 ]; then echo "✓ gates.sh --pr: all tests pass"
else echo "✗ gates.sh --pr: $failures failure(s)"; exit 1; fi
