# Feature – Honey Quality Mark South Tyrol

As of: 2026-11-16. Status: binding. Taken up for milestone M26 on 2026-11-14. Sources: *Pflichtenheft für den Sektor Honig* of the Qualitätszeichen Südtirol (Dekret Nr. 21152 vom 26.10.2018, L.G. 12/2005), given by the owner; the *Betriebsmappe Hygiene und Lebensmittelsicherheit* of the Südtiroler Imkerbund (Rev. 00, October 2023) for the cleaning plan, and the two forms *HACCP-Betriebsheft* and *Herstellerregister* for honey (made by the working group Honig of the Qualitätszeichen Südtirol and the Imkerbund with the veterinary service; control body INEQ), which are the paper operation book of the Pflichtenheft; none of them is copied into the repository. Decisions of the owner: all four parts (analyses, lab reports, operation book, label numbers and storage) and the cleaning log (added 2026-11-14), free of charge and part of the honey harvest, not of the business area ([ADR 0074](../07-decisions/0074-honey-quality-data-in-the-free-harvest.md)).

A beekeeper who sells honey under the Qualitätszeichen Südtirol has to meet limits stricter than the law, have the honey analysed in a lab at least once a year, use label numbers handed out by the EOS (Export Organisation of the Chamber of Commerce Bozen), keep an operation book and prove the origin on request. This spec adds to the [honey harvest](harvest.md): the quality data of a batch, the fillings with their label numbers, the hints on heating and storage, the cleaning log of the extraction room and its equipment, and the operation book for the inspection. The app records and checks; it does not issue the quality mark, and it does not replace the control body.

