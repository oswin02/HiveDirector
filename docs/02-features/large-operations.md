# Feature – Large Operations: Speed and Overview

As of: 2026-11-27. Status: binding. Agreed with the project owner on 2026-11-02 for milestone M12, after a measurement with the reference data below and a walk through the daily work of a professional operation. The app has not been released yet, so the concepts changed here need no migration.

HiveDirector must stay fast and give an overview for a professional operation, not only for a hobby beekeeper with a dozen colonies. A measurement on 2026-11-02 with the reference data showed: the database is fast (queries 15–300 ms, saving an inspection 22 ms) and so is the hive list (50 ms), but

- every sync took 10.5 s on a desktop computer, also without any change, because it wrote all records back into the database (9.6 s), and the sync file grew to 20 MB, uploaded at every start of the app;
- the colony list took 1.8 s, on the main thread, again after every new inspection, because it searched all inspections once per colony; the due overview took 0.5 s;
- a picker with 1500 hives took 1–3.8 s to open and had no search;
- the colony list showed 1000 cards in 100 groups and the hive list 1500 rows, without search or filter;
- on a normal day the app would show 30 to 80 notifications, one per due item, and the due overview listed about 1200 rows;
- every colony needed a name, although a professional operation knows its colonies by their hive number, and lists sorted "V-10" before "V-2".

A phone is roughly three to five times slower than that computer.

**Reference data:** 100 apiaries, 1500 hives, 1000 colonies; ten years of records ([ADR 0089](../07-decisions/0089-reference-data-of-ten-years.md)): 150,000 inspections, 15,000 treatments, 11,000 placements, 200 tasks; per year one harvest batch with an entry per colony, 5,000 time entries of ten persons, 2,000 bookings and 1,000 sales. `ReferenceData(years = 2)` gives the first two years only.

The work at the apiary itself (what is inspected today, actions for many colonies, migration, people, tasks) follows in M13 ([working at the apiary](working-at-the-apiary.md)).

## User Stories
- As a professional beekeeper, I open the app and see my apiaries at once, with what each of them needs, also with a thousand colonies.
- As a professional beekeeper, I plan my week by apiary: where are inspections due, where do withdrawal periods end.
- As a professional beekeeper, I find a colony or a hive by typing a few letters of its number or name.
- As a professional beekeeper, I get one short message a day instead of dozens.
- As a professional beekeeper, I need not invent names for a thousand colonies; the hive number is enough.
- As a professional beekeeper, my sync takes seconds and little mobile data, also over a slow connection at the apiary.

## Acceptance Criteria
### Speed and Sync
| ID | Criterion |
|---|---|
| LO-01 | With the reference data, the apiary overview, the colony list, the hive list and the due overview each build their content in less than 300 ms in a JVM test, and never on the main thread; the app stays responsive while they are built. Records are looked up per colony once, not by searching all records per colony. The apiary overview, the colony list and the due overview read only the latest inspection of each colony, not all inspections. |
| LO-02 | A sync writes into the local database only the records the merge changed; with the reference data and nothing changed, a sync run takes less than 2 s in a JVM test. When the file in the folder already holds exactly the merged records, it is not written again, unless this device's last sync in the file (SY-11) is more than a day old. |
| LO-03 | The beekeeping data is synced in sync format 2: one file `hivedirector-bees.json.gz` in the shared folder, compact JSON compressed with gzip, `formatVersion` 2 ([ADR 0032](../07-decisions/0032-sync-format-2.md)). With two years of the reference data the main file is smaller than 4 MB, and with ten years too, because the older years lie in year files (SY-22, SY-25, [ADR 0090](../07-decisions/0090-sync-file-per-year-and-conflict-copies.md)). A file of format 1 (`hivedirector-sync.json`) is ignored. |

