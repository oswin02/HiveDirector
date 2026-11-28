# 0100 – Weather Data from the Open Data Hub, Fetched in Steps

Date: 2026-11-28. Status: accepted. Amends [ADR 0052](0052-google-maps-short-links-are-looked-up-when-shared.md).

## Context
The growing degree sum ([growing degree sum](../02-features/growing-degree-sum.md), EXT-05) needs the temperatures of weather stations of South Tyrol. The old interface of the province (`daten.buergernetz.bz.it`) answers "moved" since 2026; the data are published through the Open Data Hub (`mobility.api.opendatahub.com`) without a login. Checked on 2026-11-28: the stations of the province (origin `SIAG`) have coordinates and names in German, Italian and English; the air temperature of recent days comes as measurements of 10 minutes, not as daily means (the daily values in the Hub are old archives); an anonymous request may span at most 5 days (answer "date range limit"); the answers carry a rate limit (`x-rate-limit-limit: 10`, policy "Anonymous") whose time window the Hub does not state in the answer. 25 requests in a row were not refused. The owner decided to fetch in steps of 5 days.

## Decision
- The app fetches the temperatures from the Open Data Hub's public interface, without a key and without an account.
- It asks in steps of at most 100 days, one request after the other with a pause of one second, keeps every step at once and continues where it stopped (GD-10, GD-11). It stops at the first refusal and never repeats a refused request on its own (GD-12).
- A step asks for a range of datetimes from the start of the first day in Rome time to the start of the day after the last, as UTC, e.g. `2026-11-19T23:00:00.000+0000` to `2026-11-24T23:00:00.000+0000` for five days: with date-only parameters the end is exclusive and a Rome day (which starts at 22:00 or 23:00 UTC) is cut in two (checked on 2026-11-28: 720 values for five days, 726 for the 25-hour autumn day). Requests ask for `limit=-1`, since the default page size is 200 values or stations; the station list is not cut at 200 that way.
- The list of stations comes from `tree/MeteoStation/air-temperature/latest`, which holds only stations that measure the air temperature (checked on 2026-11-28: 101 stations of the province against 238 in `tree/MeteoStation`; e.g. Eppan Warth has no air temperature at all and would show a sum of 0 with every day "without data", GD-07).
- It fetches only when the beekeeper opens the screen, never in the background. A request holds the station code and dates and a plain `User-Agent` naming the app (GD-19).
- The internet permission is already declared (ADR 0052). The privacy note, the privacy policy and the Play Console answers add the weather data (GD-19).
- Every request carries `Referer: https://hivedirector.app`, the app's website, as the Hub's documentation asks ([quotas](https://docs.opendatahub.com/use-data/authentication-and-access/quotas-and-tools)). Without it an anonymous request may span 5 days and 10 requests a second per IP and path; with it 100 days and 20 requests a second. Checked on 2026-11-28 against the Hub: 100 days with the Referer are answered (14,406 values for the 100 Rome days across the 25-hour autumn day, 1.7 MB), 150 days and 5+ days without it are refused with HTTP 429. This changes the first fetch from about 70 requests to 4 (amended on 2026-11-28).
- Licence: checked on 2026-11-28 in the Hub's documentation ([data licensing](https://docs.opendatahub.com/licensing/)): the measurements of open datasets are published under CC0 (public domain) and need no naming of the source. The data of the stations are served without a login, i.e. they belong to an open dataset. The about screen need not name the source.

## Alternatives
- **Registered access with a key of the project:** may lift the limit of 5 days, but a key in an open-source app is public and the quota would be shared by all users. Rejected.
- **A server of the project that collects the data:** one request per user, but it needs a server, its running costs and its security, against the principle of no server of our own. Rejected.
- **Daily values from the Eurac Climate Data Base:** daily means and CC BY 4.0, but only to the end of 2022. Rejected for the current year.
- **Fetching in the background every day:** always current, but the app would use the internet unasked and the privacy note would say more. Rejected.

## Consequences
- The first fetch of a station takes up to 4 requests in the second half of the year, a few seconds with the pause; later fetches take one.
- The rate limit is documented (20 requests a second with the Referer); the pause and the stop at the first refusal keep the load far below it. If the Hub changes the limit or the Referer rule, the screen shows what it holds and the error log the reason.
- If the Hub changes its interface, the screen shows what it holds and the error log the reason; nothing else is affected (GD-21).
