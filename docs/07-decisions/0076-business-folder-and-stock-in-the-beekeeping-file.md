# 0076 – The Business Folder, and Stock in the Beekeeping File

Date: 2026-11-16. Status: accepted. Carries out [ADR 0032](0032-sync-format-2.md) for the business area; follows [ADR 0070](0070-person-folders-and-vehicles-in-the-beekeeping-file.md).

## Context
M27 brings the first business data: income, expenses, products, customers, sales and the stock of material. [ADR 0032](0032-sync-format-2.md) put business data in a folder only the management shares; how a device connects it was left open. Staff need to see whether jars or feed are there, and a filling done by staff uses jars, but money, prices and customers are not for everyone. The app has no accounts and no server ([ADR 0001](0001-no-backend-file-sync.md)).

## Decision
- **Business file:** `hivedirector-business.json.gz` in a folder of its own, header `area` `business`. It holds bookings with their subcategories, products, customers, sales with their lines, corrections of the honey stock, and the receipts of the bookings as attachments in `attachments` next to it. Its records refer only to beekeeping data (batches, stock items), never the other way.
- **Material and stock live in the beekeeping file:** stock items and stock bookings, like the vehicles. Every device with the beekeeping folder sees them; the premium gate hides the area, not the data ([ADR 0071](0071-premium-gate-as-a-port-open-as-a-preview.md)). A filling refers to the items it used (beekeeping to beekeeping). A material expense creates a stock booking in the beekeeping file and refers to it (business to beekeeping).
- **Connecting:** the sync screen offers "Connect business folder" next to the person folders. Every device that connects it has the same rights; who may connect is decided by sharing the folder in the storage app.
- **Disconnecting removes the data.** Unlike the person folders (BU-08), "Disconnect business folder" removes all business records and their files from the device after a confirmation, because a phone that leaves the operation should not keep its money and customers. A device that is never disconnected keeps the last state; the app says so.
- **Unreachable folder:** after 14 days without a successful sync of the business folder, the business area shows a hint with the date of the last state. The app never deletes data on its own.
- **Records before the folder:** business records can be created before the folder is connected; they are written at the first sync with it.

## Alternatives
- **Everything in the beekeeping file:** simplest, but every staff phone sees money and customers. Rejected.
- **Stock in the business file too:** staff could not see the stock, and a filling by staff could not refer to an item. Rejected.
- **Delete the data when the folder cannot be reached:** a network failure or an expired login looks the same. Rejected.
- **Rights per person (only sales, no expenses):** needs accounts. Rejected; the operation shares a folder or not.

## Consequences
- Sync format 13 adds the stock to the beekeeping file and the business file as a third kind of file; attachments may lie in two folders, each next to the file of its record.
- The sync screen lists beekeeping, business and person folders.
- Leaving the operation is safe only if the phone is disconnected; the business area says so when connecting.
