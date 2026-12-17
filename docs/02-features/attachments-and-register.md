# Feature – Attachments, Photos and Treatment Register

As of: 2026-12-17. Status: binding. Taken up from the backlog (EXT-06, EXT-03 and the shared foundation "attachments") for milestone M24 on 2026-11-12. Extended on 2026-11-12: the purchase can be named once in the batches of treatments (TR-09). Decisions of the owner: attachments are synced; photos are taken directly in the app (2026-11-12); at most 10 photos per inspection, shrunk to 1600 px; receipts are attached, not read (no OCR); the register is the beekeeper's own documentation, not an official format ([ADR 0069](../07-decisions/0069-attachments-as-files-next-to-the-sync-file.md)).

Photos and receipts are files, and files do not belong in the sync file. They lie in a folder `attachments` next to it and are referenced by a synced record. The beekeeper photographs what they see at a colony and keeps the proof of purchase for their medicines. The treatment register lists the measures against varroa that are recorded as treatments. Everything belongs to the beekeeping and stays free ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)).

## User Stories
- As a beekeeper at the hive, I take a photo of the brood frame and it is part of the inspection.
- As a beekeeper, my helper sees my photos on their phone after the next sync.
- As a beekeeper, I keep the receipt of every medicine I bought and link it to the treatments, the measures against varroa.
- As a beekeeper, I print or hand over the year's treatments with batch numbers when somebody asks for them.

## Acceptance Criteria

