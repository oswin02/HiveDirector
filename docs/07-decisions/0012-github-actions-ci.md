# 0012 – GitHub Actions for Continuous Integration

Date: 2026-10-30. Status: accepted. Changed by [ADR 0095](0095-ci-nightly-on-release-and-manually.md).

## Context
`./gradlew test` passing is the rule for any work to count as done. So far it only runs on the developer's machine, so a commit that breaks the build on a clean checkout (a missing file, a local-only setting) goes unnoticed. [ADR 0011](0011-github-instead-of-codeberg.md) moved the repository to GitHub and named CI there as an option for when it is needed.

## Decision
A GitHub Actions workflow (`.github/workflows/ci.yml`) runs `./gradlew test` on every push to `main` and on every pull request. It runs on GitHub's Ubuntu runners, which ship with the Android SDK. It sets up the JDK that the Gradle daemon is pinned to, caches Gradle, validates the wrapper and uploads the test reports when the build fails. It needs no secrets.

## Alternatives
- **No CI, local runs only:** costs nothing, but a clean-checkout build is never tested and nothing records that the tests passed for a given commit.
- **Local Git hook (pre-push):** catches failures before the push, but can be skipped and still builds in the developer's environment, not a clean one.
- **Other hosted CI (CircleCI, Bitrise):** another account and service for no gain; Actions is built into the host the project already uses.

## Consequences
- Every pushed commit gets a visible green or red check on GitHub.
- The private repository uses the free Actions minutes of the owner's plan; unit tests stay well within them.
- Release signing stays local for now. A signed release build in CI would need the keystore as a GitHub secret and gets its own decision when it is taken up.
