# 0089 – Reference Data of Ten Years

Date: 2026-11-24. Status: accepted. Extends [0032](0032-sync-format-2.md) (limit of the sync file) and the scale tests of [large operations](../02-features/large-operations.md).

## Context
An operation that works ten years with the app has about five times the records of the two-year reference data. The review of 2026-11-17 only estimated the figures ([open questions](../08-delivery/open-questions.md)).

## Decision
- `ReferenceData` covers ten years by default (`years` can shrink it) and holds per year a harvest batch, time entries, bookings and sales as well.
- Limits that hold unchanged with ten years: lists under 300 ms (LO-01), a sync without changes under 2 s (LO-02), the figures of a year under 500 ms (EV-12).
- The compressed sync file limit (LO-03) is 4 MB for two years of data and 12 MB for ten years. Measured with ten years: 9.8 MB for the beekeeping data. The 12 MB is a ceiling for today, not a goal: the growth itself (years or archive, tombstones) is [#189](https://github.com/oswin02/HiveDirector/issues/189).
- Replaced for the sync file by [ADR 0090](0090-sync-file-per-year-and-conflict-copies.md): the main file stays under 4 MB with ten years, a year file under 2 MB (measured 2.9 MB and 0.9 MB), and the 12 MB ceiling no longer applies.
- The sync scale tests need a test heap of 3 GB.

## Alternatives
- 4 MB for ten years: the test would stay red until #189 is solved.
- Only the ten-year limit: a regression of the two-year size would go unnoticed.
