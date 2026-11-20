# 0080 – Move and Set Up Hives at Once When Scanned

Date: 2026-11-20. Status: accepted. Changes WA-20 from [0063](0063-scan-hives-to-the-target-apiary.md).

## Context
"Move hives here by scan" (WA-20) collected the hives of other apiaries and opened the migration at the end; a label no hive was created for only showed a notice. Setting up a new operation, the beekeeper creates an apiary, opens it and scans one label printed in advance after the other (QR-19). Each label needed the offer of QR-25 with three taps, and the apiary had to be picked each time until QR-57. The owner wants to scan all hives of an apiary in one go, new ones and those of other apiaries, without a step per hive and without the migration form at the end.

## Decision
- "Move hives here by scan" acts at every scan. A hive of another apiary or without one moves to this apiary from today (WA-12); a label no hive was created for creates the hive with number, UUID and type of the code and a new colony without name, placed from today at this apiary, in one transaction as in QR-27.
- Starting the mode from the menu of the apiary is the confirmation for every scan in it; the scan outside this mode keeps asking (QR-25).
- "Done" shows a summary: how many hives were moved and how many were created.
- The date is always today. A hive moved by mistake is moved back with a migration (WA-12); a hive created by mistake is deleted (HM-14).

## Alternatives
- **Collect and open the migration at the end (ADR 0063):** shows the date and the count before anything moves, but adds a form for the usual case of today, and new hives cannot be part of it. Replaced.
- **A separate mode "Scan new labels" next to "Move hives here by scan":** keeps the move with confirmation, but gives two menu entries that both fill this apiary, and a label scanned in the wrong mode shows a notice. Rejected.
- **Ask once per new label (QR-25):** safe but three taps per hive, too slow for setting up dozens of hives. Rejected for this mode.

## Consequences
- The scanner moves hives itself through the hive repository; it no longer hands hive ids to the migration screen. The migration screen keeps its target parameter for its other callers or drops it if none is left.
- A wrong scan now changes data. The vibration, the counts and the summary make each change visible; the cyber resilience analysis names the mode as the one place where a scan creates records without a dialog.
