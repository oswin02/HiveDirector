# 0121 – The Scan Tone Plays on the Media Volume

Date: 2026-12-15. Status: accepted.

## Context
The tone that confirms a scan (WA-08, TP-21, HV-14) played on the notification stream. The owner heard nothing until they raised the notification volume ([#285](https://github.com/oswin02/HiveDirector/issues/285)). Many people keep that volume low, although their phone rings normally. Scanner apps such as ZXing's Barcode Scanner play their beep on the media stream.

## Decision
- The tone plays on the media stream.
- It stays off when the phone is silent or set to vibrate. The vibration comes with every scan.

Rejected: keeping the notification stream (the tone is an answer to what the beekeeper does, not a message that arrives) and the system stream (on many phones it has no volume control of its own).

## Consequences
The volume keys during a scan set the loudness. With the media volume at zero there is no tone.
