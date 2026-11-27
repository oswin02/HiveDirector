# Feature – Hive Management

As of: 2026-11-27. Status: binding. Derived from the requirements and the data model; criteria beyond them were confirmed by the project owner on 2026-10-29.

Covers apiaries, hives, colonies and placements. Fields and rules: [data model](../03-domain/data-model.md). Terms: [glossary](../01-product/glossary.md).

## User Stories
- As a beekeeper, I create my apiaries, so I can see which hives stand where.
- As a beekeeper, I create a hive with a number, so it gets a QR code I can stick on it.
- As a beekeeper, I create a colony and place it in a hive, so inspections are linked to the right bees.
- As a beekeeper, I put a colony into an empty hive right from the hive, a new colony or one I recorded without a hive.
- As a beekeeper, I pick a hive for a colony by scanning its label instead of searching a list.
- As a beekeeper, I move a colony to another hive, and the history of where it lived is kept.
- As a beekeeper, I mark a colony as dead, merged, sold or absconded, so it no longer gets reminders.
- As a beekeeper, I see a colony's open tasks and latest inspections at a glance, also after years of records, and find everything else in its history.

## Acceptance Criteria

### Apiaries
| ID | Criterion |
|---|---|
| HM-01 | An apiary can be created with a name only. Location text, coordinates and notes are optional. |
| HM-02 | Latitude and longitude are either both set or both empty. Saving with only one of them is rejected with a message. |
| HM-03 | Deleting an apiary keeps its hives; their open stays at the apiary end on that day and stay in their history. *Changed 2026-11-02:* previously their `apiaryId` was cleared (WA-11). |
| HM-04 | Latitude must be between −90 and 90, longitude between −180 and 180. Other values are rejected with a message. |

### Hives
| ID | Criterion |
|---|---|
| HM-10 | A hive can be created with a number only. Its status starts as `ACTIVE`. |
| HM-11 | A hive number containing `\|` is rejected with a message. |
| HM-12 | A hive number already used by another live (not deleted) hive on the device, ignoring case, is rejected with a message. |
| HM-13 | Two live hives with the same number that arrive through sync are both kept and shown with a warning. |
| HM-14 | When a hive is created, its label can be printed at once (QR-10, see [QR codes](qr-codes-and-labels.md)). *Changed 2026-11-07:* the hive detail no longer shows the QR code; it took much room and was of no use, as the code is read from the label. |
| HM-15 | The hive's display name is `name`, or `number` if `name` is empty. |
| HM-16 | A hive with an open placement cannot be set to `RETIRED` or deleted. The app explains why. Deleting several selected hives (LF-21) stops all of them when one holds a colony. |
| HM-17 | A hive number is trimmed and must have 1–32 characters. Other values are rejected with a message. |
| HM-18 | Deleting a hive keeps its closed placements and the inspections that reference it. They show "deleted hive". |

### Colonies
| ID | Criterion |
|---|---|
| HM-20 | A colony can be created without a name; all its fields are optional. Its status starts as `ACTIVE`. *Changed 2026-11-02:* previously the name was required; a colony without a name is shown by the number of its hive (LO-08). |
| HM-21 | When creating a colony, the user can place it directly in a hive that has no open placement. |
| HM-22 | `inspectionIntervalDays` accepts 1–60 or empty. Other values are rejected. |
| HM-23 | The queen marking colour is shown, calculated from the queen's year (1/6 white, 2/7 yellow, 3/8 red, 4/9 green, 5/0 blue). Without a year no colour is shown. *Changed 2026-11-18:* the year belongs to the colony's current queen since M28 (QN-02, QN-16). |
| HM-24 | When a colony leaves `ACTIVE`, its open placement is closed with today's date. |
| HM-25 | Deleting a colony also deletes its placements, inspections, treatments and tasks (up to 0.11: reminders). Harvest entries stay and show "deleted colony". Several selected colonies are deleted the same way, all or none (LF-21). |
| HM-26 | The queen's year accepts 2000 to the current year or empty. Other values are rejected. *Changed 2026-11-18:* the year is a field of the queen since M28 (QN-01), no longer of the colony. |
| HM-27 | The colony status can change between any two values, including back to `ACTIVE`. Returning to `ACTIVE` does not reopen a placement. |

