# 0081 – Colony Detail Ordered by How Often It Is Used

Date: 2026-11-20. Status: accepted. Changes the order of HM-41 from [0041](0041-recent-entries-first.md); extends TP-10 and HV-12.

## Context
The colony detail grew with every milestone. Below the header came the queen, the colony formation, the Varroa tests, the breeding assessment and the yield, and only then the tasks, the inspections with "Record inspection" and the quick actions, the treatments and the harvest. The actions a beekeeper uses at almost every visit (record an inspection, a treatment, a task, a removal) lay in the middle of a long page, each in its own section, and what was done last at the colony was spread over three sections. The owner wants the frequent actions at the top, the rare ones further down, and the latest actions at the colony easy to see.

## Decision
- Below the header and its notices stand the actions (HM-44): "Record inspection" as the main button, then "Treatment", "Task" and "Removal" (when the hive type allows it, HV-18), the next inspection due and the quick actions (TP-10). The sections of tasks, inspections, treatments and harvest lose their own add buttons.
- Then the open tasks, then "Recent" (HM-45): the latest five entries of the colony history (HM-42) in one list, drawn like the rows of the colony history, with "Show all".
- Then the facts, the honey harvest, the queen, the Varroa tests, the breeding assessment, the yield, the traits of the year, the colony formation and the latest placements; at the end "Move", "Form colony" and "Edit".
- The sections "latest three inspections" and "treatments of this year" are dropped: "Recent" shows the same entries, the colony history all of them, and a running withdrawal period stays a notice below the header.

## Alternatives
- **Keep the sections per kind and only move them up:** keeps the familiar sections, but the latest actions stay spread over three sections and every section keeps an add button. Rejected.
- **A menu or a floating button for all actions:** saves room, but the frequent actions need an extra tap, and the floating button is reserved for scanning (LF-12). Rejected.
- **"Recent" as a tab next to the details:** separates reading from doing, but hides the latest entries one tap away. Rejected.

## Consequences
- The colony detail gets the slots "actions" and "tasks" besides "sections"; the recent entries come from the view model of the colony history, which now also gives the latest five.
- The scan of an occupied hive no longer needs a button of its own on the detail: "Record inspection" is the first button below the header (IN-08).
- The manual, the screenshot test and the test of the section order change with it.
