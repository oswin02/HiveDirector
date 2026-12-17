# 0126 – Sync Files Are Written Under a Temporary Name, and a Damaged File Can Be Rebuilt

Date: 2026-12-17. Status: accepted. Extends [ADR 0002](0002-saf-instead-of-drive-api.md) and [ADR 0069](0069-attachments-as-files-next-to-the-sync-file.md).

## Context
The sync file and the attachment files were overwritten in place (mode `"wt"`, [#301](https://github.com/oswin02/HiveDirector/issues/301)). An interrupted write (process killed, network drop of the cloud app) left a truncated file. A truncated main file shows "Sync file damaged" on every device, and SY-07 forbids writing, so sync stayed blocked until the device that broke it synced again: never, if that phone is gone. A truncated attachment was never written again, because the push only checked whether the name existed.

## Decision
- **Temporary name, then rename.** A file is written as `<name>.tmp` and then renamed to `<name>`: the old file is deleted just before the rename. A `.tmp` file left by an earlier run is deleted first. `.tmp` files are no conflict copies (they do not end in `.json.gz`).
- **Without rename.** A folder app that cannot rename (the document has no `FLAG_SUPPORTS_RENAME`) gets the file written in place, as before; the temporary file is removed.
- **Attachments.** An attachment file in the folder whose size differs from `sizeBytes` of its record is written again; the listing of the folder gives the size with the time of change.
- **Rebuild.** When the beekeeping file is damaged (SY-07), the sync screen offers "Rebuild sync file" (SY-34). After a confirmation, the sync runs as if there were no main file and writes a new one from this device's records. Records of other devices that are missing come back with their next sync, because a record that only the device has is taken over as it is (merge rule 3). The year files and conflict copies are read as usual.

## Alternatives
- **Keep a backup copy of the last good file:** doubles the uploads of every sync and needs a rule for which copy wins. Rejected.
- **Rebuild automatically:** a file that is damaged because a newer or a foreign app wrote it would be overwritten without asking. Rejected; the user decides.

## Consequences
- Between the delete and the rename the main file is missing for a moment. A device that syncs exactly then starts from an empty file (`Missing`) and merges its own records; nothing is lost, because every device keeps its records.
- Tests (fake document provider): an interrupted write leaves the old file intact; no `.tmp` is left; a provider without rename gets the file in place; an attachment of the wrong size is written again; the rebuild writes a readable file.
