# 0020 – Screenshots of the App for Every Release

Date: 2026-10-31. Status: accepted, changed by [0086](0086-screenshots-only-at-milestone-end.md): recorded at the end of a milestone, not before every tag. Fixed day and IDs since [0114](0114-less-repository-growth.md). Folders per language and device since [0124](0124-screenshot-folders.md). Adds to [0019](0019-release-at-milestone-end.md).

## Context
The README describes what HiveDirector does, but shows nothing of it. Beekeepers who find the repository or a release cannot see what the app looks like before they install it. Screenshots taken by hand go stale after a few releases. The project's rule is that no test needs an emulator or a device.

## Decision
- Screenshots are rendered by a test in `:app` `src/test` with [Roborazzi](https://github.com/takahirom/roborazzi) on Robolectric, without an emulator. The test starts the real app, fills it with fixed sample data and opens the screens one after the other, in German and English.
- The images live in [`docs/screenshots/`](../screenshots/) and are shown in the README under "Screenshots".
- Before every new tag `vX.Y.Z` (milestone end or on request), `./gradlew recordScreenshots` updates the images, and the release commit includes them. The tag therefore always points to screenshots of exactly that version.
- `./gradlew test` runs the same test without writing images, so a screen that no longer renders breaks the build.
- When a new screen is added, the screenshot test gets a step for it if beekeepers would want to see it.

## Alternatives
- **CI renders the screenshots on the tag push and commits them back:** no local step, but CI would push to `main` after the owner's push, and the tagged commit would still hold the old images. Rejected.
- **Screenshots only as files on the GitHub release:** nothing to commit, but they are not visible in the repository and the README cannot show them for the current version. Rejected.
- **Screenshots from an emulator or a device:** pixel-exact, but needs an emulator locally and in CI, against the testing rules. Rejected.
- **Paparazzi instead of Roborazzi:** renders single composables without Robolectric, but cannot start the activity with Hilt and real navigation. Rejected.

## Consequences
- The README always shows the app as of the latest release.
- Every release commit carries a few PNG files; the repository grows by some hundred kilobytes per release.
- Robolectric renders close to, but not exactly like, a real device (fonts, shadows). Good enough to show the screens.
- The screenshot test is a Compose UI test outside the MVP flows; the requirements allow it as the one exception.
