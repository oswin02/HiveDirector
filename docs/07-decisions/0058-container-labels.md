# 0058 – Container Labels

Date: 2026-11-06. Status: accepted (proposed to the owner on 2026-11-06, to be confirmed with the specification). Extends [ADR 0038](0038-qr-code-is-a-link.md) and [ADR 0057](0057-extractions-and-containers.md).

## Context
Containers hold the honey of a batch and are filled, emptied and filled again (HV-26, HV-27). The owner asked on 2026-11-06 for QR codes for them, as for hives, so that a scan finds the batch in a container and a container can be set up with a label printed in advance.

## Decision
- A container code is a link, `https://hivedirector.app/c/<UUID>?n=<name>`, on the path `/c/` next to the hive path `/h/` (QR-42). The two kinds are told apart by the path, so a hive code never opens a container and the other way round.
- Labels use the design and the export of the hive labels, in a colour of their own, and can be printed in advance with a prefix and range (QR-43, QR-44).
- A scan opens the batch in the container, or asks to start one; a code of an unknown container offers to create it, so labels in advance work as for hives (QR-45, QR-47).

## Alternatives
- **One path `/h/` for both and a type parameter:** one claim to keep, but the old parser would take a container for a hive. Rejected.
- **Containers without codes, picked from a list:** nothing to print, but with many containers a list is slower than a scan. Rejected by the owner.

## Consequences
- The Android manifest and the verified App Links, the website pages and `web/` get the path `/c/` (QR-46); the in-app scanner knows both kinds.
- The scan flows of the hives (QR-22 to QR-27) stay as they are; the container flow is separate (QR-45, QR-47).
