# Feature – Look and Feel

As of: 2026-11-18. Status: binding. Agreed with the project owner on 2026-11-01 for milestone M10 (LF-12 to LF-18 on 2026-11-05 after using 0.17.0; LF-22 to LF-26 on 2026-11-18 from the [rules for recurring UI elements](../05-ui/ui-patterns.md)), from the rendered proposals A, B and C in [#71](https://github.com/oswin02/HiveDirector/issues/71).

How the app looks and what it shows at a glance: its own honey colours, the queen as a coloured badge, colonies as cards with their state, and the due items grouped by urgency. The colour decision is [ADR 0029](../07-decisions/0029-honey-colours-by-default.md).

## User Stories
- As a beekeeper, I recognise HiveDirector by its honey colours, whatever my wallpaper.
- As a beekeeper, I see in the colony list which colony needs attention, without opening it.
- As a beekeeper, I see at once what is overdue and what comes this week.
- As a beekeeper, I choose a light or dark app, e.g. light in the bright apiary, whatever the phone uses.
- As a beekeeper, I find the same kind of action in the same place on every screen.

## Acceptance Criteria
| ID | Criterion |
|---|---|
| LF-01 | The app uses its honey colour scheme, light and dark, by default. A switch "Colours of the wallpaper" in the settings uses Android's dynamic colours instead; it is off by default. The choice is a device setting, carried by Android's backup. |
| LF-02 | The top bars of all screens are tinted in the theme's primary container colour. |
| LF-03 | The queen is shown as a filled circle in her marking colour (HM-23) with the last two digits of `queenYear`, e.g. "25". Without `queenYear` the circle is empty, only outlined, without text. The badge is used in the colony list and in the header of the colony detail. |
| LF-04 | The colony list shows each colony as a card, grouped by apiary under a header with an icon and sorted by hive number (LO-07): queen badge, display name (LO-08), hive and, when the filter shows all colonies, the status. The card shows the date of the latest inspection relative to today ("today", "yesterday", "4 days ago" up to 13 days, "3 weeks ago" up to 8 weeks, then "2 months ago"), or "no inspection yet", and the strength of the latest inspection as a bar of 5 steps; the bar is left out when that inspection has no strength. |
| LF-05 | A colony card shows notes for what matters now: "Withdrawal period until {date}" in the error colours while a withdrawal period is active (RM-13); for active colonies "Inspection overdue" in the error colours when the next inspection due date has passed, "Inspection today" or "Inspection in {n} days" in the tertiary colours when it is due within the next 6 days. |
| LF-06 | The due overview groups the items into "Overdue" (before today), "This week" (today and the 6 days after) and "Later". Groups without items are not shown. Within a group the order of RM-37 stays. |
| LF-07 | Every due item shows an icon for its kind (inspection, end of a withdrawal period, task) and its date as a chip with the short weekday, e.g. "Wed 11.11.", coloured by its group: error colours for overdue, primary container for this week, neutral for later. |
| LF-08 | The colony detail starts with a header card: queen badge, name, hive and apiary, and the status as a chip. The facts below the header stand in two columns. |
| LF-09 | Under "Appearance" in the settings, the beekeeper chooses "Like the system", "Light" or "Dark"; "Like the system" is the default and follows Android's dark theme. The choice applies at once to the whole app, the system bars included, and is a device setting carried by Android's backup. |
| LF-10 | When the keyboard is open, the field being edited and the buttons of the screen or dialog stay visible or can be scrolled to; the keyboard never covers them. In a compact window the bottom bar makes way while the keyboard is open. |
| LF-11 | A row with a label and a value that can be tapped, such as the hive of a colony or the colony in a hive, stands on a card in the secondary container colour with an arrow at its end, and with an icon of what it opens where there is one; rows that cannot be tapped stay plain. |
| LF-12 | Creating a new record is the "+" in the top bar at the top right, on every list. A floating button is used only for scanning. |
| LF-13 | Delete is in the edit form of a record, not on its detail screen, and always asks for confirmation first (ConfirmDeleteDialog). A record edited in a dialog is deleted in that dialog, which asks as well. |
| LF-14 | Records of the operation (apiaries, colonies, hives, inspections, treatments, tasks, templates, batches, honey removals, extractions, products, customers) are edited on a screen with Save and Delete (FormActions); small lists that hold only a name and a few values (people, hive types, harvest entries, containers) in a dialog with the shared Save and Cancel texts. |
| LF-15 | On a screen with several buttons, the main action is the only filled button and the others are outlined: on the colony detail "Record inspection" is filled and "Add treatment", "Add task", "Place in a hive" or "Move" and "Edit" are outlined; on the hive detail the same holds for its buttons. |
| LF-16 | A form in the settings, which stays on the screen after saving, has a button labelled "Save" (the shared text) that is enabled while there are unsaved changes, and confirms saving with a short message "Saved". |
| LF-17 | The colony list of an apiary holds no row of buttons. "Navigate" (only with coordinates) and "+" are symbols in the top bar; "Edit apiary", "Migrate apiary", "Select all active", "Select by scanning", "Move hives here by scan", "Scan with template" and "Scan removals" (HV-14) are in the menu of the top bar. With colonies selected, the actions for them stand in a bar below the top bar. |
| LF-18 | In the apiary form the position is taken with two symbols in the top bar ("Use current position", "Paste coordinates"); the coordinate fields have none, and below the fields only Save and Delete stand. While the phone searches, the symbol shows progress and cancels. |
| LF-19 | Where several entries of a list can be acted on together (colonies, hives), a long press on an entry starts selecting. The top bar then shows "n selected" with a back arrow that ends the selection, and the actions for the selection stand in a bar below it. The menu of the top bar has an entry that selects the active entries shown, with the search and filters applied, so that selecting does not depend on a long press; the search and filters stay available while selecting. |
| LF-20 | In the hive list, "Labels in advance" is a symbol in the top bar, not an entry of the list. |
| LF-21 | Where entries can be selected (colonies, hives), the top bar of the selection has a trash symbol. It asks once, with the number of selected entries, and deletes all of them or none. A selection that holds a hive with a colony deletes nothing and says how many of the hives have one (HM-16). A colony is deleted with its placements, inspections, treatments and tasks (HM-25). |
| LF-22 | Sharing a file is a share symbol in the top bar of the screen whose content it shares; a screen with several tables has one entry per table in the "⋮" menu of its section. The action says what is shared and how: "Share as CSV", "Share as PDF", "Share as ZIP"; no button is called "Export". |
| LF-23 | A row of a list is tapped to open or edit its record and carries at most one further action, as a symbol; it has no text buttons such as "Edit", "Mark inactive" or "Delete". |
| LF-24 | A warning that does not stop saving, such as more honey sold than on stock, is shown in the tertiary colour and says that saving stays possible. The error colour is kept for what cannot be saved. |
| LF-25 | A lasting hint, such as the business folder not being connected or not synced for 14 days, is a line in the normal text colour with one action, at the top of the start page of its area, not on every screen of it. |
| LF-26 | Lists by month show "‹ Previous", the month and "Next ›" in one row, with "Next" disabled in the current month; the sums of the month stand directly below it. *Changed 2026-11-27:* the calendar never disables "Next" (CA-08). |

## Out of Scope
- A choice between several colour themes
- Changes to the other screens beyond the tinted top bar (LF-02)
