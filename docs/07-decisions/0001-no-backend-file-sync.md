# 0001 – No Backend; Sync Through a File

Date: 2026-10-19. Status: accepted.

## Context
Beekeepers want their data on more than one device. A custom server would mean accounts, hosting costs, operations and responsibility for personal data. The app is maintained by one person. *(Originally "free software"; the license changed, see [ADR 0025](0025-proprietary-license.md).)*

## Decision
There is no HiveDirector backend and no HiveDirector account. Data lives in a Room database on each device. Devices share data through one JSON file (`hivedirector-sync.json`) in a folder of the user's own cloud storage. Sign-in is whatever the cloud storage itself requires.

## Alternatives
- **Own backend with accounts:** best sync experience, but costs, operations and data protection duties. Rejected.
- **Firebase or a similar BaaS:** less operations, but still an account and a third party holding the data. Rejected.
- **No sync:** simplest, but users with two devices or a device change would lose data. Rejected.

## Consequences
- The merge must be done on the device and must be deterministic (see [0003](0003-merge-by-version-counter.md)).
- There is no file locking, so concurrent writes must be harmless (see [sync format](../04-architecture/sync-format.md#concurrent-writes)).
- The file is open JSON, so users are never locked in. Since sync format 2 it is compressed with gzip and split into areas ([ADR 0032](0032-sync-format-2.md)).
- Sync only happens while the app runs.