### Overview and Navigation
| ID | Criterion |
|---|---|
| LO-04 | The apiary overview lists every apiary with its number of active colonies, the number of overdue inspections and of running withdrawal periods; apiaries with overdue inspections come first, then by name. Tapping an apiary shows its colonies; editing the apiary is reached from there. |
| LO-05 | *Changed 2026-11-19 ([ADR 0078](../07-decisions/0078-bees-and-breeding-areas-in-the-bottom-bar.md); before: [ADR 0054](../07-decisions/0054-colonies-and-apiaries-as-separate-areas.md)):* The bottom bar has the areas "Bees", "Due", "Breeding" (CF-01), "Business" (from M25, BU-01) and "More". "Bees" has the switch "Colonies \| Apiaries" at the top; each area always shows what its name and its switch say. The scan button stays on the start screens of the areas. *Changed 2026-11-27:* "Due" has the switch "Overview \| Calendar" (CA-06). |
| LO-14 | The switch "Colonies" of the area "Bees" shows the colony list of all colonies, grouped by apiary, with the search, the filter by apiary and the filters active, all (LO-06, LF-04). |
| LO-15 | The switch "Apiaries" always shows the apiary overview (LO-04), also with one apiary or none. Each switch keeps its own history. |
| LO-16 | The app opens on the area used last, and "Bees" on the switch used last. At the first start it opens on "Bees" with "Colonies" for up to three apiaries, else with "Apiaries". The area and the switch used last are device settings. *Changed 2026-11-27:* "Due" opens on its switch used last, on "Overview" the first time (CA-06). |
| LO-17 | The hives are listed under "More" → "Hives" and reached from a colony and by scanning. The top bar of the colony list has no symbols for apiaries and hives, and the apiary overview no shortcuts to all colonies and all hives. Back on the start screen of another area goes to "Bees"; back on "Bees" leaves the app. The queens are no longer in the menu of the colony list but in the area "Breeding". |
| LO-18 | *Added 2026-11-27 ([ADR 0099](../07-decisions/0099-swipe-between-colonies-and-apiaries.md)):* Swiping the colonies of an apiary (LO-04) to the left shows the next apiary and swiping to the right the previous one, in the order of the apiary overview when the apiary was tapped; the first and the last apiary do not wrap around. Each apiary shows its own colony list, tasks and contact from the top, with its name in the top bar; one step back leads to where the apiary was opened from. While colonies are selected (WA-08) and in an apiary opened from a contact (AC-03) the page does not swipe. |
| LO-06 | The colony list and the hive list have a search field that finds colonies by display name or hive number and hives by number or name, ignoring case, while typing; and a filter by apiary. Search and filter work together with the existing filter of the colony list (active / all). |
| LO-07 | Hive numbers and the names of colonies and apiaries are sorted naturally: numbers inside a text are compared as numbers, so "V-2" comes before "V-10", ignoring case. Within an apiary, colonies are sorted by the number of their hive. |
| LO-08 | A colony can be created without a name ([ADR 0034](../07-decisions/0034-colony-known-by-its-hive.md)). Its display name is its name; without a name, the number of its current hive; without both, "Colony without name". Lists, pickers, notices and labels use the display name. |

### Due Items and Notifications
| ID | Criterion |
|---|---|
| LO-09 | In the due overview, the items of one kind due in the same group (overdue, this week, later) at the same apiary are one row: the apiary, the number of colonies and the earliest date. The kinds are inspections, open out-winterings (RM-40) and ends of withdrawal periods; each kind has its own row. Tapping the row shows these colonies. A single item of a kind stays a row of its own; tasks are grouped by WA-17. *Changed 2026-11-27:* previously only inspections were one row, so many open out-winterings after in-wintering filled the list. Each group shows how many items it holds. |
| LO-10 | The due overview can be filtered by apiary. |
| LO-11 | On a day with due items, the app shows one notification at the reminder time that sums them up, e.g. "Today: 34 inspections at 3 apiaries, 2 withdrawal periods end, 1 reminder". Tapping it opens the due overview. It replaces the notification per item (RM-38). *Changed 2026-11-27:* it also counts the events that start that day, is also shown on a day with only events and then opens the calendar (CA-05). |

### Picking and Labels
| ID | Criterion |
|---|---|
| LO-12 | A field that picks a hive, a colony or an apiary opens a searchable list when there are more than 15 choices; the list builds only the visible rows. Fields with few fixed choices (e.g. status) stay as they are. |
| LO-13 | Labels can be printed for all hives of an apiary at once: the hive list is filtered by the apiary (LO-06), and "Select all shown" (LF-19) selects its active hives. |

## Changed Criteria
- HM-20: a colony is created without a required name (LO-08).
- RM-36: tapping the daily notification opens the due overview (LO-11).
- RM-38: one notification per day instead of one per item (LO-11).
- LF-04: the colony card shows the display name (LO-08), sorted by hive number (LO-07).

## Out of Scope
- A map of all apiaries; not built, see EXT-18 in the [backlog](../08-delivery/backlog.md) ([apiary position and navigation](apiary-location.md))
- Actions for many colonies, migration, people and tasks: M13 ([working at the apiary](working-at-the-apiary.md))
- The folders of persons and of the management (sync format 2 defines them; they are used by the business modules)
- Splitting the beekeeping data into several files, e.g. per year
