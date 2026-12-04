# 0113 – Mating Stations Are Records Entered by Hand

Date: 2026-12-03. Status: accepted (chosen by the owner on 2026-12-03). Applies to milestone M43 ([queen rearing](../02-features/queen-rearing.md)).

## Context
A beekeeper who uses a mating station needs its drone colony, season, opening times and rules when planning a series. The Südtiroler Königinnenzuchtverein announces them every year in a circular to its members (PDF) and on its website, where the schedule is a picture. No interface or export was found there or at BeeBreed; the terms of reuse were not checked.

## Decision
`MatingStation` is a synced record the beekeeper types and updates each season. The app fetches nothing and delivers no list. A series copies the name and the drone colony (the name added on 2026-12-04), and queens take both from the series, so a new season does not change the past.

## Alternatives
- **Import of a file kept by the association:** comfortable for many beekeepers, but someone has to maintain it each year and agree on a format. Not now.
- **Reading the website or the circular:** breaks with every change of layout, the schedule is a picture, mistakes of the source would pass unseen. Rejected.
- **A list delivered with the app:** out of date every year, needs a release and the consent of the association. Rejected.
- **Free text on the queen only** (as QN-07 today): no opening times to plan with. Rejected.

## Consequences
- Works without internet and for stations anywhere.
- The beekeeper types a few stations once a season; an outdated station is only noticed by its past season.
- The app stores the name and phone number of a station warden, covered by the privacy note.
