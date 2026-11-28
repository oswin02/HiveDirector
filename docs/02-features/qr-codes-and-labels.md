# Feature – QR Codes and Labels

As of: 2026-11-11. Status: binding. Derived from the requirements and the data model; criteria beyond them were confirmed by the project owner on 2026-10-29.

Printing labels is an MVP flow with a Compose UI test (see [testing strategy](../06-quality/testing-strategy.md)). Format decision: [ADR 0038](../07-decisions/0038-qr-code-is-a-link.md), replacing [ADR 0004](../07-decisions/0004-qr-code-format.md). Scan target: [ADR 0015](../07-decisions/0015-scan-opens-colony.md). Labels in advance: [ADR 0024](../07-decisions/0024-labels-in-advance.md). Hive and colony at the first scan: [ADR 0040](../07-decisions/0040-scan-sets-up-hive-and-colony.md). The label design (QR-28 to QR-34) is specified in [hive types and labels](hive-types-and-labels.md).

## User Stories
- As a beekeeper, I print QR labels for my hives on a plain A4 page, cut them apart, spread them on a laminating pouch with room for a sealed foil margin, laminate them, cut them out and fix them to the hive with thumbtacks in the notches of the corners (QR-28).
- As a beekeeper, I print a page of labels for hives I have not recorded yet, and record each hive when I first scan its label.
- As a beekeeper, when I scan the label of a new hive that already holds bees, I record the hive and its colony in one go and can start the inspection right away.
- As a beekeeper, I scan the QR code on a hive and land directly on that hive and its colony.
- As a beekeeper, I point my phone's camera at a label and HiveDirector opens with that hive, without opening the app first.
- As a beekeeper scanning in poor light, in the evening, in shade or in a hive house, I switch the phone's torch on from the scanner.
- As a beekeeper, I decide whether Google's scanning library may send its usage data, before I scan for the first time, and I can take the decision back.

## Acceptance Criteria

### QR Code Content
| ID | Criterion |
|---|---|
| QR-01 | The QR code content is the link `https://hivedirector.app/h/<hive UUID>?n=<hive number>`, the number percent-encoded, e.g. `https://hivedirector.app/h/3f2a9c1e-…?n=V-2026-014`. *Changed 2026-11-02:* previously `HD\|<number>\|<UUID>` ([ADR 0038](../07-decisions/0038-qr-code-is-a-link.md)). |
| QR-02 | Generating and parsing are implemented once, centrally, in `core/model`, with JVM unit tests for both directions. |
| QR-03 | Parsing accepts only `https` links to the host `hivedirector.app` (any case) with the path `/h/<UUID>`, a valid UUID and a non-empty number `n`. Everything else, the old format `HD\|…` included, is reported as "not a HiveDirector code". *Changed 2026-11-07:* codes for the app only (QR-50) are accepted too, whatever the setting of QR-49. |
| QR-04 | The QR code is not stored. It is generated from the hive's number and UUID whenever needed. |

### Label Page
| ID | Criterion |
|---|---|
| QR-10 | The user selects one or more hives and exports a PDF with a grid of labels on plain A4 pages. |
| QR-11 | Label size, page margin and gap are configurable in the settings and remembered on the device. Columns and rows follow from them: as many labels as fit on an A4 page. Default: labels of 60 × 65 mm, margin 10 mm, gap 0 mm, which gives 3 × 4 labels. |
| QR-12 | *Removed 2026-11-01:* no first free position; labels are printed on plain paper, not on label sheets. |
| QR-13 | Each label shows the QR code, the hive number and, when the hive has one, its name. *Changed 2026-11-04:* the label design adds further lines around it (QR-28). *Changed 2026-11-07:* previously the display name (name, or number if empty), with the number in a smaller line. |
| QR-14 | The label layout (number per row and column, positions and sizes of all labels on the page) is calculated by a pure function with JVM unit tests. Settings with which not even one label fits on A4 are rejected with a message. *Changed 2026-11-04:* it also places the lines inside a label (QR-32). |
| QR-15 | When more labels are selected than fit on one page, further pages are added. |
| QR-16 | The PDF is shared through the Android share sheet or saved through the system file dialog. |
| QR-17 | Each label has a thin cutting frame. By default the labels lie edge to edge, so one cut separates two neighbours; the foil margin and the room for thumbtacks come from spreading the cut labels on the laminating pouch. |
| QR-19 | Labels can also be printed in advance for hives not recorded yet: the user enters a prefix and a range of numbers, e.g. `V-` from 1 to 24, and gets labels `V-001` to `V-024`, numbers with at least three digits. Each label gets a new random UUID; numbers of live hives are skipped. Nothing is stored. |

