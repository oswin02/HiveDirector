# 0087 – Skip an Inspection and Switch Inspection Reminders Off

Date: 2026-11-21. Status: accepted. Extends [0085](0085-winter-rest-as-a-season-without-inspections.md).

## Context
Inspection due dates are calculated from the latest inspection (RM-05), so the only way to make a due inspection go away was to record one. In the winter rest the beekeeper does not open the colonies, and a device with its own season periods has no winter rest (ADR 0085), so every colony shows an inspection as due. The owner asked to remove planned inspections without making one, and for a quick way to switch all inspection reminders off, acknowledging what was due.

## Decision
- **Skip per colony.** The colony gets an optional date `inspectionSkippedOn`. The base of the next due date is the later of the latest inspection and this date, so a skip counts like an inspection without being one. The date is synced, so every device of the beekeeper agrees. Each due inspection in the due overview has a symbol to skip it; the expanded row of an apiary skips all its due inspections.
- **Switch per device.** "Inspection reminders" is a device setting, on by default, switched in the "⋮" menu of the due overview; while it is off, a card there switches it on again. While it is off, the due overview and the daily notification list no inspections. The calculation of due dates is unchanged, so the colony list and the colony detail still show the calculated date.
- **Acknowledging.** Switching on again skips every active colony whose inspection is due or overdue, dated today. This is done once on switching on, not as a second date kept per device, so the calculation needs no extra input.

## Alternatives
- **A device-local skip:** no schema change, but other devices keep showing the inspection. Rejected.
- **A "skipped until" date per colony:** needs a date to be chosen for every colony and does not follow the interval. Rejected.
- **An inspection record marked "not carried out":** would flow into the history, the evaluations and the breeding averages. Rejected.
- **A one-time "skip all" button instead of the switch:** the reminders come back after one interval. Rejected, the owner wants a lasting switch.
- **Acknowledging when switching off:** the colonies would be due again after the interval during a long pause. Rejected.

## Consequences
- Database version 24 and sync format 23, with a migration and an upgrade step, both with a test.
- A switch on one device acknowledges for all devices through the synced skip dates; the switch itself stays on its device.
- Colony badges and the next-inspection date on the colony detail do not follow the switch; they still show the calculated date.
