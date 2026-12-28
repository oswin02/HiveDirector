# Feature – Growing Degree Sum (Grünland-Temperatursumme)

As of: 2026-12-28. Status: binding, confirmed by the owner on 2026-11-28 ([ADR 0100](../07-decisions/0100-weather-data-from-the-open-data-hub-in-steps.md), [ADR 0101](../07-decisions/0101-daily-means-on-the-device-and-a-cache-of-three-years.md)). Taken up from the backlog (EXT-05) for milestone M39. Decisions of the owner on 2026-11-28: the assumed calculation holds (January × 0.5, February × 0.75, from March × 1, threshold 200 °C); the data come from the open data of the Autonomous Province of Bolzano – South Tyrol; the app calculates the daily mean itself and fetches in steps; the current year loads at once, earlier years only on demand.

The sum of the positive daily mean temperatures since 1 January, weighted in winter, is the beekeeper's guide to the start of the vegetation period and with it of the first flows. The app shows it for weather stations of South Tyrol that the beekeeper chooses. It is the second feature that goes on the internet ([ADR 0052](../07-decisions/0052-google-maps-short-links-are-looked-up-when-shared.md)) and the first that does so on its own account; every other feature works without a connection, and so does this one with what it has already fetched. Everything here belongs to the beekeeping and stays free ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)).

## User Stories
- As a beekeeper, I see how far the Grünland-Temperatursumme is at a station near my apiary, and when it reached 200.
- As a beekeeper, I compare this spring with last year's at the same station.
- As a beekeeper, I use the app in the valley without a connection and still see the sum as of the last time it was loaded.

## Acceptance Criteria

### The Calculation
A pure function in `:core:model`, tested on the JVM.

| ID | Criterion |
|---|---|
| GD-01 | The weighted value of a day is its daily mean temperature, when it is above 0 °C, times the weight of its month: January 0.5, February 0.75, March to December 1. A daily mean of 0 °C or less gives 0. |
| GD-02 | The sum of a year is the sum of the weighted values of its days from 1 January up to the last complete day. Days without a daily mean (GD-04) add nothing and are counted as "days without data". |
| GD-03 | The threshold is 200. The date the threshold is reached is the first day on whose weighted value the sum is 200 or more; there is none until then. The sum is shown with one decimal. |
| GD-04 | The daily mean of a day is the mean of all measurements of the station on that day, the day taken in the time zone Europe/Rome. A day counts only when it holds at least 108 of the 144 measurements of 10 minutes (75 %); with fewer, it has no daily mean. When the station reports a measurement every hour or every day, the day counts when it holds at least 75 % of the expected measurements. |
| GD-05 | Today is never part of the sum, because it is not complete: the last day is yesterday. |

### The Stations
| ID | Criterion |
|---|---|
| GD-06 | "Growing degree sum" is an entry of "More". It opens the screen "Degree sum" (in German "Temperatursumme", two words as ui-patterns asks) with the chosen stations; before the first choice it asks to "Choose a station". |
| GD-07 | Choosing a station lists the stations of the Open Data Hub that measure the air temperature, with their name in the app's language, searchable by name. When apiaries have coordinates, the list starts with "Near your apiaries": for each apiary the three nearest stations, with the distance in kilometres, rounded. The apiary's coordinates stay on the phone and are not sent anywhere (GD-19). |
| GD-08 | The beekeeper chooses up to 5 stations and removes one by swiping or with its menu; a message offers "Undo", which puts the station back at its place. The choice is a setting of the device, not part of the sync (data model, device-local data). |
| GD-09 | The list of stations is fetched when the choice opens and at most once in 30 days, and kept on the device. Without a connection and without a list it says so; with an old list it shows that. |

### Fetching and Cache
| ID | Criterion |
|---|---|
| GD-10 | A station with no data of the current year loads all days from 1 January to yesterday at once. The Open Data Hub answers at most 100 days per request when the request names the app's website (GD-19), so the app asks in steps of 100 days (changed on 2026-11-28 from 5 days, which the Hub allows without that name), one request after the other, with a pause of one second between them. The screen shows "Loading … of …" and the days loaded so far (GD-02). |
| GD-11 | Every step is kept on the device as soon as it has arrived. When the beekeeper leaves the screen or the app is closed, the fetching stops; the next opening continues with the days that are missing. A day is fetched again only while it is not complete (today, GD-05). |
| GD-12 | When the Open Data Hub refuses a request (HTTP 429 or the answer that the limit is exceeded) or does not answer, the fetching stops, what has arrived stays, and the screen says "Loading paused, try again later" with a button "Try again". The app never repeats a refused request on its own. |
| GD-13 | Opening the screen fetches only the days after the last one held, at most once an hour; "Pull down" fetches them at once. Without a connection the screen shows what is held with "As of <last day>". |
| GD-14 | Earlier years load only when the beekeeper taps "Compare with last year", for that station and that year, as in GD-10, with a visible progress; they are never loaded in the background. A year that is complete is never fetched again. |
| GD-15 | The device keeps the days of the current year and of the two years before. On the first opening of a new year, older years are deleted. Per station and year that is at most 366 numbers. |
| GD-16 | "Delete downloaded weather data" (in the settings) deletes the cache and the list of stations after a confirmation; the chosen stations stay. The cache is not synced and not in Android's backup, so a new phone fetches again. |