### Attachments
| ID | Criterion |
|---|---|
| AT-01 | A file the beekeeper adds is copied into the app's own storage. The original (gallery, files) is never changed or deleted. |
| AT-02 | A photo is shrunk to at most 1600 pixels on its longer side and stored as JPEG (quality 85). The stored file carries no EXIF data, so neither the time nor a location of the picture leaves the phone. |
| AT-03 | A receipt may be an image or a PDF. An image is shrunk to at most 2000 pixels on its longer side and stored as JPEG; a PDF is stored unchanged and may be up to 10 MB. Other file types, and a PDF over 10 MB, are refused with a message that says why. |
| AT-04 | With a sync folder, each file is written to the subfolder `attachments` next to the sync file, named by the SHA-256 hash of its content and its ending (`<hash>.jpg`, `<hash>.pdf`). The file is written before the sync file lists it. Two attachments with the same content share one file. |
| AT-05 | After a merge, the files that the attachments in the sync file name and this phone does not have are loaded from the folder, as far as the attachment changed within the period the beekeeper chose (AT-13). Until a file has arrived, the attachment shows a placeholder "Loading". When loading fails (no connection, folder lost), the next sync tries again and the error goes to the error log. |
| AT-06 | A loaded file is checked against its hash. A file that does not match is discarded; the attachment shows "Attachment damaged" and the problem goes to the error log. |
| AT-07 | Without a sync folder, attachments stay on the phone. When the first one is added, the app says that photos and receipts are lost with the phone unless sync is switched on, and offers to set it up. The message is shown once. Attachments are not in Android's backup either (SY-29, [ADR 0091](../07-decisions/0091-attachments-not-in-the-android-backup.md)). |
| AT-08 | The beekeeper can remove an attachment after a confirmation. When no attachment record, live or deleted, refers to a file any more, the file is removed from the phone and, a week after its last change, from the folder `attachments` (the phone that wrote it lists it in the sync file a little later). |
| AT-09 | Deleting an inspection, a colony (with its inspections), a medicine purchase, a Körung result or a queen (with her results) deletes its attachments with it; cancelling that deletion by a later change brings them back with it (SY-18). |
| AT-10 | The sync screen shows how many attachments this phone has and how much space they use, and how many are still to be loaded. Attachments outside the period that wait for a tap are counted apart. |
| AT-11 | Photos and receipts are taken with the camera in the app, which uses the camera permission the scanner has; files come from the system picker. No further permission is asked, and the scanning library of Google (ML Kit) takes no part, so its consent (QR-55) does not apply. The privacy note says that the camera is used also for photos, and that photos and receipts stay on the phone and in the folder the beekeeper chose. |
| AT-12 | A sync file of the new format makes an older app ask for an update and not write (SY-08). A file of the format before is upgraded without attachments. |
| AT-13 | The settings of the sync offer the period for loading attachments by themselves: "This and last season" (default), "Last 3 years" or "All" ([ADR 0096](../07-decisions/0096-attachments-loaded-by-age-and-on-request.md)). It counts from the time of the last change of the attachment and is kept on this phone only. |
| AT-14 | An attachment outside the period is not loaded by a sync and shows "Tap to load". A tap loads that one file and checks its hash (AT-06); when it fails the attachment shows the placeholder again and the error goes to the error log. |
| AT-15 | A file loaded on request stays on the phone, and choosing a shorter period removes no file. A longer period loads the files now inside it with the next sync. |
| AT-16 | *Added 2026-12-17 ([#302](https://github.com/oswin02/HiveDirector/issues/302)):* A photo, receipt or paper added while a sync runs is never removed as a file no record refers to (AT-08): adding it and the cleanup of a sync wait for each other. |

### Photos per Inspection
| ID | Criterion |
|---|---|
| PH-01 | The inspection edit offers "Add photo": take one or several in a row with the camera in the app, or choose one or several from the gallery. Before the first photo the app explains why it asks for the camera, as the scanner does (QR-21). An inspection holds at most 10 photos; beyond that, a message says so. |
| PH-02 | The photos of an inspection are shown as a row of small pictures in the edit and in the inspection's details. A tap opens one full screen; swiping goes to the next. |
| PH-03 | A photo can be removed in the full-screen view after a confirmation (AT-08) and shared as a file with other apps. |
| PH-04 | A photo can be added to an inspection that is already saved, also one that came from another phone by sync. The photos keep the order in which they were added. |
| PH-05 | The colony history marks an inspection with photos and shows how many. |
| PH-06 | Adding a photo works without a connection and does not wait for a sync. |

### Treatment Register
| ID | Criterion |
|---|---|
| TR-01 | A medicine purchase has a product (required), an active ingredient, a batch number, a purchase date (required, not in the future), a supplier, a quantity as free text and notes. It is created and edited under "Treatment register" in the More area. |
| TR-02 | A purchase holds up to 5 receipts, each taken with the camera or chosen as an image or PDF (AT-03). |
| TR-03 | A treatment can name the purchase its medicine came from ("Medicine from"; for many colonies at once see TR-09). The list of purchases is sorted by date, newest first, and can be searched by product. Choosing a purchase fills an empty product with the purchase's product. The dose and the withdrawal period stay the beekeeper's entry: the app never suggests a withdrawal period. |
| TR-04 | The register shows one year, the current one first: all treatments of the year, the measures against varroa (date, colony, product, dose, withdrawal days, batch, supplier, person) and all purchases of the year (date, product, batch, supplier, quantity, number of receipts). The year can be changed. |
| TR-05 | The register is exported as PDF. It holds both lists of TR-04; receipts that are images follow as pages, receipts that are PDFs are listed by name. The PDF is made with Android's own classes, without a new library, and handed to the share sheet; nothing is sent by the app. |
| TR-06 | Register and PDF state that they are the beekeeper's own record and not the official register (AB-09). |
| TR-07 | Deleting a purchase keeps the treatments that name it; they show no purchase. Its receipts are deleted with it (AT-09). |
| TR-08 | Purchases, receipts and the link from a treatment are synced like all records (SY-01 to SY-21). |
| TR-09 | In the batches of treatments, the form for many colonies (WA-09), applying a treatment template to selected colonies (TP-20) and scanning with a treatment template (TP-21), the beekeeper can name the purchase once, "Medicine from"; every treatment of the batch gets it. The choice is optional and is not offered while there are no purchases. The dose and the withdrawal period stay the beekeeper's entry or the template's, never the purchase's (RM-11), and a template keeps its own product. |

## Out of Scope
- Reading text from receipts or photos (OCR), and recognising varroa on images (EXT-19).
- Photos on records other than inspections (colonies, hives, apiaries), and videos.
- The official register of an authority and its format (open point in the [backlog](../08-delivery/backlog.md#ext-03--treatment-register), AB-09).
- Compressing PDF receipts.
