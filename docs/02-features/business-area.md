# Feature – Business Area: Foundation, Time Tracking and Vehicle Logbook

As of: 2026-12-17. Status: binding; the gate became the extended view on 2026-11-20 (ADR 0083); BU-10 to BU-16 and the change of BU-01 for M27 confirmed by the owner on 2026-11-16; the folder hint of BU-13 moved to the start page on 2026-11-18 (LF-25). Taken up from the backlog (EXT-01, EXT-02 and the shared foundations "business folder and person folders" and "premium") for milestone M25 on 2026-11-12. Decisions of the owner: the business area was to be a premium subscription ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)), open as a preview behind a gate ([ADR 0071](../07-decisions/0071-premium-gate-as-a-port-open-as-a-preview.md)); the time tracking has fixed activity types, a duration or a timer, and records hours only; the vehicle logbook records distances and purpose, no costs; each person's data lies in a folder of their own ([ADR 0070](../07-decisions/0070-person-folders-and-vehicles-in-the-beekeeping-file.md), [ADR 0032](../07-decisions/0032-sync-format-2.md)).

An operation with staff wants to know how many hours go into which apiary and how many kilometres the vehicles drive. This spec adds the **Business** area to the bottom bar, the sync of person folders, the working hours of a person and a logbook for several vehicles and people. The money, stock and sales modules follow in M27 and use the same foundation, with the business folder ([ADR 0076](../07-decisions/0076-business-folder-and-stock-in-the-beekeeping-file.md)).

## User Stories
- As a beekeeper, I enter how long I worked at an apiary, or I start a timer when I arrive and stop it when I leave.
- As a member of staff, I see only my own hours and trips, and the management sees the ones of all persons whose folder it connects.
- As the head of an operation, I see the hours per apiary and per person for a month and hand them to my tax advisor as a table.
- As a driver, I note a trip with the vehicle, the kilometres and the purpose in a few taps.
- As the head of an operation, I see how many kilometres each vehicle drove in a year.

## Acceptance Criteria

### The Business Area
| ID | Criterion |
|---|---|
| BU-01 | The bottom bar and the navigation rail have the area "Business" after "Due". Its start page lists the modules "Time" and "Logbook" ("Vehicle logbook"). Further business modules (M27) add their entries there. *Changed for M27:* the start page lists Time, Logbook, Income and expenses, Stock, Sales and Evaluations. |
| BU-02 | *Changed 2026-11-20 ([ADR 0083](../07-decisions/0083-simplified-and-extended-view.md)):* The settings offer the view "Simplified" or "Extended"; the choice is kept on this device and not synced. The simplified view hides the area "Business" from the bottom bar and the navigation rail, the links of the business area from the filling and the batch, and the breeding functions of QN-17. The extended view shows them all. Switching only hides or shows: records stay, keep syncing, can be exported and are there again in the extended view. Previously a gate in front of the business area, open as a preview of a paid subscription ([ADR 0071](../07-decisions/0071-premium-gate-as-a-port-open-as-a-preview.md)). |
| BU-03 | Everything about the bees stays usable in both views (hives, colonies, inspections, treatments, harvest, tasks, labels, sync). No beekeeping module depends on a business module; a build check fails when one does. *Changed 2026-11-20:* "in both views" instead of "whatever the gate says" (ADR 0083). |

