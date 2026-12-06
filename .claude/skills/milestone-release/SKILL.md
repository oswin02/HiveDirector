---
name: milestone-release
description: Milestone check and release of HiveDirector – use at the end of a milestone, when the user asks for a release vX.Y.Z, or before a tag. Covers the seven-point milestone check, the changelog rename, release notes, screenshots and the annotated tag.
---

# Milestone check and release

The safety rules stay in CLAUDE.md: push only when the user asks, never move or delete a tag, tags only at milestone end or on request.

## Milestone check
Before a milestone is released, check the whole repository, report every finding, fix it after approval or record it as an issue ([#58](https://github.com/oswin02/HiveDirector/issues/58)):
1. Build: `./gradlew test`, `./gradlew lintDebug --continue` without errors, `./gradlew assembleRelease`, compiler warnings with `--rerun-tasks --no-build-cache`.
2. Documents: consistent with the code and with each other. Module and library status in `architecture.md` and `tech-stack-and-build.md`, criteria per screen in `screens-and-navigation.md`, README (tech stack, project structure), data model, decision record index, open questions, roadmap, `As of` dates. `python3 tools/issue-check.py` clean, `python3 tools/web-check.py` in sync.
3. Code: duplicated code, refactoring needs, obsolete parts (placeholders, unused strings and resources, outdated comments), test fakes and fixtures in the right place, unused imports. Caught errors that do not report to the error log, steps or messages with content of records (see Error Log in CLAUDE.md). Pure Kotlin modules for APIs missing on the minimum Android version, which lint does not check.
4. Tests: every criterion of the milestone has a test named with its ID (`python3 tools/criteria-check.py`); MVP flow UI tests exist for the milestone's flows. Coverage before the release ([ADR 0065](../../../docs/07-decisions/0065-coverage-with-jacoco-on-demand.md)): `./gradlew coverageReport -Pcoverage`, then `python3 tools/coverage-summary.py`; report the numbers, and uncovered business logic in `core/model`, `core/data` and the ViewModels gets a test or an issue.
   Also `python3 tools/module-check.py` (the dependency rules of the architecture, BU-03, ADR 0073).
5. Security: no secrets or sensitive files tracked (see Sensitive Data in CLAUDE.md).
6. Dependencies: newer versions and Gradle deprecations noted; updates get their own issue.
7. Device: the milestone's flows in the emulator.
8. Manual: `python3 tools/manual-check.py` passes; every change of the milestone that users notice is in the manual in every language, read against the app.

## Release
- At the end of every milestone, release automatically ([ADR 0019](../../../docs/07-decisions/0019-release-at-milestone-end.md)): if `[Unreleased]` has entries, rename it to `[0.Y.0] – YYYY-MM-DD` (next minor version), add a new empty `[Unreleased]`, check with `python3 tools/release-notes.py 0.Y.0`, update the screenshots with `./gradlew recordScreenshots` and check them under `docs/screenshots/` ([ADR 0020](../../../docs/07-decisions/0020-screenshots-per-release.md), [ADR 0086](../../../docs/07-decisions/0086-screenshots-only-at-milestone-end.md)), then build the manual PDFs with `python3 tools/manual-build.py` (ADR 0079; needs `pip install -r tools/requirements-manual.txt` and Pango, e.g. in a virtual environment) and check them under `docs/manual/pdf/` (they are not committed; the release workflow builds them again, ADR 0114), commit all, and create the annotated tag `git tag -a v0.Y.0 -m "HiveDirector 0.Y.0"`. Without entries, no tag.
- Before the tag, renew the `Expires` date of `web/.well-known/security.txt` (a date within the next year, the tests in `tools/` fail once it is past) and bring the website repository `oswin02/HiveDirector_website` up to `web/`: `python3 tools/web-check.py [<checkout>]` (without a path it compares with GitHub's copy) names every file that differs; copy those files one by one, never the whole folder, and renew the privacy page with `python3 tools/privacy-html.py <checkout>` when `PRIVACY.md` changed; commit there and push only when the user asks, then `web-check` again (cyber resilience, ADR 0068).
- When the user asks for a release `vX.Y.Z` in between: the same steps with that version, but **without** `recordScreenshots` (ADR 0086): the images of the last milestone release stay, the release workflow builds the manual PDFs from the current text. Record screenshots only when the user asks for them. The user may also tag themselves.
- Screenshots are fresh at every milestone release. When a new screen is worth showing, add a step for it to `ScreenshotTest` in the same task. Look at images only when a screen they show was changed.
- Everything `./gradlew recordScreenshots` changes belongs to the release commit, `fastlane/` (store screenshots) as well as `docs/screenshots/`: check `git status` for untracked and changed files before committing.
- After the tag, run `python3 tools/release-check.py X.Y.Z [<website checkout>]` ([ADR 0118](../../../docs/07-decisions/0118-release-check-before-the-push.md)): clean working tree, changelog section, `security.txt` expiry, website in sync, annotated tag on `HEAD`. Fix every finding before the push (a fix after the tag means a new commit: move nothing, ask the user how to proceed).
- The user pushes commit and tag with `git push github main --follow-tags`; that starts the release build.
- Make no further commit before that push. The release build waits for the CI of the tagged commit, and GitHub runs the CI only on the newest commit of a push; a tag below it gets no CI and the release fails (0.18.0).
