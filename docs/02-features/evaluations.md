# Feature – Evaluations

As of: 2026-11-16. Status: binding, confirmed by the owner on 2026-11-16, with the winter of EV-03 narrowed to 1 November – 31 March. Taken up from the backlog (EXT-14) for milestone M27 on 2026-11-16. Decisions of the owner on 2026-11-16: all seven key figures, as tables and simple charts drawn by the app. Part of the business area, premium. The evaluations only read records; they store nothing and calculate on the device.

## User Stories
- As a beekeeper, I see which apiary gave how much honey per colony this year and in the years before.
- As a beekeeper, I see how many colonies I lost over the winter, per apiary.
- As the head of an operation, I see what a kilogram of honey cost us and where the hours went.

## Acceptance Criteria

### The Evaluations Screen
| ID | Criterion |
|---|---|
| EV-01 | The business start page has "Evaluations". It shows the key figures EV-02 to EV-08 for a chosen year (default: the current one), each as a section with a table and, where named, a chart. Where it says so, a filter chooses one apiary or all. *Changed 2026-11-17 (#184):* the year chooser offers the current year and every earlier year that has a harvest batch, a treatment, a placement, a booking or a sale; the apiary filter is the searchable picker (LO-12). |
| EV-02 | **Yield:** the kilograms of the harvest entries whose batch date is in the year, per colony and per apiary (apiary of a record, WA-14), with the average per colony that has at least one entry. Entries without a colony count in the total of the operation only. Chart: bars per apiary, and over the last five years for the operation. *Changed 2026-11-17 (#184):* the table per colony shows the 20 colonies with the highest yield and "Show all" for the rest; the bars show the 10 apiaries with the highest yield; the tables per apiary and the CSV hold all. |
| EV-03 | **Winter losses** of the winter that starts on 1 November of the year before the chosen one and ends on 31 March of the chosen year (decided 2026-11-16): the colonies in a hive on 1 November count as "into the winter"; of them, those with the status dead or absconded whose last placement ended in that winter count as losses, those with the status merged are shown separately and are no loss. The loss rate is losses / into the winter. Per apiary by the apiary of the hive on 1 November. Chart: a line of the loss rate over the last five winters. |
| EV-04 | **Treatments:** the treatments that start in the year, per product with the number of treatments and of colonies treated, and the number per colony. |
| EV-05 | **Working hours:** the time entries of the year of all persons whose records are on the device, per activity and per apiary (an entry with a colony counts for the colony's apiary on its date); a line names the persons counted. Chart: bars per activity. |
| EV-06 | **Income and expenses:** the bookings and sales of the year per category and month, with the totals and the result. Chart: bars of income and expenses per month. |
| EV-07 | **Cost per kilogram:** all expenses of the year divided by the kilograms of the batches extracted in the year. Without harvest it shows "–". Working hours are not costed; a line says so. |
| EV-08 | **Sales:** the sales of the year per product (quantity and amount) and per customer (amount; sales without customer as "No customer"), and the honey stock of today (SA-09). |

### Charts, Export and Missing Data
| ID | Criterion |
|---|---|
| EV-09 | Charts are drawn by the app without a library and without network, in the colours of the app and readable in dark mode. Every chart has its table next to it and a description for screen readers. |
| EV-10 | Every table can be shared as CSV through the share dialog. |
| EV-11 | A key figure whose data is not on the device says why instead of showing zero: without the business folder EV-06 to EV-08 show "Connect the business folder"; without time entries EV-05 shows "No working hours recorded". |
| EV-12 | The figures are calculated on the computation dispatcher; with the reference data of a large operation ([large operations](large-operations.md)) the screen shows the figures of a year within 500 ms. |

## Out of Scope
- A PDF report of the year (later).
- Costs or results per apiary or colony, wages, a value of the hours.
- Comparisons with other operations (EXT-16).
- Free choice of the winter's dates; the dates are fixed in EV-03.

## Open Points
See [open questions – EXT-14](../08-delivery/open-questions.md#ext-14-evaluations).
