#!/usr/bin/env bash
# Creates the labels and the first issues. Run once, with your own gh, after the first push.
#   setup/create-issues.sh owner/repo            shows what would be created
#   setup/create-issues.sh owner/repo --create   creates it
# An issue whose title already exists is skipped, so a second run is safe.
set -euo pipefail

repo="${1:?usage: $0 owner/repo [--create]}"
mode="${2:-}"
issues="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/issues"

label() {
  if [ "$mode" != --create ]; then echo "label  $1"; return; fi
  gh label create "$1" --repo "$repo" --color "$2" --description "$3" --force >/dev/null
}

label type:epic                5319e7 "Product epic"
label type:story               1d76db "Story ready to code"
label type:bug                 d73a4a "Defect"
label type:chore               c5def5 "Maintenance, dependencies, tooling"
label type:report              fbca04 "Weekly report to the board"
label status:backlog           ededed "Not ready yet"
label status:ready             0e8a16 "Ready to be picked up"
label status:in-progress       1d76db "In progress"
label status:in-review         5319e7 "Pull request under review"
label status:changes-requested d93f0b "Back to the developer"
label status:blocked           b60205 "Blocked: architect arbitration"
label review:approved          0e8a16 "Quality review OK"
label security:approved        0e8a16 "Security audit OK"
label prio:p0                  b60205 "Critical"
label prio:p1                  d93f0b "Important"
label prio:p2                  fbca04 "Normal"
label area:domain              bfd4f2 "Pure Kotlin rules"
label area:app                 bfd4f2 "Use cases and screens"
label area:adapter             bfd4f2 "Health Connect, storage, background work"
label area:factory             bfd4f2 "Factory tooling (board)"
label factory:halt             000000 "Open issue = the factory pauses"
label board                    6f42c1 "Board only: ignored by the factory"

existing=""
if [ "$mode" = --create ]; then
  existing="$(gh issue list --repo "$repo" --state all --limit 500 --json title --jq '.[].title')"
fi

for file in "$issues"/*.md; do
  title="$(sed -n 's/^title: //p' "$file" | head -1)"
  labels="$(sed -n 's/^labels: //p' "$file" | head -1)"
  if grep -qxF -- "$title" <<<"$existing"; then echo "exists $title"; continue; fi
  if [ "$mode" != --create ]; then echo "issue  $title [$labels]"; continue; fi
  sed '1,/^---$/d' "$file" | gh issue create --repo "$repo" --title "$title" --label "$labels" --body-file -
done

if [ "$mode" != --create ]; then echo; echo "Nothing was created. Add --create to do it."; fi
