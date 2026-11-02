# 0030 – Local Error Log, Shared by the User

Date: 2026-11-02. Status: accepted.

## Context
Up to 0.9.0 the app logged nothing. Errors are caught and shown to the beekeeper ("sync folder not reachable", "labels could not be shared"), but their cause is dropped, and a crash is visible only in Android's system log or, once the app is on Google Play, in the Play Console. When a sync fails with one storage provider at one beekeeper's phone, the developer learns only "it did not work". The app has no server and sends nothing to the developer ([ADR 0001](0001-no-backend-file-sync.md), privacy policy), and that must stay so.

## Decision
The app keeps an error log on the phone: the errors it catches, crashes, and a trail of the last 50 actions before them, without content of records and with addresses replaced by placeholders. The beekeeper sees it under "About" and shares it as a text file through Android's share sheet; nothing is sent by the app itself ([error report](../02-features/error-report.md), ER-01–ER-08). The log is a file in the app's no-backup folder, so it is neither synced nor part of Android's backup.

## Alternatives
- **No logging, as before:** nothing to explain in the privacy policy, but errors in the field cannot be traced. Rejected.
- **Android's system log only (`Log.w`):** helps when the phone is connected to the developer's computer, not at a beekeeper's phone. Rejected as the only means.
- **A crash reporting service (e.g. Firebase Crashlytics):** reports arrive by themselves, but data goes to a third party without the beekeeper's action, which contradicts the privacy policy and needs a consent. Rejected.
- **Logging every action:** shows when and how often the beekeeper works at which apiary and buries the errors. Rejected; the trail is limited to the last 50 actions and their kind.

## Consequences
- A new section "Error report" under "About"; the privacy note and the privacy policy get a paragraph.
- Every place that catches an error reports it to the log; a new place must do so too.
- The report is written in English, so the developer can read reports from all languages.
