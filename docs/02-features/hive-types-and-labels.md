# Feature – Hive Types and Nicer Labels

As of: 2026-11-04. Status: draft. Taken up from the backlog (EXT-09, EXT-17) for milestone M16 on 2026-11-04. Agreed with the project owner on 2026-11-04: own types are a synced list, the advertising line on the labels can be switched off and is on by default; the label preview is built in the background while the beekeeper types, without a button ([ADR 0045](../07-decisions/0045-label-preview-in-the-background.md)).

Every hive gets a type, so the beekeeper sees at a glance what box a colony lives in, and the labels get a design that looks good on the hive and tells other beekeepers where the app comes from. Hive types: [ADR 0042](../07-decisions/0042-hive-types-as-codes-and-own-records.md). Fields: [data model](../03-domain/data-model.md#hive). The label criteria continue the [QR codes and labels](qr-codes-and-labels.md) numbering. Everything here belongs to the beekeeping and stays free ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)).

## User Stories
- As a beekeeper, I see whether a colony lives in a Dadant box, a Zander box or a mating nuc, without walking to the hive.
- As a beekeeper with my own box size, I add it as a type once, and every phone of the operation offers it.
- As a beekeeper with 300 hives, I give all selected hives a type in one go instead of opening each one.
- As a beekeeper, I find all nucleus boxes of an apiary with a filter.
- As a beekeeper, I print labels that look good on the hive and stay readable with gloves and in the sun.
- As a beekeeper whose colleague scans one of my labels, they learn that it is HiveDirector and where to get it.
- As a beekeeper printing 200 labels in advance, I can type the range without the app freezing, and I see that it is still working.

## Acceptance Criteria

### Hive Types
| ID | Criterion |
|---|---|
| HT-01 | A hive has an optional type: one of the predefined types or an own type of the operation, never both. A new hive has no type. |
| HT-02 | The predefined types, in this order: Dadant, Zander, Deutsch Normalmaß, Langstroth, nucleus box (Ablegerkasten), mating nuc (Begattungskästchen). They are stored by a stable code and shown in the app's language. |
| HT-03 | The type is picked in the hive edit: first the predefined types in their order, then the own types sorted naturally by name (LO-07), then "No type". |
| HT-04 | The settings list the own types of the operation; there the beekeeper adds, renames and deletes them. A name is trimmed, has 1–40 characters and is unique among the live own types, ignoring case. Other names are rejected with a message. |
| HT-05 | Renaming an own type changes the type shown on every hive that has it. |
| HT-06 | An own type that a live hive has cannot be deleted; the app says how many hives have it. A hive whose own type was deleted on another device shows "deleted type" until another type is picked. |
| HT-07 | The hive detail and the rows of the hive list show the type; a hive without a type shows none. |
| HT-08 | The hive list can be filtered by type, together with the search and the apiary filter (LO-06): any predefined or own type, or "No type". |
| HT-09 | In the hive list, the selected hives (LO-13) can be given a type at once, or have it removed. Either all selected hives change or none, and a summary says how many changed. |

### Label Design
| ID | Criterion |
|---|---|
| QR-28 | A label shows, from top to bottom: the QR code, the hive's display name in large letters (QR-13), the hive number in small letters when the label shows a name that differs from it, the type when switched on (QR-30), and at the bottom the app icon with the line "Managed with HiveDirector · hivedirector.app" in the app's language when switched on (QR-29). The thin cutting frame of QR-17 stays. |
| QR-29 | The line with the app icon is switched on and off in the label page layout of the settings; it is on by default. The choice is device-local. |
| QR-30 | Showing the hive type on the label is switched on and off in the label page layout of the settings; it is off by default. The choice is device-local. A hive without a type shows no type line. |
| QR-31 | The label stays readable printed in black and white: text and QR code in black on white, the honey colour only as a thin band behind the line with the app icon; the QR code keeps a white quiet zone of at least four modules. |
| QR-32 | The label layout of QR-14 also places the text lines. When the label is too small for everything, it leaves out, in this order, the line with the app icon, the type, and the hive number; the QR code and the display name always stay, and the QR code is never made smaller to make room for a line. A display name that is too long for one line is shortened with "…". |
| QR-33 | Labels printed in advance (QR-19) use the same design, without a type. |
| QR-34 | The website `hivedirector.app` shows on its start page what HiveDirector is, with a link to the app on Google Play. A label's link opened on a device without the app (QR-01) shows a page that explains that this is a hive label of HiveDirector, with the same link. Both pages are files in `web/`, in German and English. |

### Label Preview and Export
| ID | Criterion |
|---|---|
| QR-35 | The label preview is built off the main thread, and only the pages on the screen are drawn; the screen stays responsive while it is built, also with 200 labels. While it is built, a progress indicator says so and sharing and saving are disabled. While the prefix or range of labels in advance (QR-19) is typed, the preview is built once the typing pauses for half a second, and a preview still being built is dropped when the input changes. |
| QR-36 | While the PDF is written for sharing or saving, a progress indicator says so and sharing and saving are disabled, so the PDF is not written twice. |

## Changed Criteria
- QR-13: the display name stays on every label; QR-28 adds what is shown around it.
- QR-14: the pure layout function also places the text lines (QR-32).

## Out of Scope
- A different number of frames per type, e.g. for brood frames (IN-04); the type changes no other value
- Hive types as part of the QR code
- Colour themes or own logos on the labels
- Printing directly to a printer without PDF
