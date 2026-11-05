# Feature – About the App

As of: 2026-11-04. Status: binding. Agreed with the project owner on 2026-11-01 for milestone M9.

What the app tells about itself: its icon, its version, its license, the libraries it is built from and how it handles data. The license decision is [ADR 0025](../07-decisions/0025-proprietary-license.md), the list of libraries [ADR 0027](../07-decisions/0027-third-party-notices-from-build.md). The error report on the same screen is specified in [error report](error-report.md).

## User Stories
- As a beekeeper, I recognise the app on my home screen, also with themed icons.
- As a beekeeper, I can see which version I have, for example when I report a problem.
- As a beekeeper, I can read under which terms I use the app and which libraries it contains.
- As a beekeeper, I can read in the app what happens with my data.

## Acceptance Criteria
| ID | Criterion |
|---|---|
| AB-01 | The app has its own launcher icon in honey yellow: an adaptive icon with a monochrome layer, so Android can show it as a themed icon. |
| AB-02 | "About" is reachable from "More". It shows the app name and the installed version name. |
| AB-03 | The about screen shows the app's license, word for word as in the repository's `LICENSE` file. The license is written in English only; it is shown in English in both languages. |
| AB-04 | The about screen lists the third-party libraries in the app with their license names. Tapping a library shows its license text. The list is generated from the build, so it cannot fall behind the dependencies. |
| AB-05 | The about screen shows a short privacy note in the app's language: no account, no advertising, no data sent to the developer; data stays on the device, in the user's own sync folder and in the Android backup (SY-21); the camera is used only for scanning, and the image never leaves the device; Google's scanning library (ML Kit) sends usage and performance data without images to Google; errors are logged on the device and leave it only when the beekeeper shares the error report (ER-07). *Changed 2026-11-05:* also that the phone's position is taken only on a tap and stays on the phone, apart from the apiary's coordinates in the sync folder, and that a shared Google Maps short link is looked up at Google (AL-14). |

## Out of Scope
- Links to a website, a store page or a feedback form; the error report is shared through Android's share sheet (ER-05)
- A changelog inside the app; the release notes are on GitHub and in the store
