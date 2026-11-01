# HiveDirector – Open Questions

As of: 2026-11-01. Status: draft.

All open points in one place. When a question is answered, move the answer into the right document (and a decision record if there were real alternatives), then delete the question here.

## MVP
- **Overlapping placements from sync (M8):** Local writes reject overlapping placements (HM-38, [ADR 0021](../07-decisions/0021-no-overlapping-placements.md)). Two devices can still create placements that overlap after a merge. Are they shown as a notice like two open placements (HM-35), and how is "hive on a date" (IN-06) decided for that period?

- **Android backup (M9):** The manifest allows Android's automatic backup, which copies the app data, including the database, into the user's Google account backup. Is that wanted, given that data otherwise stays on the phone and in the user's own sync folder? Lint also asks for data extraction rules on Android 12 and newer. Issue [#59](https://github.com/oswin02/HiveDirector/issues/59).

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

### EXT-08 Templates, Batch Scanning and Quick Actions
- Which kinds of actions do templates cover: treatment, feeding, reminder, short inspection, others?
- May a treatment template store the withdrawal days? The app never suggests them (RM-11); a template would carry the beekeeper's own value from the label, but this needs a deliberate decision.
- Is every scanned colony saved at once, or can the dose or date be corrected per colony before saving?
- Can a whole batch be undone, e.g. after scanning the wrong hives?
- How does a scan of an empty hive or a hive without an active colony behave in batch mode?

### EXT-09 Hive Types
- Which types are predefined, and in which order?
- Are own types a synced list shared by all devices, or entered as free text per hive?
- Does the type appear on the QR label, and does it change anything else, e.g. the number of frames for brood frames (IN-04)?

### EXT-10 Apiary Location and Navigation
- Which map: an open map such as OpenStreetMap, or Google Maps with an API key?
- Precise or approximate location permission, and is the position only taken on request?
- Does the map need to work offline at remote apiaries?
- Navigation: always ask Android which map app to use, or remember the beekeeper's choice?
