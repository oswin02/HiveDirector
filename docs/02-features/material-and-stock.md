# Feature – Material and Stock

As of: 2026-11-16. Status: binding, confirmed by the owner on 2026-11-16. Taken up from the backlog (EXT-12) for milestone M27 on 2026-11-16. Decisions of the owner on 2026-11-16: own items, each of a fixed kind; one stock per operation with a free text where an item lies; a filling uses jars, lids and labels, a purchase books the stock in, everything else is booked by hand; the stock is calculated ([ADR 0077](../07-decisions/0077-honey-and-material-stock-calculated-from-records.md)). Part of the business area, premium; the records lie in the beekeeping file, so staff see the stock ([ADR 0076](../07-decisions/0076-business-folder-and-stock-in-the-beekeeping-file.md)).

## User Stories
- As a beekeeper, I see how many jars, lids and how much feed are left, and where they are.
- As a beekeeper, I fill honey and the jars, lids and labels leave the stock by themselves.
- As the head of an operation, I see which items fall below their minimum and should be ordered.

## Acceptance Criteria

### Items
| ID | Criterion |
|---|---|
| ST-01 | An item has a name (1–60 characters, unique among live items, ignoring case), a kind, a unit, optionally a minimum stock, optionally where it lies (free text up to 60 characters, e.g. "Cellar, shelf 2"), notes, and whether it is active. An inactive item is no longer offered but keeps its history. |
| ST-02 | The kinds are fixed: jars, lids, labels, frames and foundation, feed, treatment products, other. The units are fixed: piece, kg, litre. Kind and unit do not change after the first booking. |
| ST-03 | Quantities are whole numbers for pieces and have up to three decimals for kg and litre. |

### Stock
| ID | Criterion |
|---|---|
| ST-04 | The stock of an item is calculated: the sum of its bookings minus the jars of the fillings that name it as jar, lid or label item. It is never stored. |
| ST-05 | A booking by hand has the item, a date that is not in the future, a quantity in or out, a reason (purchase, use, correction, other) and notes. "Count" enters the counted stock and books the difference as a correction. |
| ST-06 | The filling of a batch (HQ-07) offers, when the business area is open, a jar item, a lid item and a label item, each optional and of the matching kind; the last ones used are suggested. Each named item loses as many pieces as the filling has jars. Changing or deleting the filling changes the stock at once. The beekeeping module gets the choice through a slot filled by `:app` (BU-03). |
| ST-07 | An expense of the categories material, feed or treatment books its quantity into the stock (MO-08). |
| ST-08 | Stock may become negative. It is shown in the error colour with a hint that a booking is missing; no work is blocked. |

### Lists and Hints
| ID | Criterion |
|---|---|
| ST-09 | The stock list shows the active items by kind and name with stock, unit and place. It can be searched by name and place. Items at or below their minimum are marked and can be filtered. |
| ST-10 | The business start page shows how many items are at or below their minimum; tapping it opens the filtered list. There is no notification. |
| ST-11 | An item's page shows its stock and its history newest first: bookings and fillings, each with date, quantity and source (e.g. "Filling 2026-10-A", "Purchase"). Bookings open for editing; fillings open the filling. |

### Deleting, Data and Privacy
| ID | Criterion |
|---|---|
| ST-12 | Deleting an item asks first and deletes its bookings with it. Fillings keep the reference and show "deleted item". A booking created by an expense is deleted with the expense, not on its own. |
| ST-13 | Items and bookings are records of the beekeeping file; fillings gain the three item references. The tables and columns are added by a Room migration tested against the old schema version. The tables are in `RecordChangeTrail.TABLES`; names, places and notes never appear in the error log. |

## Out of Scope
- Several storage places with their own stock and transfers between them.
- Booking treatment products by treatments (the dose is free text), feeding (EXT-20) or frames by inspections.
- Ordering, suppliers, prices of items (the price is in the expense).
- Notifications about the minimum stock.

## Open Points
See [open questions – EXT-12](../08-delivery/open-questions.md#ext-12-material-and-stock).
