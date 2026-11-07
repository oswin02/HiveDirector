# 0059 – Honeycomb Pattern on the Labels

Date: 2026-11-07. Status: accepted. Adds QR-48, changes QR-28 and QR-31.

## Context
The coloured area of a label (QR-28) is a plain fill. The project owner wants a honeycomb pattern in it as a watermark, so the label looks like beekeeping at a glance. The text on the label must stay readable at 4.5 : 1 (QR-31), and the QR code must keep its clean white field.

## Decision
- The coloured area shows a honeycomb of thin lines in the colour of the band behind the app line, the label colour a quarter darker (QR-28). The cells have the size of natural worker cells, 5.4 mm from side to side, with lines of 0.4 mm.
- The pattern is always drawn; there is no setting. It lies under the white QR field and the band, so neither changes.
- Each text line in the coloured area has a thin halo in the plain label colour, so its letters lie on the fill and keep the contrast of QR-31 wherever the lines run.
- The pattern is drawn as zigzag lines and short connections, so no edge is drawn twice and a page of labels stays small.

## Alternatives
- **Lighter lines, about 10 % darker:** softer, but the owner wants the strength of the band.
- **No pattern behind the text:** keeps the contrast too, but leaves blank boxes in the pattern.
- **A switch in the settings:** not wanted; the pattern is part of the design.
- **Cells of a free size:** natural cells are what beekeepers know.

## Consequences
- Container labels share the design (QR-43) and get the pattern in their colour too.
- Printed in black and white, the lines become a grey texture; the halos keep the text readable.
