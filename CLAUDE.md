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
- Compose UI tests exist only for the MVP flows (record an inspection, create a colony, set a reminder, print labels). They are introduced together with the respective screen.
- Sync is tested against a fake file, not against real cloud storage.
- Libraries: JUnit 5, MockK, Turbine, kotlinx-coroutines-test, Robolectric, Compose UI testing framework.
- The build must pass with `./gradlew test` before a task counts as done.

## Workflow
- Before any change to files, present a short plan and wait for approval.
- After implementing, briefly summarize which files were changed.
- Do not delete files without asking explicitly first.
- Keep a clean software architecture, do not shy refactoring to keep the repository clean.

## Git
- Create commits only when explicitly asked.
- Never push. The user pushes themselves.
- Commit messages in English only.

## Sensitive Data
- Do not read, output, or commit keystores, `google-services.json`, `local.properties`, `.env`, `secrets.properties`, or certificates (`*.pem`, `*.p12`).
- Never leave API keys, passwords, or tokens in source code, logs, or examples. Use placeholders instead.
- If a secret accidentally shows up in the code, do not use it further and inform the user.

## Build
- Run builds and tests via `./gradlew`.
