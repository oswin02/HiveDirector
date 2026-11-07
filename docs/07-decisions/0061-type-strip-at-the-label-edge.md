# 0061 – The Hive Type Along the Label's Edge

Date: 2026-11-07. Status: accepted. Changes QR-28, QR-30 and QR-32.

## Context
The type line stood below the QR code (QR-28). With the line switched on, the QR code had to stay at 29 mm, because the number, the name, the type and the band share the 45 mm between the notches. The type is needed only when the labels are fixed to the hives, not when they are read, so it may take less room.

## Decision
- The type, when switched on (QR-30), is a narrow strip along the left edge of the label, between the notches, read from the bottom to the top in small letters, in the colour of the text (QR-31).
- The QR code takes the room below the number and above the band, about 34 mm on the default label, whether or not the type is shown. Its size no longer depends on the setting.
- The strip is left out only when the label is too small for it (QR-32), after the line with the app icon.

## Alternatives
- **Keep the type line below the QR code:** no change, QR code 29 mm.
- **Type in the band beside the app line:** fits, but the band already carries the app icon and two lines, and the type would compete with them.
- **Drop the type from the label:** the colour already shows the type; but the beekeeper asked for the type when fixing labels.

## Consequences
- Labels with the type on have the same QR code as without: the QR code is about 25 % bigger in each module.
- The type is small and at the edge, so it is for reading close up while fixing the label, not from a distance.