### Scanning
| ID | Criterion |
|---|---|
| QR-20 | The in-app scanner uses CameraX and Google ML Kit Barcode Scanning. Scanning runs on the device. |
| QR-21 | Before the first scan, the app explains why it needs the camera permission. Without it, the scanner shows how to grant it. |
| QR-22 | A valid code of a known hive with exactly one open placement opens the colony living in it. Otherwise it opens the hive. The UUID decides which hive is meant. *Changed 2026-10-30:* previously always the hive ([ADR 0015](../07-decisions/0015-scan-opens-colony.md)). |
| QR-23 | If the hive number in the code differs from the stored number, the scan is still handled as in QR-22 and a hint shows both numbers. |
| QR-24 | A deleted hive or a code in another format shows a clear notice. No record is created. *Changed 2026-11-01:* an unknown UUID is handled by QR-25 ([ADR 0024](../07-decisions/0024-labels-in-advance.md)). |
| QR-25 | A valid code whose UUID belongs to no hive offers to create the hive with the number and UUID from the code; name and apiary can be added. The offer also asks what lives in the hive: a new colony (preselected), an existing active colony without a hive (offered only when one exists, picked from a searchable list), or nothing. If a live hive already has that number, ignoring case, the hive is not created and the notice names that hive. *Changed 2026-11-04:* previously the offer created only the hive ([ADR 0040](../07-decisions/0040-scan-sets-up-hive-and-colony.md)). |
| QR-26 | Opening a label's link outside the app, e.g. with the phone's camera, starts HiveDirector and handles the link like a scan in the app (QR-22–QR-25, QR-27). The app claims the links as verified Android App Links; the domain serves the verification file ([ADR 0038](../07-decisions/0038-qr-code-is-a-link.md)). |
| QR-27 | Saving the offer of QR-25 with a new colony saves the hive, a colony without name or other fields and its placement from today in one transaction, then opens the colony as after a scan of an occupied hive (QR-22, IN-08). With an existing colony, the hive and the colony's placement from today are saved in one transaction and the colony opens. With nothing, only the hive is saved and the hive opens. Either everything is saved or nothing. |
| QR-57 | *Added 2026-11-20:* The scanner opened from the colony list of an apiary preselects that apiary in the offer of QR-25; it can still be changed. Opened from a start screen, from the colony detail or the hive detail *(changed 2026-11-28)*, or through a label's link (QR-26), the offer preselects "No apiary". A deleted apiary is not preselected. |
| QR-54 | *Added 2026-11-08:* Every camera view of the app (the scanner, "Select by scan", "Scan with template", "Scan removals", "Move hives here by scan" and the scan of a container for a batch) has a torch symbol that switches the phone's torch on and off. The torch is off whenever a camera view opens and goes off when it closes. The symbol shows whether the torch is on, and screen readers say so. A phone without a torch shows no symbol. |
| QR-55 | *Added 2026-11-11:* Before the first scan, together with the explanation of the camera permission (QR-21), the app explains that Google's scanning library (ML Kit) sends usage and performance data without images, and a random installation ID, to Google, and asks for consent ([ADR 0066](../07-decisions/0066-ml-kit-consent-before-the-first-scan.md)). Until the beekeeper agrees, no camera view opens and the app does not use ML Kit. Declining shows why the camera views are off and offers to agree later; all other parts of the app keep working. The answer is kept on the device only, not synced and not in the Android backup. |
| QR-56 | *Added 2026-11-11:* "Settings" has a switch "Scanner data" that shows the consent of QR-55 and withdraws it as easily as it was given. After the withdrawal the camera views are off again as in QR-55. |

### Container Labels
*Added 2026-11-06 ([ADR 0058](../07-decisions/0058-container-labels.md)):* containers (HV-26) get QR codes and labels like hives.

