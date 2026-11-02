# 0004 – QR Code Format

Date: 2026-10-19. Status: superseded by [ADR 0038](0038-qr-code-is-a-link.md) (the code is a link since 2026-11-02).

## Context
Each physical hive carries a printed QR code for life. Scanning it must find the right hive reliably, even if the hive number is changed or duplicated through sync. A person must also be able to check a label by eye.

## Decision
The QR code contains `HD|<hive number>|<hive UUID>`, e.g. `HD|V-2026-014|3f2a9c1e-…`.

- `HD` marks the code as a HiveDirector code.
- The UUID decides which hive is opened.
- The hive number is only a human-readable check; it must not contain `|`.
- Generating and parsing are defined once, centrally, and unit-tested.

## Alternatives
- **UUID only:** robust, but not checkable by a person and not recognisable as a HiveDirector code. Rejected.
- **Hive number only:** short and readable, but breaks when the number changes or is duplicated. Rejected.
- **URL (e.g. `https://…/hive/<uuid>`):** would open in other apps, but implies a web service that does not exist. Rejected.

## Consequences
- Labels stay valid when a colony moves, because the code belongs to the hive.
- Renaming a hive number leaves old labels working; the scanner shows a hint when the numbers differ.
- Any change to the format needs a new decision record and a compatibility rule for old labels.