### Person Folders
| ID | Criterion |
|---|---|
| BU-04 | The sync screen lists the connected folders: "Beekeeping" as before and one entry per connected person. "Connect person folder" asks for a person and, through the system folder dialog, a folder. The person's records lie in the file `hivedirector-person-<person id>.json.gz` in it. |
| BU-05 | A device offers "Connect person folder" for its own person (WA-02) and, for the management, for any active person; there are no accounts, so who sees whose data is decided by the folders a device is given in the storage app. Without "This is me" only the choice of a person is offered, with a hint. A person has at most one folder per device. |
| BU-06 | Each connected folder syncs on its own with the rules SY-01 to SY-21, at the same moments (SY-04) and in the same run. When one folder fails (permission gone, file damaged, newer format), the others still sync, and the sync screen shows the state of each folder. |
| BU-07 | A person's file holds only the records of that person (time entries and trips). Records refer from a person's file to beekeeping data (apiary, colony, vehicle), never the other way. When the referred record is not on the device, the entry shows "Unknown apiary" (or colony or vehicle) instead of failing. |
| BU-08 | Disconnecting a person folder keeps the records on the device, as SY-13 does for the beekeeping folder. The sync screen offers to remove the records of other persons from the device in the same dialog. |
| BU-09 | Vehicles are records of the beekeeping file, so every device offers them. They hold no personal data. |

### Time Tracking
| ID | Criterion |
|---|---|
| TT-01 | A time entry has the person, a date that is not in the future, a duration of 1 to 1440 minutes, an activity, optionally an apiary or a colony (not both), and notes. The form offers the active persons to choose from (WA-02); a new entry has the device's person preselected, and when the device has none, no one, so that saving asks for a choice. |
| TT-02 | The activities are a fixed list: inspection, treatment, harvest, honey processing, feeding, work at the apiary, workshop, administration, other. The list is not editable. |
| TT-03 | The duration is entered in hours and minutes. Alternatively the beekeeper starts a timer with an activity and optionally an apiary, and stops it later; the stop opens the entry with the elapsed time rounded up to whole minutes, which can be changed before saving. Only one timer runs per device. It is stored on the device and survives a restart of the app. A timer older than 24 hours is not turned into an entry: the stop asks for the duration. |
| TT-04 | The list of the time entries is newest first, one month at a time with the sum of the month; it shows the entries of the device's person. Where the device has records of other persons, a filter chooses one person or all. |
| TT-05 | Totals for a month or a year are shown per activity and per apiary, and where the device has several persons per person. |
| TT-06 | An entry can be changed and deleted by its owner's device, the device whose person ("This is me") is the person of the entry, and by the device that made it (`createdBy`, [ADR 0092](../07-decisions/0092-the-creating-device-may-change-an-entry-for-another-person.md)), also when the entry is for another person. On any other device, including one without such a person, the entry opens read-only, with a line saying so and without Save and Delete. Deleting follows the sync rules for deleted records (SY-09). |
| TT-07 | Entries are exported for a month or a year as CSV through the share dialog, with the columns date, person, activity, apiary, colony, minutes, hours (decimal) and notes. |
| TT-08 | The app records only the hours the person enters or the timer they start. It records no location and no times of day outside the timer, and nobody sees the hours of a person unless they connected that person's folder. A short notice says so when a person folder is connected first and below the first time entry; it points out that the operation may have to inform its staff and agree on the use of such records with them. |

