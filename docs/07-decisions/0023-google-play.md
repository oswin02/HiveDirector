# 0023 – Published on Google Play, with the Scanner Model Built In

Date: 2026-11-01. Status: accepted. Answers [#47](https://github.com/oswin02/HiveDirector/issues/47).

## Context
The store listing is planned for M9, but no document said where the app is published. The choice affects the listing, the release build and the libraries: the scanner uses Google ML Kit (QR-20), which is not open source, and ML Kit's barcode model comes either built into the app or downloaded later by Google Play services.

## Decision
HiveDirector is published on Google Play. The signed release APK from the tags stays available on GitHub ([ADR 0013](0013-release-apk-from-ci.md)). The ML Kit barcode model is built into the app (`com.google.mlkit:barcode-scanning`), so scanning works at once, offline and without Google Play services.

## Alternatives
- **F-Droid:** open-source store, but it does not accept the proprietary ML Kit library; the scanner would need another engine such as ZXing alone, which reads damaged or angled codes less reliably. Rejected for now.
- **Only the APK on GitHub:** no store review, but beekeepers would have to allow installs from unknown sources and get no automatic updates. Rejected as the only channel; it stays as a second one.
- **ML Kit model from Google Play services** (`play-services-mlkit-barcode-scanning`): the app is about 3 MB smaller, but the first scan needs a download over the internet, possibly at the apiary without reception. Rejected.

## Consequences
- M9 prepares a Google Play listing; Google Play's signing and its policies apply (e.g. the exact alarm permission, RM-32).
- The app is about 3 MB larger per CPU architecture.
- A later F-Droid build would need a scanner without ML Kit.
