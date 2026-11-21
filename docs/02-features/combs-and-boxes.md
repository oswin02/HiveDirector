# Feature – Combs and Boxes

As of: 2026-11-21. Status: binding, confirmed by the owner on 2026-11-21 ([ADR 0084](../07-decisions/0084-combs-and-boxes-as-a-record-of-the-colony.md)). Replaces the combs given and taken of the inspection (IN-14, IN-15).

A hive card has a column for what the beekeeper gave or took: combs, foundation, brood and food combs, a drone frame, a honey super. These changes happen at many visits that are no inspection, for example when a super is put on or foundation is added. So they are a record of the colony of their own, recorded from the colony detail, and they do not count as an inspection. The honey supers and drone frames that are in the colony are added up from these records. Cutting the drone brood out of the drone frame, a biotechnical method against the Varroa mite, is recorded with it and can be followed by a reminder.

## User Stories
- As a beekeeper, I put on a honey super and record it in a few taps from the colony, without filling in an inspection.
- As a beekeeper, I see on the colony detail how many honey supers and drone frames the colony has.
- As a beekeeper, I hang in a drone frame or cut its drone brood and am reminded to cut it again before the drones hatch.
- As a beekeeper, I see in the colony history what I gave and took, as on a hive card.

## Acceptance Criteria

### The Form
| ID | Criterion |
|---|---|
| CB-01 | The actions of the colony detail (HM-44) have the button "Combs and boxes", which opens the form for a new record of this colony. |
| CB-02 | The form has the date (today for a new record, not in the future), the rows "Combs" (drawn or empty combs), "Foundation", "Brood combs", "Food combs", "Drone frames" and "Honey supers", each a number from −30 to +30 with "−" and "+" next to it, starting at 0 (+ given, − taken), the switch "Drone brood cut", the person (this device's person for a new record, WA-02) and notes. A row at 0 is stored as empty. Saving needs at least one row other than 0 or "Drone brood cut"; otherwise the form says so. |
| CB-03 | A record stores the hive of the colony's placement on its date (as IN-06), determined again on every save. |
| CB-04 | While "Drone frames" is above 0 or "Drone brood cut" is on, a new record shows the switch "Remind me to cut drone brood", on by default, with "In days" (7 by default, 1 to 60). Saving creates the task "Cut drone brood" for the colony, due on the date of the record plus these days (WA-03). Editing a record creates no task. |
| CB-05 | Opening a record of the history shows the same form with its values; saving increases its `version`, "Delete" deletes it after a confirmation. Deleting a colony deletes its records with it (HM-25). |

### On the Colony
| ID | Criterion |
|---|---|
| CB-06 | The colony history and "Recent" (HM-42, HM-45) show each record as "Combs and boxes" with its date and the rows other than 0 in the order of the form, each with its sign and short name (German W, MW, BW, FW, BR, HR; in English the name, e.g. "+1 honey supers"), e.g. "+1 HR · +2 MW", and "Drone brood cut" when it is on. Tapping it opens the record (CB-05). |
| CB-07 | Below its actions the colony detail shows "Honey supers: n" and "Drone frames: n", the sum of the rows of all records of the colony; a sum of 0 or below is not shown. Removals of honey (HV-12) do not change the sum. |

### Earlier Combs of Inspections
| ID | Criterion |
|---|---|
| CB-08 | The combs given and taken that inspections held since 0.30.2 (IN-14) become records of their own with the date, colony, hive and person of the inspection, when the app is updated and when a sync file of format 21 is read; every device makes the same record of the same inspection. The inspection keeps its other values; the values of inspection templates (TP-04) are dropped. |

## Out of Scope
- Boxes per hive instead of per colony; the sums follow the colony when it moves to another hive
- The colony a comb went to or came from, and booking foundation from the stock (see [open questions](../08-delivery/open-questions.md))
- A count of the brood boxes and of all combs in the hive
- Templates and quick actions for combs and boxes
