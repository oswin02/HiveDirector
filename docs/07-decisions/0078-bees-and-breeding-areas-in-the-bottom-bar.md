# 0078 – "Bees" and "Breeding" in the Bottom Bar

Date: 2026-11-19. Status: accepted. Amends [ADR 0054](0054-colonies-and-apiaries-as-separate-areas.md).

## Context
The bottom bar has the areas Colonies, Apiaries, Due, Business and More. Colonies and Apiaries are two views of the same hierarchy: the colony list is grouped by apiary, and an apiary opens its colonies. They use two of the five places of a bottom bar. Breeding, the work the owner does most with queens, lies in "More" and in the menu of the colony list; forming colonies (splits, swarms, purchases) has no place at all and is only a label (`origin`) at the colony.

The owner wants a place of its own for breeding, in which colony formation sits, and asked on 2026-11-19 whether the Colonies button should make room for it. Colonies cannot simply go: the colony is the central object, search and filters hang on it, and a beekeeper with one apiary has no use for an apiary overview. ADR 0054 separated the two areas because one area named "Apiaries" showed a screen titled "Colonies".

## Decision
- The bottom bar (and the navigation rail from 600 dp, LS-01) has the areas **Bees**, **Due**, **Breeding**, **Business** and **More**.
- **Bees** has a switch at the top, "Colonies | Apiaries" (a segmented button). "Colonies" shows the colony list of LO-14, "Apiaries" the apiary overview of LO-15; each keeps its own history. The area always shows what the switch says, so the mismatch that ADR 0054 removed does not come back. The choice is a device setting and is kept (LO-16).
- **Breeding** starts with a page of modules, like Business: Queens, Colony formation, Formed colonies ([colony formation](../02-features/colony-formation.md)). The queen list is no longer reached through the menu of the colony list.
- The scan button stays on the start screens of the areas. Back on the start screen of another area goes to Bees; back on Bees leaves the app.
- The premium gate does not change. Breeding is no area of the business area: queens and colony formation stay free (BU-03); the breeding functions that follow the gate (QN-17) are parts of the queen and colony pages, not of the bottom bar.

## Alternatives
- **Remove Business from the bar (into "More"):** frees a place without touching the colony list. Rejected: Business has six modules that some beekeepers use every day, and the owner considers offering the whole app for free; Business would then be a normal area.
- **Keep both tabs and put breeding into "More":** changes nothing, and breeding stays hidden. Rejected.
- **Six areas:** too many for a bottom bar (ADR 0054).
- **Honey as the new area (harvest, batches, stock, sales):** a good candidate, but breeding is the owner's own focus. Honey can follow in a later milestone if "More" stays crowded.

## Consequences
- LO-05, LO-14 to LO-17 and LS-01 change ([large operations](../02-features/large-operations.md), [large screens](../02-features/large-screens.md)); the navigation tests, the screens list and the screenshots change; the store texts mention the areas.
- The area used last (LO-16) now also remembers the switch of "Bees".
- Nothing changes in the data. Breeding functions in the queen page and the colony page stay as they are.
