# 0053 – Inspections in the Beekeeper's Order Instead of a Round

Date: 2026-11-05. Status: accepted. Replaces the rounds of [working at the apiary](../02-features/working-at-the-apiary.md) (WA-05 to WA-07, M13).

## Context
The round opened the inspection of the first active colony by hive number, and "Save and next" went on to the next one. At the apiary the beekeeper decides which colony to open next: the weather, a colony that was restless last time, a queen that must be found, the way the hives stand. The owner pointed out on 2026-11-05 that the order cannot be foreseen and should be left to the beekeeper. What the round gave besides the order was the overview of what is still to do, which the summary at the end showed too late.

## Decision
- The round is removed: "Start round", "Save and next", "Skip", the position and the summary no longer exist.
- The colony list of an apiary shows what was done today. A colony with an inspection dated today is marked "Inspected today"; the list counts them ("7 of 24 inspected today") and offers the filter "Open today" (WA-05 to WA-07).
- The beekeeper opens colonies as he likes: by tapping, by scanning the hive's label, or by selecting colonies. Saving an inspection returns to the list, where the mark shows (WA-18).
- The mark is calculated from the inspections' dates, not stored, and not synced as a state of its own; it is the same on every device that has the records.

## Alternatives
- **Keep the round, but start at a colony of the beekeeper's choice:** solves the start, not the next step; "Save and next" would still choose for him. Rejected.
- **Remove the round without a replacement:** simplest, but the overview of the colonies still to do is lost. Rejected.
- **A "done" mark kept per round:** needs state that has to be ended and synced, and says nothing about an inspection recorded elsewhere. Rejected.

## Consequences
- Less code: the round state shared with the scanner, the round screen and its tests are removed. Scanning a hive of the colony list behaves as everywhere else.
- A day is the device's calendar day. An inspection dated today but recorded late still counts; an inspection with another date does not.
- The criteria WA-05 to WA-07 get a new meaning; WA-18 is added. Issue #84 of M13 stays closed; the change is tracked in #119.