| ID | Criterion |
|---|---|
| QR-42 | The QR code of a container is the link `https://hivedirector.app/h/<container UUID>?n=<name>&k=c`, the name percent-encoded, e.g. `https://hivedirector.app/h/3f2a9c1e-…?n=Eimer%201&k=c`: the path of the hive codes with the kind `k=c`. Generating and parsing are implemented once in `core/model` with JVM unit tests. The parser tells the kinds apart: a code without `k` is a hive (QR-03), a code with `k=c` a container, and the flows of one kind reject the other. App Links and website stay as for hives (QR-26, QR-34). |
| QR-43 | Under More → Honey harvest → "Containers" the labels of the selected containers are printed in the label design (QR-28), in a colour of their own (QR-37 does not apply), with the name in large letters in the middle of the room above the QR code, as a hive label without a name (QR-28), and no type line; with nothing selected, labels of containers in advance (QR-44). Layout, sizes, preview and sharing are those of the hive labels (QR-11 to QR-17, QR-35, QR-36). |
| QR-44 | Labels of containers in advance take a prefix and a range ("Eimer", 1 to 10) and make a new UUID for each, as labels of hives in advance (QR-19); the container is created when its label is scanned first (QR-47). |
| QR-45 | A scanned code of a container that exists opens its batch: the one in it now, else the container with the choice to start a batch in it (HV-26). Where a screen asks for a container, e.g. when a batch is started (HV-26), scanning picks it. |
| QR-46 | Opening a container link outside the app starts HiveDirector and handles the link like a scan (QR-45, QR-47), through the App Link of the hive codes (QR-26). The page of the website for these links is the one of the hive labels. |
| QR-47 | A valid container code whose UUID belongs to no container offers to create the container with the name and UUID from the code; the name can be changed before (HV-26: unique, 1–20 characters). A deleted container shows a notice and creates nothing, as a deleted hive (QR-24). |

### Labels of Several Sizes
*Added 2026-11-07 ([ADR 0062](../07-decisions/0062-label-size-and-prefix-per-type.md)):* labels take the size of their type (HT-13, HV-29).

| ID | Criterion |
|---|---|
| QR-52 | Labels of different sizes printed together are put on pages per size: each size starts on a new page with its own grid (QR-11, QR-14), in the order in which the size first appears among the selected labels; margin and gap are those of the settings. The preview shows the same pages, and the count names all labels and pages. |
| QR-53 | In the form for labels in advance (QR-19, QR-38), picking a type presets the prefix with the type's prefix (HT-14), unless the beekeeper changed the prefix, and the labels take the type's size (HT-13); without a type the prefix is `V-` and the size that of the settings. The form for labels of containers in advance (QR-44) offers the container types (HV-28) in the same way, "No type" by default, with `Eimer-` without a type. |

### Codes for the App Only
*Added 2026-11-07 ([ADR 0060](../07-decisions/0060-labels-for-the-app-only.md)):* a shorter code that only HiveDirector reads, with bigger modules and more error correction.

| ID | Criterion |
|---|---|
| QR-49 | The label page layout in the settings chooses whether new labels can be read "with any camera" (the link of QR-01 and QR-42, the default) or "with HiveDirector only" (QR-50), with a line that says what each means. The choice is device-local and applies to the labels of hives, of containers and in advance. |
| QR-50 | A code for the app only is `HD:` and the hive UUID in base32 (26 characters `A`–`Z` and `2`–`7`, without padding), for a label in advance with a type `/` and the type hint of QR-38 (the code of a predefined type, or the UUID of an own type in base32), then `:` and the hive number as it is, e.g. `HD:H4VJYHT3JVGCVHQ7BINSYPKOL4:V-2026-014`. A container is `HC:`, its UUID in base32, `:` and its name. Parsing accepts both prefixes in any case, rejects an invalid UUID and an empty number or name, and ignores a type hint it does not know; generating and parsing are implemented in `core/model` with JVM unit tests. |
| QR-51 | QR codes for the app only use error correction level Q (25 % of the code may be damaged); links stay at level M. On the default label (QR-11) a code for the app only has 29 × 29 modules instead of 37 × 37. |

## Changed Criteria
- QR-44: the form offers the container types, whose prefix and size the labels take (QR-53).
- QR-11: the label size of the settings applies to labels whose type has no size of its own (QR-52).

## Out of Scope
- Printing directly to a printer without PDF
- Other barcode formats
