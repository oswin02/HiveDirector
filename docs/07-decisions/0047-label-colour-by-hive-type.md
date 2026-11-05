# 0047 – Labels Show the Colour of Their Hive Type

Date: 2026-11-05. Status: accepted, the frame refined by [ADR 0049](0049-coloured-label-with-notches-and-readable-text.md) into a label filled with the colour. Changes QR-31, adds QR-37 and HT-10.

## Context
The new label design (QR-28) was black and white with a thin honey band behind the line with the app icon, so it stays readable from any printer (QR-31). The project owner asked for colourful labels. On the hive, a colour tells the beekeeper at a glance what box it is before the label can be read, and hive types (HT-01) already sort the hives into kinds. The QR code must stay dark on light with its white quiet zone, or phone cameras read it poorly.

## Decision
- Every label has a frame in the colour of its hive's type, inside the thin cutting frame of QR-17. Inside the frame the label stays white: the QR code, the name, the number and the type in black. The app icon is shown in its own colours.
- The predefined types have fixed colours; an own type has a colour that the beekeeper picks from a palette of ten colours (HT-10). A hive without a type and labels printed in advance get the honey colour.
- The colours are stored as stable codes (`LabelColour`); an own type keeps its colour code in the synced record. Format 4 and database version 5 are not released yet, so the field joins them without another version.
- Printed in black and white, the frame becomes grey and the label stays readable.

## Alternatives
- **Black and white with a honey band, as specified before:** readable everywhere, but plain; rejected by the owner.
- **One honey frame for all labels:** colourful, but says nothing about the hive.
- **The whole label in the type colour:** strong on the hive, but black text and the QR code lose contrast on dark colours, and the QR code would need a white box anyway.
- **Own types coloured automatically from their name:** no extra field, but two types can get similar colours and the beekeeper cannot match the colour of the real boxes.

## Consequences
- `OwnHiveType` gains `colour`; the own hive types screen picks it.
- The label drawing needs the type of each hive, also when the type line is switched off (QR-30).
- New predefined types need a colour; colours are never renamed, like all codes.