### Placements
| ID | Criterion |
|---|---|
| HM-30 | Moving a colony closes the old placement and opens a new one on the same date, in one transaction. Either both changes are saved or neither. |
| HM-31 | A colony cannot be placed in a hive that already has an open placement or is `RETIRED`. |
| HM-32 | A colony has at most one open placement. |
| HM-33 | The colony shows its current hive (the hive of the open placement) and its placement history. |
| HM-34 | The hive shows its current colony, or that it is empty, and its placement history. Empty is calculated from placements, not stored. |
| HM-35 | Two open placements for the same colony or hive arriving through sync are shown as a notice. The app does not resolve them automatically. |
| HM-36 | A placement's start date is not in the future, and its end date is not before its start date. Other values are rejected. |
| HM-37 | Only `ACTIVE` colonies can be placed in a hive. |
| HM-38 | Placements of the same hive, or of the same colony, do not overlap. They may share only the move day, on which one ends and the next starts. A placement that would overlap is rejected with a message ([ADR 0021](../07-decisions/0021-no-overlapping-placements.md)). |
| HM-39 | An empty hive that is not `RETIRED` offers "Put in colony" with two choices: a new colony, which opens the colony form with this hive already chosen (HM-21), or an existing active colony without a hive, picked from a searchable list and placed from a date that defaults to today (HM-36) ([ADR 0040](../07-decisions/0040-scan-sets-up-hive-and-colony.md)). The existing colony is offered only when there is one; otherwise "Put in colony" opens the colony form right away. |
| HM-40 | Wherever a hive is picked for a colony (creating a colony, placing or moving it), the picker has a scan button. A scanned hive without an open placement that is not `RETIRED` is chosen. A scanned unknown UUID offers to create the hive as in QR-25, without the question about the colony, and chooses it once saved. An occupied, retired or deleted hive and a code in another format show a notice, and the picker stays open. |

Moving a colony from hive H1 to hive H2:

```mermaid
sequenceDiagram
    actor U as Beekeeper
    participant App
    participant DB as Database
    U->>App: Move colony to H2 on date D
    App->>App: Check colony is ACTIVE (HM-37)<br/>and H2 is not RETIRED and has no open placement (HM-31)
    App->>DB: Begin transaction
    App->>DB: Close placement in H1 with to = D
    App->>DB: Open placement in H2 with from = D
    App->>DB: Commit, both changes or neither (HM-30)
```

### Detail Screens
| ID | Criterion |
|---|---|
| HM-41 | *Changed 2026-11-20 ([ADR 0081](../07-decisions/0081-colony-detail-by-frequency.md)):* The colony detail shows from top to bottom: the header with its notices, the actions (HM-44) with the honey supers and drone frames (CB-07), the open tasks, the recent entries (HM-45), the facts, the honey harvest with the latest removals and the harvest of the current and the previous year (HV-12, HV-07), the queen (QN-11), the Varroa tests (BT-09 to BT-12), the breeding assessment (BT-06, BT-07), the yield (BT-08), the traits of the year (BT-04, BT-05), the colony formation (CF-10) and the latest three placements; at the end "Move" (or "Place"), "Form colony" and "Edit". A section that leaves out older entries ends with "Show all", which opens the colony history ([ADR 0041](../07-decisions/0041-recent-entries-first.md)). Previously the queen and breeding sections came first, and the latest three inspections and the treatments of the year had sections of their own. |
| HM-42 | The colony history lists all inspections, treatments, combs and boxes (CB-06, *added 2026-11-21*), feedings (FD-09, *added 2026-11-26*), honey removals, harvest entries and placements of the colony in one list, newest first, grouped by year with a heading per year. Each entry shows its kind, its date and its key values; tapping an inspection, a treatment, a record of combs and boxes or a feeding opens it for editing. |
| HM-43 | The hive detail shows the latest three placements (HM-34) and the latest three stays (WA-11). A list that leaves out older entries ends with "Show all", which shows the whole list on the hive detail. |
| HM-44 | *Added 2026-11-20 (ADR 0081):* Below the header and its notices, the colony detail shows its actions: "Record inspection" as the main button, below it *(changed 2026-11-21)* "Combs and boxes" (CB-01) and "Treatment" side by side, below them *(changed 2026-11-26)* "Feeding" (FD-03) and "Task" and below them "Removal" (only when the hive type allows removals, HV-18), the next inspection due (IN-12) and the quick actions (TP-10). The sections of tasks, harvest and the rest have no add button for these records. |
| HM-45 | *Added 2026-11-20 (ADR 0081):* Under "Recent" the colony detail lists the latest five entries of the colony history (HM-42: inspections, treatments, combs and boxes, feedings, honey removals, harvest entries and placements), newest first, each as in the colony history; tapping an inspection, a treatment, a record of combs and boxes, a feeding or a removal opens it. With more than five entries "Show all" opens the colony history; without any entry the section says so in one sentence. |
| HM-46 | *Added 2026-11-27 ([ADR 0099](../07-decisions/0099-swipe-between-colonies-and-apiaries.md)):* Swiping the colony detail to the left shows the next colony and swiping to the right the previous one. The colonies are those of the list the detail was opened from, in its order (LO-07): opened from the colony list of an apiary, the colonies of that apiary; opened from "Colonies" in the area "Bees", all colonies, grouped by apiary as the list shows them (LO-14). The filter active / all and the filter by apiary (LO-06) count as they were when the colony was tapped; the search text does not. The first and the last colony have no further colony in that direction and do not wrap around. |
| HM-47 | *Added 2026-11-27 (ADR 0099):* The colony detail swiped to shows its own header, actions and entries from the top, and its name in the top bar. One step back leads to the list the detail was opened from, not to the colonies swiped through. Only the colony shown and its neighbours are built. A detail opened another way (scan, due overview, notification, history, task, hive) shows one colony without swiping. |

## Out of Scope
- Map view of apiaries; not built, see EXT-18 in the [backlog](../08-delivery/backlog.md) ([apiary position and navigation](apiary-location.md))
- Moving several colonies at once
