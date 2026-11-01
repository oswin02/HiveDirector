# Decision Records

As of: 2026-10-31. Status: binding.

Each file records one decision that shaped the project, with the alternatives that were rejected. They keep a rebuild from silently choosing differently.

## Index
| No. | Decision | Status |
|---|---|---|
| [0001](0001-no-backend-file-sync.md) | No backend; sync through a JSON file in the user's cloud storage | accepted |
| [0002](0002-saf-instead-of-drive-api.md) | Storage Access Framework instead of the Google Drive API | accepted |
| [0003](0003-merge-by-version-counter.md) | Record-level merge by version counter, timestamp and device ID | accepted |
| [0004](0004-qr-code-format.md) | QR code content `HD\|<number>\|<uuid>` | accepted |
| [0005](0005-multi-module-clean-architecture.md) | Multi-module build with convention plugins and a pure Kotlin domain module | accepted |
| [0006](0006-library-choices.md) | DataStore for settings, kotlinx-serialization for JSON, ZXing for QR images | accepted |
| [0007](0007-feature-modules-from-the-start.md) | One module per feature from the first screen on | accepted |
| [0008](0008-inspection-hive-by-date.md) | An inspection stores the hive of the placement on its date | accepted |
| [0009](0009-withdrawal-from-treatment-end.md) | Withdrawal period counted from the optional end of the treatment | accepted |
| [0010](0010-deleted-references-and-cascade-restore.md) | Hard and soft references; cascade restore when a deletion is cancelled | accepted |
| [0011](0011-github-instead-of-codeberg.md) | GitHub instead of Codeberg for repository and issues | accepted |
| [0012](0012-github-actions-ci.md) | GitHub Actions runs `./gradlew test` on every push and pull request | accepted |
| [0013](0013-release-apk-from-ci.md) | Signed release APK built by GitHub Actions on `vX.Y.Z` tags | accepted |
| [0014](0014-release-notes-from-changelog.md) | Release notes from `CHANGELOG.md`, written for users, in German and English | accepted |
| [0015](0015-scan-opens-colony.md) | A scan of an occupied hive opens its colony, an empty hive opens the hive | accepted |
| [0016](0016-season-periods-by-start-date.md) | Season default intervals as periods defined by their start dates | accepted |
| [0017](0017-no-sql-foreign-keys.md) | No SQL foreign keys in the local database; repositories enforce references | accepted |
| [0018](0018-navigation-3.md) | Navigation 3 with an app-owned back stack | accepted |
| [0019](0019-release-at-milestone-end.md) | A release with tag `v0.Y.0` at the end of every milestone with user-visible changes; other releases on request | accepted |
| [0020](0020-screenshots-per-release.md) | Screenshots rendered with Roborazzi on Robolectric, committed under `docs/screenshots/` and shown in the README before every tag | accepted |
| [0021](0021-no-overlapping-placements.md) | Placements of a hive or a colony do not overlap; they share at most the move day | accepted |
| [0022](0022-one-daily-alarm.md) | One exact alarm on the next day with something due; one notification per due item | accepted |
| [0023](0023-google-play.md) | Published on Google Play; the ML Kit barcode model is built into the app | accepted |
| [0024](0024-labels-in-advance.md) | Labels printed in advance for new hive numbers; the hive is created at the first scan | accepted |

## Writing a New Record
- File name: `NNNN-short-title.md`, numbered in order. Numbers are never reused.
- Status: `proposed`, `accepted`, `superseded by NNNN` or `rejected`.
- An accepted record is not edited in substance. A changed decision gets a new record that supersedes the old one.

Template:

```markdown
# NNNN – Title

Date: YYYY-MM-DD. Status: proposed.

## Context
What problem or force makes a decision necessary.

## Decision
What we do.

## Alternatives
What else was considered and why it was not chosen.

## Consequences
What becomes easier, what becomes harder, what follows from it.
```
