# Feature – Honey Stock and Sales

As of: 2026-11-17. Status: binding, confirmed by the owner on 2026-11-16. Taken up from the backlog (EXT-13) for milestone M27 on 2026-11-16. Decisions of the owner on 2026-11-16: the honey stock is calculated from batches, fillings, sales and corrections ([ADR 0077](../07-decisions/0077-honey-and-material-stock-calculated-from-records.md)); a customer is optional on a sale, the customers are a list of the business area; every product has a price for consumers and one for retailers; the app prints no jar labels. Part of the business area, premium; the records lie in the business file ([ADR 0076](../07-decisions/0076-business-folder-and-stock-in-the-beekeeping-file.md)).

## User Stories
- As a beekeeper, I see how many kilograms and how many jars of each batch are left.
- As a beekeeper, I note a sale at the market in a few taps, without a customer.
- As a beekeeper who supplies shops, I note which batch went to which shop, so I can trace it when asked.
- As the head of an operation, the app suggests the retailer price for a shop and the consumer price for everyone else.

## Acceptance Criteria

### Products and Customers
| ID | Criterion |
|---|---|
| SA-01 | A product has a name (1–60 characters, unique among live products, ignoring case), optionally a honey type, a jar size in grams or "loose" (sold by the kilogram), a consumer price, optionally a retailer price, and whether it is active. Without a retailer price the consumer price applies to everyone. A new product suggests its name from honey type and jar size. |
| SA-02 | A customer has a name (1–60 characters), whether it is a retailer, optionally a phone number (rules of AC-01), an address of up to 200 characters and notes, and whether it is active. Customers are listed by name and can be searched by name, phone and address. |

### Sales
| ID | Criterion |
|---|---|
| SA-03 | A sale has a date that is not in the future, optionally a customer, notes, and one or more lines. A line has a product, a batch, a quantity (jars, or kilograms with up to three decimals for a loose product), a unit price and optionally a VAT rate (rules of MO-04). The total is the sum of quantity × unit price per line, rounded to the cent; it is calculated, not stored. *Changed 2026-11-17 (#185):* customer, product and batch are picked with the searchable picker (LO-12), also the customer filter of the sales list (SA-07). |
| SA-04 | The unit price is suggested from the product: the retailer price for a retailer, the consumer price otherwise. It can be changed per line. |
| SA-05 | The batch is suggested: the oldest batch that has stock of the product's jar size (or loose honey) and the product's honey type, if any. Any batch can be chosen. A line that takes more than the batch's stock shows a warning; saving stays possible (ST-08). *Changed 2026-11-17 (#185):* the batch picker lists the batches that have stock of the line's product first, the oldest first, then the other batches, the newest first. |
| SA-06 | A sale counts as income of the category honey sales (MO-07). |
| SA-07 | The sales list shows the sales of a month, newest first, with their total and customer ("No customer" otherwise), and the sum of the month; a filter chooses a customer. |

### Honey Stock
| ID | Criterion |
|---|---|
| SA-08 | The honey stock is calculated per batch: the loose kilograms are the batch total minus the filled jars × jar size, the loose sales and the corrections in kilograms; the jars of a size are the filled jars of that size minus the sold and corrected jars of that size. A filling without jar size counts in "jars of unknown size" and not in the kilograms; the stock says so and links to the filling. *Changed 2026-11-17 (#193):* the batch page lists the fillings without a jar size, each opening its filling. A negative value stays visible and is explained by a sentence: more was filled or sold loose than was harvested, or more jars of a size were sold than were filled. |
| SA-09 | The stock page lists the batches with stock (stock other than zero) and the batches without stock that are not emptied and were changed within the last 90 days (the batch itself, its harvest, fillings, sales or corrections; after that it disappears from the page and stays reachable through the harvest), with their honey type, loose kilograms and jars per size, and the totals per honey type and jar size. |
| SA-10 | A correction has a batch, a date, either jars of a size or kilograms, a reason (breakage, own use, gift, loss, inventory) and notes. Inventory enters the counted amount and books the difference. |

### Traceability
| ID | Criterion |
|---|---|
| SA-11 | A batch has a page in the sales module with its stock, its sales (date, customer or "No customer", product, quantity) and its corrections. A customer's page shows its sales with product and batch. *Changed 2026-11-17 (#193):* the batch page opens the batch in the honey harvest, and the batch in the honey harvest has a row "Stock and sales" that opens this page while the business area is open (BU-02). |
| SA-12 | For a batch, a CSV of its sales to customers (date, customer, address, product, quantity, batch code) is shared through the share dialog, for a request of the authorities (Regulation (EC) 178/2002, Art. 18). |

### Deleting, Data and Privacy
| ID | Criterion |
|---|---|
| SA-13 | Deleting a sale deletes its lines. Deleting a customer or a product asks first; sales keep the reference and show "deleted customer" or "deleted product". Deleting a batch in the harvest leaves the sales and corrections and shows "deleted batch". |
| SA-14 | Products, customers, sales, sale lines and corrections are records of the business file with the usual fields; the tables are added by a Room migration tested against the old schema version and are in `RecordChangeTrail.TABLES`. Names, addresses, phone numbers, prices and notes never appear in the error log. |
| SA-15 | The privacy note says that names, addresses and phone numbers of customers, if entered, are stored on the device and in the business folder and nowhere else. |

## Out of Scope
- Jar labels with the legal particulars (decided against for M27 on 2026-11-16).
- Invoices, delivery notes, payments, open items ([ADR 0075](../07-decisions/0075-no-invoices-records-and-export-for-the-tax-advisor.md)).
- Customer groups beyond consumer and retailer, discounts as rules.
- Sales of other goods than honey (wax, colonies and queens are bookings of [income and expenses](income-and-expenses.md); queens come with M28).

## Open Points
See [open questions – EXT-13](../08-delivery/open-questions.md#ext-13-honey-stock-and-sales).
