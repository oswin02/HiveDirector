# 0028 – App Bundle From CI, Uploaded to Google Play by Hand

Date: 2026-11-01. Status: superseded by [0088](0088-play-upload-from-the-release-workflow.md).

## Context
Google Play accepts new apps only as Android App Bundles (AAB) and signs them itself with Play App Signing; the developer signs the upload with an upload key. The release workflow so far builds only a signed APK for GitHub ([ADR 0013](0013-release-apk-from-ci.md)). The store texts and images need a place in the repository.

## Decision
The release workflow also builds the App Bundle, signed with the same key as the APK, which serves as Play's upload key, and attaches `HiveDirector-X.Y.Z.aab` to the GitHub release. The owner uploads it to the Play Console by hand. The store texts and images live in `fastlane/metadata/android/<locale>/` in the folder layout of fastlane's `supply`, so an automated upload can use them later without moving files.

## Alternatives
- **Automated upload (Gradle Play Publisher or fastlane `supply`) from the workflow:** no manual step, but it needs a Google Cloud service account key as a repository secret and access to the Play Console API. The first upload of a new app must be manual anyway. Rejected for now.
- **Texts kept only in the Play Console:** nothing in the repository, but no review, no history and no second language check. Rejected.

## Consequences
- Every release has an APK for GitHub and an AAB for Google Play, with the same version.
- When the store listing changes, the owner copies the texts and images from `fastlane/metadata/android/` into the Play Console.
