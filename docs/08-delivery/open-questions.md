# HiveDirector – Open Questions

As of: 2026-11-02. Status: draft.

All open points in one place. When a question is answered, move the answer into the right document (and a decision record if there were real alternatives), then delete the question here.

## MVP
- **Public address of the privacy policy:** Google Play needs a public web address for [`PRIVACY.md`](../../PRIVACY.md) before the first upload ([play-console.md](../../fastlane/play-console.md)). The repository is private, so a GitHub link is not reachable. Where is it published: a public GitHub Pages site or gist, the developer's own website, or another host? ([#70](https://github.com/oswin02/HiveDirector/issues/70)) Since [ADR 0038](../07-decisions/0038-qr-code-is-a-link.md) the owner's domain `hivedirector.app` is the natural place.
- **Domain `hivedirector.app` for the QR links:** decided on 2026-11-02 ([ADR 0038](../07-decisions/0038-qr-code-is-a-link.md)). Open, by the owner: register the domain, choose the hosting (e.g. GitHub Pages of a public repository with the domain set), and publish `/.well-known/assetlinks.json` (template in [`web/`](../../web/README.md)) with the package names `de.oswaldpitscheider.hivedirector` and `de.oswaldpitscheider.hivedirector.debug` and the SHA-256 fingerprints of the release and debug certificates, plus a short page for people without the app. Until then the links open the app only after allowing it under "Open by default" in Android's app settings.

## Business
- **Billing of the premium subscription:** decided on 2026-11-02 that the business area is premium and the beekeeping stays free ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)). Open: price and period (monthly, yearly); Google Play Billing, which needs network access for the purchase check and a change of the privacy policy and the Play Console answers; and how a subscription bought by the management reaches the other phones of the operation, which have no account ([ADR 0001](../07-decisions/0001-no-backend-file-sync.md)) — e.g. only the management's devices need it, as only they open the business area. Needed before the first business module (M15 or later).
- **Invoices in Italy:** the owner wants invoices in the income and expenses module ([EXT-11](backlog.md#ext-11--income-expenses-and-invoices)). In Italy, electronic invoices through the Sistema di Interscambio (FatturaPA XML) are required for nearly all invoices, since 2024 also under the flat-rate scheme; a PDF alone is usually not a valid invoice. Open: which invoices the operation writes (to consumers, to retailers, abroad), whether the app creates the FatturaPA XML or hands the data to an accounting or e-invoicing service, and whether other countries are needed. Needed before EXT-11 is specified.

## After the MVP
Questions about the extensions in the [backlog](backlog.md). They need answers only when the extension is taken up.

### Shared Foundations
- **Attachments (EXT-03, EXT-06):** Store photos and PDFs as files in a subfolder next to the sync file, referenced by UUID and hash? Size limits and image compression?
- **Business folder and person folders:** how a device connects several folders (the shared beekeeping folder, its own person folder, and for the management the business folder and all person folders), and how a person folder is created and shared with the management (sync format 2, [ADR 0032](../07-decisions/0032-sync-format-2.md)). Needed before the first business module.

### EXT-01 Time Tracking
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
- Legal check: consent, deletion, controller, data processing; is the data still personal after reduction?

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
