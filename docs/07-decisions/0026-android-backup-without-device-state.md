# 0026 – Android Backup Keeps the Records, Not the Device State

Date: 2026-11-01. Status: accepted. Answers [#59](https://github.com/oswin02/HiveDirector/issues/59).

## Context
The manifest allowed Android's automatic backup without rules. Android then copies all app files, including the database and the settings, into the user's Google account backup, and moves them to a new phone. The settings held the device ID: a restored phone would carry the ID of the old phone, and two devices with one ID look like one device to the sync ([sync format – Device ID](../04-architecture/sync-format.md#device-id)). The settings also held the sync folder, whose permission does not survive the move. Lint asks for data extraction rules on Android 12 and newer.

## Decision
The backup stays on. The database and the settings are backed up and moved to a new phone. The device state (device ID, sync folder, last sync, sync notices) lives in its own store, `device`, which the backup rules and the data extraction rules exclude (SY-21). A missing device state gives a new device ID; the sync folder is chosen again.

## Alternatives
- **`allowBackup="false"`:** nothing leaves the phone except through the user's sync folder. A beekeeper without sync who loses or changes the phone loses all records. Rejected: losing records is worse than a backup in the user's own Google account, which the user controls in Android's settings.
- **Back up everything:** simplest, but restored phones share a device ID with the old one. Rejected.
- **Exclude only the device ID key:** Android's rules work on whole files, not on keys. Rejected.

## Consequences
- The settings store is split in two; an update moves the sync values into the device state ([data model](../03-domain/data-model.md#device-local-data-not-synced)). The device ID is not moved, because a settings file restored from an old backup may carry another phone's ID.
- The privacy note (AB-05) and the store's data safety answers mention the Android backup.
- The backup is Android's and Google's; the user can turn it off in Android's settings.
