# 0096 – Attachments Loaded by Age and on Request

Date: 2026-11-26. Status: accepted.

## Context
After every merge a device loads every attachment of the folder that it does not have (AT-05, [ADR 0069](0069-attachments-as-files-next-to-the-sync-file.md)). For an operation with ten years of records and ten people, every phone would hold all photos and receipts of all years, although a helper at the apiary needs the pictures of the running season. The review of 2026-11-17 left this open ([#190](https://github.com/oswin02/HiveDirector/issues/190)).

## Decision
- A device loads automatically only the attachments that changed within a period set on the device: **this and the last season** (default), **the last 3 years**, or **all**. The age of an attachment is the time of its last change (`updatedAt`); no field is added, so no new sync format.
- An attachment outside the period is not loaded. It shows "Tap to load"; a tap loads that one file from the folder (hash check as before, AT-06). Loading fails without a connection and is tried again by the next tap.
- A file loaded on request stays on the phone. Changing the period to a shorter one removes no file.
- The sync screen counts the attachments still to be loaded automatically and those that wait for a tap (AT-10).
- Writing is unchanged: a device writes the files it adds and does not load others for that (AT-04).

## Alternatives
- **Only on request:** least space, but a helper has to tap every photo of the running season. Rejected.
- **Always everything (before):** simple, but grows without limit on every phone. Rejected for large operations.
- **A date field on the attachment (date of the inspection):** more exact than `updatedAt`, but needs sync format 25 and an upgrade of old files. Rejected; an attachment is hardly changed after it is added.

## Consequences
- A helper may see "Tap to load" for old photos, and needs a connection to the folder to see them.
- Removing the files that no record refers to (AT-08) is unchanged.
- The setting is per device and not synced.
