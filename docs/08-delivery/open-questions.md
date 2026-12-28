# HiveDirector – Open Questions

As of: 2026-12-04. Status: draft.

All open points in one place. When a question is answered, move the answer into the right document (and a decision record if there were real alternatives), then delete the question here.

## MVP
No open points.

## Security and Compliance
- **Postal address in the legal notice (AB-06):** the full postal address of the provider is public on the website, in the app and, once the repository is public, in its history. Is it required, or are an e-mail address and a contact point enough? Points to check with a lawyer: D.Lgs. 70/2003 art. 7 (applies to services normally offered for remuneration, so likely once the premium subscription is sold, M25); CRA Art. 13(15) (postal address, e-mail or other digital contact; applies to products made available in the course of a commercial activity); Google Play (public address for developers who are traders under the Digital Services Act). Alternatives if the address should not be public: a P.O. box or c/o address, or a service for legal notice addresses. Until then the address stays as AB-06 says. Raised on 2026-11-28.
- **EU Cyber Resilience Act (CRA, Regulation (EU) 2024/2847)** ([#97](https://github.com/oswin02/HiveDirector/issues/97)): the process, the SBOM and the dependency checks are decided; no support period is promised ([ADR 0094](../07-decisions/0094-no-promise-about-the-length-of-security-updates.md)) ([cyber resilience](../06-quality/cyber-resilience.md), [ADR 0068](../07-decisions/0068-security-tooling.md)). Checked on 2026-11-26 against the text ([ADR 0093](../07-decisions/0093-cra-process-kept-declaration-only-if-commercial.md)): while the app is free and not monetised it is outside the scope, so no declaration or CE marking; the process stays, a draft declaration is ready ([draft](../06-quality/eu-declaration-of-conformity-draft.md)). Open: a lawyer reads ADR 0093 before the public release (advisable); whether the ENISA reporting platform is live; the response targets of the policy, proposed as 7, 14 and 90 days; the declaration if the app becomes commercial ([#144](https://github.com/oswin02/HiveDirector/issues/144)); Gradle dependency verification ([#145](https://github.com/oswin02/HiveDirector/issues/145)). The app is not yet public on Google Play (2026-11-11); the process must exist before it is. NIS-2 does not apply: a one-person developer is below its size threshold and in none of its sectors.

- **ML Kit and consent** ([#98](https://github.com/oswin02/HiveDirector/issues/98)): decided in [ADR 0066](../07-decisions/0066-ml-kit-consent-before-the-first-scan.md). Open: the legal basis named in the privacy policy, and the answers about data safety in the Play Console. The check that nothing goes to Google before the consent is done, see the ADR.
- **Product liability insurance** ([#98](https://github.com/oswin02/HiveDirector/issues/98)): from 2026-12-09, software is a product under Directive (EU) 2024/2853, a missing security update can be a defect, and the loss of data used privately (e.g. by a faulty sync merge) is a damage towards natural persons that the license cannot exclude. The license and the store listing are checked (2026-11-12, [ADR 0025](../07-decisions/0025-proprietary-license.md)). Open for the owner: whether a product liability insurance is worth it, to be asked of an insurance adviser.

## Business
- **Billing of the premium subscription:** closed on 2026-11-20: nothing is sold; the app is open source ([ADR 0082](../07-decisions/0082-open-source-under-apache-2.md)) and the gate became the extended view ([ADR 0083](../07-decisions/0083-simplified-and-extended-view.md)).
- **Selling the subscription** ([#99](https://github.com/oswin02/HiveDirector/issues/99)): earning money on Google Play makes the developer a trader under the Digital Services Act (Art. 30); Google then shows the postal address and phone number in the store listing. The subscription falls under Directive (EU) 2019/770 on digital content (conformity, updates for the period customers may expect, withdrawal right, price information); Google as merchant of record handles part of it and the EU VAT. Open: the trader details, the subscription terms, and the tax side in Italy (VAT number, tax regime) with a tax advisor. The European Accessibility Act does not apply to a microenterprise providing services. Needed before the gate is closed, at the latest before the subscription is sold.
- **Invoices in Italy:** decided on 2026-11-16: the app writes no invoices; it records income, expenses and sales and exports them for the tax advisor ([ADR 0075](../07-decisions/0075-no-invoices-records-and-export-for-the-tax-advisor.md)). FatturaPA for one regime can come back as an extension when there is demand.

## After the MVP
Questions about the extensions in the [backlog](backlog.md). They need answers only when the extension is taken up.

### Shared Foundations
- **Business folder:** decided on 2026-11-16 ([ADR 0076](../07-decisions/0076-business-folder-and-stock-in-the-beekeeping-file.md)): connected in the sync screen, the same rights for every device with it, disconnecting removes the data, a hint after 14 days without sync; stock stays in the beekeeping file.

### EXT-01 Time Tracking
- Decided on 2026-11-12: fixed activity types, a duration or a timer, only hours and no location ([business area](../02-features/business-area.md), TT-08). Open: the employer duties in Italy (Art. 4 Statuto dei lavoratori: agreement with the unions or the labour inspectorate's approval, information of the staff). The app only notes this (TT-08); the operation must check it with its adviser before staff use the time tracking.

### EXT-02 Vehicle Logbook
- Decided on 2026-11-12: distances and purpose, no costs, for internal use (VL-09). Open: whether the Italian tax authority needs a formal logbook for the operation's vehicles; if so, a later extension.

### EXT-11 Income and Expenses
- Decided on 2026-11-16 ([income and expenses](../02-features/income-and-expenses.md)): no invoices; fixed categories with own subcategories; gross amounts with an optional VAT rate; a ZIP export with CSV, PDF and receipts.
- Open: whether a tax advisor needs the CSV in the format of a specific accounting program; whether the fixed categories fit operations outside Italy.

### EXT-12 Material and Stock
- Decided on 2026-11-16 ([material and stock](../02-features/material-and-stock.md)): own items of fixed kinds; the filling uses jars, lids and labels, a purchase books in, the rest by hand; one stock with a place as text.
- Open: booking treatment products by treatments, once the dose is a number; booking feed by feeding (EXT-20).

### EXT-13 Honey Stock and Sales
- If the app prints jar labels: the Honey Directive 2001/110/EC as amended by (EU) 2024/1438 (countries of origin with percentages for blends), Regulation (EU) 1169/2011 on food information and the lot marking of Directive 2011/91/EU. Is traceability one step back and forward (Regulation (EC) 178/2002, Art. 18) covered by the harvest batches?
- Decided on 2026-11-16 ([honey stock and sales](../02-features/honey-stock-and-sales.md)): the app prints no jar labels; the stock is calculated from batches, fillings, sales and corrections; customers are optional records of the business area; a consumer and a retailer price per product. The traceability one step forward is the sale line with its batch and customer.
- Open: whether the traceability CSV (SA-12) meets what the veterinary service asks for.

### EXT-14 Evaluations
- Decided on 2026-11-16 ([evaluations](../02-features/evaluations.md)): all seven key figures, tables and simple charts.
- Decided on 2026-11-16: the winter of EV-03 is 1 November to 31 March, merged colonies count apart and not as losses; the cost per kg of EV-07 is all expenses of the year, without hours.

### EXT-15 Queens, Breeding and Pedigree
- **Decided 2026-11-12 in the draft ([queens and breeding](../02-features/queens-and-breeding.md), [ADR 0072](../07-decisions/0072-queen-as-a-record-of-its-own.md)):** the traits and scales follow the guide "Die Körung der Bienenrasse Carnica" of the Verband Bayerischer Carnicazüchter (VBC, 06.2016); a queen is a record of her own and moves between colonies through an assignment history. Confirmed by the owner on 2026-11-18 for part 1.
- **Assumption to confirm with the Obmann of the Königinnenzüchter Südtirol:** the Südtirol association applies the VBC rules unchanged (same database Beebreed.de). Which deviations are there (test sites, mating stations, deadlines)?
- The VBC guide does not say: how many years and how many test colonies, the minimum values of the traits scored 1 to 4, how the breeding value is calculated (probably in Beebreed.de), the rules of mating stations and artificial insemination. Ask the Obmann for the full Körordnung.
- Does Beebreed.de have an import or export (file format, interface)? Until then the app records the data and shows it in a table to key in.
- **Unit of the colony strength at in- and out-wintering (decided 2026-11-18 for BT-06, BT-07):** occupied bee streets (Wabengassen), a whole number from 0 to 30. The assessment year is the year of the in-wintering. Is that the unit the Körordnung of the Südtiroler Imkerbund uses, and is the nearest-score rule of BT-07 (limits at 0.875, 0.625, 0.375) how the association rounds?
- **Limits of the Körung (decided 2026-11-18 for KO-03):** felt band and hair length follow the DIB Zuchtrichtlinien for the Carnica (felt band F 100 %, ff at most 50 %, f 0 %; hair k 100 %, m at most 30 %, l 0 %; found on bienenzucht.de, not in the VBC guide). The first draft had "long hair at most 30 %" from the VBC guide, which differs: the DIB limits the medium class to 30 % and allows no long hair. Which is right for the Südtirol Körung, and which limits apply to corners (E), rings (R) and hair colour (the web sources do not state them)? Compare with the Körordnung of the Südtiroler Imkerbund. Open for the plain-language form (2026-11-19, KO-07): what do the shell marks O/e, E and R, the discoidal shift and the hair colour mean in words for a beekeeper? The sources found (a Körung talk of the Mellifera association) explain only that the Körung checks the breed (cubital index, hair length, felt band, shell colour), and they call the colour "Panzerfarbe"; is "hair colour" in the guide right? The form explains hair length and felt band only. Decided 2026-11-19: the Körung rules name only workers and drones as samples, so a result has no sample of the queen's wing. Open since the implementation (2026-11-19): do the limits of the shell marks also apply to the drones? The app checks the workers only and shows the drones without a limit.
- **Season of the breeding traits (decided 2026-11-18 for BT-04 and BT-05):** the calendar year. Is that right for a Körung that counts a season from spring to autumn, or does the Körordnung define it differently?
- Is there a document per Körung result (paper, PDF) that is to be attached (M24)? *Answered 2026-11-19:* yes, a Körung report; it comes from a Körstelle or the beekeeper has made it (many beekeepers in South Tyrol do the Körung themselves). It is attached to the result (KO-05).
- Export of breeding data, e.g. to a breeding association or a breeding database?
- **Rules of the Südtiroler Imkerbund (needed before the specification):** the Körordnung with traits, scales, test years, number of test colonies and the form of the result; the owner provides the document.
- Which export format does the association take (paper form, spreadsheet, a database)?
- Queen sale: what must be recorded for traceability (buyer, date, queen number, health certificate)? Is the sale of queens a sale of goods like honey (EXT-11/EXT-13), and what does the law of the sale ask (#99)?
- Artificial insemination: which data (semen source, date, instrument operator) belong to the record?
- Mating stations: only a name and a place, or a record with its registration and its drone colonies? *Answered 2026-12-03:* a record with drone colony and opening times, entered by hand ([queen rearing](../02-features/queen-rearing.md), RS-23).
- Pedigree: warning for inbreeding, and how far back (generations)?

### Queen Rearing (M43)
Open since the confirmation of [queen rearing](../02-features/queen-rearing.md) on 2026-12-03. Until answered its interim values apply.
- Which method: a queenless starter and a queenright finisher (assumed), one colony for both, or another? Is the step "Prepare the finisher" on day −9 right?
- Are the days and texts of the steps right (drone colonies −25, optional as decided on 2026-12-03, finisher −9, starter −1, acceptance +1, capping +5, move the cells +10, hatching +12, eggs +28)? Which steps are missing, e.g. feeding the starter and finisher?
- Is grafting always the way, or are other methods used that need days of their own?
- Where do the queens hatch: incubator, cages in the finisher, or mating nucs? (Decided 2026-12-03: a mating nuc keeps the day it was given and the outcome.)
- Which numbers matter for the comparison: are the rates of RS-12 enough?
- Mating stations (2026-12-03: entered by hand, ADR 0113): are bringing on day +15 (queens 3 to 5 days old) and fetching 14 days later right? (Decided 2026-12-03: single opening dates add to the weekly times.) Should the app later import a file kept by the Südtiroler Königinnenzuchtverein?
- RS-30 gives queens the name of the station as mating place, but a series copied only the drone colony (RS-27): should it copy the name too? *Answered 2026-12-04:* yes, a series copies name and drone colony, so queens made after the station was deleted still get the mating place.
- RS-01 gives the larvae grafted as 1 to 500, RS-12 says each number is 0 or more. The app takes 1 to 500 for the larvae grafted and 0 or more for the later numbers.
- RS-13: the app shows the totals while a year is chosen. Should "All years" show totals too?
- RS-12 and RS-16: more mating nucs can be laying than queens hatched are entered. The app counts them without rejecting or pointing it out. Is a hint wanted?
- Mating stations, interim readings of RS-27 to RS-29 (2026-12-04), are they right?
  - A season with only a first or only a last day is open on the other side; weekly times without a season count the whole year. A station with a season but neither weekly times nor single dates has no opening day, so the station tasks get none.
  - Once the task of bringing is done, fetching counts from its date. The day of fetching is also used for the eggs while the step of fetching is switched off.
  - A changed station places the tasks again only for series that are not cancelled and whose day 28 after grafting is today or later or that have an open station task due today or later, so a new season does not move last year's series. A change of the meeting point or the rules alone leaves the notes of existing tasks; placing a task again writes its notes anew.
  - A step that has a day only after a change gets its task then; a task the beekeeper deleted is not made again. Sync does not place tasks again.
  - The tasks of a series whose station is deleted move with the day of grafting like the other tasks.
  - Choosing a station on a saved series switches bringing and fetching on and makes their tasks; removing it deletes the open ones and the eggs are due on day +28 again. The copied name and drone colony cannot be typed over in the series.
  - The phone number of the warden follows the rule of the contacts (AC-01); the name of the warden and the rules have no length limit.
- New queens, interim readings of RS-17 to RS-19 and RS-32 (2026-12-04), are they right?
  - The limit of RS-17 counts the live queens of the series; a deleted one can be made again. It holds for "Create queen" of a mating nuc (RS-18) and of a colony (RS-32) too.
  - A series that is called off still makes queens. Queens can be made before day 12 after grafting; only a year after the current one is rejected (HM-26).
  - A series with a station gives the father `DRONE_COLONY` also when the station named no drone colony.
  - "Create queen" on a mating nuc shows as soon as the outcome laying is chosen and saves the nuc as shown first. A nuc whose queen was deleted offers one again. The notes read "Mating nuc: " and the hive or number.
  - The form of a colony formation offers every rearing series, called-off ones too, in the extended view only. It cannot be named or changed later (CF-13).
  - The colony page offers "Create queen" for an active colony whenever it has no queen, also after a later queen of it is gone.
- RS-33 and RS-20: the note on an empty hive names a series, so the app shows it in the extended view only. It also stands where a colony is moved into a hive (HM-31). Is that right?

### EXT-21 Contacts of the Apiaries
- Besides name, phone number and notes: e-mail, address, lease terms, the thanks given (e.g. honey)? Until decided only the three fields exist.
- Should the contact of an apiary appear on the apiary's label or in the due overview (e.g. "call before the visit")? Not planned.
- Is the privacy note's wording (AC-15) enough, or does it need a legal check as for the other personal data ([#98](https://github.com/oswin02/HiveDirector/issues/98))?

### Colony Formation (M30)
- Which task texts should be used? Interim: short sentences that name the colony; the owner may prefer his own words.
- A queen cell comes from the queen of a breeder colony: should the app record that queen as the mother of the queen that hatches (pedigree), once queen rearing exists (part 2 of EXT-15)? Not in M30; answered on 2026-12-03: a formation with a queen cell can name a rearing series ([queen rearing](../02-features/queen-rearing.md), RS-32).
- Should a merge keep the history of the merged colony in the surviving one (its inspections, its harvest)? Until decided the merged colony keeps its records and ends with the status `MERGED` (HM-24).
- Should the gate stay for the breeding functions once the whole app is offered for free? The owner decided on 2026-11-19 to keep it for now; it is not part of M30.

### EXT-16 Opt-in Data Pool and Comparisons
- Is the developer willing to run a server, and who hosts it (EU)?
- Which data is shared, and how coarse are locations made?
- How many operations per region are needed before comparisons are shown?
- Legal check: consent, deletion, controller, data processing; is the data still personal after reduction? A data protection impact assessment and EU hosting; the Data Act if hive scales or other sensors are connected.

### Attachments and Treatment Register (M24, [spec](../02-features/attachments-and-register.md))
Decided on 2026-11-12: attachments are synced, 10 photos of 1600 px per inspection, receipts attached without OCR, the register is the beekeeper's own record ([ADR 0069](../07-decisions/0069-attachments-as-files-next-to-the-sync-file.md)). Still open:
- Which format does an official register need (Regulation (EU) 2019/6 Art. 108, Italy and South Tyrol)? Until then the register says it is not that (AB-09, TR-06).
- Do the attachments on the phone come with Android's backup? Its size limit is small; AT-07 only warns the beekeeper without a sync folder.
- Should the app warn when the attachments in the cloud folder pass a size (e.g. 1 GB)? AT-10 only shows the amount.

### EXT-04 Calendar
Decided on 2026-11-27 for M37 ([calendar](../02-features/calendar.md), [ADR 0098](../07-decisions/0098-calendar-shows-events-and-due-items-beside-the-tasks.md)): the calendar adds events of their own and shows them beside the due items; the tasks and the due overview stay; no export to the system calendar. Still open:
- Is an export to the system calendar (iCal file) or repeating events wanted later, e.g. for the meetings of the association?

### EXT-05 Growing Degree Sum
Decided on 2026-11-28 for M39 ([growing degree sum](../02-features/growing-degree-sum.md), [ADR 0100](../07-decisions/0100-weather-data-from-the-open-data-hub-in-steps.md), [ADR 0101](../07-decisions/0101-daily-means-on-the-device-and-a-cache-of-three-years.md)). Still open:
- Which definition of the daily mean does the Landeswetterdienst use for the Grünland-Temperatursumme (mean of all measurements, or minimum and maximum)? The app takes the mean of all measurements (GD-04).
- Guide values for blooms (GD-22): the values come from a newspaper list and from the beekeepers of Wasserburg am Inn, not from a table of the Landeswetterdienst or the Versuchszentrum Laimburg. Ask them for values for South Tyrol (also for robinia and linden, which the app lacks, and for Alpenrose, whose value is only derived) and replace the guide values, see [ADR 0102](../07-decisions/0102-guide-values-for-blooms-from-an-unofficial-list.md) and [ADR 0131](../07-decisions/0131-guide-values-from-wasserburg-and-approximate-values.md).
- The four values of the newspaper list lie higher than those of Wasserburg (birch 400 against 340, cherry 500 against 380, apple 700 against 480, dandelion 700 against 350), so the list of the app mixes two scales. Should all values come from one source ([ADR 0131](../07-decisions/0131-guide-values-from-wasserburg-and-approximate-values.md))?
- Should the sum say anything about the elevation of the station against the apiary? The app shows only the station's sum.

### Honey Quality Mark (HQ-01 to HQ-19, [spec](../02-features/honey-quality.md))
- The Pflichtenheft gives the conductivity in µS/cm with the limit 0.8; the usual unit of the honey directive is mS/cm. The app takes mS/cm. Confirm with the Landesabteilung or the Südtiroler Imkerbund.
- Diastase of honey naturally low in enzymes: the Pflichtenheft asks for at least 8 "in general" and says nothing for these honeys; the law allows at least 3 with HMF up to 15 mg/kg. The app uses 8 with the mark and 3 without it. Is that right?
- Fructose and glucose: the Pflichtenheft names blossom and honeydew honey only. The app applies 60 g/100 g to every class except honeydew (45). Does that hold for chestnut and heather honey?
- Sucrose: the law allows up to 10 g/100 g for some honeys; the app uses 5 g/100 g for all.
- Format of the label numbers of the EOS: whole numbers in ranges, or a prefix and a year as well? The app takes whole numbers (HQ-07).
- The uniform container ("Einheitsbehältnis") and the use of "Bio" or "Roter Hahn" together with the mark are not covered.
- Proof that the yield was not raised by feeding: feedings are records since M35 ([feeding](../02-features/feeding.md)), but the honey quality does not use them. Which proof does the control body ask for (see also [Feeding](#feeding-m35))?
- Cleaning and register: the forms HACCP-Betriebsheft and Herstellerregister ask for entries by the day after the work, no blanks, no deleted entries (errors struck through with date and signature), a signature, showing them to the control body INEQ on request and keeping them until 31 December of the third year after the last entry. Does INEQ accept a PDF of the app, signed on paper, in place of the printed forms? The app deletes no live record itself, but a record can be edited and deleted; is an audit trail wanted?
- A batch has one class. Heather honey mixed with other kinds is not named by the Pflichtenheft; the beekeeper picks the class and with it the water limit (HQ-01). Is the stricter limit of the mixture wanted?
- Honey from two containers mixed into one filling, or honey transferred from one container into another: a filling belongs to one batch and there is no transfer yet (see also the transfer question under Honey Removal). Does the Pflichtenheft ask for a new lot for a mixture?
- Herstellerregister: it names spring and main flow locations; the app lists the apiary of each extraction and cannot tell the flows apart. The number of colonies is taken on the date of the first extraction. Is that what the form means? The operation book shows nothing about feeding; does the form ask for the feedings recorded since M35?
- Should the operation book show the origin per apiary with the number of colonies, or by name only, as now? Ask the control body what it expects to see.

### Honey Removal (HV-12 to HV-27)
- Combs are entered as whole numbers, and half-full ones are added up by the beekeeper (6 half-full = 3). Are half combs (0.5 steps) needed?
- No weight is preset for any hive type, because it depends on the frames of the operation. Should the app suggest a typical weight per type?
- The weight of a type is synced, so all phones of an operation estimate alike ([ADR 0056](../07-decisions/0056-all-hive-types-editable-through-synced-settings.md)); a removal keeps the estimate it was saved with. Should a changed weight offer to recalculate the open removals?
- A container can only hold one batch at a time. Is that enough, or can two batches share a container? Assumed: one.
- Transferring honey from one container into another: wanted by the owner for later (2026-11-07). Does the batch move with its whole amount and a date, and does the old container become free? Not specified yet.
- The honey type of a removal is free text with the earlier types offered. Should the types become a list of their own, as hive types are?

### Feeding (M35)
- Should a feeding book its feed out of the stock (ST-02, kind feed) when the business area is used? Not in M35; the fixed feed list (FD-01) keeps it possible.
- Should the honey quality mark check that no colony of a batch was fed during the flow (honey quality)? Not in M35.

### Combs and Boxes (CB-02)
- A brood comb taken from one colony is often given to another ("−2 BW i.35" on a hive card). Should the record name that colony and record the "+" there too? Today the beekeeper enters both records, or uses the colony formation for a split.
- Should foundation given at an inspection be booked out of the stock (ST-02, kind frames and foundation)?

### EXT-10 Apiary Position and Navigation
Taken up in M18 ([apiary position and navigation](../02-features/apiary-location.md)); the other questions were answered there. The tile server question is closed: M18 has no map ([ADR 0051](../07-decisions/0051-no-map-position-from-gps-and-other-apps.md)); it returns with EXT-18 in M40: the tile server is decided (OpenStreetMap server, used lightly, [ADR 0104](../07-decisions/0104-map-with-openstreetmap-tiles-used-lightly.md)). Open: the server's policy allows only light use; if the load grows, a hosted provider is reconsidered.

### EXT-19 AI-assisted Varroa Detection
- Where does the trained model come from: who trains it, on which labelled diaper images, and under which licence? YOLO models from Ultralytics are AGPL, which has to be checked against the licence of the app.
- TensorFlow Lite or ONNX Runtime Mobile? What do they and OpenCV cost in APK size, and is a model download or a dynamic feature module needed?
- Is stitching needed at all, or is one image with a reference frame or marker enough?
- Which accuracy is acceptable (false positives and negatives), and can the beekeeper correct the result by hand?
- Are the photos kept (overlap with EXT-06 and attachments in sync) or only the count?
- How does the count connect to the existing varroa count, and how is the time span of the mite fall entered?
- Which note makes clear that the result is an aid and not an official treatment decision?
- Should the app ever send images for training? Asked 2026-12-27. Not planned: the about screen says no data goes to the developer (AB-05), ADR 0001 rules out a server, photos can carry location data, and a donation would need its own consent, licence and Play Console changes. For now training images reach the developer only by manual sharing from the phone (share sheet, Tailscale), outside the app. Decide before any upload feature is specified.

### Large Operations over Many Years (review of 2026-11-17)
A review for an operation with 1000 colonies, ten people and ten years of records. The reference data now covers ten years ([ADR 0089](../07-decisions/0089-reference-data-of-ten-years.md)); measured on 2026-11-24: lists under 300 ms, a sync without changes under 2 s and the figures of a year under 500 ms hold; the compressed sync file is 9.8 MB (beekeeping records and harvest only, without the business data).
- **Sync file without limit:** one file holds every record for ever, also the tombstones; every change uploads it whole and every device downloads it whole. After ten years it is 9.8 MB measured for the beekeeping data and about 20 MB estimated with the business data. Two devices writing at the same moment can leave conflict copies in the cloud folder, which the app did not merge. With the year files of M34 the main file is 2.9 MB and the largest year file 0.9 MB with ten years. Decided 2026-11-24 ([ADR 0090](../07-decisions/0090-sync-file-per-year-and-conflict-copies.md), milestone M34): files per year, tombstones stay at 180 days, conflict copies are merged.
- **Photos and receipts on every phone:** decided 2026-11-26: loaded by age and on request ([ADR 0096](../07-decisions/0096-attachments-loaded-by-age-and-on-request.md), AT-13 to AT-15).
- **Roles and closed years:** everyone with the folder can change and delete everything, also bookings of a year that went to the tax advisor. To decide: whether roles or a lock for closed years are wanted, without accounts.
- **Hours for the management:** the evaluations count only the persons whose folder is connected on the device (EV-05); the head of an operation connects ten folders. Decided 2026-11-25: acceptable, it follows from [ADR 0070](../07-decisions/0070-person-folders-and-vehicles-in-the-beekeeping-file.md) (each person's hours stay in their own folder, no accounts); the manual says that the connected folders decide whose hours are counted.
- **Honey stock:** a batch that is not marked as emptied stays on the stock page (SA-09) for ever. Decided 2026-11-25: batches with stock 0 disappear from the stock page 90 days after their last change, done in SA-09 ([#241](https://github.com/oswin02/HiveDirector/issues/241)).
- **Android backup:** Checked 2026-11-25: the database alone is 54.6 MB with the ten-year reference data (3 years 17.2 MB, about 5.4 MB a year), the Android backup accepts about 25 MB per app (to be confirmed on a device), so a large operation exceeds it after four to five years and nothing is backed up then. Decided and done 2026-11-25: the attachments are left out of the backup and the sync screen warns when the database grows toward the limit (SY-29, [ADR 0091](../07-decisions/0091-attachments-not-in-the-android-backup.md), [#240](https://github.com/oswin02/HiveDirector/issues/240)).
