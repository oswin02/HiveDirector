# 0058 – Container Labels

Date: 2026-11-06. Status: accepted (proposed to the owner on 2026-11-06, to be confirmed with the specification). Extends [ADR 0038](0038-qr-code-is-a-link.md) and [ADR 0057](0057-extractions-and-containers.md).

## Context
Containers hold the honey of a batch and are filled, emptied and filled again (HV-26, HV-27). The owner asked on 2026-11-06 for QR codes for them, as for hives, so that a scan finds the batch in a container and a container can be set up with a label printed in advance.

## Decision
- A container code is a link on the path of the hive codes with the kind `k=c`, `https://hivedirector.app/h/<UUID>?n=<name>&k=c` (QR-42). The two kinds are told apart by the parameter, so a hive code never opens a container and the other way round. The App Links, the manifest and the website need no change (QR-46).
- Labels use the design and the export of the hive labels, in a colour of their own, and can be printed in advance with a prefix and range (QR-43, QR-44).
- A scan opens the batch in the container, or asks to start one; a code of an unknown container offers to create it, so labels in advance work as for hives (QR-45, QR-47).

## Alternatives
- **A path of its own, `/c/`:** the kinds are told apart by the path, but the manifest, the verified App Links and the website would all need the new path. Rejected by the owner.
- **Containers without codes, picked from a list:** nothing to print, but with many containers a list is slower than a scan. Rejected by the owner.

## Consequences
- The parser of `core/model` reads the kind; the in-app scanner knows both. The website shows its hive text for a container link until its wording is made neutral, which needs no change of paths or hosting.
- The scan flows of the hives (QR-22 to QR-27) stay as they are; the container flow is separate (QR-45, QR-47).
