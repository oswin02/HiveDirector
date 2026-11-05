# 0049 – Coloured Labels with Thumbtack Notches and Text That Stays Readable

Date: 2026-11-05. Status: accepted. Changes QR-28, QR-31 and QR-32, refines ADR 0047; adds QR-40 and QR-41; changes HT-04.

## Context
ADR 0047 gave labels a frame in the colour of their hive type. The project owner wanted much more colour and chose, from drawn drafts, a label filled with the colour, the name at the top, the QR code in the middle and the app line in a darker band at the bottom. Labels are pinned to the hive with thumbtacks; so far the tacks went through the foil margin (QR-17). The owner also asked that the text always stays readable, with limits on the input fields where needed and font sizes that adapt.

## Decision
- **Shape:** the label is filled with the type colour. Each corner has a white notch for a thumbtack: a circle of 10 mm, the head of a common thumbtack, touching both edges, joined to the corner and the edges with soft curves. The thin cutting frame stays.
- **Layout:** the name between the upper notches, the QR code in the middle on a white field, the number and type in one line below it, and in a darker band between the lower notches the app icon with "Managed with HiveDirector" and "hivedirector.app" on two lines. The QR code's size depends on the label only (QR-32).
- **Contrast:** every text is black or white, whichever contrasts more with its background. For any colour this gives at least 4.5 : 1, the WCAG level for normal text.
- **Font sizes:** each line takes the largest size that fits its room, down to a minimum of 8 pt for the name, 6.5 pt for number and type and 5.5 pt for the app line. Below the minimum, text is shortened with "…".
- **Input limits:** on the default label of 60 × 65 mm, 20 characters of the name fit between the notches at 8 pt, and number and type of 20 characters each fit in one line at 6.5 pt. Names and numbers of hives and names of own types are therefore entered with at most 20 characters. Longer numbers (up to 32, HM-17) and names that exist already or arrive by sync stay valid and are shortened on the label.
- **Label size:** sides of at least 40 mm, so the notches leave room for the QR code and the name.

## Alternatives
- **White text on every colour, as in the drafts:** looks uniform, but white on orange, green or olive falls below 3 : 1.
- **Darker palette colours so that white always works:** the colours would lose the brightness the owner asked for.
- **Text in two lines instead of shortening:** a second line of the name takes room from the QR code, which must not shrink.
- **No input limits, only smaller fonts:** long names would become too small to read from a step away.

## Consequences
- The pure layout places the notches and the room of each line; the drawing measures the text and picks the size.
- The palette colours stay; which text colour goes on each is a pure function with a test.
- Hive numbers of 21 to 32 characters can no longer be entered, only kept.
