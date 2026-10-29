# HiveDirector – Open Questions

As of: 2026-10-30.

All open points in one place. When a question is answered, move the answer into the right document (and a decision record if there were real alternatives), then delete the question here.

## MVP
- **Target store (M9):** Where is the app published: Google Play, F-Droid, or only as an APK? Affects the store listing, the release build and possibly the signing. Issue [#47](https://github.com/oswin02/HiveDirector/issues/47).

## After the MVP
Questions about the extensions in the [backlog](backlog.md). They need answers only when the extension is taken up.

### Shared Foundations
- **Attachments (EXT-03, EXT-06):** Store photos and PDFs as files in a subfolder next to the sync file, referenced by UUID and hash? Size limits and image compression?
- **Person:** Should a device remember "this is me" to pre-fill the person in new records?

### EXT-01 Time Tracking
- Which activity types? Fixed list or user-defined?
- Is a start/stop timer needed, or is entering a duration enough?

### EXT-02 Vehicle Logbook
- Only distances, or also costs and purpose for tax purposes?
- Does it have to meet the formal requirements of an official logbook (e.g. for tax authorities), or is it for internal use only?

### EXT-03 Treatment Register
- Does the register have to follow an officially required format (e.g. for veterinary inspections in Italy/South Tyrol), or is it for own documentation only?
- Should text from receipts be read automatically (OCR), or is attaching the image enough?

### EXT-04 Calendar
- Does the calendar replace, extend or only display the reminders and the due overview from the MVP?
- Export to the system calendar (e.g. iCal file) needed?

### EXT-05 Growing Degree Sum
- Is the assumed calculation (January × 0.5, February × 0.75, from March × 1, threshold 200 °C) the one you want?
- Data source: open weather data of the Autonomous Province of Bolzano – South Tyrol? Which stations?
- How often should data be fetched, and is a comparison with previous years needed?

### EXT-06 Photos per Inspection
- How many photos per inspection, and are they synced or kept on the device only?

## Resolved on 2026-10-29
Kept for one round so the changes are easy to follow; remove at the next review.

| Question | Answer | Recorded in |
|---|---|---|
| Records with a deleted parent | Stay hidden, listed in the sync notice; parent is not restored | [data model](../03-domain/data-model.md#deleting), SY-15 |
| Duplicate hive numbers and batch codes | Saving is rejected | HM-12, HV-02, [data model](../03-domain/data-model.md) |
| Warning when harvesting within the withdrawal period | No | HV-10 (removed) |
| Inspections only for `ACTIVE` colonies | No | IN-13 (removed) |
| First free label position | Yes | QR-12 |
| Hint when scanned number differs | Yes | QR-23 |
| Season default determined by | Today's date | RM-03, [data model](../03-domain/data-model.md#calculated-values) |
| Notification permission and rescheduling after reboot | Yes | RM-33, RM-34 |
| Settings storage, JSON library, QR generation | DataStore, kotlinx-serialization, ZXing | [ADR 0006](../07-decisions/0006-library-choices.md) |
| When to create feature modules | From the first screen on | [ADR 0007](../07-decisions/0007-feature-modules-from-the-start.md) |
| Rationale of ADRs 0001–0005 | Confirmed | [decision records](../07-decisions/README.md) |
| Navigation structure | Bottom bar (Colonies, Hives, Due, More) plus scan button | [screens and navigation](../05-ui/screens-and-navigation.md) |
| Quick presets for inspections | Not in the MVP | [vision](../01-product/vision.md#out-of-scope-for-the-mvp) |
| Sharing data | Within one operation via a shared sync folder: MVP. Between operations: out of scope | [vision](../01-product/vision.md#out-of-scope-for-the-mvp), SY-16 |
| Concurrent edits of one record | Merge rule unchanged, plus a "change overwritten" notice | SY-17, [sync format](../04-architecture/sync-format.md#merge), ADR 0003 |
| Withdrawal end reminder | Calculated only; reminder type `TREATMENT` removed | RM-12, [data model](../03-domain/data-model.md#reminder) |
| Hive status | `ACTIVE`/`RETIRED`; empty is calculated; no placement into `RETIRED` hives | HM-31, HM-34, [data model](../03-domain/data-model.md#hive) |
| Source of the 180-day check | `lastSyncAt` in the sync file | [sync format](../04-architecture/sync-format.md#tombstone-cleanup) |
| App icon and colours | Dynamic colour with honey-yellow fallback; icon in M9 | [screens and navigation](../05-ui/screens-and-navigation.md#principles) |
| Review of data model and sync format | Both set to `binding` | [data model](../03-domain/data-model.md), [sync format](../04-architecture/sync-format.md) |
| Hive of an inspection | Hive of the placement on the inspection date | IN-06, [ADR 0008](../07-decisions/0008-inspection-hive-by-date.md) |
| Start of the withdrawal period | Optional treatment end date; counted from it if set | RM-12, RM-15, [ADR 0009](../07-decisions/0009-withdrawal-from-treatment-end.md) |
| Which reference is the "parent" | Hard and soft references; only hard references cascade and hide | [data model](../03-domain/data-model.md#references), [ADR 0010](../07-decisions/0010-deleted-references-and-cascade-restore.md) |
| Cancelled deletion of a parent | Children deleted in the same cascade come back | SY-18, [ADR 0010](../07-decisions/0010-deleted-references-and-cascade-restore.md) |
| Deleting a hive with history | Allowed without open placement; history shows "deleted hive" | HM-18 |
| Placement rules | Only `ACTIVE` colonies; start not in the future; end not before start; status may return to `ACTIVE` | HM-27, HM-36, HM-37 |
| Value ranges | `queenYear` 2000 to current year; coordinates ±90/±180; hive number 1–32 characters; treatment start not in the future | HM-04, HM-17, HM-26, RM-14 |
| Uniqueness of hive numbers and batch codes | Ignoring case | HM-12, HV-02 |
