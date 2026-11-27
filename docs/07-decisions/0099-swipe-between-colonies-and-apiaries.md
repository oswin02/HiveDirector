# 0099 – Swipe between Colonies and Apiaries

Date: 2026-11-27. Status: accepted.

## Context
Working through an apiary, the beekeeper opens a colony, goes back to the list and opens the next one. With 30 colonies at an apiary that is two taps and a scroll per colony. The same holds for the pages of the apiaries. The owner asked on 2026-11-27 to swipe between colonies, within the apiary when the colony was opened from one, otherwise between all colonies, and to swipe between apiaries.

## Decision
- The colony detail is a pager over the colonies of the list it was opened from: of one apiary, or all colonies (HM-46). The colonies are not carried in the route, only the scope: an apiary or all, with the filters active / all and by apiary at the moment of the tap. The pager reads the list of that scope in the order of the colony list (LO-07).
- The page of an apiary is a pager over the apiaries in the order of the apiary overview (LO-18). That order depends on the overdue inspections, so the route carries the ids of the apiaries (a few dozen), frozen when the page opens.
- The first and the last page do not wrap around; one step back leaves the pager, not the pages swiped through (HM-47).
- A detail opened from a scan, the due overview, a notification, a history, a task or a hive stays one colony without swiping.

## Alternatives
- **Carry the list of ids in the route:** shows exactly what the list showed, also with a search text, but a route with 1000 ids is large and goes stale when records change. Rejected.
- **Swipe through the search result too:** the colonies found by a search text would be the pages. Rejected; the search is a way to find one colony, and the neighbours of a search result are of no use.
- **Previous and next buttons in the top bar:** discoverable, but a second tap per colony and the top bar is full (LF-12). Rejected; can follow if swiping is not found.
- **Wrap around at the ends:** endless, but the beekeeper loses the sense of "done with this apiary". Rejected.

## Consequences
- `ColonyDetailRoute` gets a scope; `ApiaryColoniesRoute` knows the order of the apiaries.
- No change to the data, the database or the sync format.
- A horizontally scrolling element on a page takes the swipe first.
