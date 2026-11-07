# Feature – Hive Types and Nicer Labels

As of: 2026-11-07. Status: binding. Taken up from the backlog (EXT-09, EXT-17) for milestone M16 on 2026-11-04 and agreed with the project owner on 2026-11-04 and 2026-11-05; the decisions are [ADR 0042](../07-decisions/0042-hive-types-as-codes-and-own-records.md), [ADR 0045](../07-decisions/0045-label-preview-in-the-background.md) and [ADR 0047](../07-decisions/0047-label-colour-by-hive-type.md) to [ADR 0049](../07-decisions/0049-coloured-label-with-notches-and-readable-text.md); M19 added the settings of every type ([ADR 0056](../07-decisions/0056-all-hive-types-editable-through-synced-settings.md)); the honeycomb pattern followed on 2026-11-07 ([ADR 0059](../07-decisions/0059-honeycomb-pattern-on-labels.md)).

Every hive gets a type, so the beekeeper sees at a glance what box a colony lives in, and the labels get a design that looks good on the hive and tells other beekeepers where the app comes from. Fields: [data model](../03-domain/data-model.md#hive). The label criteria continue the [QR codes and labels](qr-codes-and-labels.md) numbering. Everything here belongs to the beekeeping and stays free ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)).

## User Stories
- As a beekeeper, I see whether a colony lives in a Dadant box, a Zander box or a mating nuc, without walking to the hive.
- As a beekeeper with my own box size, I add it as a type once, and every phone of the operation offers it.
- As a beekeeper with 300 hives, I give all selected hives a type in one go instead of opening each one.
- As a beekeeper, I find all nucleus boxes of an apiary with a filter.
- As a beekeeper, I print labels that look good on the hive and stay readable with gloves and in the sun.
- As a beekeeper, I see the type of a hive by the colour of its label, from a few steps away.
- As a beekeeper whose colleague scans one of my labels, they learn that it is HiveDirector and where to get it.
- As a beekeeper printing 200 labels in advance, I can type the range without the app freezing, and I see that it is still working.

## Acceptance Criteria

### Hive Types
| ID | Criterion |
|---|---|
| HT-01 | A hive has an optional type: one of the predefined types or an own type of the operation, never both. A new hive has no type. |
| HT-02 | The predefined types, in this order: Dadant, Zander, Deutsch Normalmaß, Langstroth, nucleus box (Ablegerkasten), mating nuc (Begattungskästchen). They are stored by a stable code and shown in the app's language. |
| HT-03 | The type is picked in the hive edit: first the predefined types in their order, then the own types sorted naturally by name (LO-07), then "No type". |
| HT-04 | The settings list the own types of the operation; there the beekeeper adds, renames and deletes them. A name is trimmed, has 1–20 characters (QR-41) and is unique among the live own types, ignoring case. Other names are rejected with a message. |
| HT-05 | Renaming an own type changes the type shown on every hive that has it. |
| HT-06 | An own type that a live hive has cannot be deleted; the app says how many hives have it. A hive whose own type was deleted on another device shows "deleted type" until another type is picked. |
| HT-07 | The hive detail and the rows of the hive list show the type; a hive without a type shows none. |
| HT-08 | The hive list can be filtered by type, together with the search and the apiary filter (LO-06): any predefined or own type, or "No type". |
| HT-09 | *Removed 2026-11-05:* giving the selected hives a type at once was not needed; the type is set in the hive edit (HT-03). |
| HT-10 | Every type has a label colour (QR-37). The predefined types have fixed colours. An own type gets one of ten palette colours, picked when it is added or edited; a new own type is offered the first palette colour that no predefined and no other live own type has, or the first palette colour when all are taken. |
| HT-11 | The settings list all hive types, the predefined ones in their order (HT-02) and the own ones (HT-04), and opening one edits it ([ADR 0056](../07-decisions/0056-all-hive-types-editable-through-synced-settings.md)): its name (HT-04 rules), its label colour (HT-10), "Honey can be removed" (HV-18) and the weight of a full honey comb in kilograms (HV-20). A predefined type cannot be deleted, so its code stays valid in labels (QR-38); "Reset" returns it to its defaults. A change of a predefined type is synced; changes made on two phones are merged like any record. |
| HT-12 | By default honey can be removed from every type except the nucleus box and the mating nuc; no type has a weight. The name of a predefined type that was not changed is shown in the app's language (HT-02). |

### Label Size and Prefix per Type
*Added 2026-11-07 ([ADR 0062](../07-decisions/0062-label-size-and-prefix-per-type.md)):* each type prints its own size of label and numbers its labels in advance with its own prefix.

| ID | Criterion |
|---|---|
| HT-13 | Every hive type has an optional label size, width and height in whole millimetres, set in its edit (HT-11): both or none, each 40–200 mm (QR-40), and a size with which no label fits on A4 is rejected (QR-14). The labels of a hive take the size of its type; a type without a size and a hive without a type use the label page of the settings (QR-11). The size is synced with the type. |
| HT-14 | Every hive type has a prefix for labels printed in advance (QR-53), 1–10 characters, trimmed, without `\|` (HM-11), set in its edit. The predefined types default to `DA-` (Dadant), `ZA-` (Zander), `DN-` (Deutsch Normalmaß), `LA-` (Langstroth), `AB-` (nucleus box) and `BK-` (mating nuc), and "Reset" returns to them (HT-11). A new own type is offered the first two characters of its name in capitals and `-`. The prefix is synced with the type. |

### Label Design
| ID | Criterion |
|---|---|
| QR-28 | A label is filled with the colour of its hive's type (QR-37) and has a white notch at each corner for a thumbtack: a circle of 10 mm that touches both edges, joined to the corner and the edges with soft curves. From top to bottom it shows: the hive number in large letters between the upper notches; the hive's name, when it has one that differs from the number, in a smaller line between the number and the QR code; the QR code on a white field, centred on the label so that it lies midway between the row of the number and the row of the band (on a small label the number gets smaller, down to its minimum size, so that number and name fit above the centred QR code; only where even that is too little does the QR code sit right below them), as large as the centred room between the number and the band allows (about 34 mm on the default label, whether or not the type is shown); along the left edge, from the bottom to the top, the type in small letters, when switched on (QR-30); and in a darker band between the lower notches, ten millimetres high, or shorter where the QR code leaves less room below it, but not less than 6.5 mm (QR-32), the app icon with the lines "Managed with HiveDirector" and "hivedirector.app" in the app's language, when switched on (QR-29). The thin cutting frame of QR-17 stays. A label without a name shows the number in the middle of the room above the QR code. *Changed 2026-11-07:* previously the display name stood in the top row, the number shared the line below the QR code with the type, and the QR code was placed right below the name, which left it above the middle; the type stood in a line below it, which made the QR code smaller. Now the type is a narrow strip at the left edge (QR-28). |
| QR-29 | The line with the app icon is switched on and off in the label page layout of the settings; it is on by default. The choice is device-local. |
| QR-30 | Showing the hive type on the label is switched on and off in the label page layout of the settings; it is off by default. The choice is device-local. A hive without a type shows no type. *Changed 2026-11-07:* the type is a narrow strip along the left edge, read from the bottom to the top, not a line below the QR code (QR-28), so it is needed only when labels are fixed to the hive. |
| QR-31 | Every text is black or white, whichever contrasts more with the colour behind it, at least 4.5 : 1. The QR code is black on a white field and keeps a white quiet zone of at least four modules; the app icon keeps its colours. Printed in black and white, the colours become greys and the label stays readable. |
| QR-32 | The label layout of QR-14 also places the notches and the text lines. Each line takes the largest font size that fits its room, but not less than 8 pt for the number, 6.5 pt for the name and the type and 5.5 pt for the app line; only text that does not fit even at its minimum is shortened with "…". When the label is too small for everything, it leaves out, in this order, the line with the app icon and the type; the QR code, the number and the name always stay, and the QR code is never made smaller to make room for a line. *Changed 2026-11-07:* the number and the name swapped their places and sizes (QR-28); the type is a strip at the left edge (QR-28), so the QR code takes the room of the line below it; the band shortens before the app line goes. |
| QR-33 | Labels printed in advance (QR-19) use the same design; they have no name, so the number stands in the middle of the room above the QR code (QR-28). With a type picked (QR-38), they show its colour and, when switched on, the type line; without one, the honey colour and no type line. |
| QR-34 | The website `hivedirector.app` shows on its start page what HiveDirector is, with a link to the app on Google Play. A label's link opened on a device without the app (QR-01) shows a page that explains that this is a hive label of HiveDirector, with the same link. Both pages are files in `web/`, in German and English. |
| QR-37 | The frame colour of a label: Dadant blue, Zander green, Deutsch Normalmaß red, Langstroth purple, nucleus box orange, mating nuc pink; an own type its colour (HT-10); a hive without a type and labels printed in advance honey. The colour shows also when the type line is switched off (QR-30). |
| QR-38 | The form for labels in advance offers a hive type, in the order of HT-03, "No type" by default. A picked type goes into the code of each label as `&t=` after the number: the code of a predefined type, or the UUID of an own type. Labels of existing hives never carry it ([ADR 0048](../07-decisions/0048-type-in-the-code-of-labels-printed-in-advance.md)). |
| QR-39 | The offer of QR-25 also asks for the hive type, in the order of HT-03. The type from the code (QR-38) is preselected; an own type this device does not know, or a code without a type, preselects "No type". Scans of existing hives ignore the type in the code. |
| QR-40 | Label sides are 40–200 mm, so the notches leave room for the QR code and the name ([ADR 0049](../07-decisions/0049-coloured-label-with-notches-and-readable-text.md)). |
| QR-41 | So that the text of the default label always fits at its minimum size (QR-32), a hive's name and number are entered with at most 20 characters, and an own type's name with at most 20 (HT-04); the fields take no more. Longer names, and numbers of up to 32 characters (HM-17), that exist already or arrive by sync stay valid and are shortened on the label. |
| QR-48 | The coloured area of a label shows a honeycomb pattern of thin lines in the colour of the band (QR-28), always, with no setting ([ADR 0059](../07-decisions/0059-honeycomb-pattern-on-labels.md)). The cells are pointed at the top and bottom, 5.4 mm from side to side like natural worker cells, and the lines are 0.4 mm wide; they reach the edges and the notches, and stop under the white QR field and the band. Every text line in the coloured area has a halo of 0.5 mm in the plain label colour, so its letters keep the contrast of QR-31. The pattern is generated by a pure function in `core/model` with JVM unit tests and draws no edge twice. |

### Label Preview and Export
| ID | Criterion |
|---|---|
| QR-35 | The label preview is built off the main thread, and only the pages on the screen are drawn; the screen stays responsive while it is built, also with 200 labels. While it is built, a progress indicator says so and sharing and saving are disabled. While the prefix or range of labels in advance (QR-19) is typed, the preview is built once the typing pauses for half a second, and a preview still being built is dropped when the input changes. |
| QR-36 | While the PDF is written for sharing or saving, a progress indicator says so and sharing and saving are disabled, so the PDF is not written twice. |

## Changed Criteria
- HT-11: the edit of a type also holds its label size (HT-13) and its prefix (HT-14).
- QR-11: the label size of the settings applies to hives whose type has no size of its own (HT-13).
- HT-02, HT-05, HT-07, QR-37: the name and the colour shown for a predefined type are those of its setting when it has one (HT-11).
- HT-04: the list in the settings also holds the predefined types (HT-11); only own types are added and deleted.
- QR-13: every label shows the number and, when the hive has one, the name (QR-28).
- QR-14: the pure layout function also places the text lines (QR-32).
- QR-01, QR-03: a label printed in advance with a type adds `&t=<type>` to the link (QR-38); parsing accepts the parameter and ignores a value it does not know.
- QR-25: the offer also asks for the hive type (QR-39).
- QR-11, QR-14: label sides are 40–200 mm instead of 20–200 mm (QR-40).
- QR-28, QR-31: the coloured area carries a honeycomb pattern, and the text in it has a halo in the plain colour (QR-48).
- QR-17: the thumbtacks go into the notches at the corners (QR-28) instead of the foil margin; the thin cutting frame stays.
- HM-17: a number is entered with 1–20 characters (QR-41); stored numbers of up to 32 characters stay valid.

## Out of Scope
- A different number of frames per type, e.g. for brood frames (IN-04); besides its name and colour, the type sets only whether honey can be removed and the weight of a full honey comb (HT-11)
- The hive type in the code of an existing hive's label; only labels printed in advance carry it, as a hint for the first scan (QR-38)
- Own logos on the labels; colours other than those of QR-37
- Printing directly to a printer without PDF
