# 0086 – Screenshots Only at the End of a Milestone

Date: 2026-11-21. Status: accepted. Changes [0020](0020-screenshots-per-release.md).

## Context
Every tag got fresh screenshots (ADR 0020). Recording them runs the whole app in a test, takes minutes, changes about 90 images and makes the person or the assistant look at some of them. Releases between milestones (0.30.1 to 0.30.6) changed few screens, and two of them had to be recorded again after a failed CI run. The cost is out of proportion to what the images tell.

## Decision
- `./gradlew recordScreenshots` runs at the end of a milestone (release `0.Y.0`) and when the owner asks for new images, not for every tag.
- A release in between keeps the images of the last milestone release. The manual PDFs are still built before every tag, from the current text and the images in the repository.
- A step in `ScreenshotTest` for a new screen is still added in the same task; `./gradlew test` runs the test without writing images, so a screen that no longer renders breaks the build.
- Images are looked at only when a screen they show was changed.

## Alternatives
- **Keep a recording for every tag:** the images are always exact, but most of the cost buys nothing. Rejected.
- **Record in CI and commit back:** already rejected in ADR 0020.

## Consequences
- The README and the manual can show a screen that changed slightly since the last milestone, until the next one.
- A release in between is one command (PDFs) cheaper and does not change image files.
