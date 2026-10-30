# Feature – QR Codes and Labels

As of: 2026-10-30. Status: binding. Derived from the requirements and the data model; criteria beyond them were confirmed by the project owner on 2026-10-29.

Printing labels is an MVP flow with a Compose UI test (see [testing strategy](../06-quality/testing-strategy.md)). Format decision: [ADR 0004](../07-decisions/0004-qr-code-format.md). Scan target: [ADR 0015](../07-decisions/0015-scan-opens-colony.md).

## User Stories
- As a beekeeper, I print a sheet of QR labels for my hives on a standard A4 label sheet.
- As a beekeeper, I scan the QR code on a hive and land directly on that hive and its colony.

## Acceptance Criteria

### QR Code Content
| ID | Criterion |
|---|---|
| QR-01 | The QR code content is `HD\|<hive number>\|<hive UUID>`, e.g. `HD\|V-2026-014\|3f2a9c1e-…`. |
| QR-02 | Generating and parsing are implemented once, centrally, in `core/model`, with JVM unit tests for both directions. |
| QR-03 | Parsing accepts only content with the prefix `HD`, exactly three parts and a valid UUID. Everything else is reported as "not a HiveDirector code". |
| QR-04 | The QR code is not stored. It is generated from the hive's number and UUID whenever needed. |

### Label Sheet
| ID | Criterion |
|---|---|
| QR-10 | The user selects one or more hives and exports a PDF with an A4 grid of labels. |
| QR-11 | Columns, rows, label size, margins and gaps are configurable in the settings and remembered on the device. |
| QR-12 | The user can choose the first free label position, so partly used sheets can be reused. |
| QR-13 | Each label shows the QR code and the hive's display name (name, or number if empty). |
| QR-14 | The label layout (positions and sizes of all labels on the page) is calculated by a pure function with JVM unit tests. A layout that does not fit on A4 is rejected with a message. |
| QR-15 | When more labels are selected than fit on one page, further pages are added. |
| QR-16 | The PDF is shared through the Android share sheet or saved through the system file dialog. |

### Scanning
| ID | Criterion |
|---|---|
| QR-20 | The in-app scanner uses CameraX and Google ML Kit Barcode Scanning. Scanning runs on the device. |
| QR-21 | Before the first scan, the app explains why it needs the camera permission. Without it, the scanner shows how to grant it. |
| QR-22 | A valid code of a known hive with exactly one open placement opens the colony living in it. Otherwise it opens the hive. The UUID decides which hive is meant. *Changed 2026-10-30:* previously always the hive ([ADR 0015](../07-decisions/0015-scan-opens-colony.md)). |
| QR-23 | If the hive number in the code differs from the stored number, the scan is still handled as in QR-22 and a hint shows both numbers. |
| QR-24 | An unknown UUID, a deleted hive, or a code in another format shows a clear notice. No record is created. |

## Out of Scope
- Printing directly to a printer without PDF
- Other barcode formats
