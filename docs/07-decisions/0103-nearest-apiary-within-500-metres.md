# 0103 – The Nearest Apiary Within 500 Metres Is Chosen by One Tap

Date: 2026-11-28. Status: accepted.

## Context
Standing at an apiary, the beekeeper has to find it in a list to record a trip, a task or a new colony, or to open its colonies from the apiary overview. The phone's position is already taken on a tap for the apiary edit (AL-01, [ADR 0051](0051-no-map-position-from-gps-and-other-apps.md)), and apiaries carry optional coordinates.

## Decision
- One tap takes the position and chooses the apiary with coordinates that is nearest, when it lies within 500 m (AL-15 to AL-18). The great-circle distance is the one already used for the weather stations.
- Within 500 m means the beekeeper stands at the apiary; a wider radius would pick a neighbouring apiary by mistake. With no apiary inside, nothing is chosen and a message says so.
- The button is part of every apiary choice, in one shared component in `:core:ui`, so that every screen behaves the same (AL-17).
- Nothing about the position is kept; no new permission, the one of AL-02 is used.

## Alternatives
- **Choose the nearest apiary at any distance:** always gives an answer, but picks a wrong apiary when the beekeeper is elsewhere. Rejected.
- **Radius a setting:** more to explain for little gain; the constant can become a setting later. Not now.
- **Sort the list by distance instead of choosing:** needs the position on every opening of a list, which AL-01 rules out (only on a tap). Rejected.

## Consequences
- Apiaries without coordinates cannot be found this way; their position is set in the apiary edit (AL-01).
- GPS accuracy under trees or with only the approximate location can miss the 500 m; the message says no apiary is nearby and the list stays usable.
