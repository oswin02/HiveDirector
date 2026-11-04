# 0024 – Labels Printed in Advance; the Hive Is Created at the First Scan

Date: 2026-11-01. Status: accepted. The offer at the first scan also asks for the colony since 2026-11-04 ([ADR 0040](0040-scan-sets-up-hive-and-colony.md)).

## Context
Labels could only be printed for hives that already exist (QR-10). A beekeeper who prepares many new hives wants to print a page of labels at once, stick them on, and record each hive only when it is set up. A scan of an unknown UUID showed a notice and created nothing (QR-24).

## Decision
- The app prints labels for a range of new hive numbers: a prefix and consecutive numbers with leading zeros, e.g. `V-001` to `V-024` (QR-19). Each label carries a new random UUID in the usual format `HD|<number>|<UUID>` ([0004](0004-qr-code-format.md)). Numbers already used by a live hive are skipped. Nothing is stored when printing.
- A scan of a valid code whose UUID belongs to no hive offers to create the hive with the number and the UUID from the code (QR-25). Name and apiary can be added at once. After saving, the hive detail opens.
- If a live hive already has that number (ignoring case, HM-12), the hive is not created. The notice names the hive that has the number; the beekeeper renames it first or puts the label aside.
- A code of a deleted hive and a code in another format still only show a notice (QR-24).

## Alternatives
- **Create the hives when printing:** every printed label would show up as a hive, also the ones that are never used or get lost. Rejected.
- **Suggest another free number when the number is taken:** the hive could be created at once, but the label would show a different number than the stored one for good (QR-23 hint on every scan). Rejected by the project owner.
- **Store the printed codes as reserved numbers:** would prevent the taken-number case, but adds a new synced record type for little gain. Rejected.

## Consequences
- Two devices scanning the same label create the same UUID; the sync merges them into one hive ([0003](0003-merge-by-version-counter.md)).
- A label that is lost costs nothing; its UUID is simply never used.
- A taken number blocks the label until the other hive is renamed.
