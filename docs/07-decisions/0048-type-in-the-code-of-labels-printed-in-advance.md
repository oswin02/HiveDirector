# 0048 – Labels Printed in Advance Carry Their Hive Type in the Code

Date: 2026-11-05. Status: accepted. Adds QR-38 and QR-39, changes QR-33; QR-01 and QR-03 gain the parameter `t`.

## Context
Labels printed in advance (QR-19) belong to hives that do not exist yet; the hive is created at the first scan (QR-25, ADR 0024), and the scan knows only the code. The project owner wants to pick the hive type when printing such labels, so the labels show the type's colour (QR-37) and the hive gets the type when it is created. Nothing about labels in advance is stored (ADR 0024), so the type has to travel on the label.

## Decision
- The labels in advance form offers a type, in the order of HT-03, "No type" by default. With a type, every label of the range shows its colour and, when switched on, the type line.
- The type goes into the link as `&t=<code>` for a predefined type or `&t=<UUID>` for an own type, after the number: `https://hivedirector.app/h/<UUID>?n=<number>&t=<type>`. Labels of existing hives never carry it; the hive's stored type decides.
- Parsing accepts the parameter and ignores a value it does not know, so the code stays valid. Older app versions ignore it already.
- At the first scan, the offer of QR-25 asks for the type as well and preselects the one from the code; an own type this device does not know is not preselected. Later scans ignore `t`.

## Alternatives
- **Ask for the type at the first scan only:** the code stays as it is, but the beekeeper picks the type twice and the label cannot show its colour.
- **Remember the printed range with its type on the device or in the sync file:** keeps the code short, but labels in advance would need records, which ADR 0024 avoided, and a phone that has not synced would not know them.
- **The type in the code of every label:** a changed type would make the printed label wrong; the hive's record already knows the type.

## Consequences
- An own type's UUID makes the code of such labels denser; at the default label size it stays well readable.
- `QrCode` gains the optional type; the scanner's new-hive offer gains a type field.
