#!/usr/bin/env bash
# The factory's objective gates: what replaces human review.
#   factory/gates.sh --local     checks the current working tree (agents before pushing, or the board)
#   factory/gates.sh --pr <N>    checks PR N in a worktree, publishes the factory/gates commit status
#   factory/gates.sh --checks    (internal) the --pr checks, in the current directory
#
# Board PRs (label `board`) never come through here: the factory ignores them and the board
# merges them itself. A PR that touches a protected file is therefore always rejected.
set -euo pipefail

ROOT="$(git rev-parse --show-toplevel)"
# Absolute path of this script, resolved before any cd: in --pr mode, the child process must be
# this gates.sh (the one from main), never the copy in the PR's worktree.
SELF="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/$(basename "${BASH_SOURCE[0]}")"
# Trusted tooling (this script's factory/ folder): its tests do not depend on the PR, whose
# worktree may predate an addition to factory/ on main.
FACTORY_DIR="$(dirname "$SELF")"
BASE_REF="${BASE_REF:-origin/main}"
COVERAGE_MIN="${COVERAGE_MIN:-90}"
PROTECTED="$FACTORY_DIR/protected.pattern"
PATTERNS="${GATES_PATTERNS:-$ROOT/factory/attribution.patterns}"

step() { printf '\n▶ %s\n' "$*"; }
has_base() { git rev-parse --verify --quiet "$BASE_REF" >/dev/null; }

check_integrity() {
  step "integrity (protected files)"
  has_base || { echo "no $BASE_REF: check skipped"; return 0; }
  local touched
  touched="$(git diff --name-only "$BASE_REF"...HEAD | grep -E -f "$PROTECTED" || true)"
  if [ -n "$touched" ]; then
    echo "protected files modified:"; echo "$touched"; return 1
  fi
}

# No AI attribution: only the board's account appears on GitHub.
check_attribution() {
  local extra="${1:-}"
  step "attribution"
  local text=""
  has_base && text="$(git log --format='%an <%ae>%n%cn <%ce>%n%B' "$BASE_REF"..HEAD)"
  text="$text"$'\n'"$extra"
  if grep -niE -f "$PATTERNS" <<<"$text"; then
    echo "AI attribution found (commits, PR title or description)"; return 1
  fi
}

# Line coverage of the domain, read from the JaCoCo report. The threshold lives here, not in a build
# file that a PR may change.
check_coverage() {
  local report=domain/build/reports/jacoco/test/jacocoTestReport.csv
  if [ ! -f "$report" ]; then echo "no JaCoCo CSV report: $report"; return 1; fi
  awk -F, -v min="$COVERAGE_MIN" '
    NR == 1 { for (i = 1; i <= NF; i++) column[$i] = i; next }
    { missed += $column["LINE_MISSED"]; covered += $column["LINE_COVERED"] }
    END {
      if (missed + covered == 0) { print "empty coverage report"; exit 1 }
      rate = 100 * covered / (missed + covered)
      printf "domain line coverage: %.1f %% (minimum %d %%)\n", rate, min
      exit rate < min
    }' "$report"
}

# The build output of an earlier run must never be mistaken for the result of this one.
gradle() { ./gradlew --no-daemon --console=plain "$@"; }

# --pr mode: merges the base into the PR's worktree to judge what the merge would produce.
# Local merge, never pushed; identity passed with -c, no hook, no signature, no config
# modified. Conflict: failure with an explicit message.
merge_base() {
  step "merge with $BASE_REF"
  if ! git -c user.name="factory gates" -c user.email=gates@localhost.invalid \
      -c core.hooksPath=/dev/null -c commit.gpgsign=false \
      merge --no-edit "$BASE_REF" >/dev/null 2>&1; then
    git merge --abort >/dev/null 2>&1 || true
    echo "branch conflicts with main: needs updating"
    return 1
  fi
  echo "local merge with $BASE_REF: $(git rev-parse --short HEAD) (never pushed)"
}

run_gates() {
  # Tooling tests: from FACTORY_DIR. The checks themselves read the current directory (the PR's
  # worktree in --pr mode).
  local t
  step "modes";         bash "$FACTORY_DIR/check-modes.sh"
  step "factory tests"
  for t in check-modes check-rules check-permissions hooks/guard \
      orchestrator orchestrator-notify orchestrator-stall; do
    bash "$FACTORY_DIR/$t.test.sh"
  done
  step "rules";         bash "$FACTORY_DIR/check-rules.sh"
  step "gradle build"
  if [ ! -x gradlew ]; then echo "gradlew missing or not executable: the project has no build"; return 1; fi
  gradle clean
  step "lints";         gradle lint
  step "tests";         gradle test
  step "coverage";      gradle :domain:jacocoTestReport
                        check_coverage
  step "release build"; gradle :app:assembleRelease
  step "permissions";   bash "$FACTORY_DIR/check-permissions.sh"
}

post_status() {
  local sha="$1" state="$2" desc="$3"
  gh api "repos/{owner}/{repo}/statuses/$sha" \
    -f state="$state" -f context=factory/gates -f description="$desc" >/dev/null
}

case "${1:-}" in
  --local)
    cd "$ROOT"
    if [ "${FACTORY_AGENT:-0}" = "1" ]; then check_integrity; fi
    check_attribution
    run_gates
    echo; echo "✓ gates green"
    ;;
  --checks)
    # Child process started by --pr: here, set -e applies to every step. Inside an if
    # condition, bash ignores set -e (even in a subshell): a red step would go unnoticed.
    # Integrity and attribution on the PR head; gates on its merge with the base.
    check_integrity
    check_attribution "${GATES_PR_TEXT:-}"
    merge_base
    run_gates
    ;;
  --pr)
    pr="${2:?PR number required}"
    cd "$ROOT"
    wt="$(mktemp -d)/pr-$pr"
    # The PR head goes to refs/factory-gates/, not to a branch: a worktree left behind by a run
    # killed before its EXIT trap (container restart, PR #337) would hold that branch and make
    # git refuse every later fetch into it. A detached worktree holds no ref.
    git fetch --quiet origin "+pull/$pr/head:refs/factory-gates/pr-$pr"
    git fetch --quiet origin "${BASE_REF#origin/}"  # up-to-date base for the --checks merge
    git worktree prune  # registrations whose folder is gone
    git worktree add --quiet --detach "$wt" "refs/factory-gates/pr-$pr"
    trap 'git -C "$ROOT" worktree remove --force "$wt"' EXIT
    cd "$wt"
    sha="$(git rev-parse HEAD)"
    pr_text="$(gh pr view "$pr" --json title,body --jq '.title + "\n" + .body')"
    post_status "$sha" pending "gates running"
    # The checks run the PR's build scripts: they get neither the GitHub token nor the agents' one.
    if env -u GH_TOKEN -u GITHUB_TOKEN -u CLAUDE_CODE_OAUTH_TOKEN \
        GATES_PR_TEXT="$pr_text" GATES_PATTERNS="$PATTERNS" bash "$SELF" --checks; then
      post_status "$sha" success "all gates are green"
      echo "✓ gates green on $sha"
    else
      post_status "$sha" failure "at least one gate is red"
      exit 1
    fi
    ;;
  *)
    echo "usage: $0 --local | --pr <N>" >&2; exit 2 ;;
esac
