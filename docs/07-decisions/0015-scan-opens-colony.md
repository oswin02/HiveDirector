# 0015 – A Scan of an Occupied Hive Opens Its Colony

Date: 2026-10-30. Status: accepted.

## Context
The requirements and QR-22 said that a scan opens the scanned hive. The screens and the MVP flow "record an inspection" led from the scan to the colony detail instead. IN-08 asks for a new inspection in at most one further tap after the scan. At the hive, the beekeeper almost always wants the colony: its due date, an active withdrawal period, a new inspection or treatment. The hive itself matters mainly when it is empty.

## Decision
A valid code of a known hive (the UUID decides which hive, [0004](0004-qr-code-format.md)):

- Hive with exactly one open placement: the app opens the colony detail of the colony living in it. The current hive is shown there and opens in one tap (HM-33).
- Hive without an open placement: the app opens the hive detail and says that no colony lives in it (IN-09).
- Hive with several open placements (only possible through sync, HM-35): the app opens the hive detail with the notice, and does not pick a colony.

Criteria: QR-22, IN-08, IN-09.

## Alternatives
- **Always open the hive detail, with an "inspect" action there:** matches the earlier wording, but puts one screen between the scan and the colony, and due date and withdrawal period are not visible at once. Rejected.
- **Ask after each scan (hive or colony):** flexible, but one extra tap on every scan, against "fast at the hive". Rejected.

## Consequences
- The scan result handling needs the open placements of the hive.
- The hint for a differing hive number (QR-23) is shown on whichever screen opens.
- The colony detail must link to its current hive.