### The Screen
| ID | Criterion |
|---|---|
| GD-17 | Per chosen station the screen shows a card with the name, the sum of this year as a plain value, the day it is as of and the current bloom: the last guide value reached (GD-22) with its day, e.g. "Apple and dandelion since <date>"; before the first one, the next: with "approx. <date>" when an estimate exists (GD-24 to GD-27), otherwise with "<n> to go". Guide values with the same value are named together, e.g. "Forsythia and Winter heath since <date>"; Alpenrose is never on the card (GD-30). Changed on 2026-11-28 at the owner's request: no bar and no "of 200". The days without data are noted below when there are any ("3 days without data, sum may be higher"). |
| GD-18 | Tapping a card opens its course over the year: the weighted sum per day as a line, the threshold line at 200, and the lines of earlier years, thin, when they are loaded (GD-14). Tapping a day shows its date, its daily mean and the sum on it. |

### Guide Values for Blooms
Added on 2026-11-28 at the owner's request ([ADR 0102](../07-decisions/0102-guide-values-for-blooms-from-an-unofficial-list.md)); six more plants on 2026-12-28 ([ADR 0131](../07-decisions/0131-guide-values-from-wasserburg-and-approximate-values.md)).

| ID | Criterion |
|---|---|
| GD-22 | A pure function in `:core:model` names the guide values, in this order: liverleaf at 50, hazel at 65, coltsfoot at 75, goat willow at 120, forsythia at 200, winter heath (Erica carnea) at 200, Alpenrose at 350 (GD-29, GD-30), birch (early bloom) at 400, cherry at 500, apple and dandelion at 700. For the course of a year it gives for each value the first day on which the sum is that value or more, or none until then. |
| GD-23 | The course screen (GD-18) lists the guide values under the chart: the name, the value and either "Reached on <date>" or "<n> to go" for this year. A note says that they are guide values from unofficial lists and that South Tyrol, the elevation and the year can differ. A value not yet reached shows how much is to go and, when an estimate exists, the estimated date with its range (GD-28). |
| GD-29 | A guide value that is derived and not published is approximate: at present Alpenrose. Wherever such a value is shown, words mark it, e.g. "Alpenrose, approximate value 350: …", never a colour or a sign alone; "approx." stays the mark of an estimated date (GD-27). Under a list with an approximate value a note says that no list has one and that it is derived from the usual flowering time. |
| GD-30 | Alpenrose is shown only in the list of the course screen (GD-23), and only for a station at 1500 m or higher; never on the card of a station (GD-17). The app holds the elevation of the stations as a fixed list; a station without a known elevation does not show Alpenrose. |

### Estimate of the Next Blooms
Added on 2026-12-01 at the owner's request ([ADR 0109](../07-decisions/0109-bloom-estimate-from-earlier-years.md)).

| ID | Criterion |
|---|---|
| GD-24 | A pure function in `:core:model` estimates, for each guide value this year's sum has not reached, the day it is reached. For each earlier year held it looks for the first day on which that year's sum was as high as this year's sum on its last complete day (tie), and counts the days from there to the day that year reached the guide value (GD-22): n days. The estimate is the last complete day plus the mean of the n values, rounded to whole days, but at the earliest the day after the last complete day. |
| GD-25 | A year counts only when it reached the guide value and the tie occurs in it (its days are held far enough, GD-14). Only the years on the device count (GD-15); nothing is fetched for the estimate, and earlier years are there only after "Compare with last year" (GD-14). Without a year that counts there is no estimate for that guide value. |
| GD-26 | The estimate also gives the earliest and the latest date of the years that count and how many years that are. The range is shown only when the two dates differ. |
| GD-27 | On the card of a station (GD-17) the next bloom shows "approx. <date>" instead of "<n> to go" when there is an estimate for it; the date is always marked as approximate. Without an estimate the card shows "<n> to go" as before. Values already reached keep "Reached on <date>". |
| GD-28 | The course screen (GD-23) adds the estimate to each guide value not yet reached: "approx. <date>" and, when the years lie apart, "between <earliest> and <latest>". The note says that the estimate is the mean of the earlier years on the device. Without an estimate only "<n> to go" is shown. |

### Data and Privacy
| ID | Criterion |
|---|---|
| GD-19 | A request holds only the station code and the dates, a plain `User-Agent` that names the app and a `Referer` with the app's website `https://hivedirector.app` (the Hub asks for it and then allows 100 days per request, GD-10). No data of the records, no apiary, no coordinates, no device ID. The privacy note (AB-05), the privacy policy and the Play Console answers say that the app fetches weather data from the Open Data Hub when the beekeeper opens the screen, and that the Hub sees the phone's internet address and the station codes. |
| GD-20 | Every failure of a request or of reading an answer is written to the error log in the area `WEATHER` with its reason, e.g. "answered HTTP 429 at step 12" or "no connection", never with the name of an apiary (ER-01, ER-02). Opening the screen and fetching are steps of the trail. |
| GD-21 | No other feature depends on the weather data, and the app works unchanged when they are never fetched. |

## Out of Scope
- A weather forecast, and an estimate that fetches more data than the device holds (ADR 0109).
- Guide values per plant checked against South Tyrolean observations, and the bloom of other plants, ivy among them (ADR 0131; open question, see EXT-05).
- Stations of other provinces or other data sources, a map of the stations in this milestone (specified for M40 as AM-13 to AM-17 in [map of the apiaries](apiary-map.md)).
- Notifications at a threshold, and the sum on the apiary page.
- Adjusting the sum for the elevation of an apiary against that of the station.

## Affects
- [Requirements](../01-product/requirements.md): the line "Offline first" names this feature as an exception.
- [Data model](../03-domain/data-model.md): setting "Chosen weather stations" and the cache as a file (device-local data); calculated value "Growing degree sum".
- About (AB-05): the privacy note adds the weather data (GD-19).
- User manual: a chapter or section "Growing degree sum" in every language (UM-*).
- A new module `:feature:weather`; the data source and the cache in `:core:data`, the calculation in `:core:model`.
- String names start with `weather_`.
