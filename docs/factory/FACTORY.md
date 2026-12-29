# The software factory

> Protected file. The model comes from [Vigie](https://github.com/EnO33/vigie).

A miniature company: each agent has **one role, one scope, its own rights**. The GitHub backlog
is the only shared memory. No human in the decision loop: agents make the decisions and they are
**validated by objective gates**, not by another LLM alone.

## Org chart

| Role | Agent (`.claude/agents/`) | Model | Produces | Never does |
|---|---|---|---|---|
| Board (human) | none | none | `VISION.md`, weekly report read asynchronously, kill switch | block the flow |
| Product Owner | `product-owner` | opus | Epics, priorities, backlog triage, `docs/ROADMAP.md` | write code |
| Architect | `architect` | opus | Ready-to-code sub-issues, ADRs | implement a story |
| Developer | `developer` | sonnet | One PR per story, in TDD | touch protected files |
| Reviewer | `reviewer` | opus | Quality review (`/code-review`, `/simplify`) | fix the code itself |
| Security auditor | `security-auditor` | opus | Security review (`/security-review`) + threat model | approve an unaudited PR |
| Dependency steward | `dependency-steward` | haiku | Triage of Dependabot PRs | bump a major version without an issue |
| Tech watch | `tech-watch` | sonnet | `docs/knowledge/LOG.md`, upgrade issues | modify code |

## State machine (GitHub labels)

```
Epic   : status:backlog ─PO─▶ status:ready ─Architect─▶ status:in-progress ─(all sub-issues closed)─▶ closed
Story  : status:backlog ─PO (triage)─▶ status:ready ─Dev─▶ status:in-progress ─PR─▶ status:in-review
         status:in-review ─Reviewer + Security─▶ review:approved + security:approved ─green gates─▶ merge (closed)
                          └──────────────▶ status:changes-requested ─Dev─▶ status:in-review
         status:blocked : unresolved dependency, the architect arbitrates
                          (also a review question only the architect can settle: the story
                          goes blocked, its PR stays changes-requested, then back to in-review)
```

Other labels: `type:epic|story|bug|chore`, `prio:p0|p1|p2`, `area:domain|app|adapter|factory`.

## Orchestrator loop (`factory/orchestrator.sh`)

A **pull** system: finish before starting. On each tick, the first rule that applies wins:

1. PR in `status:changes-requested` → `developer` fixes it.
2. PR in `status:in-review` without a verdict → `reviewer`, then `security-auditor`.
3. PR approved twice → `factory/gates.sh` → squash merge if green, otherwise `changes-requested`.
4. Open Dependabot PR → `dependency-steward`.
5. Story in `status:ready` (WIP < `WIP_LIMIT`) → `developer`.
6. Epic in `status:ready` without sub-issues → `architect`.
7. Issue in `status:blocked` → `architect` arbitrates.
8. Untriaged story, chore or bug (`status:backlog` or no `status:*`, outside `board` and
   `area:factory`), at most every 2 h (`TRIAGE_HOURS`) → `product-owner` triages the backlog:
   closes what is done, obsolete or duplicated, fills the ready queue up to 3 useful issues.
9. Nothing ready → `product-owner` plans the next epic.

An epic whose sub-issues are all closed is closed at the start of a tick. This opens one
`type:chore` issue, ready for the developer, to bring `README.md` up to date with `main`.

Once a week: `tech-watch`, then the `product-owner` report (a `type:report` issue).
When the Claude usage limit is reached, the orchestrator waits and resumes (backoff).

Disk: before each tick, the orchestrator removes the agent worktrees (`/workspace/wt/<n>`, each
with its build output) whose issue or PR `<n>` is closed, and those without a number left
unchanged for 24 h (`WT_IDLE_HOURS`). If the workspace disk still holds more than
`MAX_DISK_USED_GB` (150 by default), the factory pauses and notifies the board, then resumes on
its own once space is back. Docker's data disk grows on the host and does not shrink by itself:
after a big cleanup, compact `docker_data.vhdx` (Docker Desktop stopped, `diskpart` →
`compact vdisk`).

## Gates (`factory/gates.sh`): what replaces human review

| Gate | Command | Blocks if |
|---|---|---|
| Integrity | diff against `factory/protected.pattern` | a PR touches a protected file, `contract/` and `design/` included |
| Attribution | commits, PR title and body vs `factory/attribution.patterns` | an attribution to an AI, a `Co-Authored-By` |
| Rules | `factory/check-rules.sh` | Android in `domain`, `!!`, a hidden warning, a pre-release version, the network outside `adapter/weather` and `adapter/map` |
| Lints | `./gradlew lint` | a single warning |
| Tests | `./gradlew test` | a failure, a shared case of `contract/` included |
| Coverage | JaCoCo report of `domain` | < 90 % of lines |
| Release build | `./gradlew :app:assembleRelease` | the release variant does not build |
| Permissions | `factory/check-permissions.sh`, on the APK | a permission outside `factory/permissions.allow` |

The build scripts of a PR run without the GitHub token and without the agents' token.

**The look** is not a gate: the reviewer compares the picture made by the tests with the target in
`design/screens/` (`design/README.md`, "How a screen is judged"), because two font renderers never give
the same pixels.

**Not covered yet:** emulator tests (they need hardware virtualisation inside Docker), mutation testing
and known vulnerabilities in dependencies. Dependabot alerts cover the last one in part.

The result is published as the `factory/gates` **commit status** on GitHub. Everything runs
locally, in Docker. The (squash) merge is done in the board's name, with a controlled message,
and only if the PR head is the one the gates validated (`--match-head-commit`).

## A single GitHub account: yours

The factory uses your token and your Git identity: **only your account appears** as author and
contributor. No bot account, no AI attribution (Claude Code's `attribution` setting left empty,
`commit-msg` hook, PreToolUse hook and the "attribution" gate). Squash commits of Dependabot PRs
are also signed with your address; Dependabot remains the author of its PRs, which is unavoidable.

## Protected files (anti-cheating)

An agent in a hurry may be tempted to weaken a rule to get through. Agents cannot modify the files
matched by `factory/protected.pattern` (PreToolUse hook), and the gates reject any PR that does. The
list is written once: the hook and the gates read the same file.

The board changes these files in a PR labelled **`board`**: the factory ignores it entirely,
and the board merges it itself (administrator rights on the branch rule).

## Skills and plugins

Pinned by SHA in `factory/plugins.lock` (latest release ≥ 7 days old), installed in the Docker
image by `factory/bin/install-plugins.sh`. Role → skills mapping: `CLAUDE.md`.

| Source | Contribution |
|---|---|
| caveman (JuliusBrussee) | compressed communication (hooks) |
| ponytail (DietrichGebert) | simplicity, YAGNI (hooks), `ponytail-review` |
| ECC (affaan-m) | `hexagonal-architecture`, `architecture-decision-records`, `security-review`; Node hooks |
| mattpocock/skills | `to-spec`, `to-tickets`, `domain-modeling`, `code-review`, `diagnosing-bugs` |
| impeccable (pbakaus), hallmark (Nutlope) | interface quality |
| security-audit (Cloudflare) | full audit via `security-audit-run` |
| Project skills | `check-versions`, `tdd`, `work-issue`, `next-issue`, `plan-epic`, `security-audit-run` |

The pins are the ones of Vigie.

## Token economy

- **caveman** for all inter-agent exchanges, review comments and logs.
  Issues, ADRs and docs stay in clear prose, in English (a human can audit them).
- Small stories (≤ 1 human day, ≤ ~300 lines of diff): less context per session.
- Model matched to the role (haiku → sonnet → opus).
- `WIP_LIMIT=1` to start with.

## Starting it

1. A fine-grained GitHub token from your account, limited to this repository: contents, issues, pull
   requests and commit statuses, read and write.
2. `claude setup-token` gives `CLAUDE_CODE_OAUTH_TOKEN`.
3. `cp .env.example .env` and fill it in.
4. `git config core.hooksPath .githooks` in your clone.
5. `docker compose build`, on an x86-64 machine. It accepts the Android SDK licences in your name.
6. Merge this factory, then add a branch rule on `main`: required status check `factory/gates`, no
   direct push, bypass allowed for administrators.
7. Limit interactions to collaborators in the repository settings. It lasts 6 months at most.
8. `docker compose up -d`, then `docker compose logs -f`.

Pause: open an issue with the `factory:halt` label. Resume: close it. Restart the container after a
change to `factory/orchestrator.sh`.

Check locally with the same tools: `factory/bin/in-agent-image.sh bash factory/gates.sh --local`.

## Running beside Vigie

Both factories run at the same time, each in its own container. Every factory has its own clone, `.env`,
image, network and volumes: the Compose project is `foulee-android` here and `vigie` there, and neither
publishes a port. Start and stop each one from its own folder.

They still share three things:

- **The subscription.** When the usage limit is reached, each orchestrator waits and tries again on its own.
- **The disk of Docker.** `MAX_DISK_USED_GB` counts the space used by both, so both pause together.
- **Memory and processors.** Neither container has a limit. A Gradle build and a Cargo build can overlap.
