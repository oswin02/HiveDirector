# Feature – Queen Rearing

As of: 2026-12-04. Status: binding, confirmed by the owner on 2026-12-03; the days and task texts are interim values. Part of breeding part 2 (EXT-15), split off as milestone M43 because it does not wait for the answers of the Obmann; sale of queens, export and breeding value stay in M38. Decisions: [ADR 0112](../07-decisions/0112-rearing-series-with-ordinary-tasks.md), [ADR 0113](../07-decisions/0113-mating-stations-entered-by-hand.md). *Added 2026-12-03:* mating stations (RS-23 to RS-31); supporting drone colonies of one's own is optional. Decided the same day: the day a nuc is given, single opening dates, a series on a colony formation (RS-32) and a hint on a hive used as a mating nuc (RS-33). *Decided 2026-12-04:* a series copies the name of the station too (RS-27, RS-30), and with a mating station `LAYING` stays on and is due on the day of fetching (RS-27 to RS-29). The days and task texts are interim values ([open questions](../08-delivery/open-questions.md#queen-rearing-m43)).

A **rearing series** is one round of grafting: larvae of a breeder queen are given to a starter colony, the cells are finished in a finisher colony, and the cells or queens go to mating nucs. The app plans the dates from the day of grafting, reminds of each step, and counts what became of the larvae.

## User Stories
- As a breeder, I enter the day of grafting and see every date of the series, also the preparations before it.
- As a breeder, I am reminded to prepare the starter and the finisher colony and told what to look at.
- As a breeder, I move the day of grafting when the weather is bad, and the dates move with it.
- As a breeder, I count the larvae grafted, accepted, capped, hatched and laying, and compare my series.
- As a breeder, I note which cell went into which mating nuc.
- As a breeder, I make the new queens from the series, with their mother already filled in.
- As a breeder who uses a mating station, I see its drone colony and opening times and get the days to bring and fetch the mating nucs.

## Acceptance Criteria

### The Series
| ID | Criterion |
|---|---|
| RS-01 | A rearing series has a name (1 to 40 characters after trimming; proposed as "<year>-<n>", n one above the series of that year) and the day of grafting, which may be in the future. Optional: the breeder queen (an own queen, or a text of up to 60 characters for a queen from outside, not both), the starter colony, the finisher colony (each an active colony, LO-12; both may be the same), the number of larvae grafted (1 to 500) and notes. |
| RS-02 | The area "Breeding" (CF-01) gets the module "Rearing series" with the number of running series. A series is running while it is not cancelled and either the day 28 after grafting is today or later or one of its tasks is open. |
| RS-03 | The list shows the series newest day of grafting first, with name, day of grafting, breeder queen, starter, finisher and the counts of RS-12, and filters by year. |
| RS-04 | The page of a series shows its data, the day since grafting ("day +5"; "in 9 days" before it), its tasks by date with done and open, its counts and its mating nucs. |

### The Steps
| ID | Criterion |
|---|---|
| RS-05 | The form of a new series shows the steps of the table below with their calculated dates. Each step can be switched off and its day changed (−60 to +60). The series keeps for each step its day and whether it is on; a new series starts with those of the series saved last, the table otherwise. `DRONES` is off in the table: drone colonies of one's own are optional. |
| RS-06 | Saving creates the series and, for each step switched on, an ordinary task ([reminders](reminders.md), WA-03) due on grafting + day, with the title of the step and the name of the series, the notes of the step, the person of this device, and the colony of the step when it is set. A step whose date is before today gets no task. Series and tasks are saved in one transaction. |
| RS-07 | Changing the day of grafting moves every open task of the series by the same number of days; done tasks keep their date. Changing the starter or finisher colony moves the open tasks of its steps to the new colony. The app says how many tasks it changed. A single task is changed or deleted like any other task. |
| RS-08 | A series is cancelled with a date, after a confirmation; its open tasks are deleted, the series and its counts stay. Deleting a series, after a confirmation, deletes its open tasks and its mating nucs; done tasks and queens stay. |
| RS-09 | A task of a series shows the name of the series and opens it with a tap. It appears in the due overview, the calendar and the daily notification like any task. |

