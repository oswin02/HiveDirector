# 0114 – Less Repository Growth: Manual PDFs Made in the Release, Screenshots From a Fixed Day

Date: 2026-12-05. Status: accepted. Changes [0079](0079-user-manual-as-markdown-and-pdf-per-release.md) (where the PDFs live) and [0020](0020-screenshots-per-release.md) (the data of the screenshots).

## Context
PNG and PDF files made up about 292 of 297 MB of the Git history (repository check of 2026-12-04, [#273](https://github.com/oswin02/HiveDirector/issues/273)). The two manual PDFs are about 7.5 MB and were committed with every release, although they are made entirely from files that are in the repository anyway. The screenshot tour seeded its data relative to the day of the recording and with random IDs, which the QR codes show, so a recording changed images of screens that had not changed.

## Decision
- The manual PDFs are **not committed**; `docs/manual/pdf/` is ignored by Git. The release workflow builds them with `tools/manual-build.py` in a job of its own, which has no access to the signing key, hands them to the build job, fails when the APK lacks the manual of a language, and attaches them to the GitHub release.
- A build outside the release contains the manual only if the PDFs were built on that machine before; without them the app says that this version has no manual yet. The milestone check still builds them locally to look at them.
- The screenshot tour runs on a **fixed day** and with a **fixed sequence of IDs**: the app's `Clock` and `IdGenerator` are replaced in that test.
- Code outside the clock itself never reads the system clock (`now()`, `System.currentTimeMillis()`); it takes the time from the `Clock`. `tools/test_clock_rule.py` checks the main sources and the screenshot tour.
- The history is **not cleaned up**, also not before the repository becomes public ([#227](https://github.com/oswin02/HiveDirector/issues/227)); decided by the owner on 2026-12-05.

## Alternatives
- **PDFs stay committed, only made smaller:** no change to the release, but the history still grows with every release.
- **PDFs in Git LFS:** keeps the history small, but adds a tool to every checkout and a quota on GitHub.
- **Release without a manual in the app, only as a download:** breaks the offline manual (UM-01, UM-02).
- **Rewrite the history without the old PDFs and pictures:** a much smaller clone, but every commit hash changes, all tags have to be moved and force-pushed, old release tags no longer show what was built, and GitHub keeps the old objects through the pull requests.

## Consequences
- The release needs WeasyPrint and Pango on the runner; a failure of the PDF step stops the release.
- The date on the title page and the pictures in the PDF are those of the tagged commit, as before.
- Debug builds and builds of other people have no manual unless they run `tools/manual-build.py` first.
- A screenshot changes when its screen or the sample data changes.
