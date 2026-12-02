# 0088 – Upload to the Google Play Internal Test Track From the Release Workflow

Date: 2026-11-23. Status: superseded by [0110](0110-play-upload-to-internal-and-closed-test.md). Supersedes [0028](0028-play-upload-by-hand.md).

## Context
The first version is in the Play Console (uploaded by hand, as Google requires for a new app) and internal testing starts. Uploading every following App Bundle by hand costs a step per release and can be forgotten. The release workflow already builds the signed bundle and the notes from the changelog.

## Decision
- **Upload from the workflow.** After the GitHub release, `release.yml` uploads `HiveDirector-X.Y.Z.aab` to the track `internal` with status `completed`, using `r0adkll/upload-google-play` pinned to a commit. Promotion to closed or production testing stays in the Play Console.
- **Upload again by hand.** The workflow `play-upload.yml` is started in GitHub (Actions, Run workflow) with a tag `vX.Y.Z`. It takes the App Bundle from that GitHub release and uploads it the same way. It serves a failed upload and the check of the service account's access, without a new release.
- **Access.** A Google Cloud service account with the Play Console right to release to testing tracks, its JSON key in the repository secret `PLAY_SERVICE_ACCOUNT_JSON`. The step runs only for tags (the workflow runs only for tags). Without the secret the step is skipped with a warning, so the GitHub release is never blocked.
- **Release notes.** `tools/play-notes.py` writes `whatsnew-de-DE` and `whatsnew-en-US` from the changelog section of the version, whole entries, at most 500 characters per language (Play's limit).
- **Warnings of the Play Console.** The release build keeps native debug symbols in the bundle (`ndk.debugSymbolLevel = "SYMBOL_TABLE"`). There is no mapping file: minification is off.
- **Version code.** Stays `X * 10000 + Y * 100 + Z` from the tag, so it rises with every release and the version already uploaded by hand is not uploaded again.

## Alternatives
- **fastlane `supply` or Gradle Play Publisher:** more setup (Ruby or a Gradle plugin) for the same result. The store texts keep their `supply` layout, so either can be taken up later.
- **GitHub environment with a required review:** an extra click per release, and the environment would have to cover the whole release job. Rejected; the upload only reaches testers on the internal track.
- **Keep uploading by hand:** see 0028. Rejected now that releases are regular.

## Consequences
- Every tag reaches the internal testers without a manual step, once the secret is set.
- The owner sets up the service account once (steps in [tech-stack-and-build.md](../04-architecture/tech-stack-and-build.md#release-from-ci)).
- A failing upload fails the workflow run after the GitHub release exists; the tag is not repeated, the bundle on the release can be uploaded by hand.
