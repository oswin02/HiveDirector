# Google Play Console – Prepared Answers

As of: 2026-11-29. For the owner, who enters these answers in the Play Console by hand; the release workflow uploads the App Bundle to the internal and closed test tracks ([ADR 0110](../docs/07-decisions/0110-play-upload-to-internal-and-closed-test.md)). Compared with the entries in the Play Console on 2026-11-29. Check them again when a library or permission is added. The texts and images of the listing are in `metadata/android/`; the privacy policy is [`PRIVACY.md`](../PRIVACY.md), published at https://hivedirector.app/privacy/ (generated with `tools/privacy-html.py` into the website repository `oswin02/HiveDirector_website`; publish it again after every change).

## App Content

| Section | Answer |
|---|---|
| Privacy policy | https://hivedirector.app/privacy/ |
| Ads | No, the app contains no ads |
| App access | All functions are available without special access; no login |
| Content rating | Questionnaire category "Utility, productivity, communication or other"; answer "No" to every question (no violence, sexuality, language, controlled substances, gambling, user-to-user communication, location sharing with others, purchases) |
| Target audience | 18 and over; the app is not designed for children |
| News app | No |
| COVID-19 contact tracing or status | No |
| Data safety | See below |
| Government app | No |
| Financial features | None |
| Health | No |

## Data Safety

Sources: the merged release manifest (permissions: camera, internet and network state from ML Kit, notifications, exact alarms, boot completed, fine and approximate location) and Google's [ML Kit data disclosure](https://developers.google.com/ml-kit/android-data-disclosure) for the bundled barcode model.

**Does your app collect or share any of the required user data types?** Yes, through Google ML Kit only. The app itself sends nothing to the developer. The sync file is written through the Storage Access Framework into a folder the user chooses; the app does not transmit it itself, the user's storage app does. The error report (ER-05) is the same: the app hands a text file to Android's share sheet, and the app the user picks sends it; the app transmits nothing itself. Should Google count a report e-mailed to the developer as collected, add "App info and performance → Crash logs and Diagnostics: collected, optional, App functionality".

**Is all of the user data collected by your app encrypted in transit?** Yes (ML Kit uses HTTPS).

**Do you provide a way for users to request that their data is deleted?** No. The developer holds no user data; ML Kit's diagnostic data is held by Google.

| Data type | Collected | Shared | Processed ephemerally | Required or optional | Purposes |
|---|---|---|---|---|---|
| App info and performance → Diagnostics | Yes (ML Kit: API, latency, image format, input and output size) | No | No | Optional | Analytics |
| Device or other IDs | Yes (ML Kit: per-installation identifier, not intended to identify a user or device) | Yes (as entered in the Play Console: app functionality) | No | Optional (collected) | Analytics (collected), app functionality (shared) |

Both rows are optional since QR-55 ([ADR 0066](../docs/07-decisions/0066-ml-kit-consent-before-the-first-scan.md)): the app uses ML Kit only after the beekeeper agreed before the first scan, can be used without scanning, and the beekeeper can withdraw the agreement in the settings (QR-56). Check on a device that nothing goes to Google before the agreement, before you fill in the form.

Network: the app goes on the internet itself for one thing, only on the beekeeper's action: when a Google Maps short link (`maps.app.goo.gl`) is shared to it, it asks Google where the link leads (AL-05, [ADR 0052](../docs/07-decisions/0052-google-maps-short-links-are-looked-up-when-shared.md)). The request carries the link and the phone's IP address and no data of the app. The developer receives nothing; decide whether to add this under "Location" or "Device or other IDs" as shared with a third party (Google) when you fill in the form; it is not stored by the app.

Network, second use: when the beekeeper opens the growing degree sum (M39, GD-10 to GD-13, [ADR 0100](../docs/07-decisions/0100-weather-data-from-the-open-data-hub-in-steps.md)), the app asks the Open Data Hub (`mobility.api.opendatahub.com`, NOI Techpark of South Tyrol) for the temperatures of the stations the beekeeper chose, in steps of 100 days. The request carries the station code, the dates, the phone's IP address, a plain `User-Agent` naming the app and a `Referer` with the app's website `https://hivedirector.app`; no records, no apiary, no coordinates, no device ID (GD-19). The developer receives nothing and the Hub is not a service of the developer; decide whether to add this under "Device or other IDs" as shared with a third party when you fill in the form. Nothing is stored by the app beyond the downloaded daily values on the device, which are excluded from the backup.

Network, third use: while a map is open (M40, AM-07 to AM-11, [ADR 0104](../docs/07-decisions/0104-map-with-openstreetmap-tiles-used-lightly.md)), the app loads tiles from `tile.openstreetmap.org` (OpenStreetMap Foundation). A request carries the tile of the area shown, the phone's IP address, a `User-Agent` with the app name and version and the `Referer` `https://hivedirector.app`; no records and not the phone's position. The area shown can reveal where the apiaries are; decide how to declare this when you fill in the form. The developer receives nothing.

Not collected: location (the app reads it on the device only when the beekeeper taps "Use current position", keeps it only as the apiary's coordinates and never transmits it itself; the sync file with the coordinates goes to the user's own folder), personal info, financial info, health, messages, photos and videos (the scanner image stays on the device; photos taken in the app and receipts that the beekeeper adds stay on the device and in the user's own sync folder, and the app transmits them to nobody), audio, files and docs, calendar, contacts, app activity, web browsing.

## Permissions

| Permission | Declaration |
|---|---|
| `SCHEDULE_EXACT_ALARM` | The app is not an alarm clock or calendar, so Google Play may ask for a declaration. Use case: notifications on the due day of an inspection, the end of a withdrawal period or a user's reminder, at the time the user chose (RM-32). Without the permission, the due overview still lists everything. |
| `CAMERA` | Scanning the QR labels on the hives (QR-21); no images are stored or transmitted. |
| `INTERNET` | Declared by the app itself since 0.17 (ML Kit adds it as well): one request per shared Google Maps short link (AL-05) the weather data of the growing degree sum from the Open Data Hub (GD-19) and the map tiles from OpenStreetMap while a map is open (AM-08). No tracking, no advertising. |
| `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` | Normal permissions that the map library declares; the app asks whether the phone is connected when a map opens (AM-10). |
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | Taking the position of an apiary with one tap on "Use current position" (AL-01); never in the background, not transmitted. The approximate location is enough (AL-02). Google Play may ask why the app needs the location: use case "the beekeeper records where an apiary stands", core function of the apiary form. |

## Store Settings

| Field | Value |
|---|---|
| App name | From `metadata/android/<locale>/title.txt` |
| Default language | German (de-DE), with English (en-US) |
| App or game | App |
| Category | Productivity |
| Free or paid | Free, without in-app purchases or ads; the app is open source ([ADR 0082](../docs/07-decisions/0082-open-source-under-apache-2.md)) |
| Contact email | hivedirector@proton.me (also in `PRIVACY.md`) |
| Upload | By the release workflow to the internal and closed test tracks (ADR 0110); `HiveDirector-X.Y.Z.aab` is also attached to the GitHub release |
