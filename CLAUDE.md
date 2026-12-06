# HiveDirector – Working Rules for Claude Code

Android app for beekeeping (Kotlin/Gradle).

## Context
- The project is fully specified in `docs/`. Start with `docs/README.md` (reading order, precedence, conventions).
- The binding requirements are in `docs/01-product/requirements.md`. Read them and the relevant feature spec in `docs/02-features/` before any task that touches features, the data model, sync, or reminders.
- If code and documents contradict each other, treat the documents as authoritative and point out the conflict.
- Documents change first, code second: update the spec (and add a decision record in `docs/07-decisions/` for real alternatives) before implementing a change.
- Tests reference the acceptance criterion IDs (e.g. `HM-11`) from the feature specs.
- Put new open points in `docs/08-delivery/open-questions.md`.
- New and changed screens follow `docs/05-ui/ui-patterns.md`: use the parts it names, add a missing part to `:core:ui`, and start string names with the module name (`python3 tools/string-check.py`).

## Test-Driven Development (TDD)
- Every feature starts with a failing test (red), followed by the minimal implementation (green), then cleanup (refactor).
- Show the red test run before implementing. A test that does not fail first does not count.
- Business logic is tested with JVM unit tests. They must not require an emulator or a device.
- Room queries and migrations are tested with Robolectric and an in-memory database, also without an emulator. Every migration needs a test against the old schema version.
- Compose UI tests exist only for the MVP flows (record an inspection, create a colony, set a reminder, print labels). They are introduced together with the respective screen. Exceptions: the screenshot test, and small tests for criteria about what a screen or component shows that a ViewModel test cannot check (e.g. a colour or a title bar).
- Sync is tested against a fake file, not against real cloud storage.
- Code takes the time from the `Clock`, never from `now()` or `System.currentTimeMillis()`; `python3 tools/test_clock_rule.py` checks the main sources and the screenshot tour, whose data starts from a fixed day ([ADR 0114](docs/07-decisions/0114-less-repository-growth.md)).
- In a test class with a Compose rule, no `runBlocking`: write test data with `composeRule.seed { … }` ([ADR 0116](docs/07-decisions/0116-time-limit-for-tests.md)); `python3 tools/compose-blocking-check.py` checks it.
- The build must pass with `./gradlew test` before a task counts as done.

## Saving Tokens
- One task per session: after a finished task, start a new session instead of carrying a long history ([ADR 0086](docs/07-decisions/0086-screenshots-only-at-milestone-end.md) names the reason: every answer re-reads the whole history).
- Read only the lines needed, cut command output with `grep`/`tail`, do not read whole diffs or logs. While working run the tests of the affected module; run `./gradlew test lintDebug` once at the end.
- Open screenshots only when a screen they show was changed. Keep closing messages short.
- Between milestones do not record screenshots (ADR 0086) and release only when the user asks.

## Workflow
- Before any change to files, present a short plan and wait for approval.
- After implementing, briefly summarize which files were changed.
- Do not delete files without asking explicitly first.
- Keep a clean software architecture, do not shy refactoring to keep the repository clean.

## Model Tiers
Pick the model by task. The names stand for the current model of that tier.
- **Opus – plan and architect:** architecture and module boundaries, data model and sync design, specs and ADRs, migration design, hard bugs. For a task that spans several modules or changes a spec, use `/model opusplan` (Opus plans, Sonnet implements).
- **Sonnet – default:** TDD feature work, tests, repositories, ViewModels, validation, refactoring, review of results.
- **Haiku – mechanical work:** bulk edits with a clear pattern (German and English string resources, renames across files, boilerplate mappers), reading and summarizing files.

Rules:
- The plan and the user's approval stay mandatory (see Workflow). If the current model does not fit the task, say so in the plan and propose the switch; never switch silently.
- Fixing a failing test or build: after two failed attempts, stop, write down what was tried and what is known, and hand over to Opus. Never weaken or delete a test to get green.
- Start subagents (for example Haiku for bulk edits) only for work named in the approved plan. They follow every rule of this file: TDD, no commits, no pushes, no deletions, nothing from Sensitive Data. The main session reviews their result before it counts.
- Run at most one Gradle build at a time, also with subagents. `./gradlew test` runs once, in the main session.

## Error Log
Every feature feeds the error log ([ADR 0030](docs/07-decisions/0030-local-error-log-shared-by-the-user.md), [error report](docs/02-features/error-report.md)):
- Every new `catch` or `runCatching` that handles an error reports it with `ErrorLog.error(area, e)`, or `ErrorLog.problem(area, text)` for a failure without an exception. A new area gets its own `ErrorArea`. Parsing user input that may simply be invalid is not an error.
- Screens and record changes reach the trail by themselves (navigation, database tracking). Other actions worth knowing before an error, such as an export, a scan or a sync, add a step from `Steps`. A new table goes into `RecordChangeTrail.TABLES`.
- Never put content of records (names, numbers, notes, places) or the device ID into a message or a step; addresses are replaced by the log, other content is not.
- Nothing goes to Android's system log.

