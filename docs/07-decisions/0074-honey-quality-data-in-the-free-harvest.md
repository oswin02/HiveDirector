# 0074 – Honey Quality Data Lives in the Free Harvest, the Limits Live in Code

Date: 2026-11-14. Status: accepted. Applies to milestone M26 ([honey quality](../02-features/honey-quality.md)).

## Context
Beekeepers who sell honey under the Qualitätszeichen Südtirol must meet the limits of the Pflichtenheft Honig (Dekret Nr. 21152/2018), have the honey analysed once a year, number their labels, keep an operation book and prove the origin. The app already records removals, extractions, batches and containers ([ADR 0055](0055-honey-removal-at-the-colony-batch-after-the-extraction.md), [ADR 0057](0057-extractions-and-containers.md)). The question is where the quality data belongs, and whether the limits are data or code.

## Decision
- **The quality data is part of the honey harvest** (`:feature:harvest`, the beekeeping file), free of charge. It is not a business module and not behind the premium gate ([ADR 0036](0036-business-area-is-premium.md), [ADR 0071](0071-premium-gate-as-a-port-open-as-a-preview.md)): it is the duty of every beekeeper who uses the mark, not a tool for staff and money.
- **New records of the batch:** `HarvestAnalysis`, `HarvestFilling` and `HarvestLiquefaction`, each with the batch as hard parent, and `HarvestCleaning` for the cleaning of the extraction room, which belongs to no batch because one cleaning serves a whole day of work; `HarvestBatch` gets `qualityClass` and `qualityMark`. They are synced in the beekeeping file (format 11), not in a person file.
- **Lab reports are attachments** with a new kind `LAB_REPORT` and a hard parent `analysisId`, handled by the machinery of M24 ([ADR 0069](0069-attachments-as-files-next-to-the-sync-file.md)). The section that shows receipts moves from `:feature:register` to `:core:ui` so that both features share it ([ADR 0073](0073-dependency-rules-are-checked-in-the-build.md)).
- **The limits are a table in `:core:model`** (`HoneyLimits`), not synced data and not editable by the beekeeper. A change of the Pflichtenheft is a change of the app. The verdict of a value is calculated, never stored; a change of the class or the mark changes the verdicts at once.
- **The app records, hints and checks; it does not certify.** It never says that a batch may carry the mark.
- **The operation book is a PDF** from `TextPagePdf` and `ReportPages` like the register and the logbook; its pages are tested as geometry because Robolectric cannot write PDFs.

## Alternatives
- **Business area, premium:** the same machinery, but a beekeeper without staff would have to pay for a duty of the law and the mark. Rejected.
- **Limits as editable settings:** flexible for other marks, but wrong values would make a lab report look fine. Rejected; another mark gets its own table later.
- **Analysis values as one note or only the lab report as a file:** no check against the limits, no hint, nothing for the book. Rejected.
- **A module of its own, `:feature:quality`:** it would need the batch screens of `:feature:harvest`, and features must not depend on each other. Rejected; a package `quality` in `:feature:harvest` is enough.

## Consequences
- Every beekeeper gets the batch quality data, also without the mark; without the switch the legal limits apply.
- Sync format 11 and database version 12; an old app asks for an update.
- The harvest module grows; if it becomes too large, the quality screens can move to a module that depends on the model only, with the batch screens linking to it through the navigation.
- Rules of other marks ("Bio", "Roter Hahn") are not covered and need their own decision.