| Step | Day | Colony | Title | Notes put into the task |
|---|---|---|---|---|
| `DRONES` | −25 | – | Support the drone colonies | Give drone comb to the drone colonies and feed if needed. Off unless switched on. |
| `FINISHER_PREPARE` | −9 | finisher | Prepare the finisher | Queen below the excluder, open brood above it. |
| `STARTER_PREPARE` | −1 | starter | Prepare the starter | No queen, many young bees, pollen comb, food; leave a gap for the cell frame. |
| `GRAFT` | 0 | starter | Graft | Larvae at most one day old. Check the starter for queen cells and break them. |
| `ACCEPTANCE` | +1 | starter | Count accepted cells | Count, move the cells to the finisher, check the finisher for emergency cells. |
| `CAPPING` | +5 | finisher | Check capping | Count the capped cells. Do not shake or tip the cells afterwards. |
| `CELLS_OUT` | +10 | finisher | Move the cells | Into cages, the incubator or the mating nucs. |
| `EMERGENCE` | +12 | – | Check the hatching | Count the hatched queens; feed the mating nucs. |
| `TO_STATION` | +15 | – | Bring the mating nucs to the station | Only with a mating station (RS-27). |
| `FROM_STATION` | 14 after `TO_STATION` | – | Fetch the mating nucs | Only with a mating station (RS-27). |
| `LAYING` | +28; with a mating station the day of `FROM_STATION` | – | Look for eggs | Mark the laying queens. |

Titles and notes are in the language of the app when the task is made and are ordinary text afterwards.

### Hints
| ID | Criterion |
|---|---|
| RS-10 | The form and the page show a hint, without blocking, when the starter or finisher colony has a treatment whose dates or withdrawal period overlap the days from its preparation step to `CELLS_OUT`, or when it is not active. |
| RS-11 | The form shows a hint when the colony of the breeder queen is excluded from breeding (BT-12), with the reason. |

### Counts
| ID | Criterion |
|---|---|
| RS-12 | A series records the numbers grafted, accepted, capped, hatched and laying, each optional and 0 or more. A number is not larger than the nearest earlier number that is entered. The acceptance rate (accepted / grafted) and the success rate (laying / grafted) are shown in percent, rounded to a whole number; without both values, or with 0 grafted, no rate. |
| RS-13 | The list shows below the filter of a year the totals of its series that are not cancelled, with both rates. A series counts in a rate only when it has both values. |

### Mating Nucs
| ID | Criterion |
|---|---|
| RS-14 | A series lists mating nucs: each with either a hive of the type mating nuc (HT-02) or a free number of up to 20 characters, optionally the day the cell or queen was given (not in the future, today proposed), and the outcome open, laying or failed. A hive or a number is used once per series. Several mating nucs can be added at once with the same day. A mating nuc is no colony and gets no inspection due date. Another round in the same nuc is an entry of another series. |
| RS-15 | The page of a hive that is in a running series as a mating nuc names the series and opens it, so the QR label of the nuc leads there. |
| RS-16 | When a series has mating nucs, the number of laying queens is the number of nucs with the outcome laying and is not typed. |
| RS-33 | Where an empty hive is chosen for a colony (CF-05, HM-21), a hive that is a mating nuc of a running series says so with the name of the series. It can still be chosen. |

