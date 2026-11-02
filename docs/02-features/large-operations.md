# Feature – Large Operations

As of: 2026-11-02. Status: binding. Agreed with the project owner on 2026-11-02 for milestone M12, after a measurement with the reference data below.

HiveDirector must stay fast and give an overview for a professional operation, not only for a hobby beekeeper with a dozen colonies. A measurement on 2026-11-02 with the reference data showed: the database is fast (queries 15–300 ms, saving an inspection 22 ms) and so is the hive list (50 ms), but

- every sync took 10.5 s on a desktop computer, also without any change, because it wrote all records back into the database (9.6 s), and the sync file grew to 20 MB, uploaded at every start of the app;
- the colony list took 1.8 s, on the main thread, again after every new inspection, because it searched all inspections once per colony; the due overview took 0.5 s;
- a picker with 1500 hives took 1–3.8 s to open and had no search;
- the colony list showed 1000 cards in 100 groups and the hive list 1500 rows, without search or filter.

A phone is roughly three to five times slower than that computer.

**Reference data:** 100 apiaries, 1500 hives, 1000 colonies; two years of records: 30,000 inspections, 3,000 treatments, 3,000 placements, 200 reminders.

## User Stories
- As a professional beekeeper, I open the app and see my colonies at once, also with a thousand of them.
- As a professional beekeeper, I see which apiaries need me today, before I drive out.
- As a professional beekeeper, I find a colony or a hive by typing a few letters of its name or number.
- As a professional beekeeper, my sync takes seconds and little mobile data, also over a slow connection at the apiary.

## Acceptance Criteria
| ID | Criterion |
|---|---|
| LO-01 | With the reference data, the colony list, the hive list and the due overview each build their content in less than 300 ms in a JVM test, and never on the main thread; the app stays responsive while they are built. The colony list and the due overview look up the records of a colony once, not by searching all records per colony. |
| LO-02 | A sync writes into the local database only the records the merge changed; with the reference data and nothing changed, a sync run takes less than 2 s in a JVM test. When the file in the folder already holds exactly the merged data, it is not written again. |
| LO-03 | The sync file is written as compact JSON, without indentation and line breaks between values; it stays deterministic, and files written with indentation by older versions are still read ([ADR 0032](../07-decisions/0032-compact-sync-file.md)). |
| LO-04 | "Apiaries" under "More" becomes an overview: each apiary shows its number of active colonies, the number of overdue inspections and of running withdrawal periods. Tapping an apiary shows its colonies; editing the apiary is reached from there. |
| LO-05 | The colony list and the hive list have a search field that finds colonies by name and hives by number or name, ignoring case, while typing; and a filter by apiary. Search and filter work together with the existing filter of the colony list (active / all). |
| LO-06 | The due overview can be filtered by apiary; each group shows how many items it holds. |
| LO-07 | A field that picks a hive, a colony or an apiary opens a searchable list when there are more than 15 choices; the list builds only the visible rows. Fields with few fixed choices (e.g. status) stay as they are. |
| LO-08 | Labels can be printed for all hives of an apiary at once: in label mode of the hive list, choosing an apiary selects all its active hives. |

## Out of Scope
- A map of all apiaries ([EXT-10](../08-delivery/backlog.md#ext-10--apiary-location-and-navigation))
- Applying one action to many colonies at once ([EXT-08](../08-delivery/backlog.md#ext-08--templates-batch-scanning-and-quick-actions))
- Splitting the sync file, e.g. per apiary or per year
- Which of these features belong to a possible premium subscription ([open questions](../08-delivery/open-questions.md#business))
