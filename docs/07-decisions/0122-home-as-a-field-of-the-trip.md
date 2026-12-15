# 0122 – Home as a Place of a Trip Is a Field of Its Own

Date: 2026-12-15. Status: accepted.

## Context
A trip can start or end at the beekeeper's home ([#284](https://github.com/oswin02/HiveDirector/issues/284), VL-10). Home could only be typed as free text. The owner decided that no address is stored anywhere and that exports show only the word "Home".

## Decision
- A trip gets the two Boolean fields `fromHome` and `toHome`. When one is set, the apiary and the text of that place are empty.
- The word ("Home", German "Wohnort") is put in when the trip is shown or exported, in the language of the device.
- Database version 29 adds the columns, `false` for existing trips. Sync format 29 adds them to the trips of the person file.

Rejected: saving the word as free text (no migration, but the language of the recording device would be fixed in the data, and home could not be told from typed text) and a reserved apiary ID (devices with an older version would show "Unknown apiary", and every reader of the reference would need the exception).

## Consequences
As with every new sync format, a device with an older version cannot sync the newer files until the app is updated. Trips already recorded with a typed home stay free text.
