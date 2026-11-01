# HiveDirector – Screens and Navigation

As of: 2026-11-01. Status: binding for the principles and the navigation structure (agreed 2026-10-29). The screen list is guidance; details may be refined while each screen is built, and changes are recorded here.

## Principles
- Material 3 with dynamic colour (Material You), light and dark theme. Fallback seed colour where dynamic colour is unavailable: honey yellow.
- The app icon is designed in milestone M9.
- Large touch targets and few required fields, for use at the hive with gloves.
- The scanner is reachable from every top-level screen in one tap.
- All text from string resources (English and German).
- Every screen handles three states: loading, content, empty. Errors are shown inline or as a snackbar, never as a crash.
- Decimal fields (coordinates, weights) accept both `,` and `.` as decimal separator. Text that is not a number is rejected with a message at the field ("Not a valid number").
- Whole-number fields (brood frames, intervals) open the number pad. Decimal fields keep the full keyboard, because not every number pad offers a minus sign and both separators. Years with few sensible values (the queen year) are picked from a list instead of typed.
- Every field can be read by screen readers with its label and value, also fields that open a picker (dates).

## Navigation Structure
Bottom navigation with four top-level destinations, plus a floating scan button.

| Tab | Start screen | Purpose |
|---|---|---|
| Colonies | Colony list | Main entry. Colonies grouped by apiary, with current hive, last inspection and next due date |
| Hives | Hive list | Hives with status and current colony; label printing starts here |
| Due | Due overview | Inspections due, treatment withdrawal ends, custom reminders (RM-37) |
| More | Menu | Apiaries, harvest, sync, settings, about; a dot on the tab and on the sync entry while there are unread sync notices (SY-20) |

Each tab keeps its own history. Tapping the active tab returns to its start screen. Back on the start screen of another tab goes to Colonies; back on Colonies leaves the app. The scan button is shown on the start screens of the four tabs.

After a scan, the scanner makes way for the screen the scan leads to, so back returns to the tab.

Main paths between screens. Edit screens are left out where they are reached only from their own list or detail.

```mermaid
flowchart LR
    subgraph tabs ["Bottom navigation"]
        colonies["Colonies"]
        hives["Hives"]
        due["Due"]
        more["More"]
    end
    scan(("Scan button")) --> scanner["Scanner"]
    notification(["Notification"]) --> cdetail
    colonies --> cdetail["Colony detail"]
    cdetail --> move["Move colony"]
    cdetail --> insp["Inspection edit"]
    cdetail --> treat["Treatment edit"]
    cdetail --> redit["Reminder edit"]
    scanner -- occupied hive --> cdetail
    scanner -- empty hive --> hdetail
    hives --> hdetail["Hive detail"]
    hives -- selection --> labels["Label export"]
    due --> redit
    notification --> redit
    more --> apiaries["Apiaries"]
    more --> harvest["Harvest batches"]
    more --> syncscreen["Sync"]
    more --> settings["Settings"]
```

## Screens
| Screen | Reached from | Shows / does | Criteria |
|---|---|---|---|
| Colony list | Tab | List grouped by apiary, filter active/all, queen colour, add colony | HM-20, HM-23 |
| Colony detail | Colony list, scan (occupied hive), notification | Active withdrawal period at the top; after a scan "record inspection" at the top (IN-08) and a hint when the label shows an old number (QR-23); current hive, queen info and colour, next due, inspection history, treatments, open reminders, harvest per batch and per year; actions: inspect, move, treat, add reminder, edit, delete | HM-18, HM-23, HM-25, HM-33, IN-10, IN-12, RM-13, RM-36, HV-07, QR-22 |
| Colony edit | Colony list/detail | Create or edit a colony, optional direct placement; queen year picked from a list (current year back to six years ago, each with its marking colour, plus an older stored year) | HM-20–23, HM-24, HM-26, HM-27 |
| Move colony | Colony detail | Pick a free hive and a date; places a colony without a hive | HM-30–32, HM-36–38 |
| Inspection edit | Colony detail (inspect, or an entry of the history) | Date, scales, brood, queen, queen cells, food, notes; delete for an existing inspection | IN-01–07, IN-11 |
| Treatment edit | Colony detail (treat, or an entry of the treatments) | Start date, end date, product, dose, withdrawal days (empty, number pad), notes; delete for an existing treatment | RM-10–RM-12, RM-14, RM-15 |
| Hive list | Tab | List with status and current colony, add hive, multi-select for labels, labels in advance | HM-10, HM-15, HM-34 |
| Hive detail | Hive list, scan (empty hive) | QR code preview, current colony, placement history, status; after a scan a notice when no colony lives in it (IN-09) or the label shows an old number (QR-23) | HM-14–16, HM-18, HM-34, IN-09, QR-23 |
| Hive edit | Hive list/detail | Number, name, apiary, status, notes | HM-10–12, HM-17 |
| Label export | Hive list (selection, or "labels in advance") | For labels in advance: prefix and number range; preview of the label pages, share or save the PDF | QR-10, QR-13, QR-15–17, QR-19 |
| Scanner | Scan button | Camera preview, permission explanation; notices for foreign or deleted codes; for a label printed in advance the offer to create the hive | QR-20–25, IN-08, IN-09 |
| Due overview | Tab | Due and overdue items, done reminders below; mark a reminder done or open again, add reminder; a hint when notifications are not allowed | RM-20, RM-21, RM-32, RM-37 |
| Reminder edit | Due overview, colony detail, notification | Title, date (may be in the future), colony, notes; delete for an existing reminder | RM-20, RM-36 |
| Apiary list / edit | More | Apiaries with location | HM-01–04 |
| Harvest batch list | More | Batches, newest first, with code, date and total; add batch | HV-06 |
| Harvest batch detail | Batch list | Code, date, extractor, honey type, total, entries (per colony, whole extractor or deleted colony); add or edit an entry in a dialog with "save and next"; edit, delete | HV-03–06, HV-08, HV-09 |
| Harvest batch edit | Batch list, batch detail | Code, extraction date (not in the future), extractor, honey type, notes | HV-01, HV-02, HV-11 |
| Sync | More | Folder, last sync, state (idle, running, error), sync now, choose or disconnect folder, notices of the last sync | SY-01, SY-02, SY-06–SY-13, SY-17–SY-20 |
| Settings | More | Season intervals, reminder time, permissions with explanation, label page layout | RM-03, RM-31, RM-32, RM-33, QR-11 |

## MVP Flows (with Compose UI tests)
1. **Create a colony:** Colonies tab → add → name → optional hive → save → colony detail.
2. **Record an inspection:** Scan hive → colony detail → inspect → fields → save → history shows the new entry.
3. **Set a reminder:** Due tab → add → title and date → save → listed in the due overview.
4. **Print labels:** Hives tab → select hives → export labels → PDF shared.