## Changelog
- Every change users can notice adds entries under `## [Unreleased]` in `CHANGELOG.md` in the same task, in the `### Deutsch` and the `### English` part ([ADR 0014](docs/07-decisions/0014-release-notes-from-changelog.md)).
- Write for beekeepers: what they see or can do, no module names, class names or issue numbers. No entries for build, CI, refactoring, tests or documents.
- At the end of every milestone, run the milestone check and release automatically; when the user asks for a release `vX.Y.Z` in between, release that version. The steps (check, changelog rename, release notes, screenshots at milestone end only, tag) are in the `milestone-release` skill.

## User Manual
- Every change users can notice also changes the manual in `docs/manual/<language>/`, in every language, in the same task ([ADR 0079](docs/07-decisions/0079-user-manual-as-markdown-and-pdf-per-release.md), [user manual](docs/02-features/user-manual.md)). Write for beekeepers, step by step, with the names of screens, buttons and fields as the app shows them. No entries for build, CI, refactoring, tests or documents.
- `python3 tools/manual-check.py` must pass. The PDFs under `docs/manual/pdf/` are built by the release (`tools/manual-build.py`, see the `milestone-release` skill) and never committed ([ADR 0114](docs/07-decisions/0114-less-repository-growth.md)).

## Git
- Create a commit yourself once a task is done and verified; no need to ask first.
- Every commit that changes code references a GitHub issue (`Refs #n` or `Closes #n`, see below), so every change can be traced. If no issue covers the change, propose one and create it before committing.
- Push only when the user explicitly asks for it in that message (`git push github main --follow-tags`). Never push on your own, never force-push, and never push other branches or tags than the ones asked for.
- Create tags only at the end of a milestone or when the user asks for a release (see Changelog). Never move or delete an existing tag.
- Commit messages in English only.

## GitHub Issues
The repository is the GitHub repository `oswin02/HiveDirector`, remote `github`, open source under the Apache License 2.0 ([ADR 0082](docs/07-decisions/0082-open-source-under-apache-2.md)) ([ADR 0011](docs/07-decisions/0011-github-instead-of-codeberg.md)). Use the `gh` CLI (already logged in). `docs/` stays authoritative; milestones and issues on GitHub mirror the [roadmap](docs/08-delivery/roadmap.md) and the acceptance criteria. Milestone `Mn` = roadmap milestone `Mn`. Issues list their criteria as a checklist.

Keep existing issues in sync, without asking:
- Name the issue a task belongs to before starting it.
- When a criterion's test turns green, tick its checkbox in the issue (`gh issue edit <n> --body-file <file>`).
- Commit messages reference the issue: `Refs #n` for partial work, `Closes #n` when all its criteria are done. GitHub closes the issue when the push happens.
- When a milestone is done (all its issues closed, `./gradlew test` passes): set its state in the roadmap to `done`, make the release (see Changelog), and close the GitHub milestone after the user has pushed (`gh api -X PATCH repos/{owner}/{repo}/milestones/<number> -f state=closed`).
- When criteria are added, changed or removed in `docs/`, update the checklists of the affected issues in the same task.
- Run `python3 tools/issue-check.py` at the end of every issue and every milestone, and fix or report every mismatch.

Propose new issues (title, labels, milestone) and create them only after approval, when work comes up that no issue covers:
- A bug found but not fixed in the current task: `type/bug`.
- A refactoring or technical debt beyond the current task: `type/refactor`.
- A gap or contradiction in the documents: `type/docs`. The open point itself still goes into `docs/08-delivery/open-questions.md`; the issue links to it.
- New criteria that fit no existing issue: `type/feature` in the matching milestone.
- An issue that turns out too large: propose how to split it.

Propose new milestones only together with a roadmap entry (documents first):
- When a backlog extension is taken up: specification, roadmap milestone `M10`+, GitHub milestone with issues; the `EXT-` issue moves into it.
- When a coherent block of work outside the roadmap comes up (e.g. a release after the MVP).

Never create, comment on or close issues or milestones outside these rules without asking.

## Sensitive Data
- Do not read, output, or commit keystores, `google-services.json`, `local.properties`, `.env`, `secrets.properties`, or certificates (`*.pem`, `*.p12`).
- Never leave API keys, passwords, or tokens in source code, logs, or examples. Use placeholders instead.
- If a secret accidentally shows up in the code, do not use it further and inform the user.
