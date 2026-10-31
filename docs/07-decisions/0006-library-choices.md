# 0006 – Libraries for Settings, JSON and QR Images

Date: 2026-10-29. Status: accepted.

## Context
Three building blocks needed a library choice: storage for device-local settings, JSON for the sync file, and rendering of QR codes for the hive screen and the label sheet.

## Decision
- **Device-local settings:** DataStore Preferences in `:core:data`.
- **JSON:** kotlinx-serialization-json in `:core:model`.
- **QR images:** ZXing core in `:core:ui`. The QR *content* format stays in `:core:model` without any library ([0004](0004-qr-code-format.md)).
- **Screenshots:** Roborazzi in the tests of `:app` (added 2026-10-31, [0020](0020-screenshots-per-release.md)).

## Alternatives
- **Settings in a Room table:** one technology less, but mixes device-local data with synced data and their different rules. Rejected.
- **Moshi for JSON:** proven, but Java-oriented and needs extra adapters for `java.time`. kotlinx-serialization is pure Kotlin and fits the JVM-only domain module. Rejected.
- **Own QR encoder:** no dependency, but much effort and risk for a solved problem. Rejected.

## Consequences
- Device-local settings never end up in the sync file by accident.
- The sync file codec can be tested completely on the JVM.
- ZXing is a pure Java library and could move to `:core:model` if QR matrices ever need JVM tests.
