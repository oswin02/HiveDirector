# 0039 – A Sync Run Without Changes Stops After Reading the File

Date: 2026-11-02. Status: accepted.

## Context
The app syncs when it is opened, after every local change and on request. Most of these runs change nothing: the file is still the one this device wrote, and no record changed. With the reference data of a large operation (LO-02) such a run still decodes about 16 MB of JSON, reads all 38,800 records from the database, merges and compares them. On a developer machine this takes about 0.9 s, on the CI runner just over the 2 s of LO-02, and on a weak phone it would take longer still.

## Decision
After a successful run, the device remembers a fingerprint of the file as it is now in the folder (SHA-256 of its text with the format version) and this device's `lastSyncAt` in that file. They are device state, not in the backup.

A later run reads the file and stops right there, as a successful sync, when all of these hold:
- the file has the remembered fingerprint,
- no local record changed since the last sync (`version` = `syncedVersion` everywhere),
- this device's `lastSyncAt` in the file is less than a day old.

Nothing is merged, saved or written, and the notices of the last sync stay. Otherwise the run goes on as before and remembers the new fingerprint at its end. A run whose file reads back differently forgets it; a run that stops with an error leaves the folder unchanged, so what was remembered stays true.

## Alternatives
- **Faster decoding** (typed deserialisation instead of a JSON tree, a faster date parser): saves maybe a third of the time, every run still reads all records, and the checks for damaged files would have to be rebuilt. Kept in mind for runs with changes.
- **Compare the file's modification time instead of its content:** cheaper, but cloud folders do not report it reliably. Rejected.
- **More time for the test on the CI runner:** keeps the slow run. Rejected.

## Consequences
- A run without changes costs reading the file, one hash and one count in the database.
- Tombstones older than 180 days are removed in the next full run, at the latest after a day.
- After an app update the fingerprint includes the new format version, so the first run is a full one.
