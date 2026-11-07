# 0060 – Labels Readable by the App Only

Date: 2026-11-07. Status: accepted. Extends [ADR 0038](0038-qr-code-is-a-link.md). Adds QR-49 to QR-51, changes QR-03.

## Context
Since ADR 0038 every label holds a link to `hivedirector.app`, so any phone camera opens the app. The link takes about 76 characters, and a label printed in advance with a type about 85. On the default label the modules of the QR code are then 0.65 mm wide. Labels on hives get dirty, scratched and wet; bigger modules and more error correction help the app's scanner. A beekeeper who scans only with HiveDirector does not need the link.

## Decision
- A setting in the label page layout chooses whether new labels can be read with any camera (the link, as before, the default) or with HiveDirector only (QR-49). Like the other label settings, it is device-local.
- A code for the app only is short: `HD:` and the UUID in base32 (26 characters, `A`–`Z`, `2`–`7`), an optional `/` and the type hint, a `:` and the hive number; a container `HC:`, its UUID and its name (QR-50). About 40 characters, so the default label fits it in a QR code of 29 × 29 modules instead of 37 × 37.
- The space gained goes into both bigger modules and more error correction: codes for the app only use level Q (25 % of the code may be damaged) instead of M (15 %), with modules of 0.79 mm on the default label (QR-51).
- The app reads both kinds always, whatever a device prints, so labels of one phone can be scanned by every other (QR-03).

## Alternatives
- **Only bigger modules (level M):** same size as level Q here, so the extra error correction comes free.
- **Maximum error correction (level H):** 30 %, but modules of only 0.71 mm.
- **A synced setting for the operation:** every phone would print alike, but the setting only changes new labels, and reading never depends on it; device-local like the other label settings is enough.
- **The UUID as text:** readable, but 50 characters and a bigger code.

## Consequences
- A code for the app only does not open the app from the phone's camera and does not lead people without the app to `hivedirector.app`; the line with the app icon (QR-29) still names the site.
- The old format `HD|…` stays rejected; the new prefix `HD:` is different.
- Generating and parsing both kinds stay in `QrCode` in `core/model` with JVM unit tests.
