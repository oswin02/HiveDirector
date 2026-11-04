# HiveDirector – Open Questions

As of: 2026-11-04. Status: draft.

All open points in one place. When a question is answered, move the answer into the right document (and a decision record if there were real alternatives), then delete the question here.

## MVP
- **Certificate fingerprints for the QR links:** the domain `hivedirector.app` is registered and served from the public repository `oswin02/HiveDirector_website` through GitHub Pages and Cloudflare ([ADR 0038](../07-decisions/0038-qr-code-is-a-link.md)). Open, by the owner: replace the placeholders in its `.well-known/assetlinks.json` with the SHA-256 fingerprints of the release (or Play app signing) and debug certificates (how: [`web/README.md`](../../web/README.md)). Until then the links open the app only after allowing it under "Open by default" in Android's app settings.

## Security and Compliance
- **EU Cyber Resilience Act (CRA, Regulation (EU) 2024/2847)** ([#97](https://github.com/oswin02/HiveDirector/issues/97)): HiveDirector is a product with digital elements on Google Play, and the premium subscription ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)) makes it a commercial activity, so the CRA applies (default class, self-assessment). Since 2026-09-11 actively exploited vulnerabilities and severe incidents must be reported to ENISA and the national CSIRT (24 h, 72 h, 14 days); all other obligations apply from 2027-12-11. No document covers it yet. Open: a contact point and policy for vulnerability reports (e.g. `SECURITY.md`, `security.txt` on `hivedirector.app`) and a reporting process; a machine-readable SBOM from the build attached to every release (the third-party list of [ADR 0027](../07-decisions/0027-third-party-notices-from-build.md) is not one); checking dependencies for known vulnerabilities (Dependabot or Renovate, also for the GitHub Actions); the support period with free security updates and where it is stated (store listing, "About"); the cybersecurity risk assessment and technical documentation; the EU declaration of conformity, CE marking and manufacturer information (Annex II). Also worth deciding: pinning GitHub Actions by commit SHA, Gradle dependency verification, and minifying the release build. Since when the app is publicly available on Google Play decides whether the reporting obligation already applies. NIS-2 does not apply: a one-person developer is below its size threshold and in none of its sectors.

- **Legal notice (imprint)** ([#98](https://github.com/oswin02/HiveDirector/issues/98)): neither `hivedirector.app` nor the app names the provider beyond an e-mail address. The e-commerce rules (in Italy D.Lgs. 70/2003) require name, postal address, e-mail and, once there is a business, the VAT number, at the latest with the premium subscription. Open: what the legal notice contains and where it is shown (website, "About", store listing).
- **ML Kit and consent** ([#98](https://github.com/oswin02/HiveDirector/issues/98)): ML Kit stores a random ID per installation on the device and sends usage data to Google ([privacy policy](../../PRIVACY.md)). Open: the legal basis named in the privacy policy, and whether storing the ID is strictly necessary under Art. 5(3) of the ePrivacy Directive or needs consent; if it needs consent, whether ML Kit's telemetry can be switched off instead.
- **Product liability (Directive (EU) 2024/2853)** ([#98](https://github.com/oswin02/HiveDirector/issues/98)): for products placed on the market from 2026-12-09, software is a product, a missing security update can be a defect, and loss of data used privately (e.g. by a faulty sync merge) is a damage. Liability towards consumers cannot be excluded, so section 6 of the [license](../../LICENSE) does not limit it. Open: whether the license and the store listing need a change, and whether a product liability insurance is worth it.
- **Treatment records under Regulation (EU) 2019/6** ([#98](https://github.com/oswin02/HiveDirector/issues/98)): bees are food-producing animals, so owners must keep records of veterinary medicines (Art. 108); Italy adds its own electronic records and the yearly census in the Banca Dati Apistica. The app does not claim to replace them (license section 6). Open: that the store listing and the app never present the treatments as the official register until [EXT-03](#ext-03-treatment-register) answers the format question.

## Business
- **Billing of the premium subscription:** decided on 2026-11-02 that the business area is premium and the beekeeping stays free ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)). Open: price and period (monthly, yearly); Google Play Billing, which needs network access for the purchase check and a change of the privacy policy and the Play Console answers; and how a subscription bought by the management reaches the other phones of the operation, which have no account ([ADR 0001](../07-decisions/0001-no-backend-file-sync.md)) — e.g. only the management's devices need it, as only they open the business area. Needed before the first business module (M15 or later).
- **Selling the subscription** ([#99](https://github.com/oswin02/HiveDirector/issues/99)): earning money on Google Play makes the developer a trader under the Digital Services Act (Art. 30); Google then shows the postal address and phone number in the store listing. The subscription falls under Directive (EU) 2019/770 on digital content (conformity, updates for the period customers may expect, withdrawal right, price information); Google as merchant of record handles part of it and the EU VAT. Open: the trader details, the subscription terms, and the tax side in Italy (VAT number, tax regime) with a tax advisor. The European Accessibility Act does not apply to a microenterprise providing services. Needed before the first business module.
- **Invoices in Italy:** the owner wants invoices in the income and expenses module ([EXT-11](backlog.md#ext-11--income-expenses-and-invoices)). In Italy, electronic invoices through the Sistema di Interscambio (FatturaPA XML) are required for nearly all invoices, since 2024 also under the flat-rate scheme; a PDF alone is usually not a valid invoice. Open: which invoices the operation writes (to consumers, to retailers, abroad), whether the app creates the FatturaPA XML or hands the data to an accounting or e-invoicing service, and whether other countries are needed. Needed before EXT-11 is specified.

## Usability
- **Colony and hive detail grow with every record** ([#100](https://github.com/oswin02/HiveDirector/issues/100)): the colony detail shows every inspection, treatment, harvest batch and placement (IN-10, RM-13, HV-07, HM-33), the hive detail every placement and stay (HM-34, WA-11). With weekly inspections a colony gains 20 to 30 entries per season, and the open tasks and the harvest move far down. Open: which entries the detail screens keep (e.g. the latest few, the current season) and where the full history lives (a "show all" or a history screen per colony, collapsible sections, grouping by year).
- **Done tasks pile up in the Due tab** ([#101](https://github.com/oswin02/HiveDirector/issues/101)): the Due tab lists every task ever marked done (RM-21), and a task for several colonies creates one per colony (WA-10). Open: which done tasks the tab shows (e.g. the recently done ones, the section collapsed with its count) and whether tasks created together for several colonies show as one row.

## After the MVP
Questions about the extensions in the [backlog](backlog.md). They need answers only when the extension is taken up.

### Shared Foundations
- **Attachments (EXT-03, EXT-06):** Store photos and PDFs as files in a subfolder next to the sync file, referenced by UUID and hash? Size limits and image compression?
- **Business folder and person folders:** how a device connects several folders (the shared beekeeping folder, its own person folder, and for the management the business folder and all person folders), and how a person folder is created and shared with the management (sync format 2, [ADR 0032](../07-decisions/0032-sync-format-2.md)). Needed before the first business module.

### EXT-01 Time Tracking
- Working hours of staff are personal data of employees. In Italy, a tool that can monitor employees needs an agreement with the unions or the labour inspectorate's approval and an information of the staff (Art. 4 Statuto dei lavoratori). How does the app support this, and does it avoid anything beyond the hours (e.g. location)?
- Which activity types? Fixed list or user-defined?
- Is a start/stop timer needed, or is entering a duration enough?

### EXT-02 Vehicle Logbook
- Only distances, or also costs and purpose for tax purposes?
- Does it have to meet the formal requirements of an official logbook (e.g. for tax authorities), or is it for internal use only?

### EXT-11 Income, Expenses and Invoices
- See "Invoices in Italy" above.
- Which categories (e.g. material, feed, treatment, vehicle, honey sales, subsidies), fixed or own ones?
- Is VAT recorded per booking, and which rates?
- Export format for the tax advisor: CSV, PDF, or a format of a specific accounting program?

### EXT-12 Material and Stock
- Which items: jars, lids, labels, frames, foundation, feed, treatment products, others? Own items?
- Is stock booked automatically by other records (e.g. a treatment uses treatment product, a filling uses jars), or only by hand?
- Several storage places (e.g. per apiary or vehicle)?

### EXT-13 Honey Stock and Sales
- If the app prints jar labels: the Honey Directive 2001/110/EC as amended by (EU) 2024/1438 (countries of origin with percentages for blends), Regulation (EU) 1169/2011 on food information and the lot marking of Directive 2011/91/EU. Is traceability one step back and forward (Regulation (EC) 178/2002, Art. 18) covered by the harvest batches?
- Units: kg in buckets, jars of different sizes; is filling (bucket to jars) recorded?
- Customers as records (name, address) for invoices, or free text?
- Prices per product and customer group?

### EXT-14 Evaluations
- Which key figures first: yield per colony, apiary and year; winter losses; treatments per year; working hours per apiary; costs per kg of honey?
- Charts in the app, or tables and export only?

### EXT-15 Queens, Breeding and Pedigree
- Which traits are recorded per inspection or per year (gentleness, calmness on the comb, swarming, hygiene), and on which scale?
- Is a queen moved between colonies (e.g. when requeening), or does a new queen always mean a new record?
- Export of breeding data, e.g. to a breeding association or a breeding database?

### EXT-16 Opt-in Data Pool and Comparisons
- Is the developer willing to run a server, and who hosts it (EU)?
- Which data is shared, and how coarse are locations made?
- How many operations per region are needed before comparisons are shown?
- Legal check: consent, deletion, controller, data processing; is the data still personal after reduction? A data protection impact assessment and EU hosting; the Data Act if hive scales or other sensors are connected.

### EXT-03 Treatment Register
- Does the register have to follow an officially required format (e.g. for veterinary inspections in Italy/South Tyrol), or is it for own documentation only?
- Should text from receipts be read automatically (OCR), or is attaching the image enough?

### EXT-04 Calendar
- Does the calendar replace, extend or only display the reminders and the due overview from the MVP?
- Export to the system calendar (e.g. iCal file) needed?

### EXT-05 Growing Degree Sum
- Is the assumed calculation (January × 0.5, February × 0.75, from March × 1, threshold 200 °C) the one you want?
- Data source: open weather data of the Autonomous Province of Bolzano – South Tyrol? Which stations?
- How often should data be fetched, and is a comparison with previous years needed?

### EXT-06 Photos per Inspection
- How many photos per inspection, and are they synced or kept on the device only?

### EXT-08 Templates, Batch Scanning and Quick Actions
- Which kinds of actions do templates cover: treatment, feeding, reminder, short inspection, others?
- May a treatment template store the withdrawal days? The app never suggests them (RM-11); a template would carry the beekeeper's own value from the label, but this needs a deliberate decision.
- Is every scanned colony saved at once, or can the dose or date be corrected per colony before saving?
- Can a whole batch be undone, e.g. after scanning the wrong hives?
- How does a scan of an empty hive or a hive without an active colony behave in batch mode?

### EXT-09 Hive Types
- Which types are predefined, and in which order?
- Are own types a synced list shared by all devices, or entered as free text per hive?
- Does the type appear on the QR label, and does it change anything else, e.g. the number of frames for brood frames (IN-04)?

### EXT-10 Apiary Location and Navigation
- Which map: an open map such as OpenStreetMap, or Google Maps with an API key?
- Precise or approximate location permission, and is the position only taken on request?
- Does the map need to work offline at remote apiaries?
- Navigation: always ask Android which map app to use, or remember the beekeeper's choice?

### EXT-17 Nicer Labels That Also Advertise the App
- Is the advertising line always on the label, or can the beekeeper switch it off?
- Does the design still fit the existing label sizes (from 20 mm), or does it need a minimum size?
- Colour or black and white, since many beekeepers print in black and white?
