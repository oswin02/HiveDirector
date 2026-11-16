# Feature – Income and Expenses

As of: 2026-11-16. Status: binding, confirmed by the owner on 2026-11-16. Taken up from the backlog (EXT-11) for milestone M27 on 2026-11-16. Decisions of the owner on 2026-11-16: **no invoices** ([ADR 0075](../07-decisions/0075-no-invoices-records-and-export-for-the-tax-advisor.md)); fixed categories with own subcategories; the gross amount always, a VAT rate if wanted; the export is a ZIP with CSV, PDF and receipts. Part of the business area, premium ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)); the records lie in the business file ([ADR 0076](../07-decisions/0076-business-folder-and-stock-in-the-beekeeping-file.md)).

## User Stories
- As the head of an operation, I note what I paid and what I received, with a photo of the receipt, so nothing gets lost until the tax advisor needs it.
- As the head of an operation, I see per month what came in, what went out and what is left.
- As the head of an operation, I give my tax advisor one file for a quarter or a year with the table, a summary and all receipts.
- As a beekeeper who buys jars, I enter the purchase once and the jars are in the stock.

## Acceptance Criteria

### Bookings
| ID | Criterion |
|---|---|
| MO-01 | A booking is an income or an expense with a date that is not in the future, a category, optionally a subcategory, a gross amount from 0.01 to 999,999.99 euro, optionally a VAT rate, a description of up to 60 characters (e.g. the supplier or the buyer) and notes. Amounts are entered in euro with up to two decimals and stored as whole cents. |
| MO-02 | The categories are fixed and the same for every operation. Income: honey sales, colonies and queens, wax, subsidies, other income. Expenses: material, feed, treatment, vehicle, fees and contributions, other expenses. They cannot be edited, renamed or deleted. |
| MO-03 | Below each category the operation adds its own subcategories (1–40 characters, unique within the category, ignoring case), renames and deletes them. A booking with a deleted subcategory keeps its category and shows no subcategory. |
| MO-04 | The VAT rate is optional, from 0 to 100 % with at most one decimal. With a rate, the app shows net and VAT: net = gross / (1 + rate), rounded to the cent, VAT = gross − net. The app knows no tax regime and suggests no rate; the last rate used in the category is offered. |
| MO-05 | A booking can carry up to 5 receipts, photos or PDFs, taken and shown as the receipts of a medicine purchase (TR-02, TR-05). Their files lie next to the business file ([ADR 0076](../07-decisions/0076-business-folder-and-stock-in-the-beekeeping-file.md)). Deleting the booking deletes its receipts. |

### List
| ID | Criterion |
|---|---|
| MO-06 | The list shows the bookings of a month, newest first, with the sums of income and expenses and the result of the month. A filter chooses income, expenses or both, and one category. The month changes with arrows as in TT-04. |
| MO-07 | Sales ([honey stock and sales](honey-stock-and-sales.md)) appear in the list as income of the category honey sales, marked as sale. They are not stored a second time: tapping one opens the sale, and they are changed there. |

### Stock
| ID | Criterion |
|---|---|
| MO-08 | An expense of the categories material, feed or treatment can name a stock item and a quantity ([material and stock](material-and-stock.md)). Saving creates a stock booking "purchase" with the same date and quantity in the item's stock; changing the expense changes it, deleting the expense deletes it, and the confirmation says so. |

### Export
| ID | Criterion |
|---|---|
| MO-09 | The export takes a period (a month, a quarter, a year or two dates) and shares, through the share dialog, a ZIP file `hivedirector-bookings-<from>-<to>.zip` with: a CSV table with one line per booking and sale (date, income or expense, category, subcategory, description, gross, VAT rate, net, VAT, source, receipt files); a PDF report with the sums per category and month and the result; and the receipts in a folder `receipts`, named by date and a short number that the CSV names. |
| MO-10 | The list and the export say in one line that the app records the bookings for the operation and its tax advisor, writes no invoices and makes no tax return. |

### Data and Privacy
| ID | Criterion |
|---|---|
| MO-11 | Bookings and subcategories are records of the business file with the usual fields and sync like the other records ([sync](sync.md)). The tables are added by a Room migration tested against the old schema version. |
| MO-12 | Descriptions, amounts and notes never appear in the error log or in a step of the trail; the tables are in `RecordChangeTrail.TABLES`. The export adds a step without content. |

## Out of Scope
- Invoices of any kind, FatturaPA, tax regimes, tax returns ([ADR 0075](../07-decisions/0075-no-invoices-records-and-export-for-the-tax-advisor.md)).
- Open items, payments in instalments, bank accounts, cash book, depreciation.
- Other currencies than the euro.
- Costs per apiary (the bookings have no apiary; the cost per kg of [evaluations](evaluations.md) uses the whole operation).

## Open Points
See [open questions – EXT-11](../08-delivery/open-questions.md#ext-11-income-and-expenses).
