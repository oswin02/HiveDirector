# 0075 – No Invoices: Records and an Export for the Tax Advisor

Date: 2026-11-16. Status: accepted. Applies to milestone M27 ([income and expenses](../02-features/income-and-expenses.md)).

## Context
The backlog planned invoices in the income and expenses module (EXT-11). The owner sells to consumers and to retailers (2026-11-16). In Italy nearly every invoice to a business is an electronic invoice through the Sistema di Interscambio (FatturaPA XML), also under the flat-rate scheme; a PDF alone is not a valid invoice. The XML differs by tax regime (regime speciale agricolo, esonero, ordinario, forfettario: rates, exemption codes, stamp duty, numbering, the recipient's code or PEC). The app is meant for other beekeepers too, also in Germany and Austria with their own rules. A wrong invoice falls on the beekeeper at the tax office, and from 2026-12-09 software is a product under the new product liability directive. The owner decided on 2026-11-16: if invoices get too complicated, leave them out.

## Decision
- **The app writes no invoices** and knows no tax regime. It records income, expenses and sales and hands them over.
- **Amounts are gross**, as paid or received. A VAT rate per booking or sale line is optional; the app calculates net and tax from it for the export, nothing more.
- **The export** for a chosen period is a ZIP with a CSV table, a PDF report with the sums per category and month, and the receipts. The tax advisor or the invoicing program the beekeeper already uses writes the invoices.
- **Euro only.** All target countries use the euro; amounts are whole cents.

## Alternatives
- **FatturaPA XML created by the app, uploaded by the beekeeper:** chosen first by the owner, then dropped: one XML per regime, validation against the schema, numbering across devices without a server, and only for Italy. Rejected for now; it can come back as an extension for one regime when there is demand.
- **Hand the invoice to an e-invoicing provider through its interface:** needs network, an account at one provider and a change of the privacy policy. Rejected.
- **A PDF invoice:** not a valid invoice in Italy for most sales. Rejected.

## Consequences
- The module is called "Income and expenses"; issue #87 drops "invoices".
- Invoices to retailers are written outside the app; the sale in the app keeps the batch and the customer for traceability.
- The open question "Invoices in Italy" is answered; the subscription questions (#99) stay.
