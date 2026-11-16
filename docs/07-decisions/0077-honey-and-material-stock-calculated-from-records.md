# 0077 – Honey and Material Stock Are Calculated from the Records

Date: 2026-11-16. Status: accepted. Applies to milestone M27 ([material and stock](../02-features/material-and-stock.md), [honey stock and sales](../02-features/honey-stock-and-sales.md)).

## Context
The app already knows how much honey a batch holds (its entries, HV) and how many jars were filled from it (HQ-07). Stock that is entered twice drifts from these records, and two devices that book the same filling would count it twice. Stored totals conflict in the sync; records with their own version do not ([ADR 0003](0003-merge-by-version-counter.md)).

## Decision
- **No stored stock.** The stock of an item is the sum of its bookings minus the jars, lids and labels of the fillings that name it. The honey stock of a batch is its total minus its filled jars in grams, its loose sales and its corrections; the jars of a size are the jars filled minus the jars sold and corrected. Both are calculated values like the batch total, with unit tests.
- **A filling books by reference, not by a record:** it names its jar, lid and label item; changing or deleting the filling changes the stock at once on every device.
- **A material expense creates a real stock booking,** because the booking lives in the beekeeping file and the expense in the business file: staff devices must see the stock without the expense.
- **Corrections** (breakage, own use, gifts, losses, inventory) are records of their own.
- **Stock may become negative;** the app shows it and does not block the work.

## Alternatives
- **Stock as its own bookings, entered by hand:** flexible, but double entry and a stock that disagrees with the harvest. Rejected.
- **Bookings created by the filling:** the same filling saved on two devices would create two bookings. Rejected.
- **Blocking a sale or filling without stock:** stops the work when an earlier entry is missing. Rejected.

## Consequences
- Everything stays traceable: each jar sold names its batch, each stock change its source.
- A filling without jar size counts in the jars of an unknown size and not in the kilograms; the stock says so.
- The calculation runs on the computation dispatcher and is covered by the scale test of large operations.