### Mating Stations
| ID | Criterion |
|---|---|
| RS-23 | A mating station is a record typed by the beekeeper, listed in the module "Mating stations" of the area "Breeding": name (1 to 60 characters, required); optional number (up to 10), drone colony as its stud-book number (up to 30) and line (up to 60), first and last day of the season, up to 4 weekly opening times (weekday, from, to), up to 20 single opening dates (date, from, to), meeting point (up to 120), fee per mating nuc (0 or more), station warden with name and phone number, and rules and notes. The privacy note of AC-15 covers the warden. |
| RS-24 | The last day of the season is not before the first; each weekly or single opening time ends after it begins. A rejected input names the field. |
| RS-25 | The page of a station shows all its data; a tap on the phone number opens the dialer. A station whose last day is past says that the season's data are to be updated. |
| RS-26 | A station is changed for a new season in the same record, and deleted after a confirmation. Series and queens keep what they copied from it (RS-27, RS-30). |
| RS-27 | A series can name a mating station. It copies the name and the drone colony of the station (decided 2026-12-04), shows the station's opening times and rules, and switches on the steps `TO_STATION` and `FROM_STATION`; `LAYING` is not switched off (decided 2026-12-04). Each step can be changed before saving. |
| RS-28 | An opening day is a day of a weekly opening time inside the season, or a single opening date, which counts also outside the season and adds to the weekly times without removing any. `TO_STATION` is due on the first opening day on or after grafting + its day; `FROM_STATION` on the first opening day on or after 14 days after `TO_STATION`, or else the last one after `TO_STATION`. The notes of both tasks hold the opening times of that day, the meeting point and the rules. A station without season, weekly times and single dates gives the calculated day unchanged. With a mating station `LAYING` is due on the day of `FROM_STATION` as placed here; without one on grafting + its day (decided 2026-12-04). |
| RS-29 | The form and the page show a hint when no opening day is left for bringing, when the nucs can only be fetched earlier than 14 days after bringing, or when none is left for fetching. A step without a day gets no task; without a day of fetching `LAYING` gets none either (decided 2026-12-04). |
| RS-30 | Queens made from a series with a station (RS-17, RS-18) get the mating `MATING_STATION`, the copied name of the station as mating place, and the father `DRONE_COLONY` with the copied drone colony as text (QN-06, QN-07), also when the station was changed or deleted since. |
| RS-31 | A series with a station and mating nucs shows the fee of the station times the number of nucs. It makes no booking. |

Changing the day of grafting, the station of a series or the season, opening times or single dates of its station does not shift the open station tasks (`TO_STATION`, `FROM_STATION` and `LAYING`) by days: they are placed again by RS-28.

### New Queens
| ID | Criterion |
|---|---|
| RS-17 | "Create queens" makes 1 to 100 queens from a series, at most the number hatched minus the queens it already made, when that number is entered. Each has the breeder queen as mother (QN-05), as year the year of the day 12 after grafting, the origin `OWN_REARING`, the status `ACTIVE`, a reference to the series and no assignment. |
| RS-18 | A mating nuc with the outcome laying offers "Create queen" for one queen of RS-17, linked to the nuc; the queen's notes name the nuc. |
| RS-19 | The page of a queen made from a series names it and opens it. |
| RS-32 | A colony formation with a queen cell (CF-06) can name a rearing series. The page of the new colony names it and, while the colony has no queen, offers "Create queen": a queen as of RS-17, assigned to the colony from the later of the day of the formation and day 12 after grafting, or from today if that is still ahead. |

### Views and Sync
| ID | Criterion |
|---|---|
| RS-20 | Rearing series and mating stations belong to the breeding functions of QN-17: they show only in the extended view. Their tasks show in both views. |
| RS-21 | Series, mating nucs and mating stations sync like the other records of the beekeeping file ([sync](sync.md)). A mating nuc of a series that arrives deleted is deleted with it (SY-15). |
| RS-22 | Reading and writing series, mating nucs and mating stations adds their changes to the error trail without content; the new tables are in `RecordChangeTrail.TABLES`; a name, number, phone number or note is never part of a message. |

## Out of Scope
- Importing or fetching the data of mating stations, a list delivered with the app, the data of a drone colony from a breeding database (ADR 0113)
- Choosing a station on the page of a queen: its mating place stays a text (QN-07)
- Sale of queens, export for the association, breeding value ([queens and breeding](queens-and-breeding.md), M38)
- Other methods with days of their own (cell punching, comb-box methods); the days of a series can be changed instead
- Records per grafted larva before the cells are given out
- Incubator temperature and humidity, weather for mating flights
- Labels for single cells or cages

## Open Points
See [open questions – queen rearing](../08-delivery/open-questions.md#queen-rearing-m43).
