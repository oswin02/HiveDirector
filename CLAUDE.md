# HiveDirector – Working Rules for Claude Code

Android app for beekeeping (Kotlin/Gradle).

## Context
- The project is fully specified in `docs/`. Start with `docs/README.md` (reading order, precedence, conventions).
- The binding requirements are in `docs/01-product/requirements.md`. Read them and the relevant feature spec in `docs/02-features/` before any task that touches features, the data model, sync, or reminders.
- If code and documents contradict each other, treat the documents as authoritative and point out the conflict.
- Documents change first, code second: update the spec (and add a decision record in `docs/07-decisions/` for real alternatives) before implementing a change.
- Tests reference the acceptance criterion IDs (e.g. `HM-11`) from the feature specs.
- Put new open points in `docs/08-delivery/open-questions.md`.

## Test-Driven Development (TDD)
- Every feature starts with a failing test (red), followed by the minimal implementation (green), then cleanup (refactor).
- Show the red test run before implementing. A test that does not fail first does not count.
- Business logic is tested with JVM unit tests. They must not require an emulator or a device.
- Room queries and migrations are tested with Robolectric and an in-memory database, also without an emulator. Every migration needs a test against the old schema version.
- Compose UI tests exist only for the MVP flows (record an inspection, create a colony, set a reminder, print labels). They are introduced together with the respective screen. Exceptions: the screenshot test, and small tests for criteria about what a screen or component shows that a ViewModel test cannot check (e.g. a colour or a title bar).
- Sync is tested against a fake file, not against real cloud storage.
- Libraries: JUnit 6 (Jupiter), MockK, Turbine, kotlinx-coroutines-test, Robolectric, Compose UI testing framework.
- The build must pass with `./gradlew test` before a task counts as done.

## Workflow
- Before any change to files, present a short plan and wait for approval.
- After implementing, briefly summarize which files were changed.
- Do not delete files without asking explicitly first.
- Keep a clean software architecture, do not shy refactoring to keep the repository clean.

## Error Log
Every feature feeds the error log ([ADR 0030](docs/07-decisions/0030-local-error-log-shared-by-the-user.md), [error report](docs/02-features/error-report.md)):
- Every new `catch` or `runCatching` that handles an error reports it with `ErrorLog.error(area, e)`, or `ErrorLog.problem(area, text)` for a failure without an exception. A new area gets its own `ErrorArea`. Parsing user input that may simply be invalid is not an error.
- Screens and record changes reach the trail by themselves (navigation, database tracking). Other actions worth knowing before an error, such as an export, a scan or a sync, add a step from `Steps`. A new table goes into `RecordChangeTrail.TABLES`.
- Never put content of records (names, numbers, notes, places) or the device ID into a message or a step; addresses are replaced by the log, other content is not.
- Nothing goes to Android's system log.

## Changelog
- Every change users can notice adds entries under `## [Unreleased]` in `CHANGELOG.md` in the same task, in the `### Deutsch` and the `### English` part ([ADR 0014](docs/07-decisions/0014-release-notes-from-changelog.md)).
- Write for beekeepers: what they see or can do, no module names, class names or issue numbers. No entries for build, CI, refactoring, tests or documents.
- Before the release of a milestone, run the milestone check (see below) and fix its findings.
- At the end of every milestone, release automatically ([ADR 0019](docs/07-decisions/0019-release-at-milestone-end.md)): if `[Unreleased]` has entries, rename it to `[0.Y.0] – YYYY-MM-DD` (next minor version), add a new empty `[Unreleased]`, check with `python3 tools/release-notes.py 0.Y.0`, update the screenshots with `./gradlew recordScreenshots` and check them under `docs/screenshots/` ([ADR 0020](docs/07-decisions/0020-screenshots-per-release.md)), commit both, and create the annotated tag `git tag -a v0.Y.0 -m "HiveDirector 0.Y.0"`. Without entries, no tag.
- When the user asks for a release `vX.Y.Z` in between: the same steps with that version, screenshots included, then tag. The user may also tag themselves.
- Every new tag gets fresh screenshots in the tagged commit. When a new screen is worth showing, add a step for it to `ScreenshotTest` in the same task.
- The user pushes commit and tag with `git push github main --follow-tags`; that starts the release build.

## Milestone Check
Before a milestone is released, check the whole repository, report every finding, fix it after approval or record it as an issue ([#58](https://github.com/oswin02/HiveDirector/issues/58)):
1. Build: `./gradlew test`, `./gradlew lintDebug --continue` without errors, `./gradlew assembleRelease`, compiler warnings with `--rerun-tasks --no-build-cache`.
2. Documents: consistent with the code and with each other. Module and library status in `architecture.md` and `tech-stack-and-build.md`, criteria per screen in `screens-and-navigation.md`, README (tech stack, project structure), data model, decision record index, open questions, roadmap, `As of` dates. `python3 tools/issue-check.py` clean.
3. Code: duplicated code, refactoring needs, obsolete parts (placeholders, unused strings and resources, outdated comments), test fakes and fixtures in the right place, unused imports. Caught errors that do not report to the error log, steps or messages with content of records (see Error Log). Pure Kotlin modules for APIs missing on the minimum Android version, which lint does not check.
4. Tests: every criterion of the milestone has a test named with its ID; MVP flow UI tests exist for the milestone's flows.
5. Security: no secrets or sensitive files tracked (see Sensitive Data).
6. Dependencies: newer versions and Gradle deprecations noted; updates get their own issue.
7. Device: the milestone's flows in the emulator.

## Git
- Create commits only when explicitly asked.
- Every commit that changes code references a GitHub issue (`Refs #n` or `Closes #n`, see below), so every change can be traced. If no issue covers the change, propose one and create it before committing.
- Never push. The user pushes themselves.
- Create tags only at the end of a milestone or when the user asks for a release (see Changelog). Never move or delete an existing tag.
- Commit messages in English only.

## GitHub Issues
The repository is the private GitHub repository `oswin02/HiveDirector`, remote `github` ([ADR 0011](docs/07-decisions/0011-github-instead-of-codeberg.md)). Use the `gh` CLI (already logged in). `docs/` stays authoritative; milestones and issues on GitHub mirror the [roadmap](docs/08-delivery/roadmap.md) and the acceptance criteria. Milestone `Mn` = roadmap milestone `Mn`. Issues list their criteria as a checklist.

Keep existing issues in sync, without asking:
- Name the issue a task belongs to before starting it.
- When a criterion's test turns green, tick its checkbox in the issue (`gh issue edit <n> --body-file <file>`).
- Commit messages reference the issue: `Refs #n` for partial work, `Closes #n` when all its criteria are done. GitHub closes the issue when the user pushes.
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

## Build
- Run builds and tests via `./gradlew`.