Fields: [data model](../03-domain/data-model.md#harvestanalysis).

## User Stories
- As a beekeeper with the quality mark, I enter the values of the lab report for a batch and see at once which value is over or under the limit of the Pflichtenheft.
- As a beekeeper, I can enter the water content I measured with the refractometer for an extraction and see at once whether it is too high for the batch.
- As a beekeeper who pours several extractions into one container, I see the mean water content of the container.
- As a beekeeper, I keep the lab report (photo or PDF) with the analysis, so I find it at the inspection.
- As a beekeeper, I write down which label numbers went onto the jars of a batch, so the origin of a jar can be traced.
- As a beekeeper, I am warned when I heat honey above 40 °C, when a batch has no analysis in its year and when honey in a container is older than two years.
- As a beekeeper, I note which cleaning agent I used for the extractor, the tools and the room, so I can show it at an inspection.
- As a beekeeper, I print the operation book of a year as one PDF for the control body.

## Acceptance Criteria

### Class and Mark of a Batch
| ID | Criterion |
|---|---|
| HQ-01 | A batch has an optional quality class (blossom or nectar honey, honeydew honey also mixed with blossom honey, chestnut honey, heather honey (Calluna), linden honey, honey naturally low in enzymes such as robinia or gamander honey) and a switch "Quality mark South Tyrol", off by default. Both are set in the batch form (HV-01) and shown in the batch detail. A batch without a class is checked with the general limits (HQ-02). |

### Limits and Analyses
| ID | Criterion |
|---|---|
| HQ-02 | The limits are a table in the app (the table below), chosen by the class and the switch of HQ-01. With the mark the values of the Pflichtenheft apply, without it the legal values, which differ only for water and HMF. Conductivity is in mS/cm; the Pflichtenheft writes µS/cm, which is a slip ([open questions](../08-delivery/open-questions.md#honey-quality-mark)). |
| HQ-03 | A batch holds any number of analyses. An analysis has a date (today first, not in the future), the lab as free text, and these values, all optional: water (%), HMF (mg/kg), diastase number (Schade), fructose and glucose together (g/100 g), sucrose (g/100 g), water-insoluble matter (g/100 g), free acids (meq/kg) and electrical conductivity (mS/cm); and notes. A value is a number greater than or equal to 0 with up to three decimals, comma or point as separator (HV-04); an analysis without any value is rejected. An analysis is edited and deleted from its row in the batch after asking. |
| HQ-04 | Next to each value the analysis shows whether it is within the limit of HQ-02, too high or too low; a value without a limit for the class of the batch (conductivity of linden and heather honey) shows no mark. The batch shows the verdict of its latest analysis (by date, then by the time it was added): "meets the limits", or the number of values outside them. A change of the class or the switch of the batch changes the verdicts at once; nothing is stored about them. |
| HQ-17 | The form of an extraction (HV-22) has an optional field "Water content (%)" for the value read from the refractometer: a number from 5 to 40 with up to two decimals, comma or point (HV-04). Without a value nothing changes for the extraction. The value is shown in the extraction's row in the batch detail. |
| HQ-18 | A water content is shown with its verdict against the water limit of HQ-02 for the class and the mark of the batch: within, or too high. Above the limit the form says that honey this wet can ferment and the Pflichtenheft does not accept it; saving is still possible. A change of the class or the switch of the batch changes the verdicts at once. |
| HQ-19 | When a batch holds several extractions and every one has a water content (HQ-17), the batch detail shows the amount-weighted mean of the values as "about … %" with the verdict of HQ-18; the mean is not stored. With a missing value in one extraction no mean is shown. A change of an amount or a value, or of the class or the switch of the batch, changes it at once. The mean of the extractions is not the result of an analysis (HQ-03) and is not shown as one. |
| HQ-05 | A batch with the mark that has no analysis dated in the calendar year of the batch shows the hint "No analysis this year" in the batch list and the batch detail. The hint is not shown for the current year before 1 October. |
| HQ-06 | An analysis holds up to 3 lab reports, each an image or a PDF (AT-03), taken with the camera in the app or chosen from the system picker, shown as small pictures with the PDF opened in a viewer and shared as for receipts (TR-02). A report is removed after asking (AT-08). Deleting the analysis or the batch deletes its reports with it (AT-09). The sync folder carries the files as for receipts (AT-04 to AT-06); the hint of AT-07 applies. |

#### Limits (HQ-02)
| Value | With the mark | Legal (without the mark) |
|---|---|---|
| Water | ≤ 18.5 %; heather honey ≤ 20 % | ≤ 20 %; heather honey ≤ 23 % |
| HMF | ≤ 15 mg/kg; honey low in enzymes ≤ 25 mg/kg | ≤ 40 mg/kg; honey low in enzymes ≤ 80 mg/kg |
| Diastase number | ≥ 8 | ≥ 8; honey low in enzymes ≥ 3 |
| Fructose + glucose | blossom and every other class ≥ 60 g/100 g; honeydew honey ≥ 45 g/100 g | as with the mark |
| Sucrose | ≤ 5 g/100 g | as with the mark |
| Water-insoluble matter | ≤ 0.1 g/100 g | as with the mark |
| Free acids | ≤ 50 meq/kg | as with the mark |
| Conductivity | ≤ 0.8 mS/cm; honeydew and chestnut honey ≥ 0.8 mS/cm; linden and heather honey no limit | as with the mark |

### Fillings, Heating and Storage
| ID | Criterion |
|---|---|
| HQ-07 | A batch holds any number of fillings. A filling has a date (today first, not in the future), the number of jars (a whole number from 1), optionally the label numbers from and to (whole numbers from 1, both or none, from not above to) as handed out by the EOS, optionally the jar size in grams (whole grams greater than 0) and notes. When both label numbers are given and their count differs from the number of jars, the form says so and asks for confirmation before it saves. A filling is edited and deleted from its row after asking. |
| HQ-08 | When the label numbers of a filling overlap those of another live filling, of any batch on the device, the form names the batch of that filling and its code and asks for confirmation before it saves. |
| HQ-09 | A batch holds any number of re-liquefyings of the honey. A re-liquefying has a date (today first, not in the future), the temperature measured in the honey in °C (a whole number from 20 to 100), optionally the type of the melting device as text, offered from earlier ones, the temperature of the device in °C (20 to 100) and notes. Above 40 °C in the honey the form and the row say that the honey no longer meets the Pflichtenheft; the batch with the mark shows the hint "Heated above 40 °C" in its detail and in the list. A re-liquefying is edited and deleted after asking. |
| HQ-10 | A batch with the mark whose container is not emptied (HV-27) and whose oldest extraction, or its date when it has none, is more than two years back shows the hint "Stored for more than two years" in the batch list and the batch detail. A batch without a container is not checked. |

### Cleaning Log
*After the cleaning plan of the Südtiroler Imkerbund ([open questions](../08-delivery/open-questions.md#honey-quality-mark)): the extractor, tools, surfaces, tanks and jars are cleaned before and after every use, the agent is written down.*

| ID | Criterion |
|---|---|
| HQ-13 | Under More → Honey harvest, "Cleaning" lists the cleanings, newest first, with date, what was cleaned or checked and the agent, grouped by year; "Add cleaning" opens the form; a cleaning is edited and deleted from its row after asking. A cleaning has a date (today first, not in the future) and the following, at least one of them: *cleaned* items from extraction room, equipment (extractor, tools, tanks, work surfaces), floor plates for the combs, reused jars, melting device, other; *checked* items from disposable towels and soap dispenser, waste bin emptied, equipment checked for rust, lids; further the cleaning agent as text of 1 to 60 characters, required when an item is cleaned; the person (WA-02: this device's person, which can be changed); notes. Cleanings do not belong to a batch. |
| HQ-14 | The form offers the agents used in earlier cleanings, the one of the last cleaning first, so the agent need not be typed again. A cleaning in which an item is cleaned but no agent is given is rejected with a message. |
| HQ-15 | The cleanings of the day are shown in the detail of a batch next to each of its extractions and fillings, with "Add cleaning". |
| HQ-16 | A batch with the mark whose extraction or filling has no cleaning of the extraction room or the equipment on its day shows the hint "No cleaning recorded on this day" at that row. A batch without the mark shows no hint. |

### Operation Book
| ID | Criterion |
|---|---|
| HQ-11 | "Operation book" in the batch list's menu asks for a year (the year of the batch date; the current year first, years with batches offered) and shares a PDF through the share dialog, in two parts that follow the forms of the Qualitätszeichen. *Producer register:* the number of live colonies on the date of the first extraction of the year; for each batch of the year, by code (the lot): date, honey type, class, mark, the extractions with date, person, kg and, when entered, the water content (HQ-17), and the total (HV-06, HV-22), the apiaries the colonies were at on the batch date (WA-14) of its removals and entries as the origin, "Unknown apiary" for a deleted one and "Not recorded" for an amount of the whole extractor, the analyses with every value and its verdict (HQ-04), the fillings with date, jars, jar size and label numbers, the treatments of the year with date and product, and a line for the signature. *Operation book (hygiene):* the cleanings of the year (HQ-13) with date, agent and person and, on lines of the full width so nothing is cut off, what was cleaned and checked, and the re-liquefyings (HQ-09) by date, and a line for the signature. A year without batches, cleanings and treatments shows a message and creates no file. The export adds a step to the trail without any content of the records (CLAUDE.md, Error Log). |

### Sync and Rights
| ID | Criterion |
|---|---|
| HQ-12 | The sync file carries `qualityClass` and `qualityMark` of the batches, `waterMilli` of the extractions and the new records, the cleanings among them (format 11); the lab reports are attachments with an `analysisId`. A file of format 10 is upgraded without them; an older app asks for an update and does not write (SY-08). The merge, tombstones and cascades follow the rules of the [sync format](../04-architecture/sync-format.md#merge); deleting a batch also deletes its analyses, fillings, re-liquefyings and their reports (HV-24, SY-18). |

## Out of Scope
- Cleaning of rooms and items outside the honey work (toilets, cooling, clothes, drains, ceilings), the safety data sheets and the other parts of the HACCP folder of the Südtiroler Imkerbund (training records, pest control, traceability forms): the app records the cleaning of the honey work only.
- That the control body accepts a printout of the app instead of the paper forms, which ask for entries by the next day without blanks and deletions, a signature and a keeping of three years after the last entry ([open questions](../08-delivery/open-questions.md#honey-quality-mark)). The app deletes no live record by itself.
- The quality mark itself: the contract with the Landesabteilung, the labels and their numbers (they come from the EOS), the contribution, the control body, the sample taking and the lab analysis. The app does not state that a batch may carry the mark; it shows the limits, hints and records.
- Jars as stock, sales and the traceability to customers (EXT-13, M27).
- The proof that the yield was not raised by feeding: feedings are records since M35 ([feeding](feeding.md)), the honey quality does not check them ([open questions](../08-delivery/open-questions.md#honey-quality-mark)).
- A check of the place of an apiary against the region of the mark (the Pflichtenheft allows Südtirol honey only; the app does not check positions).
- Honey of several containers mixed into one filling, and transferring honey from one container into another: a filling belongs to one batch ([open questions](../08-delivery/open-questions.md#honey-quality-mark)).
- The uniform container ("Einheitsbehältnis"), its labels and the other marks "Bio" and "Roter Hahn" used together with the mark.
- Rules of the Südtiroler Imkerbund or the Landesabteilung beyond the Pflichtenheft.
