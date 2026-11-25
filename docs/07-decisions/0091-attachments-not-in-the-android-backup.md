# 0091 – Attachments Stay Out of the Android Backup, the Sync Screen Warns Before the Limit

Date: 2026-11-25. Status: accepted. Extends [0026](0026-android-backup-without-device-state.md). Answers [#240](https://github.com/oswin02/HiveDirector/issues/240).

## Context
Android's automatic backup accepts about 25 MB per app (to be confirmed on a device). Above it nothing is backed up, and the user is not told. The database alone is 54.6 MB with the ten-year reference data, 17.2 MB with three years, about 5.4 MB more per year ([ADR 0089](0089-reference-data-of-ten-years.md)), without business data and attachments. A large operation reaches the limit after four to five years. Photos and receipts, which are in the sync folder ([attachments](../02-features/attachments-and-register.md)), would use up the room first.

## Decision
- **Attachments out of the backup.** `files/attachments` is excluded from the cloud backup and the transfer to a new phone, next to the device state (SY-21). A restored app loads the files it needs from the sync folder (AT-05).
- **Warning on the sync screen.** When the database file (with its write-ahead log) is larger than 20 MB, the sync screen shows a notice: Android's backup may not carry the records any more, the sync folder is the backup (SY-29). 20 MB is 80 % of the assumed limit. The notice names no figure of Android, because the limit is not confirmed.

## Alternatives
- **Back up the attachments too:** simplest, but they fill the limit sooner and the backup then fails for everyone with many photos. Rejected.
- **Shrink the database** (fewer reference years): lowers the data for everybody to defer a limit that a growing operation reaches anyway. Not decided here, see [ADR 0089](0089-reference-data-of-ten-years.md).
- **A notice at the limit only:** Android gives no signal when the backup fails; the size is the only hint. Rejected.

## Consequences
- Without a sync folder, photos and receipts are not in the Android backup either and are lost with the phone, as AT-07 already says.
- With a sync folder, a new phone shows "Loading" for each attachment until the sync has brought the file (AT-05).
- The size check opens no file content and reads only the length of the database files.
