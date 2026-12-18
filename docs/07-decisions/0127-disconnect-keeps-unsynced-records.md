# 0127 – Disconnecting a Folder Never Removes Unsynced Records

Date: 2026-12-17. Status: accepted. Refines BU-08 and BU-14 of the [business area](../02-features/business-area.md).

## Context
"Disconnect business folder" removed every business record from the device, also the ones never synced ([#300](https://github.com/oswin02/HiveDirector/issues/300)). The same held for removing the records of other persons when a person folder was disconnected. The folder does not hold those records, so they were lost for good, and the cleanup of the attachments then deleted the receipt files. A sync running at the same moment could also write removed rows back.

## Decision
- **Business folder (BU-18).** While business records on this device are not synced (SY-30), the disconnection removes nothing and keeps the folder connected; the sync screen says to sync first. Business records refer to each other (sales and their lines, bookings and their receipts), so a partial removal is not offered.
- **Records of other persons (BU-19).** Hours and trips are independent records: the synced ones are removed, the unsynced ones stay, and the sync screen says how many stayed.
- **No race.** The removal and a sync run wait for each other (one lock of the sync service).

## Alternatives
- **Sync first, then remove:** the sync can fail (folder lost); the removal would then have to wait or remove anyway. Rejected as the only path; the user can sync and try again.
- **Warn in the dialog and remove anyway:** still loses the records. Rejected.

## Consequences
- A business folder that cannot be reached any more cannot be disconnected while unsynced business records exist; the user connects it again or chooses another folder, and the records are written there.
