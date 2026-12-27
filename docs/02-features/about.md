# Feature – About the App

As of: 2026-12-04. Status: binding. Agreed with the project owner on 2026-11-01 for milestone M9.

What the app tells about itself: its icon, its version, its license, the libraries it is built from and how it handles data. The license decision is [ADR 0082](../07-decisions/0082-open-source-under-apache-2.md), the list of libraries [ADR 0027](../07-decisions/0027-third-party-notices-from-build.md). The error report on the same screen is specified in [error report](error-report.md).

## User Stories
- As a beekeeper, I recognise the app on my home screen, also with themed icons.
- As a beekeeper, I can see which version I have, for example when I report a problem.
- As a beekeeper, I can read under which terms I use the app and which libraries it contains.
- As a beekeeper, I can read in the app what happens with my data.
- As a beekeeper, I can see who provides the app, and how to reach them.
- As a beekeeper, I can find out how to support the project, if I want to, without being asked.

## Acceptance Criteria
| ID | Criterion |
|---|---|
| AB-01 | The app has its own launcher icon in honey yellow: an adaptive icon with a monochrome layer, so Android can show it as a themed icon. |
| AB-02 | "About" is reachable from "More". It shows the app name and the installed version name. |
| AB-03 | The about screen shows the app's license, word for word as in the repository's `LICENSE` file. The license is written in English only; it is shown in English in both languages. |
| AB-04 | The about screen lists the third-party libraries in the app with their license names. Tapping a library shows its license text. The list is generated from the build, so it cannot fall behind the dependencies. |
| AB-05 | The about screen shows a short privacy note in the app's language: no account, no advertising, no data sent to the developer; data stays on the device, in the user's own sync folder and in the Android backup (SY-21); the camera is used to scan QR codes and to take photos for inspections, and the scanner's image never leaves the device; Google's scanning library (ML Kit) sends usage and performance data without images to Google; errors are logged on the device and leave it only when the beekeeper shares the error report (ER-07). *Changed 2026-11-05:* also that the phone's position is taken only on a tap and stays on the phone, apart from the apiary's coordinates in the sync folder, and that a shared Google Maps short link is looked up at Google (AL-14). *Changed 2026-11-28:* also that a map loads tiles from the OpenStreetMap server, which sees the area shown and the address of the phone, but not the phone's position (AM-12). *Changed 2026-11-28:* also that the weather data are fetched from the Open Data Hub when the beekeeper opens the growing degree sum, and what the Hub sees (GD-19). *Changed 2026-11-11:* Google's scanning library is used only after the beekeeper agreed to it (QR-55). *Changed 2026-11-12:* also that photos and receipts the beekeeper adds are kept on the phone and in the sync folder and leave the phone only that way (AT-11). *Changed 2026-11-12:* the camera is used to scan QR codes and to take photos for inspections. *Changed 2026-11-16:* also that names and phone numbers of other people, if entered as contacts of apiaries, are kept on the phone and in the sync folder and nowhere else, and that the beekeeper is responsible for having the right to keep them (AC-15). *Changed 2026-12-04:* this covers the warden of a mating station too (RS-23). *Changed 2026-11-17:* also that bookings, stock, receipts, products, customers and sales are kept on the phone and in the business folder, and that names, addresses and phone numbers of customers, if entered, are kept there and nowhere else, and that the beekeeper is responsible for having the right to keep them (SA-15). |
| AB-06 | *Added 2026-11-11:* The about screen has a section "Legal notice" with the provider's name, postal address and e-mail address: Oswald Pitscheider, Bachtröglweg 55, 39050 Völs am Schlern, Italy, hivedirector@proton.me. The text is the same in both languages. The tax code of the provider is not shown; a VAT number is added when the provider has one, at the latest when the premium subscription is sold (M25). |
| AB-07 | *Added 2026-11-11:* The website `hivedirector.app` shows the same legal notice on a page of its own, linked from the start page and from the page for label links, in German on German phones and in English elsewhere. |
| AB-08 | *Removed 2026-11-26:* the statement of the support period (security updates free of charge for at least five years) in the about screen and the store listing; the app makes no promise about how long security updates last ([ADR 0094](../07-decisions/0094-no-promise-about-the-length-of-security-updates.md)). |
| AB-09 | *Added 2026-11-11:* The legal notice says that the treatment records of the app support the beekeeper's own bookkeeping and are not the official record of veterinary medicines. Neither the app nor the store listing presents them as the official register. |
| AB-10 | *Added 2026-12-16:* The about screen has an entry "More about the project and support" (German: "Mehr zum Projekt und Unterstützung"). Tapping it opens the page for support on the website `hivedirector.app` in the phone's browser. The page says that the app is free and open source and how to support the project voluntarily: by a donation, or by testing the app and reporting errors and wishes (error report, GitHub issues), including joining the closed test on Google Play. The app has no payment function of its own: no Google Play Billing, no amounts, no payment data ([ADR 0130](../07-decisions/0130-support-link-to-the-website.md)). |
| AB-11 | *Added 2026-12-16:* The support entry is neutral and passive: no pop-up, no reminder, no badge, and no function depends on it. The text of the entry and of the page names no amounts and does not ask for a payment ("donate now"). |
| AB-12 | *Added 2026-12-16:* The address of the page is one constant in the code, not a text in the layouts, and is opened with an external browser intent (`ACTION_VIEW`), not in a WebView. The page is in German on German phones and in English elsewhere, like the legal notice (AB-07). |

## Out of Scope
- Links to a store page or a feedback form; the error report is shared through Android's share sheet (ER-05). The one link to the website for support is AB-10.
- Payments of any kind in the app, including Google Play Billing for donations
- A changelog inside the app; the release notes are on GitHub and in the store
