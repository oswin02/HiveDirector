# 0032 – Sync Format 2: Compressed Files per Area

Date: 2026-11-02. Status: accepted. Replaces the encoding and the single file of format 1 in the [sync format](../04-architecture/sync-format.md); the merge stays as decided in [ADR 0003](0003-merge-by-version-counter.md).

## Context
Format 1 is one pretty-printed JSON file with all records. With the reference data of a large operation ([large operations](../02-features/large-operations.md)) it reached 20 MB in 712,000 lines and grows by about 15,000 inspections a year; the app writes it at every sync, so the storage app uploads it again and again, often over mobile data. The business area will add trips, working hours, stock, sales, bookings and invoices, and the owner decided on 2026-11-02 that not everyone shall see everything: the operation shares the beekeeping data, each person sees only their own trips and hours, and only the management sees the business data. The app has not been released yet, so the format can change without migration.

## Decision
- **Areas and folders.** Data is split into three areas, each synced through its own folder chosen in the system dialog:
  - *Beekeeping* (apiaries, hives, stays, colonies, placements, inspections, treatments, tasks, harvest, people): the folder the whole operation shares, file `hivedirector-bees.json.gz`.
  - *Person* (that person's trips and working hours): one folder per person, shared with the management, file `hivedirector-person-<person id>.json.gz`.
  - *Business* (stock, sales, customers, bookings, invoices): a folder only the management shares, file `hivedirector-business.json.gz`.
  A device connects the folders it may see; every staff device the shared folder and its person's folder, the management's devices all of them. Records refer across areas only from person and business data to beekeeping data, never the other way, so the beekeeping data is complete on its own.
- **Encoding.** Each file is compact JSON (no indentation), in the deterministic order of format 1, compressed with gzip. `formatVersion` is 2. Files of format 1 are ignored.
- **Merge.** Every file is merged on its own with the rules of format 1.
- M12 implements the beekeeping area (LO-03); the person and business areas come with the first business module.

## Alternatives
- **Keep one readable file:** simplest, but 20 MB per upload for a large operation, and everyone with the folder sees the finances. Rejected.
- **Only compact JSON, no gzip:** still readable in a text editor, but about 10 MB and growing. Rejected; unpacking gzip is one step with common tools.
- **One file per record kind or per year:** smaller files, but many files to keep consistent and no answer to who sees what. Rejected.
- **Encrypting the business file instead of a separate folder:** one folder for all, but a password to share and keep, and lost data when it is forgotten. Rejected; the storage provider's sharing already decides who sees a folder.

## Consequences
- The sync format document describes format 2; the store text says "open JSON format" instead of "readable JSON".
- The sync screen lists the connected folders; the beekeeping folder works as before.
- The person folders are carried out in M25 ([ADR 0070](0070-person-folders-and-vehicles-in-the-beekeeping-file.md)); how a device connects the business folder is open until M26 ([open questions](../08-delivery/open-questions.md#shared-foundations)).
