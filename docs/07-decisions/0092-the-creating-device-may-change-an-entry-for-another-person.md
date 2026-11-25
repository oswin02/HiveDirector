# 0092 – The Creating Device May Change an Entry It Made for Another Person

Date: 2026-11-25. Status: accepted. Extends [0070](0070-person-folders-and-vehicles-in-the-beekeeping-file.md). Answers [#239](https://github.com/oswin02/HiveDirector/issues/239).

## Context
A time entry or a trip may be made for another person (TT-01, VL-02). TT-06 and VL-07 allow changes only on the device of the entry's person, so the device that made the entry opened it read-only straight afterwards and could not correct a typing error. The hours of a person must still stay with that person: nobody else may change them.

## Decision
- **New field `createdBy`** (UUID, the device ID, optional) on `TimeEntry` and `Trip`. It is set once when the entry is made and never changes, also not when the entry is edited or merged.
- **Rule.** An entry can be changed and deleted on the device whose person is the person of the entry, and on the device in `createdBy`. Every other device opens it read-only (TT-06, VL-07).
- **Existing entries** get no `createdBy`; for them only the rule of the person holds. This is right because before this change an entry could only be made for the device's own person.
- **Sync.** `createdBy` is part of the record in the file of the person of the entry (ADR 0070); the merge by version is unchanged. The creating device sees the entry again only when it has connected that person's folder, as before.

## Alternatives
- **Anyone may change everything:** simple, but it undoes TT-06 and the protection of the hours of a person. Rejected.
- **A list of devices allowed per person:** more control, but needs a screen to keep the list and a record of its own. Rejected as too large for the gain.
- **Remembering the creating device only locally:** no format change, but it is lost with the phone and does not hold on a second device of the same user. Rejected.

## Consequences
- Database version 25 adds the column empty; sync format 25 adds `createdBy` to time entries and trips; a file of format 24 is upgraded with `null`.
- `createdBy` is a device ID, not content of a record; the error log never contains it.
- A device that is reset gets a new device ID and loses the right to change entries it made before. The owner's device can still do it.
