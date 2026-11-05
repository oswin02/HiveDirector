# 0013 – Signed Release APK from GitHub Actions on Version Tags

Date: 2026-10-30. Status: accepted. The test run is replaced by a check of the CI ([ADR 0050](0050-release-waits-for-ci-instead-of-testing-again.md)).

## Context
Release builds are signed on the developer's machine with properties from `~/.gradle/gradle.properties`. A release should come from a clean, tested build and be easy to install on the owner's devices. The target store is still open ([open questions](../08-delivery/open-questions.md#mvp)), and it decides the final package format. [ADR 0012](0012-github-actions-ci.md) left signing in CI to its own decision.

## Decision
A second workflow (`.github/workflows/release.yml`) runs when a tag `vX.Y.Z` is pushed. It builds `assembleRelease` with the keystore and passwords taken from GitHub secrets, checks the signature with `apksigner` and attaches `HiveDirector-X.Y.Z.apk` and its SHA-256 checksum to a GitHub release.

The version comes from the tag: `versionName = X.Y.Z`, `versionCode = X * 10000 + Y * 100 + Z` (Y and Z below 100). The app module reads both from the optional properties `HIVEDIRECTOR_VERSION_NAME` and `HIVEDIRECTOR_VERSION_CODE`; without them it keeps its built-in defaults.

This is an interim distribution for direct installation. It does not decide the target store.

## Alternatives
- **Sign locally only:** no secrets on GitHub, but the release build is not made from a clean checkout and is not tied to a tested commit.
- **Android App Bundle for Google Play:** required for Play, but cannot be installed directly. Added when Play is chosen as the store.
- **F-Droid:** builds the app itself from source and signs it; no CI release needed. Decided together with the target store.
- **versionCode from the run number:** simple, but not reproducible from the tag and jumps with every run.

## Consequences
- A release is one `git tag` and `git push` away, and always passed the tests (the CI of its commit, [ADR 0050](0050-release-waits-for-ci-instead-of-testing-again.md)).
- The keystore lives as a base64 GitHub secret. Whoever controls the repository's secrets can sign builds; the owner keeps a backup of the keystore outside GitHub.
- The repository is private, so its releases are visible only to the owner and collaborators.
- Tags must follow `vX.Y.Z`; other tags fail the workflow before anything is built.
