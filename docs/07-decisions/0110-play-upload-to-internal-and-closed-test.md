# 0110 – Every Release Goes to the Internal and the Closed Test Track of Google Play

Date: 2026-12-02. Status: accepted. Supersedes [0088](0088-play-upload-from-the-release-workflow.md).

## Context
[0088](0088-play-upload-from-the-release-workflow.md) uploads every release to the internal test track only. The closed test now starts, and its testers are to get every release as well, without a promotion by hand.

## Decision
- **Two tracks in one step.** `release.yml` and `play-upload.yml` upload `HiveDirector-X.Y.Z.aab` to the tracks `internal` and `alpha` (the default track of the closed test) with status `completed`. One step assigns both: Google Play accepts a version code only once, so a second upload of the same bundle would fail.
- **Action.** `r0adkll/upload-google-play` goes from v1.1.3 to v1.1.5, still pinned to a commit; only the newer version takes several tracks (`tracks`).
- **Unchanged from 0088.** Upload from the workflow after the GitHub release, upload again by hand with `play-upload.yml`, the service account in the secret `PLAY_SERVICE_ACCOUNT_JSON` (skipped with a warning without it), the release notes from `tools/play-notes.py`, native debug symbols and the version code from the tag. Promotion to open testing and production stays in the Play Console.

## Alternatives
- **Closed test only:** the internal testers would get new versions only if they also take part in the closed test. Rejected.
- **Keep the internal track and promote in the Play Console:** a manual step per release that can be forgotten. Rejected.
- **A second upload step for the closed test:** fails because the version code is already used.

## Consequences
- Every tag reaches the internal and the closed testers. Google reviews releases of the closed test, so they arrive later there.
- The closed test track needs countries and testers in the Play Console.
- One step for both tracks: if Google Play refuses one of them, neither gets the release. The GitHub release exists already; after the cause is fixed, `play-upload.yml` uploads again.
