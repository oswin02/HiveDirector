# Feature – Reminders and Treatments

As of: 2026-11-21. Status: binding. Derived from the requirements and the data model; criteria beyond them were confirmed by the project owner on 2026-10-29.

Setting a reminder is an MVP flow with a Compose UI test (see [testing strategy](../06-quality/testing-strategy.md)). Fields: [data model](../03-domain/data-model.md#reminder). Calculations: [data model](../03-domain/data-model.md#calculated-values).

## User Stories
- As a beekeeper, I am notified when a colony is due for its next inspection.
- As a beekeeper, I set my own inspection interval per colony and a default per season.
- As a beekeeper, I record a treatment with its withdrawal period and am reminded when the period ends.
- As a beekeeper, I create my own reminders, e.g. "add honey super".

## Acceptance Criteria

### Inspection Due Dates
| ID | Criterion |
|---|---|
| RM-01 | The next inspection due date is the date of the latest inspection plus the colony's `inspectionIntervalDays`, or the season default if empty. |
| RM-02 | Without any inspection, the due date is the date of the colony's first placement plus the interval. Without a placement, there is no due date. |
| RM-03 | The season default is the one for today's date: e.g. 7 days from April to July, 14 days otherwise. At a season change, due dates of colonies without their own interval shift accordingly. Periods and days are editable in the settings, never hard-coded. *Changed 2026-11-21:* while today lies in a winter rest (RM-41), the interval of the first period after it applies. |
| RM-04 | Only `ACTIVE` colonies get inspection due dates and notifications. |
| RM-05 | Inspection due dates are calculated, never stored, and are not part of the sync file. |

How the next inspection due date is found:

```mermaid
flowchart TD
    start(["Colony"]) --> active{"Status ACTIVE?"}
    active -- no --> none(["No due date"])
    active -- yes --> insp{"Any inspection?"}
    insp -- yes --> base1["Base: date of the latest inspection"]
    insp -- no --> plc{"Any placement?"}
    plc -- no --> none
    plc -- yes --> base2["Base: start of the first placement"]
    base1 & base2 --> own{"inspectionIntervalDays set?"}
    own -- yes --> i1["Interval: the colony's own"]
    own -- no --> i2["Interval: season default for today"]
    i1 & i2 --> due(["Due date: base + interval"])
```

### Treatments
| ID | Criterion |
|---|---|
| RM-10 | A treatment is saved with colony, start date, product and withdrawal days. End date, dose and notes are optional. |
| RM-11 | Withdrawal days must be entered by the user (0 or more). The field starts empty. The app never suggests or pre-fills a value. *Changed 2026-11-04:* a record created from a treatment template gets the withdrawal days the beekeeper entered in the template (TP-02, [ADR 0043](../07-decisions/0043-withdrawal-days-in-templates.md)). |
| RM-12 | The end of the withdrawal period is the treatment's end date, or its start date if empty, plus the withdrawal days ([ADR 0009](../07-decisions/0009-withdrawal-from-treatment-end.md)). It is calculated, never stored, and the app notifies the user on that date. Changing or deleting the treatment changes or removes the notification. |
| RM-13 | The colony shows an active withdrawal period clearly until it has ended. |
| RM-14 | The treatment start date is not in the future. |
| RM-15 | The treatment end date is optional, not before the start date, and may be in the future. |

### Custom Reminders
| ID | Criterion |
|---|---|
| RM-20 | A custom reminder is saved with a title and a due date. Colony and notes are optional. *Changed 2026-11-02:* reminders become tasks, which may also name an apiary and a person (WA-03). |
| RM-21 | A reminder can be marked as done. Done reminders no longer notify and are listed separately. |

### Notifications
| ID | Criterion |
|---|---|
| RM-30 | Notifications are scheduled locally on the device, without a server. |
| RM-31 | Due notifications are shown at the time of day set in the settings (default 08:00). |
| RM-32 | The app requests the exact alarm permission and first explains why it is needed. Without the permission, the app still works and shows due items inside the app. |
| RM-33 | On Android 13 and newer, the app requests the notification permission and first explains why it is needed. |
| RM-34 | After a device restart, a time change or an app update, all pending notifications are scheduled again. |
| RM-35 | After every local change and every sync, notifications are rescheduled from the current data. |
| RM-36 | Tapping the daily notification opens the due overview. *Changed 2026-11-02:* previously it opened the colony or reminder of its item (LO-11). |
| RM-37 | The app shows an overview of everything due, sorted by date, with overdue items first: the next inspection of every active colony, withdrawal periods not yet ended, open out-winterings of the breeding assessments (RM-40), and open reminders, without a time limit. Done reminders are listed separately below. |
| RM-38 | On a day with due items, the app shows one notification at the reminder time that sums up the inspections due, the ends of withdrawal periods, the open out-winterings and the reminders ([ADR 0022](../07-decisions/0022-one-daily-alarm.md)). *Changed 2026-11-02:* previously one notification per item (LO-11). *Changed 2026-11-27:* also the events that start that day (CA-05). |
| RM-39 | Notifications missed while the phone was off or without the exact alarm permission are not shown afterwards; the items show as overdue in the overview. |
| RM-40 | For an active colony whose breeding assessment of a year has an in-wintering and no out-wintering, the overview lists "Out-wintering <year> open" with the date 1 March of the following year (the spring of the out-wintering, BT-06). From that day the item is overdue until the out-wintering is entered; items with a later date are listed as coming. Tapping it opens the form of that assessment. A colony that is not active, or a deleted assessment, has no item. In the simplified view (QN-17) the item is not listed, because it leads into a breeding function (*changed 2026-11-20*, ADR 0083). |
| RM-41 | *Added 2026-11-21 ([ADR 0085](../07-decisions/0085-winter-rest-as-a-season-without-inspections.md)):* A season period (RM-03) can be a winter rest instead of having days. A next inspection due date (RM-01, RM-02) that falls into a winter rest moves to its last day, the day before the next period with days starts; this holds for colonies with and without their own interval. At least one period has days. By default: from 1 March 14 days, from 1 April 7 days, from 1 August 14 days, from 1 November winter rest. |
| RM-42 | *Added 2026-11-21 ([ADR 0087](../07-decisions/0087-skip-an-inspection-and-switch-inspection-reminders-off.md)):* A due inspection can be skipped for a colony without recording an inspection. A skip counts like an inspection for the next due date: skipped on 21 November plus the interval, moved to the end of a winter rest (RM-41). A skip is saved on the colony (`inspectionSkippedOn`) and synced. No inspection record is created, so the history, the evaluations and the breeding averages stay as they are. |
| RM-43 | Every due inspection in the due overview has a symbol to skip it; the expanded row of an apiary (LO-09) skips all its due inspections at once. Only inspections that are due or overdue can be skipped; a colony whose next inspection lies in the future keeps it. |
| RM-44 | The "⋮" menu of the due overview switches inspection reminders off for this device; they are on by default. While it is off, the due overview and the daily notification list no inspections and a card in the due overview says so and switches them on again; tasks, ends of withdrawal periods and open out-winterings are not affected (RM-37, RM-38). Switching it off also removes the notification of the day, as the rescheduling does after every change (RM-35). |
| RM-45 | Switching "Inspection reminders" on again acknowledges what was due until then: every active colony whose inspection is due or overdue gets a skip dated today (RM-42), so no flood of overdue colonies appears after the winter. Colonies inspected during the pause keep their own due date. |
| RM-46 | *Added 2026-11-22:* The "⋮" menu of the due overview has "Display period". There the beekeeper sets, for this device, how many days ahead due items are shown (7, 14, 30 or 90 days, or all; default all) and how many days of done tasks are shown (7, 14, 30 or 90 days; default 14, WA-16). The choice is not synced. |
| RM-47 | The look-ahead of RM-46 only limits what the due overview shows: an item whose date lies more than that many days after today is hidden; items due today and overdue items always stay. Due dates, the daily notification (RM-38) and the done tasks of RM-21 are not changed by it. When items are hidden, a line below the list says how many and offers to show all. |

## Out of Scope
- Weather-based reminders
- A treatment product database
