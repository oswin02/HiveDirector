# 0069 – Attachments as Files Next to the Sync File

Date: 2026-11-12. Status: accepted.

## Context
Photos per inspection (EXT-06) and receipts for the treatment register (EXT-03) are binary files. The sync file is compact JSON in one gzip file ([ADR 0032](0032-sync-format-2.md)); every sync reads and writes all of it, so images inside would make each run slow and the file huge. The owner wants photos and receipts on all phones of the operation (2026-11-12), at most 10 photos per inspection, shrunk to 1600 px.

## Decision
- A synced record `Attachment` holds the metadata: what it belongs to (`inspectionId` or `purchaseId`), the kind, `hash` (SHA-256 of the content), the file type, the size and the position. The content is a file `attachments/<hash>.<ending>` in the sync folder, next to the sync file.
- A device writes the file before it writes the sync file that lists it, and loads missing files after a merge. A file that no record refers to is removed from the folder only a week after its last change, so a file that another device has just written is not lost. Files are named by their content, so they never change and two phones writing the same file do not conflict.
- Photos are shrunk when added (1600 px, JPEG 85, no EXIF); receipt images to 2000 px; PDFs up to 10 MB are kept as they are. The treatment register is a second record `MedicinePurchase`; `Treatment` gets a soft reference `purchaseId`.
- Sync format 9 (files of format 8 are upgraded with no attachments). The register PDF is made with Android's `PdfDocument`; no OCR.

## Alternatives
- **Images as Base64 in the sync file:** one file, but 33 % larger, and each sync would read and write all images. Rejected.
- **Photos on the device only:** simple, but helpers do not see them and a lost phone loses them. Rejected by the owner.
- **A second sync file per attachment area:** the areas of format 2 are for people and business data, and a file per area is still merged as a whole. Rejected.
- **Unlimited photos in the original size:** 3 to 8 MB per photo would fill the cloud folder within a season. Rejected.

## Consequences
- The cloud folder grows with every photo (about 300 to 500 KB each). The sync screen shows the amount (AT-10); a file is removed when no record refers to it any more (AT-08).
- A phone without a sync folder keeps its attachments only on itself. The app says so once (AT-07); whether they come with Android's backup depends on its size limits and is not promised.
- A file in the folder that the cloud provider has not delivered yet shows a placeholder until a later sync (AT-05).
- A new record kind needs a new `ErrorArea` and an entry in `RecordChangeTrail.TABLES` (see CLAUDE.md, error log).
- Premium business receipts (EXT-11) use the same attachments later.