### Vehicle Logbook
| ID | Criterion |
|---|---|
| VL-01 | Vehicles are added, renamed and marked inactive in the logbook: a name of 1 to 60 characters and optionally the licence plate. An inactive vehicle is no longer offered but stays on the trips. |
| VL-02 | A trip has the person, the vehicle, a date that is not in the future, the distance, optionally the odometer reading at the start and at the end, a start and a destination, and a purpose. Start and destination are an apiary, home (VL-10) or free text. The person is chosen as in TT-01 (the device's person preselected). |
| VL-03 | The distance is entered in whole kilometres, or it is the difference of the two odometer readings, which must then both be given with the end not below the start. A distance of 0 is refused. |
| VL-04 | After choosing the vehicle the start reading is suggested from the end reading of the vehicle's latest trip. |
| VL-05 | The purpose is free text; the last five purposes are offered for a quick choice. |
| VL-06 | The list of the trips is newest first, one year at a time, with the totals per vehicle, and where the device has several persons per person. It starts with the trips of the device's person, as in TT-04, or with all while the device has none; a filter chooses "Mine", everyone, one person or a vehicle. |
| VL-07 | A trip can be changed and deleted by its owner's device and by the device that made it, as in TT-06; on any other device it opens read-only. |
| VL-08 | The trips of a year are exported as CSV and as a PDF with the totals per vehicle, through the share dialog. |
| VL-09 | The logbook is the operation's own record. The app does not claim that it meets the formal requirements of an official logbook of the tax authority; the logbook says so in one line. |
| VL-10 | *Added 2026-12-15 ([ADR 0122](../07-decisions/0122-home-as-a-field-of-the-trip.md)):* "Home" (German "Wohnort") is a fixed choice for start and destination, next to the apiaries and free text, also for both of one trip. No address is stored, and there is no setting. A saved trip records only that it started or ended at home; the list, the CSV and the PDF show the word "Home". |

### Business Folder (M27)
| ID | Criterion |
|---|---|
| BU-10 | The sync screen offers "Connect business folder", through the system folder dialog. The business records lie in the file `hivedirector-business.json.gz` in it, with `area` `business`; the receipts of bookings lie in `attachments` next to it. It syncs with the rules SY-01 to SY-21 and BU-06, in the same run as the other folders. |
| BU-11 | The business file holds bookings and their subcategories, products, customers, sales and their lines, and the corrections of the honey stock. They refer to beekeeping data (batches, stock items), never the other way. Stock items and stock bookings are beekeeping data ([material and stock](material-and-stock.md)). |
| BU-12 | Every device that connects the business folder sees and changes all business records; there are no rights per person. When connecting, a line says that access is given by sharing the folder in the storage app and that every phone with it sees the money, customers and prices of the operation. |
| BU-13 | Business records can be created before the folder is connected; they stay on the device and are written at the first sync with the folder. The business start page shows at its top that the folder is not connected yet, with a button to connect it (LF-25); Evaluations says it where figures from the folder are missing (EV-11). |
| BU-14 | "Disconnect business folder" asks first and then removes all business records and their receipts from the device; the folder and the file stay as they are. The dialog says that a phone which is never disconnected keeps the last state. |
| BU-15 | When the business folder has not synced successfully for 14 days, the business start page shows a hint with the date of the last successful sync and a link to the sync screen. The app never removes business data on its own. |
| BU-16 | A file whose `area` is not `business` is rejected when connected as business folder, like a damaged file (SY-07). |
| BU-17 | *Added 2026-11-20 (ADR 0083):* A new installation starts in the simplified view. A device that holds business records (time entries, trips, vehicles, bookings, stock items and bookings, products, customers, sales, honey corrections) or breeding records (needle and powdered sugar tests, breeding assessments, Körung results) when it first asks for the view starts in the extended view. That first answer is kept; from then on only the beekeeper's choice counts. |
| BU-18 | *Added 2026-12-17 ([ADR 0127](../07-decisions/0127-disconnect-keeps-unsynced-records.md), [#300](https://github.com/oswin02/HiveDirector/issues/300)):* "Disconnect business folder" removes nothing while business records on this device are not in the business folder yet (SY-30): the folder stays connected and the sync screen says to sync first. The removal waits for a running sync and the sync for the removal. |
| BU-19 | *Added 2026-12-17 ([ADR 0127](../07-decisions/0127-disconnect-keeps-unsynced-records.md), [#300](https://github.com/oswin02/HiveDirector/issues/300)):* Removing the records of other persons when a person folder is disconnected (BU-08) keeps the hours and trips that are not in a person folder yet; the sync screen says how many were kept. |

## Out of Scope
- A subscription or any other sale: nothing is sold, the app is open source ([ADR 0082](../07-decisions/0082-open-source-under-apache-2.md), [ADR 0083](../07-decisions/0083-simplified-and-extended-view.md)).
- Costs and fuel of trips (they belong to the expenses, EXT-11), the position of the vehicle, automatic recording of hours or trips.
- Approval of hours by the management, wages, payroll.
