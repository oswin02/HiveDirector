# 0032 – Compact Sync File

Date: 2026-11-02. Status: accepted. Changes the encoding rule of the [sync format](../04-architecture/sync-format.md).

## Context
The sync file has been written pretty-printed with two-space indentation, so it stays readable and its diffs stay small. With the reference data of a large operation ([large operations](../02-features/large-operations.md)) the file reached 20 MB in 712,000 lines; about half of it was indentation and line breaks. The app writes the file at every sync, and sync runs at every start of the app, so the storage app uploads it again and again, often over mobile data at the apiary.

## Decision
The file is written as compact JSON: no indentation and no line breaks between values, with the same deterministic order of keys and records as before (LO-03). The content, the field names and `formatVersion` stay the same, so older app versions read the new file, and the new version reads files written with indentation. Readers who want to look into the file use any JSON viewer or formatter.

## Alternatives
- **Keep the indentation:** readable in a plain text editor, but doubles the size of every upload. Rejected.
- **Compress the file (gzip):** smallest, but no longer readable at all without tools, and older app versions could not read it, so it would need a new `formatVersion`. Rejected for now; it can follow when files grow further.
- **Split the file, e.g. per apiary or per year:** smaller uploads, but a new format and merge across files. Out of scope (large operations).

## Consequences
- The sync format document drops "pretty-printed" and says "compact".
- Small diffs between versions of the file are no longer visible line by line; the open format (ADR 0025) stays the same.
