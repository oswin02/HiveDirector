# Feature – Error Report

As of: 2026-11-02. Status: binding. Agreed with the project owner on 2026-11-02 for milestone M11.

When something goes wrong at the apiary, the developer cannot see it: the app has no server and sends nothing ([ADR 0001](../07-decisions/0001-no-backend-file-sync.md)). The app therefore keeps a small log of errors and of the steps before them on the phone, and the beekeeper can share it as an error report. Nothing leaves the phone unless the beekeeper shares it. The decision is [ADR 0030](../07-decisions/0030-local-error-log-shared-by-the-user.md).

## User Stories
- As a beekeeper, I can send the developer a report when something did not work, without having to describe every step.
- As a beekeeper, I see what the report contains before I share it, and I can delete it.
- As the developer, I learn what failed, where, and what the beekeeper did just before.

## Acceptance Criteria
| ID | Criterion |
|---|---|
| ER-01 | The app keeps an error log on the phone. Each entry holds the time, the app version, the area (sync, sync folder, labels, notifications, crash), the kind of error, its message and its stack trace. The report adds the Android version and the phone model. |
| ER-02 | The log holds no content of records (names, numbers, notes, places) and not the device ID. In messages and stack traces, folder and file addresses (`content://…`, `file://…`, paths) and e-mail addresses are replaced by placeholders. |
| ER-03 | Logged are the errors the app catches and shows or works around: the sync folder cannot be read or written, the sync file is damaged or needs a newer app, the file read back after writing differs, labels cannot be shared or saved, a notification cannot be shown. A crash is logged too, before the app closes. |
| ER-04 | The log keeps at most 200 errors, none older than 30 days; older ones are dropped. It is neither synced nor part of Android's backup. |
| ER-05 | "About" has a section "Error report" with the number of logged errors. "Show report" shows the full report as text; "Share" hands it to Android's share sheet as a text file. The report names the developer's address hivedirector@proton.me; the beekeeper chooses where it goes. The app never sends it by itself. Without logged errors the section says "No errors logged" and offers neither. |
| ER-06 | "Delete log" removes all errors and the trail (ER-08) after a confirmation. |
| ER-07 | The privacy note (AB-05) and the privacy policy say that the app keeps an error log on the phone and that it leaves the phone only when the beekeeper shares it. |
| ER-08 | The log also keeps a trail of the last 50 actions with their time: screens opened (by the screen's name), which kinds of records were changed, sync started and its result, a QR code scanned and what it led to, labels shared or saved. The trail holds no content of records either (ER-02). The report shows it below the errors. |

## Report
A plain text file, `hivedirector-error-report.txt`, in English whatever the app's language, so the developer can read every report:

```
HiveDirector error report
Created: 2026-11-02 14:03 (Europe/Rome)
App version: 0.10.0
Android: 15 (API 35)
Phone: Google Pixel 8
Send to: hivedirector@proton.me

Errors (2)
2026-11-02 13:58:12  Sync folder  0.10.0
  java.io.FileNotFoundException: <address> not found
    at …

Steps before (last 50)
2026-11-02 13:57:40  Screen Sync
2026-11-02 13:57:41  Sync started
2026-11-02 13:57:43  Sync ended: connection lost
```

Times are in the phone's time zone. Errors and steps are listed oldest first.

The release build is obfuscated ([ADR 0111](../07-decisions/0111-r8-for-the-release-build.md)): screen names and the results of a scan stay readable, class and method names in stack traces and kinds of errors are shortened. The developer reads them with the mapping file of the app version named in the entry.

## Out of Scope
- Sending the report automatically, or to a server of the developer
- A crash reporting service of a third party (e.g. Firebase Crashlytics)
- Logging what the beekeeper enters
