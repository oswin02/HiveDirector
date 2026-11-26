# 0050 – The Release Waits for the CI Instead of Testing Again

Date: 2026-11-05. Status: accepted. Changes [ADR 0013](0013-release-apk-from-ci.md). Changed by [ADR 0095](0095-ci-nightly-on-release-and-manually.md).

## Context
A push with `git push github main --follow-tags` starts two workflows at once: the CI on `main` (tests, lint, tool tests, [ADR 0012](0012-github-actions-ci.md)) and the release on the tag. The release ran `./gradlew test` a second time before building, so every release tested the same commit twice, about 7 to 10 runner minutes more, and it did not run lint at all.

## Decision
The release workflow no longer runs the tests. It builds and signs the APK and the App Bundle at once, in parallel with the CI, and checks the signature. Before it creates the GitHub release, it looks for the CI run of the tagged commit and waits for it (`gh run watch --exit-status`):
- CI passed: the release is created.
- CI failed or was cancelled: the release workflow fails and nothing is published.
- No CI run exists for the commit: the workflow looks for two minutes, then fails with a message that the commit must be pushed to `main` first.

The workflow gets the permission `actions: read` for this.

## Alternatives
- **Start the release from the CI with `workflow_run`:** publishes only after a green CI, but the run no longer belongs to the tag, so the tag name and the version have to be passed around. Rejected as more complex.
- **Wait for the CI before building anything:** simplest, but the release then takes as long as the CI plus the build. Building in parallel finishes with the CI.
- **Drop the check and trust the owner:** saves the same minutes, but a release could then be published from a red or never tested commit. Rejected.

## Consequences
- A release is published only from a commit whose tests and lint passed in the CI, which is stricter than before, because lint counts now.
- The wall-clock time drops a little (the release ends about when the CI ends); the runner minutes of the second test run are saved.
- A tag on a commit that was never pushed to `main` fails; the commit has to be pushed first, as it always was in practice.
- Re-running a failed CI run is enough to let a waiting or failed release run succeed again after "Re-run jobs".
