# 0025 – Proprietary License

Date: 2026-11-01. Status: replaced by [0082](0082-open-source-under-apache-2.md).

## Context
The vision and [ADR 0001](0001-no-backend-file-sync.md) described HiveDirector as free software under the GNU GPL v3.0. During M6 the project owner replaced the `LICENSE` file with a proprietary license (all rights reserved), and the README followed. The about screen (AB-03) and the store listing need one answer.

## Decision
HiveDirector is proprietary software. The `LICENSE` file in the repository is the license; the app shows it word for word (AB-03). Third-party components keep their own licenses and are listed in the app (AB-04, [ADR 0027](0027-third-party-notices-from-build.md)). The sync file stays open, documented JSON ([sync format](../04-architecture/sync-format.md)), so beekeepers are never locked in.

*Changed 2026-11-12:* sections 6 and 7 of the license say that the exclusion of warranty applies only as far as the law permits, and name liability for defective products towards natural persons as one that cannot be limited (Directive (EU) 2024/2853, products placed on the market from 2026-12-09).

## Alternatives
- **GNU GPL v3.0, as first planned:** anyone could build, change and pass on the app, provided the source stays open. It does not fit the owner's plans for distribution and possible paid terms. Rejected.
- **A permissive license (MIT, Apache 2.0):** even fewer restrictions than the GPL. Rejected for the same reason.

## Consequences
- The vision's principle "free software" becomes "open data": the data format stays open even though the app is not.
- F-Droid is ruled out for good, not only because of ML Kit ([ADR 0023](0023-google-play.md)).
- Every library must have a license that allows use in a proprietary app; the GPL is excluded for libraries. The generated license list (AB-04) makes this visible.
