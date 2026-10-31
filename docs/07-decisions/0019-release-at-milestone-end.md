# 0019 – Release at the End of Every Milestone

Date: 2026-10-31. Status: accepted. Adds to [0013](0013-release-apk-from-ci.md) and [0014](0014-release-notes-from-changelog.md).

## Context
Releases are built by CI when a tag `vX.Y.Z` is pushed ([0013](0013-release-apk-from-ci.md)), with notes from `CHANGELOG.md` ([0014](0014-release-notes-from-changelog.md)). Until now a release was made only when the owner asked for one, so user-visible changes could collect under `[Unreleased]` without ever reaching the devices. Each milestone ends with a coherent, tested state of the app.

## Decision
- At the end of every milestone (all its issues done, `./gradlew test` passes), the closing commit also makes the release: `[Unreleased]` becomes `[0.Y.0] – YYYY-MM-DD` with the next minor version, a new empty `[Unreleased]` is added above it, `python3 tools/release-notes.py 0.Y.0` must pass, and the commit gets the annotated tag `v0.Y.0`.
- The tag is created locally. The owner pushes it together with the commit (`git push github main --follow-tags`), which starts the release workflow.
- A milestone without user-visible changes (`[Unreleased]` is empty) gets no tag; the release workflow would fail without notes.
- Further releases are made when the owner asks for one, with the version the owner chooses. Version 1.0.0 is reserved for the MVP release.

## Alternatives
- **A release for every user-visible change:** devices are always up to date, but every push creates a GitHub release and an APK, and many of them show half-built features. Rejected.
- **Releases only on request (as before):** fewest releases, but finished milestones can stay unreleased. Rejected.

## Consequences
- Every finished milestone with visible changes is installable as an APK.
- Version numbers follow the milestones (M3 → 0.2.0, M4 → 0.3.0, …), as long as each milestone has visible changes.
- The owner still decides when a tag leaves the machine.
